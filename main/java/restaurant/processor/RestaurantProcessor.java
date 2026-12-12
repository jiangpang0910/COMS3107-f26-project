package restaurant.processor;

import java.util.*;
import restaurant.common.Inspection;
import restaurant.common.*;
import restaurant.data.*;

public class RestaurantProcessor {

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
        this.ratings = Collections.unmodifiableList(rejoinSplitCuisine(ratingReader.readRatings()));
        this.inspections = Collections.unmodifiableList(inspectionReader.readInspections());
        this.zipCodes = Collections.unmodifiableList(zipCodeReader.readZipCodes());
    }

    // RatingReader (Data tier, which the spec says not to change) splits at every comma,
    // even inside quotes. The only cuisine in ratings.csv with commas is "Juice, Smoothies,
    // Fruit Salads" (319 rows); it arrives as cuisine "\"Juice", rating "Smoothies", price
    // level "Fruit Salads\"". Join it back; the real rating and price were cut off: "N/A".
    private static List<Rating> rejoinSplitCuisine(List<Rating> read) {
        List<Rating> fixed = new ArrayList<>();
        for (Rating r : read) {
            if (r.cuisine.startsWith("\"") && r.priceLevel.endsWith("\"")) {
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
            String temp = inspection.restaurant.strip().trim();
            dba = dba.strip().trim();
            if (sameText(temp, dba)) {
                return Optional.of(inspection);
            }
        }
        return Optional.empty();
    }


    public List<RestaurantSummary> getRestaurantsInNeighborhood(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        Set<String> zipsInNeighborhood = new HashSet<>();
        for (ZipCode z : zipCodes) {
            // System.out.println(z.neighborhood);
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

    // Part 2.1, Feature 1: Search by neighborhood and cuisine.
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

    // Part 2.1, Feature 2: Best restaurants for each cuisine in a neighborhood.
    public Map<String, List<RestaurantSummary>> getBestRestaurantsByCuisine(String neighborhood) {
        Map<String, List<RestaurantSummary>> results = new TreeMap<>();
        Map<String, Double> bestRatings = new TreeMap<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            if (!isNumber(restaurant.rating)) {
                continue;
            }
            String cuisine = restaurant.cuisine.trim().toLowerCase();
            double rating = Double.parseDouble(restaurant.rating);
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

    // Part 2.1, Feature 3: Neighborhood report.
    // Returns an empty Optional when the neighborhood has no restaurants.
    public Optional<NeighborhoodReport> getNeighborhoodReport(String neighborhood) {
        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);
        if (restaurants.isEmpty()) {
            return Optional.empty();
        }

        double ratingTotal = 0;
        double priceTotal = 0;
        int readableCount = 0;
        double scoreTotal = 0;
        int scoreCount = 0;
        Map<String, Integer> cuisineCounts = new TreeMap<>();
        int highestCount = 0;
        for (RestaurantSummary restaurant : restaurants) {
            if (isNumber(restaurant.rating) && isNumber(restaurant.priceLevel)) {
                ratingTotal += Double.parseDouble(restaurant.rating);
                priceTotal += Double.parseDouble(restaurant.priceLevel);
                readableCount++;
            }
            String score = restaurant.inspectionScore;
            if (score != null && !score.isBlank() && !sameText(score, "N/A")) {
                scoreTotal += Double.parseDouble(score);
                scoreCount++;
            }
            String cuisine = restaurant.cuisine.trim().toLowerCase();
            int count = cuisineCounts.getOrDefault(cuisine, 0) + 1;
            cuisineCounts.put(cuisine, count);
            highestCount = Math.max(highestCount, count);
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

    // Part 2.1, Feature 4: Restaurants at or below a price level.
    public List<RestaurantSummary> getRestaurantsByPrice(String neighborhood, int maxPrice) {
        if (maxPrice < 1 || maxPrice > 4) {
            throw new IllegalArgumentException("Price level must be between 1 and 4.");
        }
        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            if (isNumber(restaurant.priceLevel) && Double.parseDouble(restaurant.priceLevel) <= maxPrice) {
                results.add(restaurant);
            }
        }
        results.sort((first, second) -> Double.compare(
                Double.parseDouble(second.priceLevel), Double.parseDouble(first.priceLevel)));
        return results;
    }

    // Part 2.1, Feature 5: Up to N restaurants meeting rating and inspection requirements.
    public List<RestaurantSummary> getTopRestaurants(
            String neighborhood, double minRating, String minGrade, int limit) {
        if (!(minRating >= 0 && minRating <= 5)) {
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
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            int grade = gradeRank(restaurant.inspectionGrade);
            if (grade >= requiredGrade && isNumber(restaurant.rating) &&
                    Double.parseDouble(restaurant.rating) >= minRating) {
                results.add(restaurant);
                if (results.size() == limit) {
                    break;
                }
            }
        }
        return results;
    }

    // Part 2.1, Feature 6: Restaurants by cuisine, grouped by neighborhood.
    public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String cuisine) {
        requireNonBlank(cuisine, "Cuisine");
        Map<String, List<RestaurantSummary>> results = new TreeMap<>();
        for (Rating rating : ratings) {
            if (!sameText(rating.cuisine, cuisine)) {
                continue;
            }
            for (ZipCode zipCode : zipCodes) {
                if (sameText(zipCode.zip, rating.zip)) {
                    String neighborhood = zipCode.neighborhood.trim().toLowerCase();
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

    // Exclude unreadable ratings and prices from comparisons and averages.
    private static boolean isNumber(String value) {
        return value.matches("\\d+(\\.\\d+)?");
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Joins a rating with its inspection (matched by restaurant name). */
    RestaurantSummary buildSummary(Rating r) {
        Optional<Inspection> inspection = Optional.empty();//findInspection(r.restaurant);
        for (Inspection in : inspections) {
            if (sameText(in.restaurant, r.restaurant)) {
                inspection = Optional.of(in);
                break;
            }
        }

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
