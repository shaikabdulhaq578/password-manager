import java.util.ArrayList;
import java.util.List;

public class PasswordVault {
    private final List<PasswordEntry> entries = new ArrayList<>();

    public List<PasswordEntry> getEntries() { return entries; }

    public void add(PasswordEntry e) { entries.add(e); }

    public void remove(int index) {
        if (index >= 0 && index < entries.size()) entries.remove(index);
    }

    public void update(int index, PasswordEntry e) {
        if (index >= 0 && index < entries.size()) entries.set(index, e);
    }

    public String serialize() {
        StringBuilder sb = new StringBuilder();
        sb.append("PMV1\n"); // version header
        for (PasswordEntry e : entries) {
            sb.append(e.serialize()).append("\n");
        }
        return sb.toString();
    }

    public static PasswordVault deserialize(String text) {
        PasswordVault v = new PasswordVault();
        String[] lines = text.split("\\R", -1);
        int start = 0;
        if (lines.length > 0 && lines[0].equals("PMV1")) start = 1;
        for (int i = start; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            v.add(PasswordEntry.parse(line));
        }
        return v;
    }
}
