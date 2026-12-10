package restaurant.processor;

import java.util.*;
import restaurant.common.*;
import restaurant.data.*;

public class RestaurantProcessor {

    // Valid ranges for price level ($ to $$$$) and review rating (0 to 5 stars),
    // kept in one place so every check uses the same limits.
    private static final int MIN_PRICE_LEVEL = 1;
    private static final int MAX_PRICE_LEVEL = 4;
    private static final double MIN_RATING = 0;
    private static final double MAX_RATING = 5;

    protected final List<Rating> ratings;
    protected final List<Inspection> inspections;
    protected final List<ZipCode> zipCodes;

    public RestaurantProcessor(RatingReader ratingReader,
                               InspectionReader inspectionReader,
                               ZipCodeReader zipCodeReader) {
        Objects.requireNonNull(ratingReader, "ratingReader must not be null");
        Objects.requireNonNull(inspectionReader, "inspectionReader must not be null");
        Objects.requireNonNull(zipCodeReader, "zipCodeReader must not be null");

        // Load each file once; unmodifiable so callers can't change our data.
        this.ratings = Collections.unmodifiableList(rejoinSplitCuisines(ratingReader.readRatings()));
        this.inspections = Collections.unmodifiableList(inspectionReader.readInspections());
        this.zipCodes = Collections.unmodifiableList(zipCodeReader.readZipCodes());
    }

    /**
     * RatingReader splits every line on commas, so the quoted cuisine
     * "Juice, Smoothies, Fruit Salads" arrives in three pieces: cuisine "\"Juice",
     * rating "Smoothies" and price level "Fruit Salads\"". This puts the cuisine
     * back together so it can be searched. The real rating and price level are
     * lost in the reader, so they become "N/A" (Features 2 to 5 already skip those).
     *
     * <p><b>Feature:</b> Part 1 option 3 and Part 2.1 Features 1 to 6 (every restaurant list).
     *
     * @param read the ratings as the reader returned them
     * @return the same ratings, with split cuisines joined back together
     */
    private static List<Rating> rejoinSplitCuisines(List<Rating> read) {
        List<Rating> fixed = new ArrayList<>();
        for (Rating r : read) {
            if (r.cuisine != null && r.cuisine.startsWith("\"")
                    && r.priceLevel != null && r.priceLevel.endsWith("\"")) {
                String cuisine = r.cuisine + ", " + r.rating + ", " + r.priceLevel;
                fixed.add(new Rating(r.restaurant, r.zip,
                        cuisine.substring(1, cuisine.length() - 1), "N/A", "N/A"));
            } else {
                fixed.add(r);
            }
        }
        return fixed;
    }

    public Optional<Inspection> getInspectionForRestaurant(String dba) {
        requireNonBlank(dba, "Restaurant name");
        for (Inspection inspection : inspections) {
            if (sameText(inspection.restaurant, dba)) {
                return Optional.of(inspection);
            }
        }
        return Optional.empty();
    }


