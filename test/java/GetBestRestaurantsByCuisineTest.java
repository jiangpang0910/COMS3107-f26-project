import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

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
    void rejectsWhitespaceNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getBestRestaurantsByCuisine("   "));
    }

    @Test
    void skipsRestaurantWithTextRating() {
        // alpha (5) would tie with Beta for best pizza, but its rating is text.
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(1).rating = "Smoothies";
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        assertEquals(Arrays.asList("Beta"), Part2TestData.names(
                p.getBestRestaurantsByCuisine("Uptown").get("pizza")));
    }
}
