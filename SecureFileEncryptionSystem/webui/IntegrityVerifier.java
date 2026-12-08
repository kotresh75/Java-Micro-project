import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Java Concepts Used:
 * - Classes & Objects [Problem Statement #3]: Encapsulates SHA-256 file integrity checks.
 * - Byte Streams & File Handling: Reads file bytes using File and FileInputStream.
 * - Exception Handling [Problem Statement #7]: Throws IOException and custom CryptoException.
 */
public class IntegrityVerifier {
    private static final String HASH_ALGORITHM = "SHA-256";
    private static final int BUFFER_SIZE = 8192;

    public String computeSha256(File file) throws IOException, CryptoException {
        if (file == null || !file.isFile() || !file.canRead()) {
            throw new IOException("File does not exist or cannot be read: " + file);
        }
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] buffer = new byte[BUFFER_SIZE];
            try (FileInputStream in = new FileInputStream(file)) {
                int read;
                while ((read = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            return toHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new CryptoException("SHA-256 algorithm not available.", e);
        }
    }

    public boolean verifySha256(File file, String expectedHex) throws IOException, CryptoException {
        if (expectedHex == null || expectedHex.trim().isEmpty()) {
            throw new CryptoException("Expected SHA-256 hash cannot be empty.");
        }
        String actual = computeSha256(file);
        return actual.equalsIgnoreCase(expectedHex.trim());
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
