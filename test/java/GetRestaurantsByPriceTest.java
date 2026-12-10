import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RestaurantProcessor.getRestaurantsByPrice (Feature 4):
 * the price limit and sort order, the 1 and 4 boundaries, no matches,
 * out-of-range limits, blank input, and every kind of unreadable price level.
 * Uses Part2TestData's mock readers instead of the real CSV files.
 */
class GetRestaurantsByPriceTest {
    private final RestaurantProcessor processor = Part2TestData.processor();

    @Test
    void includesThePriceLimitAndSortsHighestPriceFirst() {
        assertEquals(Arrays.asList("Cafe", "Deli", "Zeta", "Beta"),
                Part2TestData.names(processor.getRestaurantsByPrice(" UPTOWN ", 3)));
    }

    @Test
    void acceptsLowestPriceLimit() {
        assertEquals(Arrays.asList("Beta"), Part2TestData.names(processor.getRestaurantsByPrice("Uptown", 1)));
    }

    @Test
    void acceptsHighestPriceLimit() {
        assertEquals(5, processor.getRestaurantsByPrice("Uptown", 4).size());
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(processor.getRestaurantsByPrice("Missing", 2).isEmpty());
    }

    @Test
    void returnsEmptyWhenEveryRestaurantCostsMore() {
        List<Rating> ratings = Arrays.asList(new Rating("Expensive", "10001", "Pizza", "4", "4"));
        assertTrue(Part2TestData.processor(ratings, Part2TestData.inspections())
                .getRestaurantsByPrice("Uptown", 1).isEmpty());
    }

    @Test
    void rejectsPriceLimitBelowOne() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice("Uptown", 0));
    }

    @Test
    void rejectsPriceLimitAboveFour() {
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
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getRestaurantsByPrice("   ", 2));
    }

    /** Uptown at price level 4 after giving "Zeta" the given stored price level. */
    private List<String> namesWithZetaPrice(String priceLevel) {
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(0).priceLevel = priceLevel;
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        return Part2TestData.names(p.getRestaurantsByPrice("Uptown", 4));
    }

    @Test
    void skipsRestaurantWithMissingPriceLevel() {
        assertEquals(Arrays.asList("alpha", "Cafe", "Deli", "Beta"), namesWithZetaPrice(null));
    }

    @Test
    void skipsRestaurantWithTextPriceLevel() {
        assertEquals(Arrays.asList("alpha", "Cafe", "Deli", "Beta"), namesWithZetaPrice("Fruit Salads"));
    }

    @Test
    void skipsRestaurantWithDecimalPriceLevel() {
        assertEquals(Arrays.asList("alpha", "Cafe", "Deli", "Beta"), namesWithZetaPrice("2.5"));
    }

    @Test
    void skipsRestaurantWithPriceLevelBelowOne() {
        assertEquals(Arrays.asList("alpha", "Cafe", "Deli", "Beta"), namesWithZetaPrice("0"));
    }

    @Test
    void skipsRestaurantWithPriceLevelAboveFour() {
        assertEquals(Arrays.asList("alpha", "Cafe", "Deli", "Beta"), namesWithZetaPrice("5"));
    }
}
