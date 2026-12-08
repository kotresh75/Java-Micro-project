import java.time.LocalDateTime;

/**
 * Java Concepts Used:
 * - Classes & Objects [Problem Statement #3]: Stores details of a single file operation.
 * - Enumeration [Problem Statement #9]: Uses OperationType (ENCRYPT, DECRYPT, VERIFY).
 * - Wrapper Classes & Autoboxing [Problem Statement #10]: Uses Long wrapper object for file size in bytes.
 */
public class OperationRecord {
    private final OperationType type;
    private final String inputPath;
    private final String outputPath;
    private final Long fileSizeBytes;
    private final String details;
    private final byte[] previousBytes;
    private final LocalDateTime timestamp;

    OperationRecord(OperationType type, String inputPath, String outputPath,
                    Long fileSizeBytes, String details) {
        this(type, inputPath, outputPath, fileSizeBytes, details, null);
    }

    OperationRecord(OperationType type, String inputPath, String outputPath,
                    Long fileSizeBytes, String details, byte[] previousBytes) {
        this.type = type;
        this.inputPath = inputPath;
        this.outputPath = outputPath != null ? outputPath : "";
        this.fileSizeBytes = fileSizeBytes != null ? fileSizeBytes : 0L;
        this.details = details != null ? details : "";
        this.previousBytes = previousBytes;
        this.timestamp = LocalDateTime.now();
    }

    OperationType getType() { return type; }
    public String getInputPath() { return inputPath; }
    public String getOutputPath() { return outputPath; }
    public Long getFileSizeBytes() { return fileSizeBytes; }
    public String getDetails() { return details; }
    public byte[] getPreviousBytes() { return previousBytes; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
