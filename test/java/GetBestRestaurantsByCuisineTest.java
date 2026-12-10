import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RestaurantProcessor.getBestRestaurantsByCuisine (Feature 2):
 * ties for the top rating, replacing an earlier best, an unknown neighborhood,
 * blank input, and skipping unreadable ratings.
 * Uses Part2TestData's mock readers instead of the real CSV files.
 */
class GetBestRestaurantsByCuisineTest {
    private final RestaurantProcessor processor = Part2TestData.processor();

    @Test
    void returnsEveryCuisineAndIncludesRatingTies() {
        Map<String, List<RestaurantSummary>> result = processor.getBestRestaurantsByCuisine(" UPTOWN ");
        assertEquals(3, result.size());
        assertEquals(Arrays.asList("alpha", "Beta"), Part2TestData.names(result.get("pizza")));
        assertEquals("Cafe", result.get("cafe").get(0).restaurant);
        assertEquals("Deli", result.get("deli").get(0).restaurant);
    }

    @Test
    void replacesAnEarlierWinnerWhenAHigherRatingAppears() {
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(0).rating = "5";
        ratings.get(1).rating = "3";
        ratings.get(2).rating = "4";
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        assertEquals(Arrays.asList("Zeta"), Part2TestData.names(
                p.getBestRestaurantsByCuisine("Uptown").get("pizza")));
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(processor.getBestRestaurantsByCuisine("Missing").isEmpty());
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getBestRestaurantsByCuisine(null));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getBestRestaurantsByCuisine(""));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getBestRestaurantsByCuisine("   "));
    }

    @Test
    void skipsRestaurantWithUnreadableRating() {
        // alpha (5.0) would tie with Beta for best pizza, but its rating cannot be read.
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(1).rating = "Smoothies";
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        assertEquals(Arrays.asList("Beta"), Part2TestData.names(
                p.getBestRestaurantsByCuisine("Uptown").get("pizza")));
    }
}
