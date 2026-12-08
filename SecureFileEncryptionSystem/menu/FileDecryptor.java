import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Arrays;

/**
 * Java Concepts Used:
 * - Inheritance [Problem Statement #4]: Extends AbstractCryptoOperation.
 * - Polymorphism (@Override) [Problem Statement #4]: Overrides execute() for AES-256-GCM decryption.
 * - Custom Exception Throwing [Problem Statement #7]: Throws InvalidPasswordException on wrong password/tampered file.
 * - File Handling & Byte Streams: Uses File, FileInputStream, DataInputStream, FileOutputStream.
 */
public class FileDecryptor extends AbstractCryptoOperation {
    private final KeyManager keyManager = new KeyManager();

    // Method Overriding: implements execute() from CryptoOperation interface
    @Override
    public void execute(File input, File output, char[] password) throws IOException, CryptoException {
        validatePaths(input, output);
        validatePassword(password);

        long totalLength = input.length();
        int headerLength = Integer.BYTES + 1 + SALT_LENGTH + NONCE_LENGTH;
        if (totalLength < headerLength + 16) {
            throw new CryptoException("File is too short or not a valid encrypted file.");
        }

        byte[] salt = new byte[SALT_LENGTH];
        byte[] nonce = new byte[NONCE_LENGTH];
        byte[] encrypted;

        try (DataInputStream in = new DataInputStream(new FileInputStream(input))) {
            int magic = in.readInt();
            byte version = in.readByte();
            if (magic != MAGIC || version != VERSION) {
                throw new CryptoException("Invalid encrypted file header.");
            }
            in.readFully(salt);
            in.readFully(nonce);
            encrypted = in.readAllBytes();
        }

        try {
            SecretKey key = keyManager.deriveKey(password, salt);
            Cipher cipher = newCipher(Cipher.DECRYPT_MODE, key, nonce);
            byte[] plainText = cipher.doFinal(encrypted);
            try (FileOutputStream out = new FileOutputStream(output)) {
                out.write(plainText);
            } finally {
                Arrays.fill(plainText, (byte) 0);
            }
        } catch (AEADBadTagException e) {
            throw new InvalidPasswordException("Wrong password or file was modified.", e);
        } catch (GeneralSecurityException e) {
            throw new CryptoException("Decryption failed.", e);
        } finally {
            Arrays.fill(encrypted, (byte) 0);
        }
    }
}
