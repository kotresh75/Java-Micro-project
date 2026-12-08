import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Arrays;

/**
 * Java Concepts Used:
 * - Inheritance [Problem Statement #4]: Extends AbstractCryptoOperation.
 * - Polymorphism (@Override) [Problem Statement #4]: Overrides execute() for AES-256-GCM encryption.
 * - File Handling & Byte Streams: Uses File, FileInputStream, FileOutputStream, DataOutputStream.
 * - Exception Handling (try-with-resources, try-catch-finally) [Problem Statement #7].
 */
public class FileEncryptor extends AbstractCryptoOperation {
    private final KeyManager keyManager = new KeyManager();

    // Method Overriding: implements execute() from CryptoOperation interface
    @Override
    public void execute(File input, File output, char[] password) throws IOException, CryptoException {
        validatePaths(input, output);
        validatePassword(password);

        byte[] salt = randomBytes(SALT_LENGTH);
        byte[] nonce = randomBytes(NONCE_LENGTH);
        byte[] plainText;
        try (FileInputStream in = new FileInputStream(input)) {
            plainText = in.readAllBytes();
        }

        try {
            SecretKey key = keyManager.deriveKey(password, salt);
            Cipher cipher = newCipher(Cipher.ENCRYPT_MODE, key, nonce);
            byte[] encrypted = cipher.doFinal(plainText);

            try (DataOutputStream out = new DataOutputStream(new FileOutputStream(output))) {
                out.writeInt(MAGIC);
                out.writeByte(VERSION);
                out.write(salt);
                out.write(nonce);
                out.write(encrypted);
            }
        } catch (GeneralSecurityException e) {
            throw new CryptoException("Encryption failed.", e);
        } finally {
            Arrays.fill(plainText, (byte) 0);
        }
    }
}
