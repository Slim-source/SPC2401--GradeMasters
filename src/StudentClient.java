import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.*;

public class StudentClient extends UnicastRemoteObject implements StudentListener {
    private static final Logger LOG = Logger.getLogger(StudentClient.class.getName());
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static {
        try {
            FileHandler fh = new FileHandler("evidence/student.log", true);
            fh.setFormatter(new SimpleFormatter() {
                @Override
                public String format(LogRecord r) {
                    return DTF.format(LocalDateTime.now()) + " [STUDENT] " + r.getMessage() + "\n";
                }
            });
            LOG.addHandler(fh);
            LOG.setUseParentHandlers(false);
        } catch (Exception ignored) {}
    }

    public StudentClient() throws RemoteException {}

    @Override
    public void markPublished(String unitCode) throws RemoteException {
        System.out.println(">>> Notification: marks published for " + unitCode);
        LOG.info("Received markPublished for " + unitCode);
    }

    public static void main(String[] args) throws Exception {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port   = (args.length > 1) ? Integer.parseInt(args[1]) : 1099;
        String studentId = (args.length > 2) ? args[2] : "KYU001";

        Registry registry = LocateRegistry.getRegistry(host, port);
        GradeService service = (GradeService) registry.lookup("GradeService");

        StudentListener me = new StudentClient();
        service.subscribe(studentId, me, 3600);          // lease 1 hour
        System.out.println(studentId + " subscribed. Waiting for notifications...");
        LOG.info("Subscribed " + studentId);

        // Keep the client alive so it can receive callbacks
        Thread.sleep(30_000);   // wait 30 s for a publish

        service.unsubscribe(studentId);
        System.out.println(studentId + " unsubscribed.");
        LOG.info("Unsubscribed " + studentId);
    }
}