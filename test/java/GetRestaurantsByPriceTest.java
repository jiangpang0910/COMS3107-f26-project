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
    void acceptsBothPriceBoundaries() {
        assertEquals(Arrays.asList("Beta"), Part2TestData.names(processor.getRestaurantsByPrice("Uptown", 1)));
        assertEquals(5, processor.getRestaurantsByPrice("Uptown", 4).size());
    }

    @Test
    void returnsEmptyWhenNoRestaurantsQualify() {
        assertTrue(processor.getRestaurantsByPrice("Missing", 2).isEmpty());
        List<Rating> ratings = Arrays.asList(new Rating("Expensive", "10001", "Pizza", "4", "4"));
        assertTrue(Part2TestData.processor(ratings, Part2TestData.inspections())
                .getRestaurantsByPrice("Uptown", 1).isEmpty());
    }

    @Test
    void rejectsOutOfRangePriceLimits() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice("Uptown", 0));
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice("Uptown", 5));
    }

    @Test
    void rejectsMissingNeighborhood() {
        for (String invalid : new String[] {null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice(invalid, 2));
        }
    }

    @Test
    void rejectsInvalidStoredPrices() {
        for (String invalid : new String[] {null, "2.0", "2.5", "0", "5", "bad"}) {
            List<Rating> ratings = Part2TestData.ratings();
            ratings.get(0).priceLevel = invalid;
            RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
            assertThrows(IllegalStateException.class, () -> p.getRestaurantsByPrice("Uptown", 4));
        }
    }
}
