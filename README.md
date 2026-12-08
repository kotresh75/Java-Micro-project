# Secure File Encryption and Decryption System (Core Java)

A Core Java micro-project for **Micro Project (Point 11)** providing **AES-256-GCM** file encryption/decryption, **multithreaded folder processing**, **SHA-256 integrity verification**, and **Stack-based history & undo**.

Two standalone versions are included with no external dependencies:
- **`SecureFileEncryptionSystem/menu/`** — Menu-driven console application (`Main.java`)
- **`SecureFileEncryptionSystem/webui/`** — Browser-based HTML UI (`WebUI.java` + `index.html`)

---

## Features
- **In-Place File Encryption & Decryption:** Encrypts and decrypts the target file directly using `AES/GCM/NoPadding` (256-bit key, 128-bit authentication tag).
- **Password-Based Key Derivation:** Uses `PBKDF2WithHmacSHA256` (100,000 iterations) with a fresh random 16-byte salt and 12-byte GCM nonce per encryption.
- **Multithreaded Folder Encryption & Decryption:** Processes all files in a folder (and its subfolders) concurrently using `BatchCryptoThread` (`extends Thread`).
- **SHA-256 Integrity Verification:** Computes a file's SHA-256 digest or verifies it against an expected hash to detect modifications.
- **Session History & Undo:** Uses a `Stack` (`OperationHistory`) to track operations in LIFO order and undo the most recent in-place operation by restoring the file's previous bytes.
- **Custom Exceptions:** `CryptoException` and `InvalidPasswordException` handle invalid passwords, tampered files, and validation errors.

---

## Project Structure

```text
Java/
├── .gitignore
├── README.md
├── Problem Statement.md
└── SecureFileEncryptionSystem/
    ├── menu/                         # Menu-driven console version
    │   ├── Main.java                 # Console menu + OperationType enum
    │   ├── CryptoOperation.java      # Interface
    │   ├── AbstractCryptoOperation.java
    │   ├── FileEncryptor.java
    │   ├── FileDecryptor.java
    │   ├── KeyManager.java
    │   ├── IntegrityVerifier.java
    │   ├── BatchCryptoThread.java    # Multithreading (extends Thread)
    │   ├── OperationRecord.java
    │   ├── OperationHistory.java     # Stack-based history & undo
    │   ├── CryptoException.java
    │   └── InvalidPasswordException.java
    │
    └── webui/                        # Optional HTML Web UI version
        ├── WebUI.java                # Built-in HttpServer + OperationType enum
        ├── index.html                # Single-page browser UI
        └── (same core .java files)
```

---

## Java / Problem Statement Concepts Covered

| Concept | Implementation |
| --- | --- |
| **Classes & Objects** | `KeyManager`, `IntegrityVerifier`, `OperationRecord`, `OperationHistory` |
| **Inheritance** | `FileEncryptor` and `FileDecryptor` extend `AbstractCryptoOperation` |
| **Polymorphism** | `CryptoOperation` interface implemented and overridden (`@Override execute(...)`) |
| **Interface** | `CryptoOperation` |
| **Custom Exceptions** | `CryptoException` (with overloaded constructors) and `InvalidPasswordException` |
| **Multithreading** | `BatchCryptoThread extends Thread` using `super(threadName)`, `start()`, `run()`, `join()` |
| **Enumeration (`enum`)** | `OperationType` (`ENCRYPT`, `DECRYPT`, `VERIFY`) with `OperationType.valueOf(...)` |
| **Wrapper Classes** | `Integer`, `Long`, `Boolean` (autoboxing/unboxing for menu input, sizes, durations) |
| **Stack** | `java.util.Stack<OperationRecord>` in `OperationHistory` (`push`, `pop` undo) |
| **File Handling & Streams** | `java.io.File`, `FileInputStream`, `FileOutputStream`, `DataInputStream`, `DataOutputStream` |

---

## Requirements
- **JDK 11 or later** (standard Java library only, no third-party dependencies).

---

## Compile & Run

### 1. Menu-Driven Console Version (Primary)
```bash
cd SecureFileEncryptionSystem/menu
javac *.java
java Main
```

**Menu options:**
1. Encrypt a file (in-place)
2. Decrypt a file (in-place)
3. Encrypt a folder (Multithreaded)
4. Decrypt a folder (Multithreaded)
5. Verify file integrity (SHA-256)
6. View operation history
7. Undo last operation (Stack pop)
8. Exit

### 2. HTML Web UI Version (Backup)
```bash
cd SecureFileEncryptionSystem/webui
javac *.java
java WebUI
```
Then open **http://127.0.0.1:8080** in your browser.

---

## Security & Usage Notes
- Passwords must be at least **8 characters**. If you forget the password, encrypted files cannot be recovered.
- AES-GCM detects both wrong passwords and modified files, reporting them as `Wrong password or file was modified.`
- This educational micro-project reads files into memory and is intended for small/medium demo files.
- Session history and undo backups are stored in memory and cleared when the program exits.
