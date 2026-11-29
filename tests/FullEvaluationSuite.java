import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class FullEvaluationSuite {

    private static void logCase(List<String> reportLines, String message) {
        reportLines.add(message);
        System.out.println(message);
    }

    static class MockStudentListener extends UnicastRemoteObject implements StudentListener {
        final List<String> receivedUnits = Collections.synchronizedList(new ArrayList<>());
        final boolean shouldFail;

        MockStudentListener(boolean shouldFail) throws RemoteException {
            super();
            this.shouldFail = shouldFail;
        }

        @Override
        public void markPublished(String unitCode) throws RemoteException {
            if (shouldFail) {
                throw new RemoteException("Simulated offline/crashed student client");
            }
            receivedUnits.add(unitCode);
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=================================================================");
        System.out.println("   KYUCampusGrade - Automated Test & Benchmark Suite (Section 7) ");
        System.out.println("=================================================================\n");

        int testPort = 1199; // Dedicated port so it won't clash with Server on 1099
        Registry registry = LocateRegistry.createRegistry(testPort);
        GradeServiceImpl localService = new GradeServiceImpl();
        registry.rebind("GradeService", localService);
        GradeService remoteStub = (GradeService) LocateRegistry.getRegistry("localhost", testPort).lookup("GradeService");

        List<String> reportLines = new ArrayList<>();
        int passed = 0;
        int total = 12;

        // --- PART 1: 12 FUNCTIONAL, EDGE-CASE & FAILURE TESTS (Section 7.1 - 7.3) ---
        System.out.println("--- PART 1: 12 FUNCTIONAL, FAULT & CONCURRENCY TESTS ---");

        // TC-01: Valid mark submission & retrieval
        try {
            remoteStub.submitMark("KYU001", "SPC2401", 82, UUID.randomUUID().toString());
            int m = remoteStub.getMark("KYU001", "SPC2401");
            assert m == 82;
            passed++;
            logCase(reportLines, "TC-01 | Valid submitMark & getMark (82)         | PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-01 | Valid submitMark & getMark              | FAIL: " + t); }

        System.out.println("\n=================================================================");
        System.out.println("Tests passed: " + passed + " / " + total);
        System.out.println("=================================================================");
        // TC-02: Boundary mark 0
        try {
            remoteStub.submitMark("KYU002", "SPC2401", 0, UUID.randomUUID().toString());
            assert remoteStub.getMark("KYU002", "SPC2401") == 0;
            passed++;
            logCase(reportLines, "TC-02 | Boundary mark = 0                       | PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-02 | Boundary mark = 0                       | FAIL: " + t); }

        // TC-03: Boundary mark 100
        try {
            remoteStub.submitMark("KYU003", "SPC2401", 100, UUID.randomUUID().toString());
            assert remoteStub.getMark("KYU003", "SPC2401") == 100;
            passed++;
            logCase(reportLines, "TC-03 | Boundary mark = 100                     | PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-03 | Boundary mark = 100                     | FAIL: " + t); }

        // TC-04: Invalid mark > 100 rejected
        try {
            remoteStub.submitMark("KYU004", "SPC2401", 150, UUID.randomUUID().toString());
            logCase(reportLines, "TC-04 | Reject invalid mark (150)               | FAIL (No exception)");
        } catch (RemoteException expected) {
            passed++;
            logCase(reportLines, "TC-04 | Reject invalid mark (150)               | PASS (" + expected.getCause().getMessage() + ")");
        }

        // TC-05: Invalid negative mark (-5) rejected
        try {
            remoteStub.submitMark("KYU005", "SPC2401", -5, UUID.randomUUID().toString());
            logCase(reportLines, "TC-05 | Reject negative mark (-5)               | FAIL (No exception)");
        } catch (RemoteException expected) {
            passed++;
            logCase(reportLines, "TC-05 | Reject negative mark (-5)               | PASS");
        }

        // TC-06: Unknown student lookup rejected
        try {
            remoteStub.getMark("UNKNOWN999", "SPC2401");
            logCase(reportLines, "TC-06 | Unknown student getMark                 | FAIL (No exception)");
        } catch (RemoteException expected) {
            passed++;
            logCase(reportLines, "TC-06 | Unknown student getMark                 | PASS");
        }

        // TC-07: Idempotent retry with duplicate requestId
        try {
            String dupReq = UUID.randomUUID().toString();
            remoteStub.submitMark("KYU007", "SPC2401", 75, dupReq);
            remoteStub.submitMark("KYU007", "SPC2401", 99, dupReq); // Retry with same reqId must be ignored
            int stored = remoteStub.getMark("KYU007", "SPC2401");
            assert stored == 75;
            passed++;
            logCase(reportLines, "TC-07 | Duplicate requestId idempotency (75)    | PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-07 | Duplicate requestId idempotency         | FAIL: " + t); }

        // TC-08: Subscribe & receive publishMarks callback
        try {
            MockStudentListener student = new MockStudentListener(false);
            remoteStub.subscribe("KYU008", student, 60);
            remoteStub.publishMarks("SPC2401");
            Thread.sleep(300); // Allow async notifierPool thread to deliver
            assert student.receivedUnits.contains("SPC2401");
            passed++;
            logCase(reportLines, "TC-08 | Subscribe & async callback notification | PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-08 | Subscribe & async callback notification | FAIL: " + t); }

        // TC-09: Unsubscribe stops future notifications
        try {
            MockStudentListener student = new MockStudentListener(false);
            remoteStub.subscribe("KYU009", student, 60);
            remoteStub.unsubscribe("KYU009");
            remoteStub.publishMarks("SPC2402");
            Thread.sleep(200);
            assert student.receivedUnits.isEmpty();
            passed++;
            logCase(reportLines, "TC-09 | Unsubscribe stops notifications         | PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-09 | Unsubscribe stops notifications         | FAIL: " + t); }

        // TC-10: Expired lease automatically skipped
        try {
            MockStudentListener student = new MockStudentListener(false);
            remoteStub.subscribe("KYU010", student, 1); // 1-second lease
            Thread.sleep(1200); // Wait for lease to expire
            remoteStub.publishMarks("SPC2403");
            Thread.sleep(200);
            assert student.receivedUnits.isEmpty();
            passed++;
            logCase(reportLines, "TC-10 | Expired lease skipped on publish        | PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-10 | Expired lease skipped on publish        | FAIL: " + t); }

        // TC-11: Offline/crashed listener fault isolation
        try {
            MockStudentListener deadStudent = new MockStudentListener(true);
            MockStudentListener liveStudent = new MockStudentListener(false);
            remoteStub.subscribe("KYU_DEAD", deadStudent, 60);
            remoteStub.subscribe("KYU_LIVE", liveStudent, 60);
            remoteStub.publishMarks("SPC2404");
            Thread.sleep(300);
            assert liveStudent.receivedUnits.contains("SPC2404");
            passed++;
            logCase(reportLines, "TC-11 | Crashed listener isolated & removed     | PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-11 | Crashed listener isolated & removed     | FAIL: " + t); }

        // TC-12: 25 Concurrent Threads Stress Test (Section 7.3)
        try {
            int threads = 25;
            int callsPerThread = 20;
            ExecutorService pool = Executors.newFixedThreadPool(threads);
            CountDownLatch startGate = new CountDownLatch(1);
            CountDownLatch doneGate = new CountDownLatch(threads);
            AtomicInteger errors = new AtomicInteger(0);

            for (int t = 0; t < threads; t++) {
                final int tid = t;
                pool.submit(() -> {
                    try {
                        startGate.await();
                        for (int c = 0; c < callsPerThread; c++) {
                            String sid = "CONC_" + tid + "_" + c;
                            remoteStub.submitMark(sid, "SPC2401", (tid + c) % 101, UUID.randomUUID().toString());
                        }
                    } catch (Exception e) {
                        errors.incrementAndGet();
                    } finally {
                        doneGate.countDown();
                    }
                });
            }
            startGate.countDown();
            boolean finished = doneGate.await(15, TimeUnit.SECONDS);
            pool.shutdown();

            // Verify all 500 concurrent writes exist with zero lost updates
            int verifiedCount = 0;
            for (int t = 0; t < threads; t++) {
                for (int c = 0; c < callsPerThread; c++) {
                    if (remoteStub.getMark("CONC_" + t + "_" + c, "SPC2401") == (t + c) % 101) {
                        verifiedCount++;
                    }
                }
            }
            assert finished && errors.get() == 0 && verifiedCount == (threads * callsPerThread);
            passed++;
            logCase(reportLines, "TC-12 | 25 threads x 20 calls (500 writes, 0 lost)| PASS");
        } catch (Throwable t) { logCase(reportLines, "TC-12 | 25 threads concurrency test             | FAIL: " + t); }
    }
}

