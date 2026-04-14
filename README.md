# NeoTalks
Real-time multi-user chat system in Java with Swing GUI, supporting multiple clients, private messaging, and socket-based communication.
🚀 Multi-User Chat System (Java GUI)

A real-time multi-user chat application built using Java Socket Programming and Swing GUI, enabling multiple clients to connect, communicate, and interact over a network.

🧠 Project Overview

This project implements a client-server architecture where a central server manages multiple client connections concurrently using multithreading.

Users can:

Send messages to everyone (broadcast)
Send private messages to specific users
View currently online users in real time
✨ Features
💬 Real-time chat between multiple users
👥 Live online users panel
🔒 Private messaging (/pm <username> <message>)
📣 Broadcast messaging
🎨 Modern dark-themed GUI (Java Swing)
⚡ Multi-threaded server (handles multiple clients simultaneously)
📡 TCP socket-based communication
🛠️ Tech Stack
Technology	Purpose
Java	Core language
Socket Programming	Networking
Multithreading	Concurrent client handling
Java Swing	GUI
📂 Project Structure
gui_chat/
├── src/
│   └── chatapp/
│       ├── client/        # GUI Client
│       ├── server/        # Server logic
│       └── common/        # Shared classes (Message)
├── run.bat                # Windows launcher
├── run.sh                 # Linux/Mac launcher
└── README.md
▶️ Getting Started
🔹 Prerequisites
Java JDK 8 or higher
javac installed and configured
🔹 Run the Application
🖥️ Start Server
run.bat server
💻 Start Client
run.bat client
🌐 Connect from Another Device
Start the server on your machine

Find your IP using:

ipconfig
Share your IPv4 address with your friend
Friend connects using:
Host: your IP (e.g. 192.168.x.x)
Port: 5000


🧪 Key Concepts Demonstrated
Client-Server Architecture
Socket Communication (TCP/IP)
Multithreading in Java
GUI Development (Swing)
Real-time message handling
🚀 Future Enhancements
🔐 End-to-end encryption
📎 File/image sharing
🗄️ Chat history with database (MongoDB / PostgreSQL)
🌍 Internet-based deployment
📱 Mobile/Web version
🏆 Why This Project Matters

This project demonstrates practical understanding of:

Real-time systems
Networking fundamentals
Scalable multi-client handling

It forms a strong base for building:

Messaging apps
Collaboration tools
Distributed systems
