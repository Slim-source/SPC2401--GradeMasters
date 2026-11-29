import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
// Concrete implementation of the remote GradeService
public class GradeServiceImpl extends UnicastRemoteObject implements GradeService {
 // Thread-safe map: key = studentId+unitCode, value = mark
 private final ConcurrentHashMap<String, Integer> marks = new ConcurrentHashMap<>();
 // Track processed request IDs so retries do not apply twice
 private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();
 // studentId -> (listener, lease expiry timestamp)
 private final ConcurrentHashMap<String, Subscription> subscriptions = new ConcurrentHashMap<>();
 // Pool used only for notifications so we never hold a lock while calling back
 private final ExecutorService notifierPool = Executors.newFixedThreadPool(20);
 // Simple counter of successful submissions
 private final AtomicInteger submitted = new AtomicInteger(0);
 // Logger for failures
 private static final Logger LOG = Logger.getLogger(GradeServiceImpl.class.getName());
 public GradeServiceImpl() throws RemoteException {
 super(); // export the object
 }
 private String key(String sid, String unit) {
 return sid + "|" + unit;
 }
 @Override
 public void submitMark(String studentId, String unitCode, int mark, String requestId) throws RemoteException {
 if (mark < 0 || mark > 100) {
 LOG.warning("Invalid mark " + mark + " for " + studentId);
 throw new RemoteException("Mark must be 0-100");
 }
 if (!processedRequests.add(requestId)) {
 LOG.info("Duplicate requestId " + requestId + " ignored");
 return;
 }
 marks.put(key(studentId, unitCode), mark);
 submitted.incrementAndGet();
 LOG.info("Stored mark " + mark + " for " + studentId + " " + unitCode);
 }
 @Override
 public int getMark(String studentId, String unitCode) throws RemoteException {
 Integer m = marks.get(key(studentId, unitCode));
 if (m == null) {
 throw new RemoteException("No mark found for " + studentId + " " + unitCode);
 }
 return m;
 }
 @Override
 public void publishMarks(String unitCode) throws RemoteException {
 List<Map.Entry<String, Subscription>> snapshot = new ArrayList<>(subscriptions.entrySet());
 for (Map.Entry<String, Subscription> e : snapshot) {
 Subscription sub = e.getValue();
 if (sub.expiry < System.currentTimeMillis()) {
 subscriptions.remove(e.getKey());
 continue;
 }
 notifierPool.submit(() -> {
 try {
 sub.listener.markPublished(unitCode);
 } catch (RemoteException ex) {
 LOG.warning("Unreachable listener for " + e.getKey() + ": " + ex.getMessage());
 subscriptions.remove(e.getKey());
 }
 });
 }
 }
 @Override
 public void subscribe(String studentId, StudentListener listener, int leaseSeconds) throws RemoteException {
 long expiry = System.currentTimeMillis() + leaseSeconds * 1000L;
 subscriptions.put(studentId, new Subscription(listener, expiry));
 LOG.info("Subscribed " + studentId + " until " + expiry);
 }
 @Override
 public void unsubscribe(String studentId) throws RemoteException {
 subscriptions.remove(studentId);
 }
 private static class Subscription {
 final StudentListener listener;
 final long expiry;
 Subscription(StudentListener l, long exp) {
 this.listener = l;
 this.expiry = exp;
 }
 }
}