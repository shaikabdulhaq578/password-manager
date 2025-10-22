import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.util.Base64;

public class CryptoUtils {
    private static final int SALT_LEN = 16;           // 128-bit salt
    private static final int IV_LEN = 12;             // 96-bit IV for AES-GCM
    private static final int KEY_LEN = 256;           // AES-256
    private static final int ITERATIONS = 150_000;    // PBKDF2 rounds
    private static final String KDF = "PBKDF2WithHmacSHA256";
    private static final String CIPHER = "AES/GCM/NoPadding";

    private static final SecureRandom RNG = new SecureRandom();

    public static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        RNG.nextBytes(b);
        return b;
    }

    public static SecretKey deriveKey(char[] password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LEN);
        SecretKeyFactory skf = SecretKeyFactory.getInstance(KDF);
        byte[] keyBytes = skf.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, "AES");
    }

    public static String encryptToBase64(byte[] plaintext, char[] password) throws Exception {
        byte[] salt = randomBytes(SALT_LEN);
        byte[] iv = randomBytes(IV_LEN);
        SecretKey key = deriveKey(password, salt);

        Cipher cipher = Cipher.getInstance(CIPHER);
        GCMParameterSpec gcm = new GCMParameterSpec(128, iv); // 128-bit tag
        cipher.init(Cipher.ENCRYPT_MODE, key, gcm);
        byte[] ct = cipher.doFinal(plaintext);

        // package: SALT || IV || CIPHERTEXT+TAG   → base64
        byte[] packed = new byte[salt.length + iv.length + ct.length];
        System.arraycopy(salt, 0, packed, 0, salt.length);
        System.arraycopy(iv, 0, packed, salt.length, iv.length);
        System.arraycopy(ct, 0, packed, salt.length + iv.length, ct.length);
        return Base64.getEncoder().encodeToString(packed);
    }

    public static byte[] decryptFromBase64(String b64, char[] password) throws Exception {
        byte[] packed = Base64.getDecoder().decode(b64);
        if (packed.length < SALT_LEN + IV_LEN + 16) throw new IllegalArgumentException("Corrupt blob");

        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        byte[] ct = new byte[packed.length - SALT_LEN - IV_LEN];

        System.arraycopy(packed, 0, salt, 0, SALT_LEN);
        System.arraycopy(packed, SALT_LEN, iv, 0, IV_LEN);
        System.arraycopy(packed, SALT_LEN + IV_LEN, ct, 0, ct.length);

        SecretKey key = deriveKey(password, salt);
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
        return cipher.doFinal(ct); // throws AEADBadTagException if wrong password/tampered
    }
}
