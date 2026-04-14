package chatapp.common;

import java.io.Serializable;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Message.java - A shared data class used by both Server and Client.
 * 
 * It implements Serializable so it can be sent over a network (ObjectOutputStream).
 * Think of Serializable as "making the object packageable for transport".
 */
public class Message implements Serializable {

    // This ID is required for Serializable classes. Just keep it as 1L.
    private static final long serialVersionUID = 1L;

    // --- Message Types ---
    public enum Type {
        CHAT,       // A normal chat message
        JOIN,       // A user joined the room
        LEAVE,      // A user left the room
        SERVER,     // A message from the server itself (e.g., welcome, error)
        PRIVATE,    // A private/direct message between two users
        USER_LIST   // Server sends the list of online users
    }

    private Type type;
    private String sender;   // Who sent it
    private String receiver; // For PRIVATE messages: who receives it. Otherwise null.
    private String content;  // The actual message text
    private String timestamp;

    // Constructor
    public Message(Type type, String sender, String receiver, String content) {
        this.type = type;
        this.sender = sender;
        this.receiver = receiver;
        this.content = content;
        // Auto-stamp the time when message is created
        this.timestamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    // Convenience constructor for broadcast (no specific receiver)
    public Message(Type type, String sender, String content) {
        this(type, sender, null, content);
    }

    // --- Getters ---
    public Type getType()      { return type; }
    public String getSender()  { return sender; }
    public String getReceiver(){ return receiver; }
    public String getContent() { return content; }
    public String getTimestamp(){ return timestamp; }

    // How the message looks when printed
    @Override
    public String toString() {
        return "[" + timestamp + "] " + sender + ": " + content;
    }
}
