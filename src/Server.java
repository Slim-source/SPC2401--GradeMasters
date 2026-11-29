import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
// Starts the RMI registry and binds the GradeService
public class Server {
 public static void main(String[] args) throws Exception {
 Registry registry = LocateRegistry.createRegistry(1099);
 GradeService service = new GradeServiceImpl();
 registry.rebind("GradeService", service);
 System.out.println("GradeService bound and ready");
 }
}
