import java.io.File;
import java.io.IOException;
import java.util.Arrays;

/**
 * Java Concepts Used:
 * - Multithreading (extends Thread) [Problem Statement #8]: Constructor calls super(name),
 *   starts the thread with start(), and executes encryption/decryption concurrently in run().
 * - Polymorphism [Problem Statement #4]: Uses CryptoOperation reference (FileEncryptor or FileDecryptor).
 * - Wrapper Classes & Autoboxing [Problem Statement #10]: Uses Boolean and Long for status, size, and duration.
 */
public class BatchCryptoThread extends Thread {
    private final File input;
    private final File output;
    private final char[] password;
    private final OperationType type;

    private Boolean success = false;
    private String message = "";
    private Long fileSizeBytes = 0L;
    private Long durationMs = 0L;
    private byte[] previousBytes;

    BatchCryptoThread(String threadName, File input, File output, char[] password, OperationType type) {
        super(threadName); // Call Thread base class constructor using super
        this.input = input;
        this.output = output;
        this.password = password != null ? password.clone() : new char[0];
        this.type = type;
    }

    // Method Overriding: overrides Thread.run() for concurrent execution
    @Override
    public void run() {
        long startMs = System.currentTimeMillis();
        try {
            if (input.isFile()) {
                fileSizeBytes = input.length();
                try (java.io.FileInputStream in = new java.io.FileInputStream(input)) {
                    previousBytes = in.readAllBytes();
                }
            }
            CryptoOperation operation;
            if (type == OperationType.ENCRYPT) {
                operation = new FileEncryptor();
            } else {
                operation = new FileDecryptor();
            }
            operation.execute(input, output, password);
            success = true;
            message = type + " succeeded";
        } catch (CryptoException | IOException e) {
            success = false;
            message = e.getMessage();
        } finally {
            Arrays.fill(password, '\0');
            durationMs = System.currentTimeMillis() - startMs;
        }
    }

    public File getInput() { return input; }
    public File getOutput() { return output; }
    public Boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public Long getFileSizeBytes() { return fileSizeBytes; }
    public Long getDurationMs() { return durationMs; }
    public byte[] getPreviousBytes() { return previousBytes; }

    static BatchCryptoThread[] runFolder(
            File folder, char[] password, OperationType type) throws InterruptedException, IOException {
        if (folder == null || !folder.isDirectory()) {
            throw new IOException("Folder does not exist or is not a directory: " + folder);
        }
        java.util.ArrayList<File> fileList = new java.util.ArrayList<>();
        collectFiles(folder, fileList);
        File[] files = fileList.toArray(new File[0]);
        BatchCryptoThread[] threads = new BatchCryptoThread[files.length];
        for (int i = 0; i < files.length; i++) {
            File f = files[i];
            threads[i] = new BatchCryptoThread("CryptoThread-" + (i + 1), f, f, password, type);
            threads[i].start();
        }
        for (BatchCryptoThread worker : threads) {
            worker.join();
        }
        return threads;
    }

    private static void collectFiles(File dir, java.util.ArrayList<File> result) {
        File[] entries = dir.listFiles();
        if (entries == null) return;
        for (File entry : entries) {
            if (entry.isFile()) {
                result.add(entry);
            } else if (entry.isDirectory()) {
                collectFiles(entry, result);
            }
        }
    }
}