    public List<RestaurantSummary> getRestaurantsInNeighborhood(String neighborhood) {
        // Throws IllegalArgumentException if the name is null or blank.
        requireNonBlank(neighborhood, "Neighborhood");

        Set<String> zipsInNeighborhood = new HashSet<>();
        for (ZipCode z : zipCodes) {
            if (sameText(z.neighborhood, neighborhood)) {
                zipsInNeighborhood.add(z.zip.trim());
            }
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (Rating r : ratings) {
            if (r.zip != null && zipsInNeighborhood.contains(r.zip.trim())) {
                results.add(buildSummary(r));
            }
        }

        results.sort((a, b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        return results;
    }

    /**
     * Finds every restaurant in a neighborhood that serves a given cuisine.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 1 (Search by Neighborhood and Cuisine).
     *
     * @param neighborhood the neighborhood to search; case is ignored
     * @param cuisine      the cuisine type to match; case is ignored
     * @return the matching restaurants, sorted A to Z by name (case ignored);
     *         an empty list if none match
     * @throws IllegalArgumentException if neighborhood or cuisine is null or blank
     */
    public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(
            String neighborhood, String cuisine) {
        requireNonBlank(cuisine, "Cuisine");
        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            if (sameText(restaurant.cuisine, cuisine)) {
                results.add(restaurant);
            }
        }
        return results;
    }

    /**
     * For each cuisine in a neighborhood, finds the highest-rated restaurant(s).
     * Restaurants whose rating or price level cannot be read are left out.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 2 (Best Restaurants by Cuisine in Neighborhood).
     *
     * @param neighborhood the neighborhood to search; case is ignored
     * @return a map from cuisine (spelled as in the data, sorted A to Z ignoring
     *         case; lookups ignore case) to the restaurants
     *         that share the top review rating for that cuisine; ties are all
     *         included; an empty map if the neighborhood has no restaurants
     * @throws IllegalArgumentException if neighborhood is null or blank
     */
    public Map<String, List<RestaurantSummary>> getBestRestaurantsByCuisine(String neighborhood) {
        Map<String, List<RestaurantSummary>> results = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, Double> bestRatings = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (RestaurantSummary restaurant : getReadableRestaurantsInNeighborhood(neighborhood)) {
            String cuisine = restaurant.cuisine.trim();
            double rating = parseRating(restaurant.rating);
            if (!bestRatings.containsKey(cuisine) || rating > bestRatings.get(cuisine)) {
                bestRatings.put(cuisine, rating);
                results.put(cuisine, new ArrayList<>());
            }
            if (rating == bestRatings.get(cuisine)) {
                results.get(cuisine).add(restaurant);
            }
        }
        return results;
    }

    /**
     * Builds a summary report (counts and averages) for one neighborhood.
     * Every restaurant is counted (the same list as option 3), but one whose
     * rating or price level cannot be read is left out of those two averages.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 3 (Neighborhood Report).
     *
     * @param neighborhood the neighborhood to report on; case is ignored
     * @return the report: number of restaurants, average review rating, average
     *         inspection score (null if no restaurant has a score), average price
     *         level, and every most-common cuisine; an empty Optional if the
     *         neighborhood has no restaurant with a readable rating and price level
     * @throws IllegalArgumentException if neighborhood is null or blank
     * @throws IllegalStateException    if a stored inspection score is not a
     *                                  real, non-negative number
     */
    public Optional<NeighborhoodReport> getNeighborhoodReport(String neighborhood) {
        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);

        double ratingTotal = 0;
        double priceTotal = 0;
        int readableCount = 0;
        double scoreTotal = 0;
        int scoreCount = 0;
        Map<String, Integer> cuisineCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        int highestCount = 0;
        for (RestaurantSummary restaurant : restaurants) {
            if (hasReadableRatingAndPrice(restaurant)) {
                ratingTotal += parseRating(restaurant.rating);
                priceTotal += parsePriceLevel(restaurant.priceLevel);
                readableCount++;
            }
            String score = restaurant.inspectionScore;
            if (score != null && !score.isBlank() && !sameText(score, "N/A")) {
                scoreTotal += parseInspectionScore(score);
                scoreCount++;
            }
            String cuisine = restaurant.cuisine.trim();
            int count = cuisineCounts.getOrDefault(cuisine, 0) + 1;
            cuisineCounts.put(cuisine, count);
            highestCount = Math.max(highestCount, count);
        }

        if (readableCount == 0) {
            return Optional.empty();
        }

        List<String> mostCommonCuisines = new ArrayList<>();
        for (String cuisine : cuisineCounts.keySet()) {
            if (cuisineCounts.get(cuisine) == highestCount) {
                mostCommonCuisines.add(cuisine);
            }
        }
        Double averageScore = null;
        if (scoreCount > 0) {
            averageScore = scoreTotal / scoreCount;
        }
        return Optional.of(new NeighborhoodReport(restaurants.size(),
                ratingTotal / readableCount, averageScore,
                priceTotal / readableCount, mostCommonCuisines));
    }

    /**
     * Lists the restaurants in a neighborhood that cost at most maxPrice.
     * Restaurants whose rating or price level cannot be read are left out.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 4 (Restaurants by Price Level).
     *
     * @param neighborhood the neighborhood to search; case is ignored
     * @param maxPrice     the highest price level to include, 1 to 4
     * @return the matching restaurants, highest price level first;
     *         an empty list if none qualify
     * @throws IllegalArgumentException if neighborhood is null or blank,
     *                                  or maxPrice is outside 1 to 4
     */
    public List<RestaurantSummary> getRestaurantsByPrice(String neighborhood, int maxPrice) {
        if (maxPrice < MIN_PRICE_LEVEL || maxPrice > MAX_PRICE_LEVEL) {
            throw new IllegalArgumentException("Price level must be between 1 and 4.");
        }
        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getReadableRestaurantsInNeighborhood(neighborhood)) {
            if (parsePriceLevel(restaurant.priceLevel) <= maxPrice) {
                results.add(restaurant);
            }
        }
        results.sort((first, second) -> {
            int firstPrice = parsePriceLevel(first.priceLevel);
            int secondPrice = parsePriceLevel(second.priceLevel);
            return Integer.compare(secondPrice, firstPrice);
        });
        return results;
    }

