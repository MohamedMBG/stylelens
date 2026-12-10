package com.stylelens.catalog.search;

import com.stylelens.catalog.product.Product;
import com.stylelens.catalog.product.ScoredProduct;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Re-ranks a bounded visual shortlist using agreement between several indexed products. */
final class TypeAwareRanking {
    static final int CANDIDATES = 60;
    private static final double MIN_EVIDENCE = 0.64;
    private static final double FAMILY_MARGIN = 0.015;
    private static final double TYPE_MARGIN = 0.010;
    private static final double TYPE_BONUS = 0.10;
    private static final double COLOUR_BONUS = 0.02;
    private static final Set<String> CLOSED = Set.of("Sports Shoes", "Casual Shoes", "Formal Shoes", "Boots");
    private static final Set<String> OPEN = Set.of("Sandals", "Flip Flops");

    private TypeAwareRanking() {}

    static List<ScoredProduct> rank(List<ScoredProduct> hits, int limit, Product known) {
        return rank(hits, limit, known, null);
    }

    static List<ScoredProduct> rank(List<ScoredProduct> hits, int limit, Product known, String colourGuess) {
        return rank(hits, limit, known, colourGuess, null);
    }

    static List<ScoredProduct> rank(List<ScoredProduct> hits, int limit, Product known, String colourGuess, String shoeType) {
        String family = known == null ? consensus(hits, TypeAwareRanking::family, FAMILY_MARGIN) : family(known);
        List<ScoredProduct> eligible = family == null ? new ArrayList<>(hits)
                : new ArrayList<>(hits.stream().filter(hit -> family.equals(family(hit.product()))).toList());
        String type = known == null ? consensus(eligible, Product::articleType, TYPE_MARGIN) : known.articleType();
        if (known == null && "Footwear/closed".equals(family) && shoeType != null
                && ShoeStyleProfile.TYPES.contains(shoeType) && eligible.stream().limit(20)
                .anyMatch(hit -> shoeType.equals(hit.product().articleType()))) {
            var first = eligible.stream().max(order(type, colourGuess)).orElseThrow();
            if (ShoeStyleProfile.TYPES.contains(first.product().articleType())) type = shoeType;
        }
        if (type != null || colourGuess != null) eligible.sort(order(type, colourGuess).reversed());
        return eligible.stream().limit(limit).toList();
    }

    private static Comparator<ScoredProduct> order(String type, String colourGuess) {
        // Scores in the response remain the original visual cosine similarity.
        return Comparator.comparingDouble(h ->
                h.score() + (type != null && type.equals(h.product().articleType()) ? TYPE_BONUS : 0.0)
                        + (colourGuess != null && colourGuess.equals(ColourFamilies.ofLabel(h.product().baseColour()))
                        ? COLOUR_BONUS : 0.0));
    }

    private static String family(Product product) {
        if (!"Footwear".equals(product.masterCategory())) return product.masterCategory();
        if (CLOSED.contains(product.articleType())) return "Footwear/closed";
        if (OPEN.contains(product.articleType())) return "Footwear/open";
        return "Footwear/other";
    }

    private static String consensus(List<ScoredProduct> hits, Function<Product, String> key, double margin) {
        Map<String, List<Double>> evidence = new HashMap<>();
        for (ScoredProduct hit : hits) {
            List<Double> scores = evidence.computeIfAbsent(key.apply(hit.product()), ignored -> new ArrayList<>(3));
            if (scores.size() < 3) scores.add(hit.score());
        }
        var ranked = evidence.entrySet().stream()
                .filter(entry -> entry.getValue().size() >= 2)
                .map(entry -> Map.entry(entry.getKey(), strength(entry.getValue())))
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .toList();
        if (ranked.isEmpty() || ranked.getFirst().getValue() < MIN_EVIDENCE) return null;
        if (ranked.size() > 1 && ranked.getFirst().getValue() - ranked.get(1).getValue() < margin) return null;
        return ranked.getFirst().getKey();
    }

    private static double strength(List<Double> samples) {
        return .55 * samples.getFirst() + .30 * samples.get(1) + .15 * samples.getLast();
    }
}
