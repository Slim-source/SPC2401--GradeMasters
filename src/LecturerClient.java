import java.rmi.ConnectException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.logging.*;

public class LecturerClient {
    private static final Logger LOG = Logger.getLogger(LecturerClient.class.getName());
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static {
        try {
            FileHandler fh = new FileHandler("evidence/lecturer.log", true);
            fh.setFormatter(new SimpleFormatter() {
                @Override
                public String format(LogRecord r) {
                    return DTF.format(LocalDateTime.now()) + " [LECTURER] " + r.getMessage() + "\n";
                }
            });
            LOG.addHandler(fh);
            LOG.setUseParentHandlers(false);
        } catch (Exception ignored) {}
    }

    public static void main(String[] args) throws Exception {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port   = (args.length > 1) ? Integer.parseInt(args[1]) : 1099;

        GradeService service = lookupWithRetry(host, port);

        // Demonstrate all five methods
        String reqId = UUID.randomUUID().toString();
        submitWithRetry(service, "KYU001", "SPC2401", 78, reqId);

        int mark = service.getMark("KYU001", "SPC2401");
        System.out.println("Retrieved mark: " + mark);
        LOG.info("getMark returned " + mark);

        service.publishMarks("SPC2401");
        LOG.info("publishMarks called");

        // Optional: show serialisation mode
        System.out.println("Serialisation mode: " + service.getSerialisationMode());
    }

    private static GradeService lookupWithRetry(String host, int port) throws Exception {
        for (int i = 1; i <= 3; i++) {
            try {
                Registry reg = LocateRegistry.getRegistry(host, port);
                return (GradeService) reg.lookup("GradeService");
            } catch (ConnectException e) {
                LOG.warning("Lookup attempt " + i + " failed: " + e.getMessage());
                Thread.sleep(1000);
            }
        }
        throw new RuntimeException("Could not connect to server after retries");
    }

    private static void submitWithRetry(GradeService service, String sid, String unit,
                                        int mark, String reqId) throws Exception {
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                service.submitMark(sid, unit, mark, reqId);
                System.out.println("submitMark succeeded on attempt " + attempt);
                LOG.info("submitMark success req=" + reqId);
                return;
            } catch (Exception e) {
                LOG.warning("submitMark attempt " + attempt + " failed: " + e.getMessage());
                if (attempt == 3) throw e;
                Thread.sleep(1000);
            }
        }
    }
}