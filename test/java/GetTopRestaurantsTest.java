import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RestaurantProcessor.getTopRestaurants (Feature 5):
 * both thresholds, grades Z/pending/missing, the N limit, no matches,
 * and invalid rating, grade, N and neighborhood input.
 * Uses Part2TestData's mock readers instead of the real CSV files.
 */
class GetTopRestaurantsTest {
    private final RestaurantProcessor processor = Part2TestData.processor();

    @Test
    void appliesBothThresholdsAndExcludesPendingOrMissingGrades() {
        assertEquals(Arrays.asList("alpha", "Zeta"), Part2TestData.names(
                processor.getTopRestaurants(" UPTOWN ", 4, " b ", 10)));
        assertEquals(Arrays.asList("alpha", "Beta", "Zeta"), Part2TestData.names(
                processor.getTopRestaurants("Uptown", 0, "C", 10)));
        assertEquals(Arrays.asList("alpha"), Part2TestData.names(
                processor.getTopRestaurants("Uptown", 5, "A", 10)));
    }

    @Test
    void skipsRestaurantWithUnreadableRating() {
        // alpha would match (5.0, grade A), but its rating cannot be read.
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(1).rating = "Smoothies";
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        assertTrue(p.getTopRestaurants("Uptown", 5, "A", 10).isEmpty());
    }

    @Test
    void stopsAtTheRequestedLimit() {
        assertEquals(1, processor.getTopRestaurants("Uptown", 0, "C", 1).size());
    }

    @Test
    void returnsEmptyWhenNothingQualifies() {
        assertTrue(processor.getTopRestaurants("Missing", 0, "A", 10).isEmpty());
        assertTrue(processor.getTopRestaurants("Downtown", 5, "A", 10).isEmpty());
    }

    @Test
    void rejectsInvalidRatingThresholds() {
        for (double invalid : new double[] {-1, 5.1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> processor.getTopRestaurants("Uptown", invalid, "A", 1));
        }
    }

    @Test
    void rejectsInvalidGradeThresholds() {
        for (String invalid : new String[] {null, "", " ", "Z", "AB"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> processor.getTopRestaurants("Uptown", 4, invalid, 1));
        }
    }

    @Test
    void rejectsNonpositiveLimits() {
        assertThrows(IllegalArgumentException.class, () -> processor.getTopRestaurants("Uptown", 4, "A", 0));
        assertThrows(IllegalArgumentException.class, () -> processor.getTopRestaurants("Uptown", 4, "A", -1));
    }

    @Test
    void rejectsMissingNeighborhood() {
        for (String invalid : new String[] {null, "", "   "}) {
            assertThrows(IllegalArgumentException.class,
                    () -> processor.getTopRestaurants(invalid, 4, "A", 1));
        }
    }
}
