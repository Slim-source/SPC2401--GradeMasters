import java.rmi.Remote;
import java.rmi.RemoteException;
// Remote interface that clients use to call the grading service
public interface GradeService extends Remote {
 // Submit a mark; requestId makes retries idempotent
 void submitMark(String studentId, String unitCode, int mark, String requestId) throws RemoteException;
 // Retrieve a mark
 int getMark(String studentId, String unitCode) throws RemoteException;
 // Publish marks for a unit (triggers callbacks)
 void publishMarks(String unitCode) throws RemoteException;
 // Subscribe a student; leaseSeconds is the lifetime of the subscription
 void subscribe(String studentId, StudentListener listener, int leaseSeconds) throws RemoteException;
 // Remove a subscription
 void unsubscribe(String studentId) throws RemoteException;
}

