import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Optional backup HTML UI launcher (run with: java WebUI).
 * Uses Java's built-in HttpServer to serve index.html on http://127.0.0.1:8080.
 */
public class WebUI {
    private static final int PORT = 8080;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OperationHistory history = new OperationHistory();
    private final IntegrityVerifier verifier = new IntegrityVerifier();

    public static void main(String[] args) throws Exception {
        new WebUI().start();
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        server.createContext("/", this::handleIndex);
        server.createContext("/api/browse", this::handleBrowse);
        server.createContext("/api/crypto", this::handleCrypto);
        server.createContext("/api/folder", this::handleFolder);
        server.createContext("/api/verify", this::handleVerify);
        server.createContext("/api/history", this::handleHistory);
        server.createContext("/api/undo", this::handleUndo);
        server.start();

        System.out.println("Backup HTML UI running at: http://127.0.0.1:" + PORT);
        System.out.println("Press Ctrl+C to stop.");
    }

    private void handleIndex(HttpExchange ex) throws IOException {
        File htmlFile = new File("index.html");
        if (!htmlFile.exists()) {
            sendJson(ex, 404, "{\"ok\":false,\"message\":\"index.html not found\"}");
            return;
        }
        byte[] bytes;
        try (FileInputStream in = new FileInputStream(htmlFile)) {
            bytes = in.readAllBytes();
        }
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void handleBrowse(HttpExchange ex) throws IOException {
        String query = ex.getRequestURI().getQuery();
        boolean folderMode = query != null && query.contains("mode=folder");
        boolean saveMode = query != null && query.contains("mode=save");
        final String[] selectedPath = new String[1];

        try {
            SwingUtilities.invokeAndWait(() -> {
                JFrame parent = new JFrame();
                parent.setAlwaysOnTop(true);
                parent.setUndecorated(true);
                parent.setLocationRelativeTo(null);
                try {
                    JFileChooser chooser = new JFileChooser();
                    if (folderMode) {
                        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                        chooser.setDialogTitle("Select Folder");
                    } else {
                        chooser.setDialogTitle(saveMode ? "Select Output File" : "Select File");
                    }
                    int result = saveMode ? chooser.showSaveDialog(parent) : chooser.showOpenDialog(parent);
                    if (result == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
                        selectedPath[0] = chooser.getSelectedFile().getAbsolutePath();
                    }
                } finally {
                    parent.dispose();
                }
            });
        } catch (Exception e) {
            sendJson(ex, 500, "{\"ok\":false,\"message\":\"Could not open file picker: " + esc(e.getMessage()) + "\"}");
            return;
        }

        if (selectedPath[0] != null) {
            sendJson(ex, 200, "{\"ok\":true,\"path\":\"" + esc(selectedPath[0]) + "\"}");
        } else {
            sendJson(ex, 200, "{\"ok\":false,\"cancelled\":true}");
        }
    }

    private void handleCrypto(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"ok\":false,\"message\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> form = parseForm(ex);
        String opName = form.getOrDefault("operation", "ENCRYPT").trim().toUpperCase();
        String inPath = form.getOrDefault("inputPath", "").trim();
        String outPath = form.getOrDefault("outputPath", "").trim();
        File input = new File(inPath);
        File output = outPath.isEmpty() ? input : new File(outPath);
        char[] password = form.getOrDefault("password", "").toCharArray();

        try {
            byte[] previousBytes = null;
            if (input.isFile() && input.getCanonicalPath().equals(output.getCanonicalPath())) {
                try (FileInputStream in = new FileInputStream(input)) {
                    previousBytes = in.readAllBytes();
                }
            }

            OperationType type = OperationType.valueOf(opName);
            CryptoOperation operation = (type == OperationType.ENCRYPT)
                    ? new FileEncryptor()
                    : new FileDecryptor();
            operation.execute(input, output, password);

            Long size = output.length();
            String sha256 = verifier.computeSha256(output);
            history.add(new OperationRecord(type, input.getPath(), output.getPath(), size,
                    "SHA-256: " + sha256, previousBytes));

            String json = "{\"ok\":true,\"message\":\"" + esc(type + " completed successfully.")
                    + "\",\"output\":\"" + esc(output.getAbsolutePath())
                    + "\",\"size\":" + size
                    + ",\"sha256\":\"" + esc(sha256) + "\"}";
            sendJson(ex, 200, json);
        } catch (IllegalArgumentException e) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"Invalid operation type.\"}");
        } catch (CryptoException | IOException e) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"" + esc(e.getMessage()) + "\"}");
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void handleFolder(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"ok\":false,\"message\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> form = parseForm(ex);
        String folderPath = form.getOrDefault("folderPath", "").trim();
        String opName = form.getOrDefault("operation", "ENCRYPT").trim().toUpperCase();
        char[] password = form.getOrDefault("password", "").toCharArray();

        try {
            OperationType type = OperationType.valueOf(opName);
            if (folderPath.isEmpty()) {
                sendJson(ex, 400, "{\"ok\":false,\"message\":\"Provide a folder path.\"}");
                return;
            }
            File folder = new File(folderPath);
            BatchCryptoThread[] workers = BatchCryptoThread.runFolder(folder, password, type);

            StringBuilder items = new StringBuilder("[");
            for (int i = 0; i < workers.length; i++) {
                BatchCryptoThread w = workers[i];
                if (w.isSuccess()) {
                    history.add(new OperationRecord(type, w.getInput().getPath(),
                            w.getOutput().getPath(), w.getFileSizeBytes(),
                            "Thread: " + w.getName(), w.getPreviousBytes()));
                }
                if (i > 0) items.append(",");
                items.append("{")
                        .append("\"file\":\"").append(esc(w.getInput().getName())).append("\",")
                        .append("\"thread\":\"").append(esc(w.getName())).append("\",")
                        .append("\"success\":").append(w.isSuccess()).append(",")
                        .append("\"size\":").append(w.getFileSizeBytes()).append(",")
                        .append("\"durationMs\":").append(w.getDurationMs()).append(",")
                        .append("\"message\":\"").append(esc(w.getMessage())).append("\"")
                        .append("}");
            }
            items.append("]");
            sendJson(ex, 200, "{\"ok\":true,\"results\":" + items + "}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"" + esc(e.getMessage()) + "\"}");
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void handleVerify(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"ok\":false,\"message\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> form = parseForm(ex);
        File file = new File(form.getOrDefault("filePath", "").trim());
        String expected = form.getOrDefault("expectedHash", "").trim();

        try {
            String actual = verifier.computeSha256(file);
            if (expected.isEmpty()) {
                sendJson(ex, 200, "{\"ok\":true,\"sha256\":\"" + esc(actual) + "\",\"message\":\"SHA-256 computed.\"}");
            } else {
                boolean match = verifier.verifySha256(file, expected);
                String status = match ? "MATCH (Integrity Verified)" : "MISMATCH (File Modified or Wrong Hash)";
                sendJson(ex, 200, "{\"ok\":true,\"match\":" + match + ",\"sha256\":\"" + esc(actual)
                        + "\",\"message\":\"" + esc(status) + "\"}");
            }
        } catch (CryptoException | IOException e) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"" + esc(e.getMessage()) + "\"}");
        }
    }

    private void handleHistory(HttpExchange ex) throws IOException {
        List<OperationRecord> list = history.getNewestFirst();
        StringBuilder arr = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            OperationRecord r = list.get(i);
            if (i > 0) arr.append(",");
            arr.append("{")
                    .append("\"time\":\"").append(esc(r.getTimestamp().format(TIME_FMT))).append("\",")
                    .append("\"type\":\"").append(esc(r.getType().name())).append("\",")
                    .append("\"input\":\"").append(esc(r.getInputPath())).append("\",")
                    .append("\"output\":\"").append(esc(r.getOutputPath())).append("\",")
                    .append("\"size\":").append(r.getFileSizeBytes()).append(",")
                    .append("\"details\":\"").append(esc(r.getDetails())).append("\"")
                    .append("}");
        }
        arr.append("]");
        String json = "{\"ok\":true,\"count\":" + history.size()
                + ",\"totalBytes\":" + history.totalBytesProcessed()
                + ",\"records\":" + arr + "}";
        sendJson(ex, 200, json);
    }

    private void handleUndo(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"ok\":false,\"message\":\"Method not allowed\"}");
            return;
        }
        OperationRecord undone = history.undoLast();
        if (undone != null) {
            sendJson(ex, 200, "{\"ok\":true,\"message\":\"Undid " + esc(undone.getType() + " on " + undone.getInputPath()) + "\"}");
        } else {
            sendJson(ex, 200, "{\"ok\":false,\"message\":\"History stack is empty.\"}");
        }
    }

    private static Map<String, String> parseForm(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        for (String pair : body.split("&")) {
            if (pair.isEmpty()) continue;
            int idx = pair.indexOf('=');
            String key = idx >= 0 ? pair.substring(0, idx) : pair;
            String val = idx >= 0 ? pair.substring(idx + 1) : "";
            map.put(URLDecoder.decode(key, StandardCharsets.UTF_8),
                    URLDecoder.decode(val, StandardCharsets.UTF_8));
        }
        return map;
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}

enum OperationType {
    ENCRYPT,
    DECRYPT,
    VERIFY
}
