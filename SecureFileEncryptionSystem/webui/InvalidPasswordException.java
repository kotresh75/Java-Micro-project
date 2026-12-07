/**
 * Java Concepts Used:
 * - User-Defined Exception Hierarchy [IPCC #7]: Subclasses CryptoException to represent
 *   wrong password or tampered ciphertext errors.
 */
public class InvalidPasswordException extends CryptoException {
    public InvalidPasswordException(String message, Throwable cause) {
        super(message, cause);
    }
}
