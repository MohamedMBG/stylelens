package com.stylelens.catalog.search;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;

/** A conservative coat detector trained on labelled garment photos, not the uploaded query. */
final class CoatProfile {
    private static final int VISUAL_DIM = 384;
    private static final int EMBEDDING_DIM = 416;
    private static final double[] PARAMETERS = load();

    private CoatProfile() {}

    static boolean detects(float[] embedding) {
        if (embedding == null || embedding.length != EMBEDDING_DIM) return false;
        double score = PARAMETERS[0];
        for (int i = 0; i < VISUAL_DIM; i++) score += PARAMETERS[i + 2] * embedding[i];
        return Double.isFinite(score) && score >= PARAMETERS[1];
    }

    private static double[] load() {
        try (var input = Objects.requireNonNull(CoatProfile.class.getResourceAsStream("/search/dino-coat-profile.tsv"))) {
            var fields = new String(input.readAllBytes(), StandardCharsets.UTF_8).strip().split("\t");
            if (fields.length != VISUAL_DIM + 2) throw new IllegalStateException("Invalid coat profile dimensions");
            return Arrays.stream(fields).mapToDouble(Double::parseDouble).toArray();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load coat profile", e);
        }
    }
}