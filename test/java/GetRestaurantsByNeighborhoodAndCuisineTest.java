import org.junit.jupiter.api.Test;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;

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
    void returnsEmptyWhenCuisineDoesNotMatch() {
        assertTrue(processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", "Thai").isEmpty());
    }

    @Test
    void returnsEmptyWhenNeighborhoodDoesNotMatch() {
        assertTrue(processor.getRestaurantsByNeighborhoodAndCuisine("Missing", "Pizza").isEmpty());
    }

    @Test
    void rejectsMissingSearchTerms() {
        for (String invalid : new String[] {null, "", "   "}) {
            assertThrows(IllegalArgumentException.class,
                    () -> processor.getRestaurantsByNeighborhoodAndCuisine(invalid, "Pizza"));
            assertThrows(IllegalArgumentException.class,
                    () -> processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", invalid));
        }
    }
}
