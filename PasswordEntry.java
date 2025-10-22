public class PasswordEntry {
    public String site;
    public String username;
    public String password;
    public String notes;

    public PasswordEntry(String site, String username, String password, String notes) {
        this.site = site;
        this.username = username;
        this.password = password;
        this.notes = notes;
    }

    // simple CSV-like escaping
    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace(",", "\\,").replace("\n", "\\n");
    }

    public static String unesc(String s) {
        StringBuilder out = new StringBuilder();
        boolean esc = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (esc) {
                if (c == 'n') out.append('\n');
                else out.append(c);
                esc = false;
            } else {
                if (c == '\\') esc = true;
                else out.append(c);
            }
        }
        return out.toString();
    }

    public String serialize() {
        return esc(site) + "," + esc(username) + "," + esc(password) + "," + esc(notes);
    }

    public static PasswordEntry parse(String line) {
        // split by commas but honor backslash escapes
        String[] parts = new String[4];
        StringBuilder cur = new StringBuilder();
        int idx = 0;
        boolean esc = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (esc) { cur.append('\\').append(c); esc = false; }
            else if (c == '\\') { esc = true; }
            else if (c == ',' && idx < 3) { parts[idx++] = cur.toString(); cur.setLength(0); }
            else { cur.append(c); }
        }
        parts[idx] = cur.toString();
        for (int i = 0; i < parts.length; i++) if (parts[i] == null) parts[i] = "";
        return new PasswordEntry(unesc(parts[0]), unesc(parts[1]), unesc(parts[2]), unesc(parts[3]));
    }
}
