package restaurant.common;

import java.util.List;

public class NeighborhoodReport {
    public final int restaurantCount;
    public final double averageRating;
    // Null when no restaurant has an inspection score.
    public final Double averageInspectionScore;
    public final double averagePriceLevel;
    public final List<String> mostCommonCuisines;

    public NeighborhoodReport(int restaurantCount, double averageRating,
                              Double averageInspectionScore, double averagePriceLevel,
                              List<String> mostCommonCuisines) {
        this.restaurantCount = restaurantCount;
        this.averageRating = averageRating;
        this.averageInspectionScore = averageInspectionScore;
        this.averagePriceLevel = averagePriceLevel;
        this.mostCommonCuisines = List.copyOf(mostCommonCuisines);
    }
}
