package restaurant.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class NeighborhoodReport {
    public final int restaurantCount;
    public final double averageRating;
    // Empty when no restaurant has an inspection score.
    public final Optional<Double> averageInspectionScore;
    public final double averagePriceLevel;
    public final List<String> mostCommonCuisines;

    public NeighborhoodReport(int restaurantCount, double averageRating,
                              Optional<Double> averageInspectionScore, double averagePriceLevel,
                              List<String> mostCommonCuisines) {
        this.restaurantCount = restaurantCount;
        this.averageRating = averageRating;
        this.averageInspectionScore = averageInspectionScore;
        this.averagePriceLevel = averagePriceLevel;
        this.mostCommonCuisines = Collections.unmodifiableList(new ArrayList<>(mostCommonCuisines));
    }
}
