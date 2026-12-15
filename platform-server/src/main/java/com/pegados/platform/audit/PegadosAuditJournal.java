package com.pegados.platform.audit;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Append-only, hash-chained local audit journal. This makes accidental or
 * unsophisticated edits detectable; it is not a substitute for remote,
 * independently protected immutable storage.
 */
public final class PegadosAuditJournal {
    private static final Pattern ACTION = Pattern.compile("[a-z][a-z0-9_.-]{1,63}");
    private static final Pattern ACTOR = Pattern.compile("[A-Za-z0-9@._:-]{1,120}");
    private static final Pattern RESULT = Pattern.compile("success|denied|failure|pending");
    private static final Pattern HASH = Pattern.compile("[a-f0-9]{64}");
    private static final long MAX_FILE_BYTES = 16L * 1024L * 1024L;
    private static final String GENESIS = "0".repeat(64);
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
        synchronized (lock) {
            Path parent = file.getParent();
            if (parent != null) Files.createDirectories(parent);
            String previousHash = verifyAndGetTailHash();
            String timestamp = Instant.now().toString();
            String canonical = timestamp + "\t" + actor + "\t" + action + "\t" + result + "\t" + previousHash;
            String hash = sha256(canonical);
            String line = canonical + "\t" + hash + "\n";
            byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
            try {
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
            } finally {
                java.util.Arrays.fill(bytes, (byte) 0);
            }
        }
    }

    public List<String> readLast(int limit) throws Exception {
        if (limit < 1 || limit > 500) throw new IllegalArgumentException("audit read limit out of range");
        synchronized (lock) {
            List<String> all = readAndVerify();
            int start = Math.max(0, all.size() - limit);
            return List.copyOf(all.subList(start, all.size()));
        }
    }

    /** Compatibility reader with a bounded result; callers should prefer readLast. */
    public List<String> readAll() throws Exception {
        return readLast(500);
    }

    private String verifyAndGetTailHash() throws Exception {
        List<String> lines = readAndVerify();
        if (lines.isEmpty()) return GENESIS;
        return lines.get(lines.size() - 1).split("\\t", -1)[5];
    }

    private List<String> readAndVerify() throws Exception {
        if (!Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return List.of();
        if (!Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS))
            throw new java.io.IOException("audit journal must be a regular non-symlink file");
        long fileSize = Files.size(file);
        if (fileSize > MAX_FILE_BYTES)
            throw new java.io.IOException("audit journal exceeds the configured size limit");
        List<String> lines = new ArrayList<>();
        String expectedPrevious = GENESIS;
        try (Stream<String> stream = Files.lines(file, StandardCharsets.UTF_8)) {
            var iterator = stream.iterator();
            while (iterator.hasNext()) {
                String line = iterator.next();
                String[] fields = line.split("\\t", -1);
                if (fields.length != 6 || !ACTOR.matcher(fields[1]).matches()
                        || !ACTION.matcher(fields[2]).matches() || !RESULT.matcher(fields[3]).matches()
                        || !HASH.matcher(fields[4]).matches() || !HASH.matcher(fields[5]).matches()
                        || !expectedPrevious.equals(fields[4])) {
                    throw new java.io.IOException("audit journal integrity check failed");
                }
                String canonical = String.join("\t", fields[0], fields[1], fields[2], fields[3], fields[4]);
                String actual = sha256(canonical);
                if (!MessageDigest.isEqual(actual.getBytes(StandardCharsets.US_ASCII),
                        fields[5].getBytes(StandardCharsets.US_ASCII))) {
                    throw new java.io.IOException("audit journal integrity check failed");
                }
                expectedPrevious = fields[5];
                lines.add(line);
            }
        }
        return lines;
    }

    private static String sha256(String value) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    public Path path() { return file; }
}
