package com.pegados.platform.audit;

import com.pegados.platform.security.PegadosEncryptedVault;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

    public List<String> readAll() throws Exception {
        synchronized (lock) {
            if (!Files.exists(file)) return List.of();
            return List.copyOf(Files.readAllLines(file, StandardCharsets.UTF_8));
        }
    }

    public Path path() { return file; }
}
