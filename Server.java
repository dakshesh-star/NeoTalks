package chatapp.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server.java — The main server program.
 *
 * HOW IT WORKS:
 * 1. Opens a ServerSocket on a port (like opening a door at a specific address).
 * 2. Waits in a loop for clients to connect (accept() blocks until someone connects).
 * 3. For each new connection, creates a ClientHandler thread so it can keep
 *    listening for more clients without getting stuck on one.
 *
 * RUN THIS FIRST before starting any clients.
 * Usage: java chatapp.server.Server [port]   (default port: 5000)
 */
public class Server {

    private static final int DEFAULT_PORT = 5000;

    // ConcurrentHashMap is thread-safe — multiple threads can read/write safely.
    // Key = username, Value = the handler for that client
    private Map<String, ClientHandler> connectedClients = new ConcurrentHashMap<>();

    public void start(int port) {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║        Multi-User Chat Server        ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println("[SERVER] Starting on port " + port + "...");

        // Try-with-resources: automatically closes the ServerSocket when done
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[SERVER] Ready! Waiting for clients to connect...\n");

            // This loop runs forever, accepting new connections
            while (true) {
                // accept() BLOCKS here — it pauses and waits until a client connects
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] New connection from: " + clientSocket.getInetAddress().getHostAddress());

                // Create a handler for this client
                ClientHandler handler = new ClientHandler(clientSocket, connectedClients);

                // Run the handler in a NEW THREAD so we can go back to accepting more clients
                Thread thread = new Thread(handler);
                thread.setDaemon(true); // Dies when main program exits
                thread.start();
            }

        } catch (IOException e) {
            System.err.println("[SERVER ERROR] Could not start server: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;

        // Allow custom port via command line: java Server 6000
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("[WARNING] Invalid port. Using default: " + DEFAULT_PORT);
            }
        }

        new Server().start(port);
    }
}
