package chatapp.client;

import chatapp.common.Message;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * ChatClientGUI.java — Swing GUI for the Multi-User Chat Client.
 *
 * Replaces the console-based Client.java with a full graphical interface.
 * Features:
 *  - Login screen (username, host, port)
 *  - Chat window with colour-coded messages
 *  - Online users panel
 *  - Private messaging via double-click or @mention
 *  - Send button + Enter key support
 *  - Status bar
 */
public class ChatClientGUI extends JFrame {

    // ── Network ──────────────────────────────────────────────────────────────
    private Socket socket;
    private ObjectOutputStream outputStream;
    private ObjectInputStream  inputStream;
    private String username;
    private volatile boolean running = false;

    // ── Colours ──────────────────────────────────────────────────────────────
    private static final Color BG_DARK      = new Color(30,  33,  40);
    private static final Color BG_MID       = new Color(40,  43,  52);
    private static final Color BG_PANEL     = new Color(50,  54,  65);
    private static final Color BG_INPUT     = new Color(58,  62,  74);
    private static final Color ACCENT       = new Color(88, 166, 255);
    private static final Color ACCENT_SEND  = new Color(67, 190, 130);
    private static final Color TEXT_MAIN    = new Color(220, 223, 228);
    private static final Color TEXT_DIM     = new Color(130, 138, 151);
    private static final Color COL_JOIN     = new Color(100, 210, 150);
    private static final Color COL_LEAVE    = new Color(210, 120, 100);
    private static final Color COL_PRIVATE  = new Color(220, 170,  80);
    private static final Color COL_SERVER   = new Color(150, 150, 200);
    private static final Color COL_SELF     = new Color(100, 180, 255);
    private static final Color COL_OTHER    = TEXT_MAIN;
    private static final Color COL_TIME     = TEXT_DIM;

    // ── Fonts ─────────────────────────────────────────────────────────────────
    private static final Font FONT_CHAT   = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD   = new Font("Segoe UI", Font.BOLD,  14);
    private static final Font FONT_SMALL  = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_TITLE  = new Font("Segoe UI", Font.BOLD,  18);

    // ── Chat pane ─────────────────────────────────────────────────────────────
    private JTextPane chatPane;
    private StyledDocument chatDoc;
    private DefaultListModel<String> userListModel;
    private JList<String> userList;
    private JTextField inputField;
    private JButton sendButton;
    private JLabel statusLabel;

    // ── PM target ────────────────────────────────────────────────────────────
    private String pmTarget = null;    // non-null while "PM mode" is active
    private JLabel pmLabel;

    // ─────────────────────────────────────────────────────────────────────────
    //  ENTRY POINT
    // ─────────────────────────────────────────────────────────────────────────
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new ChatClientGUI().showLoginDialog();
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  LOGIN DIALOG
    // ─────────────────────────────────────────────────────────────────────────
    private void showLoginDialog() {
        JDialog login = new JDialog((Frame) null, "Connect to Chat", true);
        login.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        login.setSize(420, 320);
        login.setLocationRelativeTo(null);
        login.setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        // Title
        JLabel title = new JLabel("Multi-User Chat", SwingConstants.CENTER);
        title.setFont(FONT_TITLE);
        title.setForeground(ACCENT);
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        root.add(title, BorderLayout.NORTH);

        // Form
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(BG_DARK);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(6, 0, 6, 8);

        JTextField usernameField = styledField("YourName");
        JTextField hostField     = styledField("localhost");
        JTextField portField     = styledField("5000");

        addFormRow(form, gc, 0, "Username", usernameField);
        addFormRow(form, gc, 1, "Host",     hostField);
        addFormRow(form, gc, 2, "Port",     portField);
        root.add(form, BorderLayout.CENTER);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setBackground(BG_DARK);
        btnPanel.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JButton cancelBtn = styledButton("Cancel", BG_PANEL, TEXT_DIM);
        JButton connectBtn = styledButton("Connect", ACCENT_SEND, Color.WHITE);

        cancelBtn.addActionListener(e -> { login.dispose(); System.exit(0); });
        connectBtn.addActionListener(e -> {
            String user = usernameField.getText().trim();
            String host = hostField.getText().trim();
            String portStr = portField.getText().trim();
            if (user.isEmpty()) { shake(login); usernameField.requestFocus(); return; }
            int port;
            try { port = Integer.parseInt(portStr); }
            catch (NumberFormatException ex) { shake(login); portField.requestFocus(); return; }
            username = user;
            login.dispose();
            buildChatWindow();
            connectToServer(host, port);
        });

        // Allow Enter key to connect
        ActionListener connectAction = e -> connectBtn.doClick();
        usernameField.addActionListener(connectAction);
        hostField.addActionListener(connectAction);
        portField.addActionListener(connectAction);

        btnPanel.add(cancelBtn);
        btnPanel.add(connectBtn);
        root.add(btnPanel, BorderLayout.SOUTH);

        login.setContentPane(root);
        login.getRootPane().setDefaultButton(connectBtn);
        login.setVisible(true);
    }

