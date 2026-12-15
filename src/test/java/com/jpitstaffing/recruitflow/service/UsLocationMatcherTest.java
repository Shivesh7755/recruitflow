package com.jpitstaffing.recruitflow.service;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsLocationMatcherTest {

    private final UsLocationMatcher matcher = new UsLocationMatcher();

    @Test
    void recognisesCityStateCodes() {
        assertTrue(matcher.isUsLocation("Dallas, TX"));
        assertTrue(matcher.isUsLocation("Charlotte, NC"));
        assertTrue(matcher.isUsLocation("Frisco TX 75034"));
        assertTrue(matcher.isUsLocation("NJ/NY Hybrid"));
    }

    @Test
    void recognisesStateNamesAndCountryWords() {
        assertTrue(matcher.isUsLocation("Austin, Texas"));
        assertTrue(matcher.isUsLocation("Remote (USA)"));
        assertTrue(matcher.isUsLocation("United States"));
        assertTrue(matcher.isUsLocation("Remote - US"));
        assertTrue(matcher.isUsLocation("New York"));
    }

    @Test
    void ambiguousCodesNeedACommaBeforeThem() {
        assertTrue(matcher.isUsLocation("Boise, ID"));
        assertTrue(matcher.isUsLocation("Portland, OR"));
        assertFalse(matcher.isUsLocation("REMOTE OR HYBRID"));
        assertFalse(matcher.isUsLocation("ONSITE IN OFFICE"));
    }

    @Test
    void rejectsNonUsAndEmptyLocations() {
        assertFalse(matcher.isUsLocation("London, United Kingdom"));
        assertFalse(matcher.isUsLocation("Hyderabad, India"));
        assertFalse(matcher.isUsLocation("Toronto, Canada"));
        assertFalse(matcher.isUsLocation("Remote"));
        assertFalse(matcher.isUsLocation("   "));
        assertFalse(matcher.isUsLocation(null));
    }

    @Test
    void aliasesLinkStateNamesAndCodes() {
        assertEquals(Set.of("texas", "tx"), matcher.aliasesFor("Texas"));
        assertEquals(Set.of("tx", "texas"), matcher.aliasesFor("TX"));
        assertEquals(Set.of("dallas"), matcher.aliasesFor("Dallas"));
    }
}
