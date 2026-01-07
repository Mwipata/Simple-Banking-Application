package bankserver;

import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 *
 * @author JOSHUA
 */


public class BankServer {
    private static final int PORT = 12345;
    private static final String DB_FILE = "bank_db.txt";
    private static final String LOG_FILE = "transaction_logs.txt";
    
    private static final Map<String, BankAccount> accounts = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        System.out.println(">> SERVER INITIALIZING...");
        loadDatabase();
        System.out.println(">> SERVER STARTED on Port " + PORT);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                new Thread(new ClientHandler(serverSocket.accept())).start();
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    // --- DATABASE ---
    private static void loadDatabase() {
        File file = new File(DB_FILE);
        if (file.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split(",");
                    if (parts.length >= 6) {
                        String user = parts[0];
                        String pass = parts[1];
                        double bal = Double.parseDouble(parts[2]);
                        boolean isAdmin = Boolean.parseBoolean(parts[3]);
                        String phone = parts[4];
                        boolean isFrozen = Boolean.parseBoolean(parts[5]);
                        
                        accounts.put(user, new BankAccount(user, pass, bal, isAdmin, phone, isFrozen, true));
                    }
                }
            } catch (IOException e) { e.printStackTrace(); }
        }
        if (!accounts.containsKey("admin")) {
            System.out.println(">> Creating Default Admin...");
            createAccount("admin", "1234", "N/A", true);
        }
    }

    public static synchronized void saveDatabase() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(DB_FILE))) {
            for (BankAccount acc : accounts.values()) pw.println(acc.toFileString());
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static void createAccount(String user, String rawPass, String phone, boolean isAdmin) {
        BankAccount newAcc = new BankAccount(user, rawPass, 0.0, isAdmin, phone, false, false);
        accounts.put(user, newAcc);
        saveDatabase();
        Logger.log(user, "ACCOUNT CREATED");
    }

    // --- LOGGER ---
    static class Logger {
        public static synchronized void log(String user, String action) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(LOG_FILE, true))) {
                String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                pw.println(time + " | " + user + " | " + action);
            } catch (IOException e) {}
        }
        public static synchronized String getLogs(String filterUser) {
            File f = new File(LOG_FILE);
            if(!f.exists()) return "No records.";
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (filterUser == null || line.contains("| " + filterUser + " |")) 
                        sb.append(line).append("###");
                }
            } catch (Exception e) {}
            return sb.toString();
        }
    }

    // --- CLIENT HANDLER ---
    private static class ClientHandler implements Runnable {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String currentUser = null;

        public ClientHandler(Socket socket) { this.socket = socket; }

        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);
                String req;
                while ((req = in.readLine()) != null) out.println(process(req));
            } catch (IOException e) {} 
        }

        private String process(String request) {
            String[] parts = request.split(":");
            String cmd = parts[0];

            if (currentUser == null) { 
                if (cmd.equals("LOGIN")) {
                    BankAccount acc = accounts.get(parts[1]);
                    if (acc != null && acc.checkPassword(parts[2])) {
                        if (acc.isFrozen()) return "FAIL:Account is FROZEN. Contact Admin.";
                        currentUser = parts[1];
                        return acc.isAdmin() ? "SUCCESS:ADMIN" : "SUCCESS:USER";
                    }
                    return "FAIL:Invalid Credentials";
                }
                if (cmd.equals("REGISTER")) {
                    if (accounts.containsKey(parts[1])) return "FAIL:User exists";
                    createAccount(parts[1], parts[2], "N/A", false);
                    return "SUCCESS:Account Created";
                }
                return "FAIL:Login First";
            }

            BankAccount myAcc = accounts.get(currentUser);
            
            // --- ADMIN COMMANDS ---
            if (myAcc.isAdmin()) {
                if (cmd.equals("LIST_USERS")) {
                    StringBuilder sb = new StringBuilder();
                    for (BankAccount acc : accounts.values()) {
                        // CHANGED TO 'R' FOR RANDS
                        sb.append(acc.getUsername()).append(" | R ").append(String.format("%.2f", acc.getBalance()))
                          .append(" | Frozen: ").append(acc.isFrozen()).append("###");
                    }
                    return "LIST_START:" + sb.toString();
                }
                if (cmd.equals("ADMIN_LOGS")) return "HISTORY_START:" + Logger.getLogs(null);
                if (cmd.equals("USER_LOGS")) return "HISTORY_START:" + Logger.getLogs(parts[1]);
                
                if (cmd.equals("FREEZE_USER")) {
                    BankAccount target = accounts.get(parts[1]);
                    if(target == null) return "FAIL:User not found";
                    target.setFrozen(true); BankServer.saveDatabase();
                    Logger.log(currentUser, "FROZE USER: " + parts[1]);
                    return "SUCCESS:User Frozen";
                }
                if (cmd.equals("UNFREEZE_USER")) {
                    BankAccount target = accounts.get(parts[1]);
                    if(target == null) return "FAIL:User not found";
                    target.setFrozen(false); BankServer.saveDatabase();
                    Logger.log(currentUser, "UNFROZE USER: " + parts[1]);
                    return "SUCCESS:User Unfrozen";
                }
                if (cmd.equals("DELETE_USER")) {
                    if (parts[1].equals("admin")) return "FAIL:Cannot delete admin";
                    accounts.remove(parts[1]); BankServer.saveDatabase();
                    Logger.log(currentUser, "DELETED: " + parts[1]);
                    return "SUCCESS:Deleted";
                }
            }

            // --- USER COMMANDS ---
            try {
                if (myAcc.isFrozen() && (cmd.equals("DEPOSIT") || cmd.equals("WITHDRAW") || cmd.equals("TRANSFER"))) {
                    return "FAIL:Account Frozen";
                }

                switch (cmd) {
                   
                    case "BALANCE": return "SUCCESS:Balance: R " + String.format("%.2f", myAcc.getBalance());
                    
                    case "DEPOSIT": 
                        double d = Double.parseDouble(parts[1]);
                        myAcc.deposit(d); BankServer.saveDatabase();
                        Logger.log(currentUser, "DEPOSIT +R" + d);
                        return "SUCCESS:Deposited";
                    
                    case "WITHDRAW":
                        double w = Double.parseDouble(parts[1]);
                        if (myAcc.withdraw(w)) {
                            BankServer.saveDatabase();
                            Logger.log(currentUser, "WITHDRAW -R" + w);
                            return "SUCCESS:Withdrawn";
                        }
                        return "FAIL:Insufficient Funds";
                    
                    case "TRANSFER":
                        BankAccount t = accounts.get(parts[1]);
                        double amt = Double.parseDouble(parts[2]);
                        if (t != null && myAcc.withdraw(amt)) {
                            t.deposit(amt); BankServer.saveDatabase();
                            Logger.log(currentUser, "SENT R" + amt + " to " + parts[1]);
                            Logger.log(t.getUsername(), "RECEIVED R" + amt + " from " + currentUser);
                            return "SUCCESS:Transferred";
                        }
                        return "FAIL:Error";
                    
                    case "HISTORY": return "HISTORY_START:" + Logger.getLogs(currentUser);
                    
                    case "UPDATE_PROFILE": 
                        // parts[1] is password, parts[2] is phone
                        if(!parts[1].isEmpty()) myAcc.setPassword(parts[1]);
                        if(!parts[2].isEmpty()) myAcc.setPhone(parts[2]);
                        BankServer.saveDatabase();
                        Logger.log(currentUser, "UPDATED PASSWORD/PROFILE");
                        return "SUCCESS:Profile Updated";

                    case "GET_PROFILE": return "PROFILE:" + myAcc.getPhone();

                    case "LOGOUT": currentUser = null; return "SUCCESS:Logged Out";
                }
            } catch (Exception e) { return "FAIL:Error"; }
            return "FAIL:Unknown Command";
        }
    }
}

