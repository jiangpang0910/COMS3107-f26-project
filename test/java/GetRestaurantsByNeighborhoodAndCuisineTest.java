import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RestaurantProcessor.getRestaurantsByNeighborhoodAndCuisine (Feature 1):
 * matching both fields, case-insensitive A-to-Z sorting, no matches, and blank input.
 * Uses Part2TestData's mock readers instead of the real CSV files.
 */
class GetRestaurantsByNeighborhoodAndCuisineTest {
    private final RestaurantProcessor processor = Part2TestData.processor();

    @Test
    void filtersBothFieldsAndSortsNamesIgnoringCase() {
        assertEquals(Arrays.asList("alpha", "Beta", "Zeta"), Part2TestData.names(
                processor.getRestaurantsByNeighborhoodAndCuisine(" UPTOWN ", " PIZZA ")));
    }

    @Test
    void findsCuisineThatTheReaderSplitOnCommas() {
        List<Rating> ratings = Arrays.asList(
                new Rating("Juicy", "10001", "\"Juice", "Smoothies", "Fruit Salads\""));
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        assertEquals(Arrays.asList("Juicy"), Part2TestData.names(
                p.getRestaurantsByNeighborhoodAndCuisine("Uptown", "Juice, Smoothies, Fruit Salads")));
    }

    @Test
    void returnsEmptyWhenCuisineDoesNotMatch() {
        assertTrue(processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", "Thai").isEmpty());
    }

    @Test
    void returnsEmptyWhenNeighborhoodDoesNotMatch() {
        assertTrue(processor.getRestaurantsByNeighborhoodAndCuisine("Missing", "Pizza").isEmpty());
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByNeighborhoodAndCuisine(null, "Pizza"));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByNeighborhoodAndCuisine("", "Pizza"));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByNeighborhoodAndCuisine("   ", "Pizza"));
    }

    @Test
    void rejectsNullCuisine() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", null));
    }

    @Test
    void rejectsEmptyCuisine() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", ""));
    }

    @Test
    void rejectsBlankCuisine() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", "   "));
    }
}
