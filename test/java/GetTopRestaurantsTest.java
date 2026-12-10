import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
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
    void appliesBothThresholdsIgnoringCaseAndSpaces() {
        assertEquals(Arrays.asList("alpha", "Zeta"), Part2TestData.names(
                processor.getTopRestaurants(" UPTOWN ", 4, " b ", 10)));
    }

    @Test
    void gradeCIncludesAllGradesButExcludesZAndMissingGrades() {
        assertEquals(Arrays.asList("alpha", "Beta", "Zeta"), Part2TestData.names(
                processor.getTopRestaurants("Uptown", 0, "C", 10)));
    }

    @Test
    void gradeAWithTopRatingKeepsOnlyGradeA() {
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
    void usesTheInspectionFromTheSameZipForAChain() {
        // "Chain" has a grade A location in 10003 (listed first) and a grade C one in 10002 (Uptown).
        List<Rating> ratings = Arrays.asList(new Rating("Chain", "10002", "Pizza", "5", "1"));
        List<Inspection> inspections = Arrays.asList(
                Part2TestData.inspection("Chain", "10003", "8", "A"),
                Part2TestData.inspection("Chain", "10002", "30", "C"));
        RestaurantProcessor p = Part2TestData.processor(ratings, inspections);
        assertTrue(p.getTopRestaurants("Uptown", 0, "A", 10).isEmpty());
    }

    @Test
    void stopsAtTheRequestedLimit() {
        assertEquals(1, processor.getTopRestaurants("Uptown", 0, "C", 1).size());
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(processor.getTopRestaurants("Missing", 0, "A", 10).isEmpty());
    }

    @Test
    void returnsEmptyWhenNoRestaurantMeetsBothThresholds() {
        assertTrue(processor.getTopRestaurants("Downtown", 5, "A", 10).isEmpty());
    }

    @Test
    void rejectsNegativeRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", -1, "A", 1));
    }

    @Test
    void rejectsAboveFiveRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", 5.1, "A", 1));
    }

    @Test
    void rejectsNaNRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", Double.NaN, "A", 1));
    }

    @Test
    void rejectsInfiniteRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", Double.POSITIVE_INFINITY, "A", 1));
    }

    @Test
    void rejectsNullGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", 4, null, 1));
    }

    @Test
    void rejectsEmptyGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", 4, "", 1));
    }

    @Test
    void rejectsBlankGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", 4, " ", 1));
    }

    @Test
    void rejectsZGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", 4, "Z", 1));
    }

    @Test
    void rejectsTwoLetterGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", 4, "AB", 1));
    }

    @Test
    void rejectsZeroLimit() {
        assertThrows(IllegalArgumentException.class, () -> processor.getTopRestaurants("Uptown", 4, "A", 0));
    }

    @Test
    void rejectsNegativeLimit() {
        assertThrows(IllegalArgumentException.class, () -> processor.getTopRestaurants("Uptown", 4, "A", -1));
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getTopRestaurants(null, 4, "A", 1));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getTopRestaurants("", 4, "A", 1));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getTopRestaurants("   ", 4, "A", 1));
    }
}
