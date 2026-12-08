import java.io.File;
import java.io.IOException;

/**
 * Java Concepts Used:
 * - Interface [Problem Statement #5]: Defines a common contract for encryption and decryption classes.
 * - Polymorphism [Problem Statement #4]: Callers can work with any CryptoOperation uniformly.
 */
public interface CryptoOperation {
    void execute(File input, File output, char[] password) throws IOException, CryptoException;
}