class BankAccount {
    private String username;
    private String passwordHash;
    private double balance;
    private boolean isAdmin;
    private String phone;
    private boolean isFrozen;

    public BankAccount(String u, String p, double b, boolean isAdmin, String phone, boolean isFrozen, boolean isHashed) {
        this.username = u; this.balance = b; this.isAdmin = isAdmin; this.phone = phone; this.isFrozen = isFrozen;
        if (isHashed) this.passwordHash = p; else this.passwordHash = SecurityUtils.hashPassword(p);
    }

    public boolean checkPassword(String r) { return SecurityUtils.hashPassword(r).equals(this.passwordHash); }
    public void setPassword(String r) { this.passwordHash = SecurityUtils.hashPassword(r); }
    public void setPhone(String p) { this.phone = p; }
    public void setFrozen(boolean f) { this.isFrozen = f; }
    
    public String getUsername() { return username; }
    public boolean isAdmin() { return isAdmin; }
    public boolean isFrozen() { return isFrozen; }
    public String getPhone() { return phone; }
    public synchronized double getBalance() { return balance; }
    public synchronized void deposit(double a) { balance += a; }
    public synchronized boolean withdraw(double a) { if(balance>=a){balance-=a; return true;} return false; }
    
    public String toFileString() {
        return username+","+passwordHash+","+balance+","+isAdmin+","+phone+","+isFrozen;
    }
}

class SecurityUtils {
    public static String hashPassword(String p) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(p.getBytes());
            StringBuilder h = new StringBuilder();
            for (byte b : hash) h.append(String.format("%02x", b));
            return h.toString();
        } catch (Exception e) { return ""; }
    }
}