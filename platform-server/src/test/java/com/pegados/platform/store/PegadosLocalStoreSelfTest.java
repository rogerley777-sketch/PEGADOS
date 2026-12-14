package com.pegados.platform.store;

import java.nio.file.Files;
import java.nio.file.Path;

/** Dependency-free executable verification for the PEGADOS local store. */
public final class PegadosLocalStoreSelfTest {
    private PegadosLocalStoreSelfTest() {}

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("pegados-store-test-");
        try {
            PegadosLocalStore first = new PegadosLocalStore(directory);
            require(first.size() == 0, "new store must be empty");
            first.put("platform.owner", "PEGADOS");
            first.put("unicode", "tecnología propia — PEGADOS ñ");
            require("PEGADOS".equals(first.get("platform.owner")), "read after write");
            require(first.size() == 2, "entry count");
            PegadosLocalStore reopened = new PegadosLocalStore(directory);
            require("PEGADOS".equals(reopened.get("platform.owner")), "data survives restart");
            require("tecnología propia — PEGADOS ñ".equals(reopened.get("unicode")), "UTF-8 survives restart");
            require(reopened.remove("platform.owner"), "remove existing key");
            require(!reopened.remove("missing"), "remove missing key");
            PegadosLocalStore finalOpen = new PegadosLocalStore(directory);
            require(finalOpen.get("platform.owner") == null, "remove survives restart");
            require("tecnología propia — PEGADOS ñ".equals(finalOpen.get("unicode")), "remaining value survives restart");
            System.out.println("PEGADOS_LOCAL_STORE_SELF_TEST=PASS");
        } finally {
            try (var paths = Files.walk(directory)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (Exception ignored) { }
                });
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
