package com.stylelens.catalog.search;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class CoatProfileTest {
    @Test
    void abstainsForWrongDimensionsAndUninformativeVectors() {
        assertFalse(CoatProfile.detects(null));
        assertFalse(CoatProfile.detects(new float[384]));
        var embedding = new float[416];
        assertFalse(CoatProfile.detects(embedding));
        embedding[0] = Float.NaN;
        assertFalse(CoatProfile.detects(embedding));
    }
}