package com.pegados.training;

import org.junit.Test;
import static org.junit.Assert.*;

public class TestCatalogTest {
    @Test public void catalogHasStableUniqueIds() {
        assertTrue(TestCatalog.all().size() >= 7);
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (TestCatalog.Check check : TestCatalog.all()) {
            assertTrue(ids.add(check.id));
            assertNotNull(check.domain);
            assertFalse(check.domain.trim().isEmpty());
        }
    }

    @Test public void everyCheckStartsAsNotRun() {
        for (TestCatalog.Check check : TestCatalog.all()) {
            assertEquals(TestCatalog.Status.NOT_RUN, check.initialStatus);
        }
    }

    @Test public void passingRequiresEvidence() {
        assertFalse(TestCatalog.mayPass(TestCatalog.Status.PASSED, ""));
        assertFalse(TestCatalog.mayPass(TestCatalog.Status.PASSED, null));
        assertTrue(TestCatalog.mayPass(TestCatalog.Status.PASSED, "CI run #123"));
        assertTrue(TestCatalog.mayPass(TestCatalog.Status.FAILED, null));
    }
}
