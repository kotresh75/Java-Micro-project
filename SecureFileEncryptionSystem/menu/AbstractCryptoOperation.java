import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.io.File;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;

/**
 * Java Concepts Used:
 * - Abstract Class & Inheritance [Problem Statement #4]: Base class sharing common AES-GCM setup and validation.
 * - Interface Implementation [Problem Statement #5]: Implements CryptoOperation.
 * - File Handling (java.io.File) & Custom Exception Throwing (throw) [Problem Statement #7].
 */
public abstract class AbstractCryptoOperation implements CryptoOperation {
    protected static final String TRANSFORMATION = "AES/GCM/NoPadding";
    protected static final int SALT_LENGTH = 16;
    protected static final int NONCE_LENGTH = 12;
    protected static final int TAG_BITS = 128;
    protected static final int MAGIC = 0x53464531; // "SFE1"
    protected static final byte VERSION = 1;

    protected final SecureRandom secureRandom = new SecureRandom();

    protected byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        secureRandom.nextBytes(bytes);
        return bytes;
    }

    protected Cipher newCipher(int mode, SecretKey key, byte[] nonce) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, nonce));
        return cipher;
    }

    protected void validatePaths(File input, File output) throws IOException, CryptoException {
        if (input == null || output == null) {
            throw new CryptoException("Input and output files are required.");
        }
        if (!input.isFile() || !input.canRead()) {
            throw new IOException("Input file does not exist or cannot be read: " + input);
        }
        File parent = output.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    protected void validatePassword(char[] password) throws CryptoException {
        if (password == null || password.length < 8) {
            throw new CryptoException("Password must be at least 8 characters.");
        }
    }
}
