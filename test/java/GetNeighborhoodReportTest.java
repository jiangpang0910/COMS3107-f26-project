import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RestaurantProcessor.getNeighborhoodReport (Feature 3):
 * the averages and counts, tied most-common cuisines, missing inspection scores,
 * empty results, blank input, and every kind of unreadable rating, price or score.
 * Uses Part2TestData's mock readers instead of the real CSV files.
 */
class GetNeighborhoodReportTest {
    @Test
    void calculatesAveragesAndCountsAcrossAllNeighborhoodZips() {
        NeighborhoodReport report = Part2TestData.processor().getNeighborhoodReport(" UPTOWN ").get();
        assertEquals(5, report.restaurantCount);
        assertEquals(3.8, report.averageRating, 0.0001);
        assertEquals(2.4, report.averagePriceLevel, 0.0001);
        assertEquals(15, report.averageInspectionScore, 0.0001);
        assertEquals(Arrays.asList("pizza"), report.mostCommonCuisines);
    }

    @Test
    void includesAllTiedMostCommonCuisines() {
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(0).cuisine = "Cafe";
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        assertEquals(Arrays.asList("Cafe", "pizza"),
                p.getNeighborhoodReport("Uptown").get().mostCommonCuisines);
    }

    @Test
    void leavesInspectionAverageNullWhenNoScoresAreAvailable() {
        List<Inspection> inspections = Arrays.asList(Part2TestData.inspection("alpha", "", "Z"),
                Part2TestData.inspection("Beta", null, "Z"));
        NeighborhoodReport report = Part2TestData.processor(Part2TestData.ratings(), inspections)
                .getNeighborhoodReport("Uptown").get();
        assertNull(report.averageInspectionScore);
        assertEquals(5, report.restaurantCount);
    }

    @Test
    void countsRestaurantsWhoseRatingCannotBeRead() {
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(0).rating = "N/A";
        NeighborhoodReport report = Part2TestData.processor(ratings, Part2TestData.inspections())
                .getNeighborhoodReport("Uptown").get();
        assertEquals(Part2TestData.processor(ratings, Part2TestData.inspections())
                .getRestaurantsInNeighborhood("Uptown").size(), report.restaurantCount);
    }

    @Test
    void returnsEmptyWhenNoRatingOrPriceCanBeRead() {
        List<Rating> ratings = Arrays.asList(new Rating("Juicy", "10001", "Juice", "N/A", "N/A"));
        assertTrue(Part2TestData.processor(ratings, Part2TestData.inspections())
                .getNeighborhoodReport("Uptown").isEmpty());
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(Part2TestData.processor().getNeighborhoodReport("Missing").isEmpty());
    }

    @Test
    void returnsEmptyForEmptyData() {
        assertTrue(Part2TestData.processor(Collections.emptyList(), Collections.emptyList())
                .getNeighborhoodReport("Uptown").isEmpty());
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> Part2TestData.processor().getNeighborhoodReport(null));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> Part2TestData.processor().getNeighborhoodReport(""));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> Part2TestData.processor().getNeighborhoodReport("   "));
    }

    /**
     * Builds the Uptown report after giving "Zeta" (rating 4, price 2) the given stored
     * rating and price level. Zeta should still be counted, but left out of the
     * rating and price averages when either one cannot be read.
     */
    private NeighborhoodReport reportWithZeta(String rating, String priceLevel) {
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(0).rating = rating;
        ratings.get(0).priceLevel = priceLevel;
        return Part2TestData.processor(ratings, Part2TestData.inspections())
                .getNeighborhoodReport("Uptown").get();
    }

    /** Uptown averages without Zeta: alpha 5/$4, Beta 5/$1, Cafe 3/$3, Deli 2/$2; all 5 counted. */
    private void assertZetaWasSkipped(NeighborhoodReport report) {
        assertEquals(5, report.restaurantCount);
        assertEquals(3.75, report.averageRating, 0.0001);
        assertEquals(2.5, report.averagePriceLevel, 0.0001);
    }

    @Test
    void skipsRestaurantWithMissingRating() {
        assertZetaWasSkipped(reportWithZeta(null, "2"));
    }

    @Test
    void skipsRestaurantWithTextRating() {
        assertZetaWasSkipped(reportWithZeta("Smoothies", "2"));
    }

    @Test
    void skipsRestaurantWithNaNRating() {
        assertZetaWasSkipped(reportWithZeta("NaN", "2"));
    }

    @Test
    void skipsRestaurantWithRatingAboveFive() {
        assertZetaWasSkipped(reportWithZeta("6", "2"));
    }

    @Test
    void skipsRestaurantWithNegativeRating() {
        assertZetaWasSkipped(reportWithZeta("-1", "2"));
    }

    @Test
    void skipsRestaurantWithTextPriceLevel() {
        assertZetaWasSkipped(reportWithZeta("4", "Fruit Salads"));
    }

    @Test
    void rejectsMalformedInspectionScores() {
        List<Inspection> inspections = Arrays.asList(Part2TestData.inspection("alpha", "bad", "A"));
        RestaurantProcessor p = Part2TestData.processor(Part2TestData.ratings(), inspections);
        assertThrows(IllegalStateException.class, () -> p.getNeighborhoodReport("Uptown"));
    }

    @Test
    void rejectsNegativeInspectionScore() {
        List<Inspection> inspections = Arrays.asList(Part2TestData.inspection("alpha", "-1", "A"));
        RestaurantProcessor p = Part2TestData.processor(Part2TestData.ratings(), inspections);
        assertThrows(IllegalStateException.class, () -> p.getNeighborhoodReport("Uptown"));
    }

    @Test
    void rejectsNaNInspectionScore() {
        List<Inspection> inspections = Arrays.asList(Part2TestData.inspection("alpha", "NaN", "A"));
        RestaurantProcessor p = Part2TestData.processor(Part2TestData.ratings(), inspections);
        assertThrows(IllegalStateException.class, () -> p.getNeighborhoodReport("Uptown"));
    }
}