    /**
     * Returns up to N restaurants in a neighborhood that meet a minimum
     * review rating AND a minimum inspection grade.
     * Grade order is A &gt; B &gt; C; restaurants graded Z, pending or with no
     * grade never qualify. Restaurants whose rating or price level cannot be
     * read are left out.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @param neighborhood the neighborhood to search; case is ignored
     * @param minRating    the lowest review rating to include, 0 to 5
     * @param minGrade     the lowest inspection grade to include: "A", "B" or "C"
     *                     (case ignored)
     * @param limit        the most restaurants to return; must be positive
     * @return at most limit qualifying restaurants, in neighborhood-list order;
     *         an empty list if none qualify
     * @throws IllegalArgumentException if neighborhood is null or blank,
     *                                  minRating is NaN or outside 0 to 5,
     *                                  minGrade is not A, B or C,
     *                                  or limit is 0 or negative
     */
    public List<RestaurantSummary> getTopRestaurants(
            String neighborhood, double minRating, String minGrade, int limit) {
        if (Double.isNaN(minRating) || minRating < MIN_RATING || minRating > MAX_RATING) {
            throw new IllegalArgumentException("Review rating must be between 0 and 5.");
        }
        int requiredGrade = gradeRank(minGrade);
        if (requiredGrade == -1) {
            throw new IllegalArgumentException("Inspection grade must be A, B, or C.");
        }
        if (limit <= 0) {
            throw new IllegalArgumentException("Number of restaurants must be positive.");
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getReadableRestaurantsInNeighborhood(neighborhood)) {
            int grade = gradeRank(restaurant.inspectionGrade);
            if (grade >= requiredGrade &&
                    parseRating(restaurant.rating) >= minRating) {
                results.add(restaurant);
                if (results.size() == limit) {
                    break;
                }
            }
        }
        return results;
    }

