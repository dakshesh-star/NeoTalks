package chatapp.server;

import chatapp.common.Message;

import java.io.*;
import java.net.Socket;
import java.util.Map;

/**
 * ClientHandler.java
 *
 * Every time a new client connects, the Server creates a new ClientHandler
 * and runs it in its own Thread. This is how multiple users can be handled
 * at the same time — each one gets its own dedicated thread.
 *
 * Think of it like: Server = hotel reception, ClientHandler = each room attendant.
 */
public class ClientHandler implements Runnable {

    private Socket socket;                        // The connection to this specific client
    private ObjectInputStream inputStream;        // We read Messages FROM the client
    private ObjectOutputStream outputStream;      // We send Messages TO the client
    private String username;
    private Map<String, ClientHandler> clients;   // Shared map of ALL connected clients

    public ClientHandler(Socket socket, Map<String, ClientHandler> clients) {
        this.socket = socket;
        this.clients = clients;
    }

    @Override
    public void run() {
        try {
            // Set up streams. IMPORTANT: Output stream must be opened FIRST.
            outputStream = new ObjectOutputStream(socket.getOutputStream());
            inputStream  = new ObjectInputStream(socket.getInputStream());

            // --- Step 1: Receive the JOIN message to get the username ---
            Message joinMsg = (Message) inputStream.readObject();
            this.username = joinMsg.getSender();

            // Check if username is already taken
            if (clients.containsKey(username)) {
                sendMessage(new Message(Message.Type.SERVER, "Server",
                        "Username '" + username + "' is already taken. Disconnecting."));
                closeConnection();
                return;
            }

            // Register this client in the shared map
            clients.put(username, this);
            System.out.println("[SERVER] " + username + " connected. Total online: " + clients.size());

            // Welcome this user
            sendMessage(new Message(Message.Type.SERVER, "Server",
                    "Welcome, " + username + "! Type /help for commands."));

            // Tell EVERYONE else that this user joined
            broadcast(new Message(Message.Type.JOIN, "Server",
                    username + " has joined the chat!"), username);

            // Send the current user list to the new user
            sendUserList();

            // --- Step 2: Main loop — keep reading messages from this client ---
            Message incoming;
            while ((incoming = (Message) inputStream.readObject()) != null) {
                handleMessage(incoming);
            }

        } catch (IOException e) {
            // Client disconnected (closed their window, lost internet, etc.)
        } catch (ClassNotFoundException e) {
            System.err.println("[ERROR] Unknown message type received: " + e.getMessage());
        } finally {
            disconnect();
        }
    }

    /**
     * Decides what to do with an incoming message based on its type.
     */
    private void handleMessage(Message msg) {
        switch (msg.getType()) {
            case CHAT:
                System.out.println("[CHAT] " + msg);
                broadcast(msg, null); // null = send to everyone including sender? No — broadcast skips sender
                break;

            case PRIVATE:
                System.out.println("[PM] " + msg.getSender() + " -> " + msg.getReceiver() + ": " + msg.getContent());
                sendPrivateMessage(msg);
                break;

            case LEAVE:
                disconnect();
                break;

            default:
                System.out.println("[SERVER] Unhandled message type: " + msg.getType());
        }
    }

    /**
     * Broadcasts a message to ALL clients except the one specified in 'excludeUsername'.
     * Pass null to broadcast to absolutely everyone.
     */
    public void broadcast(Message msg, String excludeUsername) {
        for (Map.Entry<String, ClientHandler> entry : clients.entrySet()) {
            if (!entry.getKey().equals(excludeUsername)) {
                entry.getValue().sendMessage(msg);
            }
        }
    }

    /**
     * Sends a private message to a specific user.
     */
    private void sendPrivateMessage(Message msg) {
        String targetUser = msg.getReceiver();
        ClientHandler targetHandler = clients.get(targetUser);

        if (targetHandler != null) {
            // Send to recipient
            targetHandler.sendMessage(msg);
            // Echo back to sender so they see their own PM
            sendMessage(new Message(Message.Type.PRIVATE, "Server",
                    "(PM sent to " + targetUser + "): " + msg.getContent()));
        } else {
            sendMessage(new Message(Message.Type.SERVER, "Server",
                    "User '" + targetUser + "' not found or is offline."));
        }
    }

    /**
     * Sends the current list of online users to THIS client only.
     */
    private void sendUserList() {
        String userListStr = String.join(", ", clients.keySet());
        sendMessage(new Message(Message.Type.USER_LIST, "Server",
                "Online users: [" + userListStr + "]"));
    }

    /**
     * Sends a single message to THIS client.
     * Synchronized to prevent two threads writing to the same stream at once.
     */
    public synchronized void sendMessage(Message msg) {
        try {
            outputStream.writeObject(msg);
            outputStream.flush();
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to send message to " + username);
        }
    }

    /**
     * Cleanly removes this client: notifies others, removes from map, closes socket.
     */
    private void disconnect() {
        if (username != null && clients.containsKey(username)) {
            clients.remove(username);
            System.out.println("[SERVER] " + username + " disconnected. Total online: " + clients.size());

            // Notify all remaining users
            broadcast(new Message(Message.Type.LEAVE, "Server",
                    username + " has left the chat."), null);

            // Update everyone's user list
            for (ClientHandler handler : clients.values()) {
                handler.sendUserList();
            }
        }
        closeConnection();
    }

    private void closeConnection() {
        try {
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            // Ignore cleanup errors
        }
    }

    public String getUsername() { return username; }
}
