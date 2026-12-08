/**
 * Java Concepts Used:
 * - User-Defined (Custom) Exception [Problem Statement #7]: Extends Exception for application-specific errors.
 * - Inheritance & super() constructor call.
 */
public class CryptoException extends Exception {
    // Constructor Overloading (1 parameter)
    public CryptoException(String message) {
        super(message);
    }

    // Constructor Overloading (2 parameters)
    public CryptoException(String message, Throwable cause) {
        super(message, cause);
    }
}