    /**
     * Finds every restaurant with a given cuisine, grouped by neighborhood.
     * A restaurant whose zip code is not in nyc-zip-codes.csv is left out.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 6 (Restaurants by Cuisine).
     *
     * @param cuisine the cuisine type to match; case is ignored
     * @return a map from neighborhood (spelled as in nyc-zip-codes.csv, sorted
     *         A to Z ignoring case; lookups ignore case) to its
     *         restaurants, sorted A to Z by name (case ignored);
     *         an empty map if no restaurant has that cuisine
     * @throws IllegalArgumentException if cuisine is null or blank
     */
    public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String cuisine) {
        requireNonBlank(cuisine, "Cuisine");
        Map<String, List<RestaurantSummary>> results = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Rating rating : ratings) {
            if (!sameText(rating.cuisine, cuisine)) {
                continue;
            }
            for (ZipCode zipCode : zipCodes) {
                if (sameText(zipCode.zip, rating.zip)) {
                    String neighborhood = zipCode.neighborhood.trim();
                    if (!results.containsKey(neighborhood)) {
                        results.put(neighborhood, new ArrayList<>());
                    }
                    results.get(neighborhood).add(buildSummary(rating));
                    break;
                }
            }
        }
        for (List<RestaurantSummary> restaurants : results.values()) {
            restaurants.sort((a, b) -> a.restaurant.toLowerCase().compareTo(b.restaurant.toLowerCase()));
        }
        return results;
    }

    /**
     * Same as getRestaurantsInNeighborhood, minus restaurants whose
     * rating or price level can't be read as a number (for example the "N/A"
     * left by rejoinSplitCuisines). Features 2, 4 and 5 leave those restaurants out
     * instead of failing for the whole neighborhood.
     *
     * <p><b>Feature:</b> Part 2.1, Features 2 (Best Restaurants by Cuisine in Neighborhood), 4 (Restaurants by Price Level) and 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @param neighborhood the neighborhood to search; case is ignored
     * @return the readable restaurants, sorted A to Z by name (case ignored)
     * @throws IllegalArgumentException if neighborhood is null or blank
     */
    private List<RestaurantSummary> getReadableRestaurantsInNeighborhood(String neighborhood) {
        List<RestaurantSummary> readable = new ArrayList<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            if (hasReadableRatingAndPrice(restaurant)) {
                readable.add(restaurant);
            }
        }
        return readable;
    }

    /**
     * Checks whether a restaurant's rating and price level are usable numbers.
     *
     * <p><b>Feature:</b> Part 2.1, Features 2 (Best Restaurants by Cuisine in Neighborhood), 3 (Neighborhood Report), 4 (Restaurants by Price Level) and 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @param restaurant the restaurant to check
     * @return true if the rating is a number from 0 to 5 and the price level is
     *         a whole number from 1 to 4; false otherwise
     */
    private static boolean hasReadableRatingAndPrice(RestaurantSummary restaurant) {
        try {
            parseRating(restaurant.rating);
            parsePriceLevel(restaurant.priceLevel);
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    /**
     * Turns an inspection grade into a number so grades can be compared.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @param grade the grade letter; case is ignored
     * @return 3 for A, 2 for B, 1 for C, and -1 for anything else
     *         (Z, pending, blank or null)
     */
    private static int gradeRank(String grade) {
        if (sameText(grade, "A")) {
            return 3;
        }
        if (sameText(grade, "B")) {
            return 2;
        }
        if (sameText(grade, "C")) {
            return 1;
        }
        return -1;
    }

    /**
     * Reads a stored inspection score as a double.
     * A score has no upper limit, but it must be a real, non-negative number.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 3 (Neighborhood Report).
     *
     * @param value the score text from the data, e.g. "13"
     * @return the score as a double
     * @throws IllegalStateException if value is not a number, is NaN or
     *                               infinite, or is negative
     */
    private static double parseInspectionScore(String value) {
        double score;
        try {
            score = Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Invalid Inspection score: " + value, e);
        }
        if (Double.isNaN(score) || Double.isInfinite(score)) {
            throw new IllegalStateException("Invalid Inspection score: " + value);
        }
        if (score < 0) {
            throw new IllegalStateException("Inspection score cannot be negative: " + value);
        }
        return score;
    }

    /**
     * Reads a stored price level ("1" to "4") as an int.
     *
     * <p><b>Feature:</b> Part 2.1, Features 3 (Neighborhood Report) and 4 (Restaurants by Price Level). Also used by hasReadableRatingAndPrice (Features 2 to 5).
     *
     * @param value the price-level text from the data
     * @return the price level, 1 to 4
     * @throws IllegalStateException if value is null, not a whole number,
     *                               or outside 1 to 4
     */
    private static int parsePriceLevel(String value) {
        if (value == null) {
            throw new IllegalStateException("Price level is missing.");
        }
        int price;
        try {
            price = Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Invalid price level: " + value, e);
        }
        if (price < MIN_PRICE_LEVEL || price > MAX_PRICE_LEVEL) {
            throw new IllegalStateException("Price level must be between 1 and 4: " + value);
        }
        return price;
    }

    /**
     * Reads a stored review rating ("0" to "5") as a double.
     *
     * <p><b>Feature:</b> Part 2.1, Features 2 (Best Restaurants by Cuisine in Neighborhood), 3 (Neighborhood Report) and 5 (Top N Restaurants by Inspection Grade and Rating). Also used by hasReadableRatingAndPrice (Features 2 to 5).
     *
     * @param value the rating text from the data
     * @return the rating, 0 to 5
     * @throws IllegalStateException if value is null, not a number, NaN,
     *                               or outside 0 to 5
     */
    private static double parseRating(String value) {
        if (value == null) {
            throw new IllegalStateException("Review rating is missing.");
        }
        double rating;
        try {
            rating = Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Invalid review rating: " + value, e);
        }
        if (Double.isNaN(rating) || rating < MIN_RATING || rating > MAX_RATING) {
            throw new IllegalStateException("Review rating must be between 0 and 5: " + value);
        }
        return rating;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /**
     * Joins a rating with its inspection. A chain has several locations with the
     * same name, so the inspection with the same name and zip code wins; if there
     * is none, the first inspection with the same name is used.
     */
    RestaurantSummary buildSummary(Rating r) {
        Inspection match = null;
        for (Inspection in : inspections) {
            if (sameText(in.restaurant, r.restaurant)) {
                if (sameText(in.zip, r.zip)) {
                    match = in;
                    break;
                }
                if (match == null) {
                    match = in;
                }
            }
        }
        Optional<Inspection> inspection = Optional.ofNullable(match);

        // A restaurant in ratings.csv might still be missing from inspections.csv.
        String street = inspection.map(i -> i.street).orElse("N/A");
        String grade = inspection.map(i -> i.grade).orElse("N/A");
        String score = inspection.map(i -> i.score).orElse("N/A");

        return new RestaurantSummary(
                r.restaurant, street, r.zip, r.cuisine, r.rating, r.priceLevel, grade, score);
    }

    static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static void requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
    }

    public Optional<RestaurantSummary> getRestaurantInfo(String selection) {
        if (selection == null || selection.isBlank()) throw new IllegalArgumentException("selection must not be empty.");
        Optional<RestaurantSummary> summary = Optional.empty();

        for (Rating r : ratings) {
            if (sameText(r.restaurant, selection)) {
                summary = Optional.of(buildSummary(r));
                break;
            }
        }

        return summary;
    }
}
