
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.UUID;
public class LecturerClient {
 public static void main(String[] args) throws Exception {
 Registry registry = LocateRegistry.getRegistry(args.length > 0 ? args[0] : "localhost", 1099);
 GradeService service = (GradeService) registry.lookup("GradeService");
 String reqId = UUID.randomUUID().toString();
 service.submitMark("KYU001", "SPC2401", 78, reqId);
 System.out.println("Mark submitted");
 service.publishMarks("SPC2401");
 System.out.println("Marks published");
 }
}
