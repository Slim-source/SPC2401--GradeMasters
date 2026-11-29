import java.rmi.Remote;
import java.rmi.RemoteException;
// Callback interface that the server invokes on the student client
public interface StudentListener extends Remote {
 // Called by the server when marks for a unit are published
 void markPublished(String unitCode) throws RemoteException;
}
