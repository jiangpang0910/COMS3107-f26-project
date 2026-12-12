import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GetNeighborhoodReportTest {
    @Test
    void calculatesAveragesAndCountsAcrossAllNeighborhoodZips() {
        NeighborhoodReport report = Part2TestData.processor().getNeighborhoodReport(" UPTOWN ").get();
        assertEquals(5, report.restaurantCount);
        assertEquals(3.8, report.averageRating, 0.0001);
        assertEquals(2.4, report.averagePriceLevel, 0.0001);
        assertEquals(15, report.averageInspectionScore, 0.0001);
        assertEquals(Arrays.asList("pizza"), report.mostCommonCuisines);
    }

    @Test
    void includesAllTiedMostCommonCuisines() {
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(0).cuisine = "Cafe";
        RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
        assertEquals(Arrays.asList("cafe", "pizza"),
                p.getNeighborhoodReport("Uptown").get().mostCommonCuisines);
    }

    @Test
    void leavesInspectionAverageNullWhenNoScoresAreAvailable() {
        List<Inspection> inspections = Arrays.asList(Part2TestData.inspection("alpha", "", "Z"),
                Part2TestData.inspection("Beta", null, "Z"));
        NeighborhoodReport report = Part2TestData.processor(Part2TestData.ratings(), inspections)
                .getNeighborhoodReport("Uptown").get();
        assertNull(report.averageInspectionScore);
        assertEquals(5, report.restaurantCount);
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(Part2TestData.processor().getNeighborhoodReport("Missing").isEmpty());
    }

    @Test
    void returnsEmptyForEmptyData() {
        assertTrue(Part2TestData.processor(Collections.emptyList(), Collections.emptyList())
                .getNeighborhoodReport("Uptown").isEmpty());
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> Part2TestData.processor().getNeighborhoodReport(null));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> Part2TestData.processor().getNeighborhoodReport(""));
    }

    @Test
    void rejectsWhitespaceNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> Part2TestData.processor().getNeighborhoodReport("   "));
    }

    @Test
    void countsRestaurantWithTextRatingButLeavesItOutOfAverages() {
        // Zeta's rating and price are text; the averages use alpha, Beta, Cafe and Deli.
        List<Rating> ratings = Part2TestData.ratings();
        ratings.get(0).rating = "Smoothies";
        ratings.get(0).priceLevel = "Fruit Salads";
        NeighborhoodReport report = Part2TestData.processor(ratings, Part2TestData.inspections())
                .getNeighborhoodReport("Uptown").get();
        assertEquals(5, report.restaurantCount);
        assertEquals(3.75, report.averageRating, 0.0001);
        assertEquals(2.5, report.averagePriceLevel, 0.0001);
    }
}
