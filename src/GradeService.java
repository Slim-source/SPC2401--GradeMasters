import java.rmi.Remote;
import java.rmi.RemoteException;

public interface GradeService extends Remote {
    void submitMark(String studentId, String unitCode, int mark, String requestId) throws RemoteException;
    int getMark(String studentId, String unitCode) throws RemoteException;
    void publishMarks(String unitCode) throws RemoteException;
    void subscribe(String studentId, StudentListener listener, int leaseSeconds) throws RemoteException;
    void unsubscribe(String studentId) throws RemoteException;
    SerialisationMode getSerialisationMode() throws RemoteException;
}
