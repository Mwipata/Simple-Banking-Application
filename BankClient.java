
package bankserver;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.Socket;


/**
 *
 * @author JOSHUA
 */

public class BankClient extends JFrame {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 12345;
    
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private JLabel lblBalance;

    public BankClient() {
        // Nimbus Design
        try { 
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {}

        setTitle("Banking System");
        setSize(850, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        connect();
        initUI();
    }

    private void connect() {
        try {
            socket = new Socket(SERVER_HOST, SERVER_PORT);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Server Not Found"); System.exit(1);
        }
    }

    private void initUI() {
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        mainPanel.add(createLogin(), "LOGIN");
        mainPanel.add(createUserDash(), "USER");
        mainPanel.add(createAdminDash(), "ADMIN");
        add(mainPanel);
    }

    // --- LOGIN SCREEN ---
    private JPanel createLogin() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(new Color(44, 62, 80));
        GridBagConstraints g = new GridBagConstraints(); 
        g.insets = new Insets(10,10,10,10);
        
        JLabel t = new JLabel("SECURE BANKING PORTAL");
        t.setForeground(Color.WHITE); 
        t.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.gridwidth=2; g.gridx=0; g.gridy=0; p.add(t, g);

        JTextField u = new JTextField(15); 
        JPasswordField pw = new JPasswordField(15);
        
        g.gridwidth=1; g.gridy=1; 
        p.add(new JLabel("Username:") {{setForeground(Color.WHITE);}}, g);
        g.gridx=1; p.add(u, g);
        
        g.gridy=2; g.gridx=0; 
        p.add(new JLabel("Password:") {{setForeground(Color.WHITE);}}, g);
        g.gridx=1; p.add(pw, g);

        JButton bLog = new JButton("Login"); 
        JButton bReg = new JButton("Register");
        
        g.gridy=3; g.gridx=1; 
        JPanel bp = new JPanel(); bp.setOpaque(false); 
        bp.add(bReg); bp.add(bLog);
        p.add(bp, g);

        bLog.addActionListener(e -> {
            String username = u.getText();
            String res = send("LOGIN:" + username + ":" + new String(pw.getPassword()));
            
            if (res.startsWith("SUCCESS")) {
                u.setText(""); pw.setText("");
                if (res.contains("ADMIN")) {
                    setTitle("Administrator Panel - Logged in as: " + username);
                    cardLayout.show(mainPanel, "ADMIN");
                } else {
                    setTitle("My Banking - Logged in as: " + username);
                    cardLayout.show(mainPanel, "USER"); 
                    refreshBal(); 
                }
            } else {
                JOptionPane.showMessageDialog(this, res);
            }
        });

        bReg.addActionListener(e -> JOptionPane.showMessageDialog(this, send("REGISTER:" + u.getText() + ":" + new String(pw.getPassword()))));
        return p;
    }

    // --- USER DASHBOARD (Green/Blue) ---
    private JPanel createUserDash() {
        JPanel p = new JPanel(new BorderLayout());
        JPanel head = new JPanel(new BorderLayout()); 
        head.setBackground(new Color(46, 204, 113)); 
        
        JLabel title = new JLabel("  My Personal Banking"); 
        title.setForeground(Color.WHITE); 
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        
        JButton out = new JButton("Logout");
        out.addActionListener(e -> { 
            send("LOGOUT"); 
            setTitle("Banking System"); 
            cardLayout.show(mainPanel, "LOGIN"); 
        });
        
        head.add(title, BorderLayout.WEST); 
        head.add(out, BorderLayout.EAST); 
        p.add(head, BorderLayout.NORTH);

        JPanel cen = new JPanel(new GridLayout(5, 1, 10, 10)); 
        cen.setBorder(BorderFactory.createEmptyBorder(20,50,20,50));
        
        // --- CURRENCY ---
        lblBalance = new JLabel("Balance: R 0.00", SwingConstants.CENTER); 
        lblBalance.setFont(new Font("Arial", Font.BOLD, 30));
        cen.add(lblBalance);
        
        JButton bDep = new JButton("Deposit Money");
        JButton bWith = new JButton("Withdraw Money");
        JButton bTrans = new JButton("Transfer Funds");
        JButton bHist = new JButton("View My Statement");
        
        // --- BUTTON: Change Password ---
        JButton bSettings = new JButton("Change Password / Profile");
        
        cen.add(bDep); cen.add(bWith); cen.add(bTrans); 
        cen.add(bHist); cen.add(bSettings);
        p.add(cen, BorderLayout.CENTER);

        // Actions
        bDep.addActionListener(e -> { send("DEPOSIT:" + JOptionPane.showInputDialog("Enter Amount (R):")); refreshBal(); });
        bWith.addActionListener(e -> { send("WITHDRAW:" + JOptionPane.showInputDialog("Enter Amount (R):")); refreshBal(); });
        bTrans.addActionListener(e -> {
            JPanel tp = new JPanel(new GridLayout(2,2)); 
            JTextField tu=new JTextField(); JTextField ta=new JTextField();
            tp.add(new JLabel("To User:")); tp.add(tu); 
            tp.add(new JLabel("Amount (R):")); tp.add(ta);
            if(JOptionPane.showConfirmDialog(this, tp, "Transfer Funds", JOptionPane.OK_CANCEL_OPTION)==0) {
                JOptionPane.showMessageDialog(this, send("TRANSFER:"+tu.getText()+":"+ta.getText())); 
                refreshBal();
            }
        });
        
        bHist.addActionListener(e -> showBigLogWindow("HISTORY", "My Full Bank Statement"));

        // CHANGE PASSWORD LOGIC 
        bSettings.addActionListener(e -> {
            String phoneResp = send("GET_PROFILE"); 
            String currentPhone = phoneResp.startsWith("PROFILE:") ? phoneResp.split(":")[1] : "";
            
            JPanel sp = new JPanel(new GridLayout(4, 1, 5, 5));
            sp.add(new JLabel("Update your details below:"));
            
            JTextField txtPhone = new JTextField(currentPhone);
            JPasswordField txtPass = new JPasswordField();
            
            sp.add(new JLabel("Phone Number:"));
            sp.add(txtPhone);
            
            sp.add(new JLabel("New Password (Leave empty to keep current):"));
            sp.add(txtPass);

            int result = JOptionPane.showConfirmDialog(this, sp, "Settings & Security", JOptionPane.OK_CANCEL_OPTION);
            if (result == JOptionPane.OK_OPTION) {
                String psw = new String(txtPass.getPassword());
                JOptionPane.showMessageDialog(this, send("UPDATE_PROFILE:" + psw + ":" + txtPhone.getText()));
            }
        });

        return p;
    }

    // --- ADMIN DASHBOARD (
    private JPanel createAdminDash() {
        JPanel p = new JPanel(new BorderLayout());
        JPanel head = new JPanel(new BorderLayout()); 
        head.setBackground(new Color(192, 57, 43)); 
        
        JLabel title = new JLabel("  ADMINISTRATION PANEL"); 
        title.setForeground(Color.WHITE); 
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        
        JButton out = new JButton("Logout");
        out.addActionListener(e -> { 
            send("LOGOUT"); 
            setTitle("Banking System"); 
            cardLayout.show(mainPanel, "LOGIN"); 
        });
        
        head.add(title, BorderLayout.WEST); 
        head.add(out, BorderLayout.EAST); 
        p.add(head, BorderLayout.NORTH);

        JPanel cen = new JPanel(new GridLayout(6, 1, 10, 10)); 
        cen.setBorder(BorderFactory.createEmptyBorder(20,80,20,80));
        
        JButton bList = new JButton("View All Users");
        JButton bFreeze = new JButton("Freeze Account");
        JButton bUnfreeze = new JButton("Unfreeze Account");
        JButton bUserLog = new JButton("View Specific User Logs");
        JButton bAllLog = new JButton("View Global Logs");
        JButton bDel = new JButton("Delete User");

        cen.add(bList); cen.add(bFreeze); cen.add(bUnfreeze); 
        cen.add(bUserLog); cen.add(bAllLog); cen.add(bDel);
        p.add(cen, BorderLayout.CENTER);

        bList.addActionListener(e -> showBigLogWindow("LIST_USERS", "System Users Database"));
        bAllLog.addActionListener(e -> showBigLogWindow("ADMIN_LOGS", "Global Transaction Audit"));
        
        bFreeze.addActionListener(e -> {
            String u = JOptionPane.showInputDialog("Username to FREEZE:");
            if(u!=null) JOptionPane.showMessageDialog(this, send("FREEZE_USER:"+u));
        });
        bUnfreeze.addActionListener(e -> {
            String u = JOptionPane.showInputDialog("Username to UNFREEZE:");
            if(u!=null) JOptionPane.showMessageDialog(this, send("UNFREEZE_USER:"+u));
        });
        bUserLog.addActionListener(e -> {
            String u = JOptionPane.showInputDialog("View Logs for User:");
            if(u!=null) showBigLogWindow("USER_LOGS:"+u, "Logs for User: "+u);
        });
        bDel.addActionListener(e -> {
            String u = JOptionPane.showInputDialog("DELETE User:");
            if(u!=null) JOptionPane.showMessageDialog(this, send("DELETE_USER:"+u));
        });

        return p;
    }

    // TEXT AREA WINDOW ---
    private void showBigLogWindow(String cmd, String title) {
        String raw = send(cmd);
        String data = "";
        
        if (raw.startsWith("HISTORY_START:") || raw.startsWith("LIST_START:")) {
            data = raw.substring(raw.indexOf(":")+1).replace("###", "\n");
        } else {
            data = "No records found or Access Denied.";
        }

        JTextArea area = new JTextArea(data);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 14)); 
        area.setMargin(new Insets(10,10,10,10));

        JScrollPane scrollPane = new JScrollPane(area);
        scrollPane.setPreferredSize(new Dimension(600, 450)); 

        JOptionPane.showMessageDialog(this, scrollPane, title, JOptionPane.PLAIN_MESSAGE);
    }

    private void refreshBal() {
        String s = send("BALANCE");
        if(s.startsWith("SUCCESS")) lblBalance.setText(s.split(":")[2]);
    }

    private String send(String msg) {
        out.println(msg);
        try { return in.readLine(); } catch (Exception e) { return "ERROR"; }
    }

    public static void main(String[] args) { new BankClient().setVisible(true); }
}