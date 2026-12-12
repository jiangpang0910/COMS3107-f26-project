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

class Part2TestData {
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

    static List<Inspection> inspections() {
        return Arrays.asList(
                inspection("Zeta", "20", "B"),
                inspection("alpha", "10", "A"),
                inspection("Beta", "30", "C"),
                inspection("Cafe", "0", "Z"),
                inspection("Other", "8", "A"));
    }

    static Inspection inspection(String name, String score, String grade) {
        return new Inspection(name, "Manhattan", "Broadway", "10001", "", "", score, grade, "");
    }

    static RestaurantProcessor processor() {
        return processor(ratings(), inspections());
    }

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

    static List<String> names(List<RestaurantSummary> restaurants) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            names.add(restaurant.restaurant);
        }
        return names;
    }
}
