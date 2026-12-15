package com.pegados.platform.audit;

import com.pegados.platform.security.PegadosEncryptedVault;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.ArrayDeque;
import java.util.stream.Stream;
import java.util.regex.Pattern;

/**
 * Append-only local audit journal. Events deliberately accept only a bounded,
 * allow-listed vocabulary; arbitrary payloads (passwords, tokens, keys) are not accepted.
 * Protect the journal file and its encryption key with deployment-level controls.
 */
public final class PegadosAuditJournal {
    private static final Pattern ACTION = Pattern.compile("[a-z][a-z0-9_.-]{1,63}");
    private static final Pattern ACTOR = Pattern.compile("[A-Za-z0-9@._:-]{1,120}");
    private static final Pattern RESULT = Pattern.compile("success|denied|failure|pending");
    private static final long MAX_FILE_BYTES = 16L * 1024L * 1024L;
    private final Path file;
    private final Object lock = new Object();

    public PegadosAuditJournal(Path file) {
        if (file == null) throw new IllegalArgumentException("audit path required");
        this.file = file.toAbsolutePath().normalize();
    }

    public void record(String actor, String action, String result) throws Exception {
        if (actor == null || !ACTOR.matcher(actor).matches())
            throw new IllegalArgumentException("invalid audit actor");
        if (action == null || !ACTION.matcher(action).matches())
            throw new IllegalArgumentException("invalid audit action");
        if (result == null || !RESULT.matcher(result).matches())
            throw new IllegalArgumentException("invalid audit result");
        String line = Instant.now().toString() + "\t" + actor + "\t" + action + "\t" + result + "\n";
        byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
        synchronized (lock) {
            Path parent = file.getParent();
            if (parent != null) Files.createDirectories(parent);
            long currentSize = Files.exists(file) ? Files.size(file) : 0L;
            if (currentSize + bytes.length > MAX_FILE_BYTES)
                throw new IllegalStateException("audit journal capacity reached; archive through owner-controlled backup");
            try (var channel = java.nio.channels.FileChannel.open(file,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.WRITE,
                    java.nio.file.StandardOpenOption.APPEND)) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
        }
        java.util.Arrays.fill(bytes, (byte) 0);
    }

    public List<String> readLast(int limit) throws Exception {
        if (limit < 1 || limit > 500) throw new IllegalArgumentException("audit read limit out of range");
        synchronized (lock) {
            if (!Files.exists(file)) return List.of();
            ArrayDeque<String> tail = new ArrayDeque<>(limit);
            try (Stream<String> lines = Files.lines(file, StandardCharsets.UTF_8)) {
                lines.forEach(line -> {
                    if (tail.size() == limit) tail.removeFirst();
                    tail.addLast(line);
                });
            }
            return List.copyOf(tail);
        }
    }

    /** Compatibility reader with a bounded result; callers should prefer readLast. */
    public List<String> readAll() throws Exception {
        return readLast(500);
    }

    public Path path() { return file; }
}
