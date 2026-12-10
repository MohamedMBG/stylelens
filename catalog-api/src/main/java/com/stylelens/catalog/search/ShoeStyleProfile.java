package com.stylelens.catalog.search;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Lightweight ridge head over the visual part of the expanded catalogue's DINOv2 embeddings. */
final class ShoeStyleProfile {
    static final Set<String> TYPES = Set.of("Casual Shoes", "Formal Shoes", "Sports Shoes");
    private static final int VISUAL_DIM = 384;
    private static final int EMBEDDING_DIM = 416;
    private static final double MIN_SCORE = .45;
    private static final double MIN_MARGIN = .18;
    private static final List<Weights> MODEL = load();

    private ShoeStyleProfile() {}

    static String predict(float[] embedding) {
        if (embedding == null || embedding.length != EMBEDDING_DIM) return null;
        double best = Double.NEGATIVE_INFINITY, second = best;
        String predicted = null;
        for (Weights head : MODEL) {
            double score = head.bias();
            for (int i = 0; i < VISUAL_DIM; i++) score += head.coefficients()[i] * embedding[i];
            if (!Double.isFinite(score)) return null;
            if (score > best) {
                second = best;
                best = score;
                predicted = head.label();
            } else if (score > second) {
                second = score;
            }
        }
        return best >= MIN_SCORE && best - second >= MIN_MARGIN ? predicted : null;
    }

    private static List<Weights> load() {
        try (var in = Objects.requireNonNull(ShoeStyleProfile.class.getResourceAsStream("/search/dino-shoe-style.tsv"));
             var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            var heads = reader.lines().map(Weights::parse).toList();
            if (heads.size() != TYPES.size() || !TYPES.stream().allMatch(t -> heads.stream().anyMatch(h -> h.label().equals(t)))) {
                throw new IllegalStateException("Invalid DINOv2 footwear profile labels");
            }
            return heads;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load DINOv2 footwear profile", e);
        }
    }

    private record Weights(String label, double bias, double[] coefficients) {
        static Weights parse(String line) {
            var fields = line.split("\t");
            if (fields.length != VISUAL_DIM + 2) throw new IllegalStateException("Unexpected footwear profile dimensions");
            double[] coefficients = new double[VISUAL_DIM];
            for (int i = 0; i < VISUAL_DIM; i++) coefficients[i] = Double.parseDouble(fields[i + 2]);
            return new Weights(fields[0], Double.parseDouble(fields[1]), coefficients);
        }
    }
}
