package com.stylelens.catalog.search;

import com.stylelens.catalog.product.Product;
import com.stylelens.catalog.product.ScoredProduct;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TypeAwareRankingTest {
    private static ScoredProduct shoe(long id, String type, double score) {
        return new ScoredProduct(new Product(id, type, null, "Footwear", null, type, null, "photo.jpg"), score);
    }

    @Test
    void agreementAmongClosedShoesRejectsSandalsEvenWhenOneSandalsScoreIsHigh() {
        var hits = List.of(shoe(1, "Sports Shoes", .94), shoe(2, "Sandals", .90),
                shoe(3, "Sports Shoes", .89), shoe(4, "Casual Shoes", .88),
                shoe(5, "Flip Flops", .78));
        assertEquals(List.of(1L, 3L, 4L),
                TypeAwareRanking.rank(hits, 5, null).stream().map(h -> h.product().id()).toList());
    }

    @Test
    void aConfidentSandalsQueryCanStillFindSandals() {
        var hits = List.of(shoe(1, "Sandals", .94), shoe(2, "Flip Flops", .91),
                shoe(3, "Sports Shoes", .84), shoe(4, "Casual Shoes", .83));
        assertEquals(List.of(1L, 2L),
                TypeAwareRanking.rank(hits, 5, null).stream().map(h -> h.product().id()).toList());
    }

    @Test
    void keepsAlternativesWhenVisualEvidenceIsAmbiguous() {
        var hits = List.of(shoe(1, "Sports Shoes", .83), shoe(2, "Sandals", .83),
                shoe(3, "Casual Shoes", .82), shoe(4, "Flip Flops", .82));
        assertEquals(hits, TypeAwareRanking.rank(hits, 5, null));
    }

    @Test
    void productToProductUsesKnownFamilyAndDoesNotPadResults() {
        var hits = List.of(shoe(1, "Sandals", .98), shoe(2, "Casual Shoes", .95),
                 shoe(3, "Sports Shoes", .89));
        assertEquals(List.of(3L, 2L), TypeAwareRanking.rank(hits, 12, shoe(7, "Sports Shoes", 1).product())
                .stream().map(h -> h.product().id()).toList());
    }
    @Test
    void clearColourMovesACloseMatchAboveAnotherColourWithoutBreakingTheType() {
        var blue = new Product(1L, "Blue trainer", null, "Footwear", null, "Sports Shoes", "Blue", "blue.jpg");
        var black = new Product(2L, "Black trainer", null, "Footwear", null, "Sports Shoes", "Black", "black.jpg");
        var sandal = new Product(3L, "Black sandal", null, "Footwear", null, "Sandals", "Black", "sandal.jpg");
        var hits = List.of(new ScoredProduct(blue, .91), new ScoredProduct(black, .90), new ScoredProduct(sandal, .86));
        assertEquals(List.of(2L, 1L),
                TypeAwareRanking.rank(hits, 5, null, "black").stream().map(h -> h.product().id()).toList());
    }

    @Test
    void footwearProfileReranksCloseDressAndSportsCandidatesWithoutChangingTheirScores() {
        var hits = List.of(shoe(1, "Formal Shoes", .91), shoe(2, "Formal Shoes", .89),
                shoe(3, "Sports Shoes", .88), shoe(4, "Sports Shoes", .87), shoe(5, "Sandals", .80));
        assertEquals(hits.getFirst(), TypeAwareRanking.rank(hits, 5, null).getFirst());
        assertEquals(hits.get(2), TypeAwareRanking.rank(hits, 5, null, null, "Sports Shoes").getFirst());
    }

    @Test
    void footwearProfileCannotOverrideOpenShoesOrKnownProductSearch() {
        var hits = List.of(shoe(1, "Sandals", .94), shoe(2, "Flip Flops", .93),
                shoe(3, "Formal Shoes", .84), shoe(4, "Casual Shoes", .83));
        assertEquals(TypeAwareRanking.rank(hits, 5, null),
                TypeAwareRanking.rank(hits, 5, null, null, "Formal Shoes"));
        var known = shoe(9, "Casual Shoes", 1).product();
        assertEquals(TypeAwareRanking.rank(hits, 5, known),
                TypeAwareRanking.rank(hits, 5, known, null, "Formal Shoes"));
    }

    @Test
    void footwearProfileCannotPromoteATypeOutsideTheFirstTwentyVisualCandidates() {
        var hits = new java.util.ArrayList<ScoredProduct>();
        for (long i = 0; i < 20; i++) hits.add(shoe(i + 1, "Casual Shoes", .92 - i * .001));
        hits.add(shoe(21, "Sports Shoes", .88));
        assertEquals(TypeAwareRanking.rank(hits, 5, null),
                TypeAwareRanking.rank(hits, 5, null, null, "Sports Shoes"));
    }

    @Test
    void footwearProfileRejectsAnUninformativeOrInvalidVector() {
        var vector = new float[416];
        assertEquals(null, ShoeStyleProfile.predict(vector));
        vector[0] = Float.NaN;
        assertEquals(null, ShoeStyleProfile.predict(vector));
        assertEquals(null, ShoeStyleProfile.predict(new float[384]));
    }
}
