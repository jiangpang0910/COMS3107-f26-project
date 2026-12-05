package restaurant.common;

import java.util.List;

/**
 * The results of a Neighborhood Report (Part 2.1, Feature 3).
 * The Processor tier builds it and the UI tier prints it, so it lives in
 * restaurant.common. Its fields are final, so it can't change once made.
 *
 * <p><b>Feature:</b> Part 2.1, Feature 3 (Neighborhood Report).
 */
public class NeighborhoodReport {
    /** Number of restaurants in the neighborhood that were counted. */
    public final int restaurantCount;
    /** Average review rating, 0 to 5. */
    public final double averageRating;
    /** Average inspection score; null when no restaurant has an inspection score. */
    public final Double averageInspectionScore;
    /** Average price level, 1 to 4. */
    public final double averagePriceLevel;
    /** The most common cuisine(s), lowercase; more than one if they tie. Cannot be changed. */
    public final List<String> mostCommonCuisines;

    /**
     * Stores the report values; the cuisine list is copied so it can't change.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 3 (Neighborhood Report).
     *
     * @param restaurantCount        number of restaurants counted
     * @param averageRating          average review rating
     * @param averageInspectionScore average inspection score, or null if there are none
     * @param averagePriceLevel      average price level
     * @param mostCommonCuisines     the most common cuisine(s)
     * @throws NullPointerException if mostCommonCuisines or any item in it is null
     */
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
