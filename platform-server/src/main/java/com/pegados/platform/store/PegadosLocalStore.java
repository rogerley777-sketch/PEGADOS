package com.pegados.platform.store;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Properties;

/** PEGADOS-owned local persistence primitive using atomic snapshot replacement. */
public final class PegadosLocalStore {
    private final Path directory;
    private final Path snapshot;
    private final Path temporary;
    private final Properties values = new Properties();

    public PegadosLocalStore(Path directory) throws IOException {
        this.directory = directory.toAbsolutePath().normalize();
        Files.createDirectories(this.directory);
        this.snapshot = this.directory.resolve("pegados.store");
        this.temporary = this.directory.resolve("pegados.store.tmp");
        load();
    }

    public synchronized String get(String key) {
        validateKey(key);
        return values.getProperty(key);
    }

    public synchronized void put(String key, String value) throws IOException {
        validateKey(key);
        if (value == null || value.length() > 1_000_000)
            throw new IllegalArgumentException("value is required and must be at most 1,000,000 characters");
        String previous = (String) values.setProperty(key, value);
        try { persist(); }
        catch (IOException failure) {
            if (previous == null) values.remove(key); else values.setProperty(key, previous);
            throw failure;
        }
    }

    public synchronized boolean remove(String key) throws IOException {
        validateKey(key);
        String previous = (String) values.remove(key);
        if (previous == null) return false;
        try { persist(); return true; }
        catch (IOException failure) { values.setProperty(key, previous); throw failure; }
    }

    public synchronized int size() { return values.size(); }
    public Path directory() { return directory; }

    private void load() throws IOException {
        if (!Files.exists(snapshot)) return;
        try (InputStream input = Files.newInputStream(snapshot)) { values.load(input); }
        catch (IllegalArgumentException corrupted) {
            throw new IOException("PEGADOS store snapshot is invalid; refusing silent reset", corrupted);
        }
    }

    private void persist() throws IOException {
        try (OutputStream output = Files.newOutputStream(temporary, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            values.store(output, "PEGADOS owned local store");
            output.flush();
        }
        try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) { channel.force(true); }
        try { Files.move(temporary, snapshot, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary, snapshot, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void validateKey(String key) {
        if (key == null || key.isBlank() || key.length() > 200
                || key.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("key must be 1-200 printable characters");
    }
}
