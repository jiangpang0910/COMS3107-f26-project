import org.junit.jupiter.api.Test;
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
