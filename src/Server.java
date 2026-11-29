import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.ExportException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Server {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? parsePort(args[0]) : 1099;
        Files.createDirectories(Path.of("evidence"));

        Registry registry;
        try {
            registry = LocateRegistry.createRegistry(port);
        } catch (ExportException portInUse) {
            registry = LocateRegistry.getRegistry("localhost", port);
        }

        GradeServiceImpl service = new GradeServiceImpl();
        registry.rebind("GradeService", service);
        System.out.println("GradeService bound on port " + port);
    }

    private static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("Port must be between 1 and 65535");
            }
            return port;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid port: " + value);
        }
    }
}