    private void addFormRow(JPanel p, GridBagConstraints gc, int row, String lbl, JTextField field) {
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        JLabel label = new JLabel(lbl);
        label.setForeground(TEXT_DIM);
        label.setFont(FONT_SMALL);
        p.add(label, gc);
        gc.gridx = 1; gc.weightx = 1;
        p.add(field, gc);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  MAIN CHAT WINDOW
    // ─────────────────────────────────────────────────────────────────────────
    private void buildChatWindow() {
        setTitle("Chat — " + username);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(900, 620);
        setMinimumSize(new Dimension(640, 440));
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { handleQuit(); }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_DARK);

        // ── Top bar ───────────────────────────────────────────────────────────
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(BG_MID);
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel appTitle = new JLabel("💬  Multi-User Chat");
        appTitle.setFont(FONT_BOLD);
        appTitle.setForeground(ACCENT);
        topBar.add(appTitle, BorderLayout.WEST);

        statusLabel = new JLabel("Connecting…");
        statusLabel.setFont(FONT_SMALL);
        statusLabel.setForeground(TEXT_DIM);
        topBar.add(statusLabel, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);

        // ── Centre: chat + user list ──────────────────────────────────────────
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(640);
        splitPane.setDividerSize(3);
        splitPane.setBorder(null);
        splitPane.setBackground(BG_DARK);

        // Chat pane
        chatPane = new JTextPane();
        chatPane.setEditable(false);
        chatPane.setBackground(BG_DARK);
        chatPane.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        chatDoc = chatPane.getStyledDocument();
        JScrollPane chatScroll = new JScrollPane(chatPane);
        chatScroll.setBorder(null);
        chatScroll.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        chatScroll.setBackground(BG_DARK);
        splitPane.setLeftComponent(chatScroll);

        // Users panel
        JPanel usersPanel = new JPanel(new BorderLayout());
        usersPanel.setBackground(BG_PANEL);
        usersPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JLabel usersTitle = new JLabel("Online Users");
        usersTitle.setFont(FONT_BOLD);
        usersTitle.setForeground(ACCENT);
        usersTitle.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 4));
        usersPanel.add(usersTitle, BorderLayout.NORTH);

        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setBackground(BG_PANEL);
        userList.setForeground(TEXT_MAIN);
        userList.setFont(FONT_CHAT);
        userList.setSelectionBackground(BG_INPUT);
        userList.setSelectionForeground(ACCENT);
        userList.setCellRenderer(new UserListCellRenderer());
        userList.setToolTipText("Double-click to send a private message");
        userList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String sel = userList.getSelectedValue();
                    if (sel != null && !sel.equals(username)) {
                        startPM(sel);
                    }
                }
            }
        });

        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(null);
        userScroll.setBackground(BG_PANEL);
        usersPanel.add(userScroll, BorderLayout.CENTER);

        JLabel pmHint = new JLabel("↑ Double-click to PM");
        pmHint.setFont(FONT_SMALL);
        pmHint.setForeground(TEXT_DIM);
        pmHint.setHorizontalAlignment(SwingConstants.CENTER);
        pmHint.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        usersPanel.add(pmHint, BorderLayout.SOUTH);

        splitPane.setRightComponent(usersPanel);
        root.add(splitPane, BorderLayout.CENTER);

        // ── Bottom: PM label + input ──────────────────────────────────────────
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 4));
        bottomPanel.setBackground(BG_MID);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));

        // PM indicator row
        pmLabel = new JLabel();
        pmLabel.setFont(FONT_SMALL);
        pmLabel.setForeground(COL_PRIVATE);
        pmLabel.setVisible(false);
        bottomPanel.add(pmLabel, BorderLayout.NORTH);

        // Input row
        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setBackground(BG_MID);

        inputField = new JTextField();
        inputField.setBackground(BG_INPUT);
        inputField.setForeground(TEXT_MAIN);
        inputField.setCaretColor(TEXT_MAIN);
        inputField.setFont(FONT_CHAT);
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BG_PANEL, 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        inputField.addActionListener(e -> sendCurrentInput());

        // Placeholder
        inputField.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                if (inputField.getText().equals("Type a message…")) {
                    inputField.setText("");
                    inputField.setForeground(TEXT_MAIN);
                }
            }
            @Override public void focusLost(FocusEvent e) {
                if (inputField.getText().isEmpty()) {
                    inputField.setText("Type a message…");
                    inputField.setForeground(TEXT_DIM);
                }
            }
        });
        inputField.setText("Type a message…");
        inputField.setForeground(TEXT_DIM);

        sendButton = styledButton("Send ➤", ACCENT_SEND, Color.WHITE);
        sendButton.setFont(FONT_BOLD);
        sendButton.addActionListener(e -> sendCurrentInput());

        // ESC to cancel PM
        inputField.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancelPM");
        inputField.getActionMap().put("cancelPM", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { cancelPM(); }
        });

        inputRow.add(inputField, BorderLayout.CENTER);
        inputRow.add(sendButton, BorderLayout.EAST);
        bottomPanel.add(inputRow, BorderLayout.CENTER);

        root.add(bottomPanel, BorderLayout.SOUTH);

        setContentPane(root);
        setVisible(true);
        inputField.requestFocus();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  NETWORKING
    // ─────────────────────────────────────────────────────────────────────────
    private void connectToServer(String host, int port) {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override protected Void doInBackground() {
                try {
                    socket = new Socket(host, port);
                    outputStream = new ObjectOutputStream(socket.getOutputStream());
                    inputStream  = new ObjectInputStream(socket.getInputStream());
                    running = true;

                    // Send JOIN
                    sendMsg(new Message(Message.Type.JOIN, username, "Joining"));

                    SwingUtilities.invokeLater(() ->
                            setStatus("Connected as " + username + "  •  " + host + ":" + port, COL_JOIN));

                    // Receive loop
                    while (running) {
                        Message msg = (Message) inputStream.readObject();
                        SwingUtilities.invokeLater(() -> handleIncoming(msg));
                    }
                } catch (IOException e) {
                    if (running) SwingUtilities.invokeLater(() ->
                            setStatus("Disconnected: " + e.getMessage(), COL_LEAVE));
                } catch (ClassNotFoundException e) {
                    SwingUtilities.invokeLater(() ->
                            setStatus("Unknown message received.", COL_LEAVE));
                } finally {
                    running = false;
                }
                return null;
            }
        };
        worker.execute();
    }

    private void handleIncoming(Message msg) {
        switch (msg.getType()) {
            case CHAT:
                boolean isSelf = msg.getSender().equals(username);
                appendMsg("[" + msg.getTimestamp() + "] ", COL_TIME, false);
                appendMsg(msg.getSender() + ": ", isSelf ? COL_SELF : ACCENT, true);
                appendMsg(msg.getContent() + "\n", isSelf ? COL_SELF : COL_OTHER, false);
                break;
            case PRIVATE:
                appendMsg("[" + msg.getTimestamp() + "] 🔒 ", COL_TIME, false);
                appendMsg("[PM] " + msg.getSender() + ": ", COL_PRIVATE, true);
                appendMsg(msg.getContent() + "\n", COL_PRIVATE, false);
                break;
            case JOIN:
                appendMsg("  ➤ " + msg.getContent() + "\n", COL_JOIN, false);
                break;
            case LEAVE:
                appendMsg("  ← " + msg.getContent() + "\n", COL_LEAVE, false);
                break;
            case SERVER:
                appendMsg("  [Server] " + msg.getContent() + "\n", COL_SERVER, false);
                break;
            case USER_LIST:
                // Parse "Online users: [alice, bob]" and update panel
                String raw = msg.getContent();
                int s = raw.indexOf('['), e = raw.indexOf(']');
                if (s >= 0 && e > s) {
                    String inside = raw.substring(s + 1, e).trim();
                    updateUserList(inside.isEmpty() ? new String[0] : inside.split(",\\s*"));
                }
                setStatus("Connected as " + username + "  •  " + userListModel.size() + " online", ACCENT);
                break;
        }
        scrollToBottom();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  SEND
    // ─────────────────────────────────────────────────────────────────────────
    private void sendCurrentInput() {
        String text = inputField.getText().trim();
        if (text.isEmpty() || text.equals("Type a message…")) return;
        if (!running) { appendMsg("  [Not connected]\n", COL_LEAVE, false); return; }

        if (pmTarget != null) {
            // PM mode
            sendMsg(new Message(Message.Type.PRIVATE, username, pmTarget, text));
            appendMsg("[" + now() + "] 🔒 ", COL_TIME, false);
            appendMsg("You → " + pmTarget + ": ", COL_PRIVATE, true);
            appendMsg(text + "\n", COL_PRIVATE, false);
            scrollToBottom();
        } else if (text.startsWith("/pm ")) {
            // Inline /pm command
            String[] parts = text.split(" ", 3);
            if (parts.length < 3) {
                appendMsg("  Usage: /pm <username> <message>\n", COL_SERVER, false);
            } else {
                sendMsg(new Message(Message.Type.PRIVATE, username, parts[1], parts[2]));
            }
        } else if (text.equals("/users")) {
            sendMsg(new Message(Message.Type.SERVER, username, "/users"));
        } else if (text.equals("/quit") || text.equals("/exit")) {
            handleQuit();
            return;
        } else if (text.equals("/help")) {
            showHelp();
        } else if (text.startsWith("/")) {
            appendMsg("  Unknown command. Try /pm <user> <msg>, /users, /quit\n", COL_SERVER, false);
        } else {
            sendMsg(new Message(Message.Type.CHAT, username, text));
        }

        inputField.setText("");
    }

    private void sendMsg(Message msg) {
        try {
            outputStream.writeObject(msg);
            outputStream.flush();
        } catch (IOException e) {
            appendMsg("  [Error sending message: " + e.getMessage() + "]\n", COL_LEAVE, false);
            running = false;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  PM MODE
    // ─────────────────────────────────────────────────────────────────────────
    private void startPM(String target) {
        pmTarget = target;
        pmLabel.setText("🔒  Private message to: " + target + "   (Esc to cancel)");
        pmLabel.setVisible(true);
        inputField.setBackground(new Color(60, 55, 35));
        inputField.requestFocus();
        if (inputField.getText().equals("Type a message…")) inputField.setText("");
    }

    private void cancelPM() {
        pmTarget = null;
        pmLabel.setVisible(false);
        inputField.setBackground(BG_INPUT);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────────────────────────────────
    private void appendMsg(String text, Color color, boolean bold) {
        Style style = chatPane.addStyle("s" + System.nanoTime(), null);
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        StyleConstants.setFontFamily(style, "Segoe UI");
        StyleConstants.setFontSize(style, 14);
        try { chatDoc.insertString(chatDoc.getLength(), text, style); }
        catch (BadLocationException ignored) {}
    }

    private void scrollToBottom() {
        chatPane.setCaretPosition(chatDoc.getLength());
    }

    private void updateUserList(String[] users) {
        userListModel.clear();
        for (String u : users) userListModel.addElement(u.trim());
    }

    private void setStatus(String msg, Color color) {
        statusLabel.setText(msg);
        statusLabel.setForeground(color);
    }

    private void showHelp() {
        appendMsg("\n── Commands ──────────────────────────\n", TEXT_DIM, false);
        appendMsg("  /pm <user> <msg>  Private message\n", COL_PRIVATE, false);
        appendMsg("  /users             List online users\n", COL_SERVER, false);
        appendMsg("  /quit              Leave chat\n", COL_LEAVE, false);
        appendMsg("  Double-click a user in the panel for PM mode\n", TEXT_DIM, false);
        appendMsg("──────────────────────────────────────\n\n", TEXT_DIM, false);
        scrollToBottom();
    }

    private void handleQuit() {
        if (running) {
            try { sendMsg(new Message(Message.Type.LEAVE, username, "has left the chat")); }
            catch (Exception ignored) {}
        }
        running = false;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        dispose();
        System.exit(0);
    }

    private static String now() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    // ── Visual helpers ────────────────────────────────────────────────────────
    private static JTextField styledField(String placeholder) {
        JTextField f = new JTextField(placeholder);
        f.setBackground(new Color(50, 54, 65));
        f.setForeground(new Color(220, 223, 228));
        f.setCaretColor(new Color(220, 223, 228));
        f.setFont(FONT_CHAT);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 74, 90), 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        return f;
    }

    private static JButton styledButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isPressed() ? bg.darker() :
                        getModel().isRollover() ? bg.brighter() : bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(fg);
        b.setFont(FONT_BOLD);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        return b;
    }

    private static void shake(Window w) {
        Point orig = w.getLocation();
        Timer t = new Timer(30, null);
        int[] step = {0};
        int[] dx = {10, -10, 8, -8, 5, -5, 2, -2, 0};
        t.addActionListener(e -> {
            if (step[0] < dx.length) {
                w.setLocation(orig.x + dx[step[0]++], orig.y);
            } else { t.stop(); w.setLocation(orig); }
        });
        t.start();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CUSTOM RENDERERS / UI
    // ─────────────────────────────────────────────────────────────────────────
    private class UserListCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean hasFocus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, hasFocus);
            String user = value.toString();
            lbl.setText("  🟢  " + user + (user.equals(username) ? "  (you)" : ""));
            lbl.setFont(FONT_CHAT);
            lbl.setForeground(user.equals(username) ? COL_SELF : TEXT_MAIN);
            lbl.setBackground(isSelected ? BG_INPUT : BG_PANEL);
            lbl.setBorder(BorderFactory.createEmptyBorder(5, 4, 5, 4));
            return lbl;
        }
    }

    // Thin scrollbar UI
    private static class ThinScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = new Color(80, 86, 100);
            trackColor = BG_DARK;
        }
        @Override protected JButton createDecreaseButton(int o) { return zeroButton(); }
        @Override protected JButton createIncreaseButton(int o) { return zeroButton(); }
        private JButton zeroButton() {
            JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b;
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
            g2.dispose();
        }
    }
}
