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
        assertEquals(15, report.averageInspectionScore.get(), 0.0001);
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
    void leavesInspectionAverageEmptyWhenNoScoresAreAvailable() {
        List<Inspection> inspections = Arrays.asList(Part2TestData.inspection("alpha", "", "Z"),
                Part2TestData.inspection("Beta", null, "Z"));
        NeighborhoodReport report = Part2TestData.processor(Part2TestData.ratings(), inspections)
                .getNeighborhoodReport("Uptown").get();
        assertFalse(report.averageInspectionScore.isPresent());
        assertEquals(5, report.restaurantCount);
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertFalse(Part2TestData.processor().getNeighborhoodReport("Missing").isPresent());
    }

    @Test
    void returnsEmptyForEmptyData() {
        assertFalse(Part2TestData.processor(Collections.emptyList(), Collections.emptyList())
                .getNeighborhoodReport("Uptown").isPresent());
    }

    @Test
    void rejectsMissingNeighborhood() {
        RestaurantProcessor p = Part2TestData.processor();
        for (String invalid : new String[] {null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () -> p.getNeighborhoodReport(invalid));
        }
    }

    @Test
    void rejectsMissingOrOutOfRangeStoredRatings() {
        for (String invalid : new String[] {null, "NaN", "Infinity", "-1", "6"}) {
            List<Rating> ratings = Part2TestData.ratings();
            ratings.get(0).rating = invalid;
            RestaurantProcessor p = Part2TestData.processor(ratings, Part2TestData.inspections());
            assertThrows(IllegalStateException.class, () -> p.getNeighborhoodReport("Uptown"));
        }
    }

    @Test
    void rejectsMalformedInspectionScores() {
        List<Inspection> inspections = Arrays.asList(Part2TestData.inspection("alpha", "bad", "A"));
        RestaurantProcessor p = Part2TestData.processor(Part2TestData.ratings(), inspections);
        assertThrows(IllegalStateException.class, () -> p.getNeighborhoodReport("Uptown"));
    }
}
