import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Scanner;

/**
 * Java Concepts Used:
 * - Menu-Driven Console Program (Scanner, while loop, switch).
 * - File Handling (java.io.File) & Arrays (File[]).
 * - Polymorphism [IPCC #4]: Uses CryptoOperation reference for FileEncryptor and FileDecryptor.
 * - Enumeration valueOf() [IPCC #9]: Converts operation string to OperationType enum.
 * - Stack [IPCC #2] & Wrapper Classes [IPCC #10]: OperationHistory + Integer/Long wrappers.
 * - Multithreading [IPCC #8]: Batch option runs BatchCryptoThread workers concurrently.
 * - Exception Handling [IPCC #7]: try-catch-finally with custom CryptoException & InvalidPasswordException.
 */
public class Main {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Scanner scanner = new Scanner(System.in);
    private final OperationHistory history = new OperationHistory();
    private final IntegrityVerifier verifier = new IntegrityVerifier();

    public static void main(String[] args) {
        new Main().run();
    }

    public void run() {
        System.out.println("==========================================");
        System.out.println("   SECURE FILE ENCRYPTION SYSTEM (JAVA)");
        System.out.println("==========================================");

        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("1. Encrypt a file");
            System.out.println("2. Decrypt a file");
            System.out.println("3. Encrypt a folder (Multithreaded)");
            System.out.println("4. Decrypt a folder (Multithreaded)");
            System.out.println("5. Verify file integrity (SHA-256)");
            System.out.println("6. View operation history");
            System.out.println("7. Undo last operation (Stack pop)");
            System.out.println("8. Exit");
            System.out.print("Enter your choice: ");

            Integer choice = parseInteger(scanner.nextLine().trim()); // IPCC #10: Integer wrapper
            if (choice == null) {
                System.out.println("Invalid input. Please enter a number (1-8).");
                continue;
            }

            switch (choice) {
                case 1:
                    runCrypto("ENCRYPT");
                    break;
                case 2:
                    runCrypto("DECRYPT");
                    break;
                case 3:
                    runFolder("ENCRYPT");
                    break;
                case 4:
                    runFolder("DECRYPT");
                    break;
                case 5:
                    runVerify();
                    break;
                case 6:
                    showHistory();
                    break;
                case 7:
                    undoLast();
                    break;
                case 8:
                    running = false;
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice. Please enter 1 to 8.");
            }
        }
    }

    public void runCrypto(String opName) {
        System.out.print("Enter file path: ");
        File file = new File(scanner.nextLine().trim());

        System.out.print("Enter password (min 8 chars): ");
        char[] password = scanner.nextLine().toCharArray();

        try {
            byte[] previousBytes = null;
            if (file.isFile()) {
                try (FileInputStream in = new FileInputStream(file)) {
                    previousBytes = in.readAllBytes();
                }
            }

            OperationType type = OperationType.valueOf(opName); // IPCC #9: enum valueOf()
            CryptoOperation operation;
            if (type == OperationType.ENCRYPT) {
                operation = new FileEncryptor();
            } else {
                operation = new FileDecryptor();
            }

            operation.execute(file, file, password);
            Long size = file.length();
            String sha256 = verifier.computeSha256(file);
            history.add(new OperationRecord(type, file.getPath(), file.getPath(), size,
                    "SHA-256: " + sha256, previousBytes));

            System.out.println(type + " completed successfully.");
            System.out.println("File: " + file.getAbsolutePath());
            System.out.println("Size: " + size + " bytes");
            System.out.println("SHA-256: " + sha256);
        } catch (CryptoException | IOException e) {
            System.out.println("Operation failed: " + e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public void runFolder(String opName) {
        System.out.print("Enter folder path: ");
        File folder = new File(scanner.nextLine().trim());

        System.out.print("Enter password (min 8 chars): ");
        char[] password = scanner.nextLine().toCharArray();

        try {
            OperationType type = OperationType.valueOf(opName);
            BatchCryptoThread[] workers = BatchCryptoThread.runFolder(folder, password, type);
            if (workers.length == 0) {
                System.out.println("No files found in folder: " + folder.getAbsolutePath());
                return;
            }
            for (BatchCryptoThread w : workers) {
                String status = "FAILED";
                if (w.isSuccess()) {
                    status = "OK";
                }
                System.out.println("[" + w.getName() + "] " + w.getInput().getName()
                        + " -> " + status
                        + " (" + w.getDurationMs() + " ms) - " + w.getMessage());
                if (w.isSuccess()) {
                    history.add(new OperationRecord(type, w.getInput().getPath(),
                            w.getOutput().getPath(), w.getFileSizeBytes(), "Thread: " + w.getName()));
                }
            }
        } catch (IOException e) {
            System.out.println("Folder error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Folder operation interrupted.");
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public void runVerify() {
        System.out.print("Enter file path: ");
        File file = new File(scanner.nextLine().trim());

        System.out.print("Enter expected SHA-256 (leave blank to compute only): ");
        String expected = scanner.nextLine().trim();

        try {
            Long size = file.length();
            if (expected.isEmpty()) {
                String hash = verifier.computeSha256(file);
                history.add(new OperationRecord(OperationType.VERIFY, file.getPath(), "", size, "SHA-256: " + hash));
                System.out.println("SHA-256: " + hash);
            } else {
                boolean match = verifier.verifySha256(file, expected);
                String status = match ? "MATCH (Integrity Verified)" : "MISMATCH (Modified or Wrong Hash)";
                history.add(new OperationRecord(OperationType.VERIFY, file.getPath(), "", size, status));
                System.out.println("Result: " + status);
            }
        } catch (CryptoException | IOException e) {
            System.out.println("Verification failed: " + e.getMessage());
        }
    }

    public void showHistory() {
        if (history.isEmpty()) {
            System.out.println("No operations recorded yet.");
            return;
        }
        System.out.println("\n=== OPERATION HISTORY (Count: " + history.size()
                + ", Total Bytes: " + history.totalBytesProcessed() + ") ===");
        for (OperationRecord r : history.getNewestFirst()) {
            String pathInfo = r.getInputPath();
            if (!r.getOutputPath().isEmpty()) {
                pathInfo = pathInfo + " -> " + r.getOutputPath();
            }
            System.out.println(r.getTimestamp().format(TIME_FMT)
                    + " | " + r.getType()
                    + " | " + pathInfo
                    + " | " + r.getFileSizeBytes() + " B");
        }
    }

    public void undoLast() {
        try {
            OperationRecord undone = history.undoLast();
            if (undone != null) {
                System.out.println("Undid " + undone.getType() + " on " + undone.getInputPath());
            } else {
                System.out.println("History stack is empty.");
            }
        } catch (IOException e) {
            System.out.println("Undo failed: " + e.getMessage());
        }
    }

    public static Integer parseInteger(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

enum OperationType {
    ENCRYPT,
    DECRYPT,
    VERIFY
}
