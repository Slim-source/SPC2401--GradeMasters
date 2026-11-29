
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
public class StudentClient extends UnicastRemoteObject implements StudentListener {
 public StudentClient() throws RemoteException {}
 @Override
 public void markPublished(String unitCode) throws RemoteException {
 System.out.println("Notification received: marks published for " + unitCode);
 }
 public static void main(String[] args) throws Exception {
 Registry registry = LocateRegistry.getRegistry(args.length > 0 ? args[0] : "localhost", 1099);
 GradeService service = (GradeService) registry.lookup("GradeService");
 StudentListener me = new StudentClient();
 service.subscribe("KYU001", me, 3600);
 System.out.println("Subscribed – waiting for notifications");
 Thread.sleep(Long.MAX_VALUE);
 }
}
