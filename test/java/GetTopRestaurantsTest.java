import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GetTopRestaurantsTest {
    private final RestaurantProcessor processor = Part2TestData.processor();

    @Test
    void appliesBothThresholdsIgnoringCaseAndWhitespace() {
        assertEquals(Arrays.asList("alpha", "Zeta"), Part2TestData.names(
                processor.getTopRestaurants(" UPTOWN ", 4, " b ", 10)));
    }

    @Test
    void acceptsMinimumRatingAndExcludesPendingOrMissingGrades() {
        assertEquals(Arrays.asList("alpha", "Beta", "Zeta"), Part2TestData.names(
                processor.getTopRestaurants("Uptown", 0, "C", 10)));
    }

    @Test
    void acceptsMaximumRatingAndRequiresGradeA() {
        assertEquals(Arrays.asList("alpha"), Part2TestData.names(
                processor.getTopRestaurants("Uptown", 5, "A", 10)));
    }

    @Test
    void skipsRestaurantWithTextRating() {
        // alpha would match (5, grade A), but its rating is text.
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
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(processor.getTopRestaurants("Missing", 0, "A", 10).isEmpty());
    }

    @Test
    void returnsEmptyWhenNoRestaurantsMeetTheRating() {
        assertTrue(processor.getTopRestaurants("Downtown", 5, "A", 10).isEmpty());
    }

    @Test
    void rejectsRatingBelowMinimum() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", -1, "A", 1));
    }

    @Test
    void rejectsRatingAboveMaximum() {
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
    void rejectsWhitespaceGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", 4, " ", 1));
    }

    @Test
    void rejectsGradeZ() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("Uptown", 4, "Z", 1));
    }

    @Test
    void rejectsMultipleGradeLetters() {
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
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants(null, 4, "A", 1));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("", 4, "A", 1));
    }

    @Test
    void rejectsWhitespaceNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopRestaurants("   ", 4, "A", 1));
    }
}
