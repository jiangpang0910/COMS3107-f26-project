import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GetRestaurantsByPriceTest {
    private final RestaurantProcessor processor = Part2TestData.processor();

    @Test
    void includesThePriceLimitAndSortsHighestPriceFirst() {
        assertEquals(Arrays.asList("Cafe", "Deli", "Zeta", "Beta"),
                Part2TestData.names(processor.getRestaurantsByPrice(" UPTOWN ", 3)));
    }

    @Test
    void acceptsMinimumPriceLimit() {
        assertEquals(Arrays.asList("Beta"), Part2TestData.names(processor.getRestaurantsByPrice("Uptown", 1)));
    }

    @Test
    void acceptsMaximumPriceLimit() {
        assertEquals(5, processor.getRestaurantsByPrice("Uptown", 4).size());
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(processor.getRestaurantsByPrice("Missing", 2).isEmpty());
    }

    @Test
    void returnsEmptyWhenAllRestaurantsExceedPriceLimit() {
        List<Rating> ratings = Arrays.asList(new Rating("Expensive", "10001", "Pizza", "4", "4"));
        assertTrue(Part2TestData.processor(ratings, Part2TestData.inspections())
                .getRestaurantsByPrice("Uptown", 1).isEmpty());
    }

    @Test
    void rejectsPriceLimitBelowMinimum() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice("Uptown", 0));
    }

    @Test
    void rejectsPriceLimitAboveMaximum() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice("Uptown", 5));
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice(null, 2));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice("", 2));
    }

    @Test
    void rejectsWhitespaceNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice("   ", 2));
    }

    @Test
    void skipsRestaurantWithTextPriceLevel() {
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(0).priceLevel = "Fruit Salads";
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        assertEquals(Arrays.asList("alpha", "Cafe", "Deli", "Beta"),
                Part2TestData.names(p.getRestaurantsByPrice("Uptown", 4)));
    }
}
