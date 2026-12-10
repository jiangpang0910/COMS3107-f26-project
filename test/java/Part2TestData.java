import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Shared fake data and a mock-backed processor for the Part 2 unit tests.
 * The Data-tier readers are replaced by anonymous subclasses that return these
 * lists, so no test reads the real CSV files.
 * Zip codes: 10001 and 10002 are "Uptown", 10003 is "Downtown"; 99999 is not listed.
 *
 * <p><b>Feature:</b> Tests for Part 2.1 Features 1 to 6.
 */
class Part2TestData {
    /**
     * The default fake ratings: 7 restaurants with mixed cuisines, prices and zips.
     *
     * <p><b>Feature:</b> Tests for Part 2.1 Features 1 to 6.
     *
     * @return a new list of ratings
     */
    static List<Rating> ratings() {
        return Arrays.asList(
                new Rating("Zeta", "10001", "Pizza", "4", "2"),
                new Rating("alpha", "10001", "pizza", "5", "4"),
                new Rating("Beta", "10002", "Pizza", "5", "1"),
                new Rating("Cafe", "10002", "Cafe", "3", "3"),
                new Rating("Deli", "10001", "Deli", "2", "2"),
                new Rating("Other", "10003", "Pizza", "4", "1"),
                new Rating("Unknown ZIP", "99999", "Pizza", "5", "1"));
    }

    /**
     * The default fake inspections for 5 of the restaurants in ratings()
     * (grades A, B, C and Z).
     *
     * <p><b>Feature:</b> Part 2.1, Features 3 (Neighborhood Report) and 5 (Top N Restaurants by Inspection Grade and Rating). Only these features read inspections.
     *
     * @return a new list of inspections
     */
    static List<Inspection> inspections() {
        return Arrays.asList(
                inspection("Zeta", "20", "B"),
                inspection("alpha", "10", "A"),
                inspection("Beta", "30", "C"),
                inspection("Cafe", "0", "Z"),
                inspection("Other", "8", "A"));
    }

    /**
     * Makes one fake inspection; only the name, score and grade matter to the tests.
     *
     * <p><b>Feature:</b> Part 2.1, Features 3 (Neighborhood Report) and 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @param name  the restaurant name
     * @param score the inspection score text
     * @param grade the inspection grade text
     * @return an inspection with placeholder values for every other field
     */
    static Inspection inspection(String name, String score, String grade) {
        return inspection(name, "10001", score, grade);
    }

    /**
     * Makes one fake inspection at a given zip code, for chains with several locations.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @param name  the restaurant name
     * @param zip   the zip code of this location
     * @param score the inspection score text
     * @param grade the inspection grade text
     * @return an inspection with placeholder values for every other field
     */
    static Inspection inspection(String name, String zip, String score, String grade) {
        return new Inspection(name, "Manhattan", "Broadway", zip, "", "", score, grade, "");
    }

    /**
     * A processor built on the default fake ratings and inspections.
     *
     * <p><b>Feature:</b> Tests for Part 2.1 Features 1 to 6.
     *
     * @return the processor
     */
    static RestaurantProcessor processor() {
        return processor(ratings(), inspections());
    }

    /**
     * A processor built on the given ratings and inspections, using mock
     * readers and the 3 fake zip codes.
     *
     * <p><b>Feature:</b> Tests for Part 2.1 Features 1 to 6.
     *
     * @param ratings     what the mock RatingReader returns
     * @param inspections what the mock InspectionReader returns
     * @return the processor
     */
    static RestaurantProcessor processor(List<Rating> ratings, List<Inspection> inspections) {
        return new RestaurantProcessor(new RatingReader("unused") {
            @Override
            public List<Rating> readRatings() {
                return ratings;
            }
        }, new InspectionReader("unused") {
            @Override
            public List<Inspection> readInspections() {
                return inspections;
            }
        }, new ZipCodeReader("unused") {
            @Override
            public List<ZipCode> readZipCodes() {
                return Arrays.asList(new ZipCode("Manhattan", "Uptown", "10001"),
                        new ZipCode("Manhattan", "Uptown", "10002"),
                        new ZipCode("Manhattan", "Downtown", "10003"));
            }
        });
    }

    /**
     * Pulls out just the restaurant names, so a test can compare names and order.
     *
     * <p><b>Feature:</b> Part 2.1, Features 1 (Search by Neighborhood and Cuisine), 2 (Best Restaurants by Cuisine in Neighborhood), 4 (Restaurants by Price Level), 5 (Top N Restaurants by Inspection Grade and Rating) and 6 (Restaurants by Cuisine).
     *
     * @param restaurants the restaurants
     * @return their names, in the same order
     */
    static List<String> names(List<RestaurantSummary> restaurants) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            names.add(restaurant.restaurant);
        }
        return names;
    }
}
