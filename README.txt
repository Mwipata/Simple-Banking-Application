
# Secure Client Server Banking System

## Project Overview
A Multi-threaded Client-Server Banking System built with Java Swing and Sockets. 
This project simulates a professional financial environment where users can securely transact in South African Rands (ZAR), 
and Administrators can manage accounts and security risks.

The system features SHA-256 security, persistent file storage, and Role-Based Access Control (RBAC). 
Distinct Admin and User dashboards allow Admins to freeze accounts and audit global logs, 
while Users can securely deposit, withdraw, transfer funds, and check balances.


## Key Features

### Security and Architecture

Client-Server Architecture: Uses java.net.Socket to handle multiple concurrent connections.
Multi-Threading: The server spawns a new thread for every client to ensure high performance.
SHA-256 Hashing: User passwords are encrypted before storage; plain text passwords are never saved.
Role-Based Access Control (RBAC): Distinct interfaces and permissions for Admins and Users.

### User Panel (Client)
Intuitive UI: Green/Blue theme indicating a user-friendly environment.
Transactions:Deposit, Withdraw, and Transfer funds in Rands (R).
Profile Management: Users can update their password and contact details securely.
Statement View: View a detailed, scrollable transaction history log.
Real-time Feedback: Balances update instantly after transfers.

### Admin Panel (Management)
Professional UI: Red theme indicating high-level privileges.
User Management: View all registered users and their balances.
Security Control: Freeze/Unfreeze accounts (stops specific users from transacting).
Audit Trail: View a global "System-Wide Transaction Log" to track every move in the bank.
Account Deletion: Remove users from the database.

---
Tech Stack
Language: Java (JDK 8+)
GUI: Java Swing (Nimbus Look and Feel)
Networking: TCP/IP Sockets
Concurrency: java.util.concurrent (Thread-safe HashMaps)
Persistence: Custom File Handling (Text-based database and audit logging)

---

## How to Run

### Prerequisites
 Java Development Kit (JDK) installed.
 A terminal or IDE (NetBeans, Eclipse, IntelliJ, VS Code).

### Steps
1.  Compile the Code:
    javac -d . *.java

2.  Start the Server:
    (This must be running first for clients to connect)
    java bankserver.BankServer
    *Note: The server will automatically create bank_db.txt and a default Admin account.*

3.  Start the Client:
    (Run this in a new terminal window)
    java bankserver.BankClient

---

## Login Credentials (For Testing)

1. Administrator
 Username: admin
 Password: 1234
 Note: This account is auto-created by the server.

2. Regular User
 Click "Register" on the login screen to create a new client account.

---

## Project Structure

BankServer.java: Handles business logic, database file I/O, hashing, and client connections.
BankClient.java: Handles the GUI, user input, and network requests to the server.
bank_db.txt: Stores user data (Username, HashedPassword, Balance, Role, Phone, FrozenStatus).
transaction_logs.txt: Stores a permanent audit history of all actions.

---

## Author
**Joshua**
Honours Student | Software Engineering

Developed as part of the Computer Science Honours Curriculum.