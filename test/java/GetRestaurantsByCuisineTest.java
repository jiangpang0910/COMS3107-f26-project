import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GetRestaurantsByCuisineTest {
    private final RestaurantProcessor processor = Part2TestData.processor();

    @Test
    void groupsAndSortsNeighborhoodsAndRestaurantsIgnoringCase() {
        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine(" PIZZA ");
        assertEquals(Arrays.asList("downtown", "uptown"), new ArrayList<>(result.keySet()));
        assertEquals(Arrays.asList("Other"), Part2TestData.names(result.get("downtown")));
        assertEquals(Arrays.asList("alpha", "Beta", "Zeta"), Part2TestData.names(result.get("uptown")));
    }

    @Test
    void findsCuisineThatTheReaderSplitOnCommas() {
        Map<String, List<RestaurantSummary>> result = withSplitCuisine()
                .getRestaurantsByCuisine("juice, smoothies, fruit salads");
        assertEquals("Juice, Smoothies, Fruit Salads", result.get("uptown").get(0).cuisine);
    }

    @Test
    void showsNAForRatingAndPriceOfASplitCuisine() {
        RestaurantSummary juicy = withSplitCuisine()
                .getRestaurantsByCuisine("Juice, Smoothies, Fruit Salads").get("uptown").get(0);
        assertEquals(Arrays.asList("N/A", "N/A"), Arrays.asList(juicy.rating, juicy.priceLevel));
    }

    // A processor whose only rating is a row RatingReader split at the commas in its cuisine.
    private static RestaurantProcessor withSplitCuisine() {
        List<Rating> ratings = Arrays.asList(
                new Rating("Juicy", "10001", "\"Juice", "Smoothies", "Fruit Salads\""));
        return Part2TestData.processor(ratings, Part2TestData.inspections());
    }

    @Test
    void returnsEmptyForUnknownCuisine() {
        assertTrue(processor.getRestaurantsByCuisine("Thai").isEmpty());
    }

    @Test
    void rejectsNullCuisine() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByCuisine(null));
    }

    @Test
    void rejectsEmptyCuisine() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByCuisine(""));
    }

    @Test
    void rejectsWhitespaceCuisine() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByCuisine("   "));
    }
}
