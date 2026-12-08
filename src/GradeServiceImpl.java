import java.io.IOException;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.*;

public class GradeServiceImpl extends UnicastRemoteObject implements GradeService {

    private final ConcurrentHashMap<String, Integer> marks = new ConcurrentHashMap<>();
    private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<String, Subscription> subscriptions = new ConcurrentHashMap<>();
    private final ExecutorService notifierPool = Executors.newFixedThreadPool(20);
    private final AtomicInteger submitted = new AtomicInteger(0);

    // Timestamped file logger (Section 6 requirement)
    private static final Logger LOG = Logger.getLogger(GradeServiceImpl.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("evidence/server.log", true);
            fh.setFormatter(new SimpleFormatter() {
                private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                @Override
                public String format(LogRecord record) {
                    return dtf.format(LocalDateTime.now()) + " [" + record.getLevel() + "] "
                            + record.getMessage() + System.lineSeparator();
                }
            });
            LOG.addHandler(fh);
            LOG.setUseParentHandlers(false);
        } catch (IOException e) {
            System.err.println("Could not open server log: " + e.getMessage());
        }
    }

    public GradeServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public SerialisationMode getSerialisationMode() throws RemoteException {
        return SerialisationMode.BY_VALUE;
    }

    private String key(String sid, String unit) {
        return sid + "|" + unit;
    }

    @Override
    public void submitMark(String studentId, String unitCode, int mark, String requestId) throws RemoteException {
        if (mark < 0 || mark > 100) {
            LOG.warning("Invalid mark " + mark + " rejected for " + studentId);
            throw new RemoteException("Mark must be between 0 and 100");
        }
        if (!processedRequests.add(requestId)) {
            LOG.info("Duplicate requestId " + requestId + " ignored (idempotent)");
            return;
        }
        marks.put(key(studentId, unitCode), mark);
        submitted.incrementAndGet();
        LOG.info("Stored mark " + mark + " for " + studentId + " " + unitCode + " (req=" + requestId + ")");
    }

    @Override
    public int getMark(String studentId, String unitCode) throws RemoteException {
        Integer m = marks.get(key(studentId, unitCode));
        if (m == null) {
            throw new RemoteException("No mark found for " + studentId + " " + unitCode);
        }
        LOG.info("Returned mark " + m + " for " + studentId + " " + unitCode);
        return m;
    }

    @Override
    public void publishMarks(String unitCode) throws RemoteException {
        LOG.info("Publishing marks for unit " + unitCode);
        List<Map.Entry<String, Subscription>> snapshot = new ArrayList<>(subscriptions.entrySet());
        for (Map.Entry<String, Subscription> e : snapshot) {
            Subscription sub = e.getValue();
            if (sub.expiry < System.currentTimeMillis()) {
                subscriptions.remove(e.getKey());
                LOG.info("Removed expired lease for " + e.getKey());
                continue;
            }
            notifierPool.submit(() -> {
                try {
                    sub.listener.markPublished(unitCode);
                    LOG.info("Notified " + e.getKey() + " for " + unitCode);
                } catch (RemoteException ex) {
                    LOG.warning("Unreachable listener " + e.getKey() + ": " + ex.getMessage());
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
        LOG.info("Unsubscribed " + studentId);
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