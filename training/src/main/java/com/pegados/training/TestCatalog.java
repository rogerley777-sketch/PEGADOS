package com.pegados.training;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Versioned inventory of technology checks. Entries remain NOT_RUN until a
 * runner records evidence; the catalog itself never implies a passing test.
 */
public final class TestCatalog {
    public enum Status { NOT_RUN, PASSED, PASSED_WITH_NOTES, FAILED, NOT_TESTED }

    public static final class Check {
        public final String id;
        public final String domain;
        public final String title;
        public final String target;
        public final Status initialStatus;

        Check(String id, String domain, String title, String target) {
            this.id = id;
            this.domain = domain;
            this.title = title;
            this.target = target;
            this.initialStatus = Status.NOT_RUN;
        }
    }

    private static final List<Check> CHECKS = Collections.unmodifiableList(Arrays.asList(
        new Check("CORE-001", "SYSTEM CORE", "Estructura de módulos y contratos", "Repositorio aislado"),
        new Check("CORE-002", "SYSTEM CORE", "Identidad de paquetes y versiones", "Artefactos de compilación"),
        new Check("INFRA-001", "INFRAESTRUCTURA", "Configuración de CI y publicación", "GitHub Actions"),
        new Check("SEC-001", "SEGURIDAD", "Permisos de manifiesto y exportación", "Manifiestos Android"),
        new Check("APP-001", "PEGADOS APP", "Compilación del cliente principal", "Módulo app"),
        new Check("DEVICE-001", "DISPOSITIVOS", "Compatibilidad mínima Android", "Configuración Gradle"),
        new Check("REL-001", "VERSIONES", "Validación de artefacto debug", "APK de pruebas")
    ));

    private TestCatalog() { }

    public static List<Check> all() { return CHECKS; }

    /** A result cannot be marked passed without a non-empty evidence reference. */
    public static boolean mayPass(Status status, String evidence) {
        if (status != Status.PASSED && status != Status.PASSED_WITH_NOTES) return true;
        return evidence != null && !evidence.trim().isEmpty();
    }
}
