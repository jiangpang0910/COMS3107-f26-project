import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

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
