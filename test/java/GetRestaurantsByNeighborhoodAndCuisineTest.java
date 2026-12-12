import org.junit.jupiter.api.Test;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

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
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine(null, "Pizza"));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("", "Pizza"));
    }

    @Test
    void rejectsWhitespaceNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("   ", "Pizza"));
    }

    @Test
    void rejectsNullCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", null));
    }

    @Test
    void rejectsEmptyCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", ""));
    }

    @Test
    void rejectsWhitespaceCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("Uptown", "   "));
    }
}
