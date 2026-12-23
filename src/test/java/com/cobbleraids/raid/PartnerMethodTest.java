package com.cobbleraids.raid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A partner mod that is not there is silent, an older one is named once. */
class PartnerMethodTest {
    /** Stands in for the partner's class. */
    public static final class Partner {
        public static int known(int n) { return n; }
    }

    private final List<String> log = new ArrayList<>();
    private final String type = Partner.class.getName();

    @Test
    void aMissingModSaysNothing() {
        assertNull(PartnerMethod.find(log::add, "SomeMod", "com.example.not.There", "known"));
        assertTrue(log.isEmpty());
    }

    @Test
    void aMissingMethodIsLoggedOnceWithTheModAndTheMethod() {
        for (int i = 0; i < 3; i++) assertNull(PartnerMethod.find(log::add, "SomeMod", type, "newer"));
        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("SomeMod") && log.get(0).contains("Partner.newer"), log.get(0));
        assertNull(PartnerMethod.find(log::add, "SomeMod", type, "known", String.class));
        assertEquals(2, log.size(), "other parameters are another method");
    }

    @Test
    void aMethodThatIsThereIsFoundQuietly() {
        assertNotNull(PartnerMethod.find(log::add, "SomeMod", type, "known", int.class));
        assertTrue(log.isEmpty());
    }
}
