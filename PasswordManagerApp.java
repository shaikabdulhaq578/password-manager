import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.security.SecureRandom;

public class PasswordManagerApp {

    private JFrame frame;
    private JTable table;
    private DefaultTableModel model;
    private PasswordVault vault = new PasswordVault();
    private File vaultFile = new File("vault.dat");
    private char[] masterPassword;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PasswordManagerApp().start());
    }

    private void start() {
        frame = new JFrame("Password Manager");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(820, 480);
        frame.setLocationRelativeTo(null);

        initUI();
        frame.setVisible(true);

        promptForVault();
    }

    private void initUI() {
        model = new DefaultTableModel(new Object[]{"Site", "Username", "Password", "Notes"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(table);

        JButton addBtn = new JButton("Add");
        JButton editBtn = new JButton("Edit");
        JButton delBtn = new JButton("Delete");
        JButton saveBtn = new JButton("Save");
        JButton lockBtn = new JButton("Lock");
        JButton copyBtn = new JButton("Copy Password");
        JToggleButton showBtn = new JToggleButton("Show Passwords");
        JButton genBtn = new JButton("Generate");

        addBtn.addActionListener(e -> addEntry());
        editBtn.addActionListener(e -> editEntry());
        delBtn.addActionListener(e -> deleteEntry());
        saveBtn.addActionListener(e -> saveVault());
        lockBtn.addActionListener(e -> lockVault());
        copyBtn.addActionListener(e -> copyPassword());
        showBtn.addActionListener(e -> toggleShow(showBtn.isSelected()));
        genBtn.addActionListener(e -> JOptionPane.showMessageDialog(frame, "Generated: " + generatePassword(16)));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(addBtn); top.add(editBtn); top.add(delBtn);
        top.add(saveBtn); top.add(lockBtn);
        top.add(copyBtn); top.add(showBtn); top.add(genBtn);

        frame.setLayout(new BorderLayout());
        frame.add(top, BorderLayout.NORTH);
        frame.add(scroll, BorderLayout.CENTER);
    }

    private void promptForVault() {
        // choose file or accept default
        int choose = JOptionPane.showConfirmDialog(frame, "Use default vault file: " + vaultFile.getAbsolutePath() + " ?", "Vault File", JOptionPane.YES_NO_OPTION);
        if (choose == JOptionPane.NO_OPTION) {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Select/Create Vault File");
            if (fc.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {
                vaultFile = fc.getSelectedFile();
            }
        }

        if (vaultFile.exists()) {
            unlockExistingVault();
        } else {
            createNewVault();
        }
    }

    private void unlockExistingVault() {
        while (true) {
            JPasswordField pf = new JPasswordField();
            int ok = JOptionPane.showConfirmDialog(frame, pf, "Enter Master Password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;
            char[] pass = pf.getPassword();
            try {
                vault = VaultStorage.load(vaultFile, pass);
                masterPassword = pass;
                reloadTable();
                JOptionPane.showMessageDialog(frame, "Vault unlocked.");
                break;
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Unlock failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void createNewVault() {
        JPanel panel = new JPanel(new GridLayout(0,1));
        JPasswordField pf1 = new JPasswordField();
        JPasswordField pf2 = new JPasswordField();
        panel.add(new JLabel("Create Master Password:"));
        panel.add(pf1);
        panel.add(new JLabel("Confirm Master Password:"));
        panel.add(pf2);
        int ok = JOptionPane.showConfirmDialog(frame, panel, "Create Vault", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) {
            char[] p1 = pf1.getPassword();
            char[] p2 = pf2.getPassword();
            if (!String.valueOf(p1).equals(String.valueOf(p2))) {
                JOptionPane.showMessageDialog(frame, "Passwords do not match.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            masterPassword = p1;
            saveVault(); // saves empty vault
            JOptionPane.showMessageDialog(frame, "New vault created.");
        }
    }

    private void reloadTable() {
        model.setRowCount(0);
        for (PasswordEntry e : vault.getEntries()) {
            model.addRow(new Object[]{e.site, e.username, mask(e.password), e.notes});
        }
    }

    private void addEntry() {
        PasswordEntry e = editDialog(null);
        if (e != null) {
            vault.add(e);
            model.addRow(new Object[]{e.site, e.username, mask(e.password), e.notes});
        }
    }

    private void editEntry() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        PasswordEntry cur = vault.getEntries().get(row);
        PasswordEntry upd = editDialog(cur);
        if (upd != null) {
            vault.update(row, upd);
            model.setValueAt(upd.site, row, 0);
            model.setValueAt(upd.username, row, 1);
            model.setValueAt(mask(upd.password), row, 2);
            model.setValueAt(upd.notes, row, 3);
        }
    }

    private void deleteEntry() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        if (JOptionPane.showConfirmDialog(frame, "Delete selected entry?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            vault.remove(row);
            model.removeRow(row);
        }
    }

    private void saveVault() {
        if (masterPassword == null) {
            JOptionPane.showMessageDialog(frame, "No master password set.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            VaultStorage.save(vaultFile, vault, masterPassword);
            JOptionPane.showMessageDialog(frame, "Vault saved.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(frame, "Save failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void lockVault() {
        masterPassword = null;
        model.setRowCount(0);
        JOptionPane.showMessageDialog(frame, "Vault locked. Reopen the app to unlock.");
    }

    private void copyPassword() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        String masked = (String) model.getValueAt(row, 2);
        String actual = vault.getEntries().get(row).password;
        StringSelection ss = new StringSelection(actual);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(ss, null);
        JOptionPane.showMessageDialog(frame, "Password copied to clipboard (clears when overwritten).");
    }

    private void toggleShow(boolean show) {
        for (int r = 0; r < model.getRowCount(); r++) {
            String val = show ? vault.getEntries().get(r).password : mask(vault.getEntries().get(r).password);
            model.setValueAt(val, r, 2);
        }
    }

    private PasswordEntry editDialog(PasswordEntry base) {
        JTextField site = new JTextField(base == null ? "" : base.site);
        JTextField user = new JTextField(base == null ? "" : base.username);
        JPasswordField pass = new JPasswordField(base == null ? "" : base.password);
        JTextArea notes = new JTextArea(base == null ? "" : base.notes, 4, 20);
        JScrollPane notesScroll = new JScrollPane(notes);

        JPanel p = new JPanel(new GridLayout(0,1));
        p.add(new JLabel("Site:")); p.add(site);
        p.add(new JLabel("Username:")); p.add(user);
        p.add(new JLabel("Password:")); p.add(pass);
        p.add(new JLabel("Notes:")); p.add(notesScroll);

        int ok = JOptionPane.showConfirmDialog(frame, p, (base==null?"Add Entry":"Edit Entry"), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) {
            return new PasswordEntry(site.getText().trim(), user.getText().trim(), new String(pass.getPassword()), notes.getText());
        }
        return null;
        }

    private static String mask(String s) {
    if (s == null) return "";
    int n = Math.max(8, Math.min(16, s.length()));
    StringBuilder sb = new StringBuilder(n);
    for (int i = 0; i < n; i++) sb.append('•');
    return sb.toString();
}


    private static String generatePassword(int len) {
        final String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%^&*()-_=+";
        SecureRandom rng = new SecureRandom();
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) sb.append(chars.charAt(rng.nextInt(chars.length())));
        return sb.toString();
    }
}
