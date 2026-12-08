import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Stack;

/**
 * Java Concepts Used:
 * - Stack [Problem Statement #2]: Uses java.util.Stack (LIFO) for session history and Undo (push/pop).
 * - Wrapper Classes & Autoboxing/Unboxing [Problem Statement #10]: Returns Integer size and Long total bytes.
 */
public class OperationHistory {
    private final Stack<OperationRecord> stack = new Stack<>();

    public void add(OperationRecord record) {
        stack.push(record);
    }

    public boolean isEmpty() {
        return stack.isEmpty();
    }

    public Integer size() {
        return stack.size();
    }

    public Long totalBytesProcessed() {
        long total = 0L;
        for (OperationRecord record : stack) {
            total += record.getFileSizeBytes(); // unboxing Long -> long
        }
        return total; // autoboxing long -> Long
    }

    public OperationRecord undoLast() throws IOException {
        if (stack.isEmpty()) {
            return null;
        }
        OperationRecord last = stack.pop();
        if (last.getPreviousBytes() != null) {
            try (FileOutputStream out = new FileOutputStream(new File(last.getInputPath()))) {
                out.write(last.getPreviousBytes());
            }
        } else if ((last.getType() == OperationType.ENCRYPT
                || last.getType() == OperationType.DECRYPT)
                && !last.getOutputPath().isEmpty()
                && !last.getOutputPath().equals(last.getInputPath())) {
            new File(last.getOutputPath()).delete();
        }
        return last;
    }

    public List<OperationRecord> getNewestFirst() {
        List<OperationRecord> copy = new ArrayList<>(stack);
        Collections.reverse(copy);
        return copy;
    }
}
