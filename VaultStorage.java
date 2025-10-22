import java.io.*;
import java.nio.charset.StandardCharsets;

public class VaultStorage {

    public static void save(File vaultFile, PasswordVault vault, char[] masterPassword) throws Exception {
        String serialized = vault.serialize();
        String b64 = CryptoUtils.encryptToBase64(serialized.getBytes(StandardCharsets.UTF_8), masterPassword);
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(vaultFile), StandardCharsets.UTF_8))) {
            pw.println("PM-ENC-1");  // encrypted file marker
            pw.println(b64);
        }
    }

    public static PasswordVault load(File vaultFile, char[] masterPassword) throws Exception {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(vaultFile), StandardCharsets.UTF_8))) {
            String header = br.readLine();
            if (header == null || !header.equals("PM-ENC-1")) throw new IOException("Not a vault file");
            StringBuilder b64 = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) b64.append(line.trim());
            byte[] plain = CryptoUtils.decryptFromBase64(b64.toString(), masterPassword);
            String text = new String(plain, StandardCharsets.UTF_8);
            return PasswordVault.deserialize(text);
        }
    }
}
