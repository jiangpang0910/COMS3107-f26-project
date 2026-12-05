package restaurant.ui;

import restaurant.common.*;
import restaurant.data.*;
import restaurant.processor.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

public class UI {
    private RestaurantProcessor processor;

    public UI(RestaurantProcessor rp){
        this.processor = rp;
    }

    public void doInspectionForRestaurant(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        if (name.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }
        Optional<Inspection> inspection = processor.getInspectionForRestaurant(name.toUpperCase());
        if (inspection.isEmpty()){
            System.out.println("No data found");
            return;
        }
        System.out.println(inspection.get());
    }

    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        if (name.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }

        Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name);
        if (summary.isEmpty()){
            System.out.println("No data found");
            return;
        }
        System.out.println(summary.get());
    }

    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();
        if (name.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }
        List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(name);
        if (list.isEmpty()){
            System.out.println("No data found");
            return;
        }
        list.forEach(r -> System.out.println(r));
    }

    // Part 2, Feature 1: Search by neighborhood and cuisine.
    public void doSearchByNeighborhoodAndCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        if (cuisine.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }

        List<RestaurantSummary> list = processor.getRestaurantsByNeighborhoodAndCuisine(neighborhood, cuisine);
        if (list.isEmpty()){
            System.out.println("No restaurants found");
            return;
        }
        for (RestaurantSummary r : list) {
            System.out.println(r);
        }
    }

    // Part 2, Feature 2: Best restaurants for each cuisine in a neighborhood.
    public void doBestRestaurantsByCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }

        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine(neighborhood);
        if (best.isEmpty()){
            System.out.println("No restaurants found");
            return;
        }
        for (String cuisine : best.keySet()) {
            System.out.println(capitalizeWords(cuisine) + ":");
            for (RestaurantSummary r : best.get(cuisine)) {
                System.out.println("  " + r);
            }
        }
    }

    // Part 2, Feature 3: Neighborhood report.
    public void doNeighborhoodReport(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }

        Optional<NeighborhoodReport> result = processor.getNeighborhoodReport(neighborhood);
        if (result.isEmpty()){
            System.out.println("No restaurants found");
            return;
        }
        NeighborhoodReport report = result.get();
        System.out.println("Number of restaurants: " + report.restaurantCount);
        System.out.printf("Average review rating: %.2f%n", report.averageRating);
        if (report.averageInspectionScore == null) {
            System.out.println("Average inspection score: N/A");
        } else {
            System.out.printf("Average inspection score: %.2f%n", report.averageInspectionScore);
        }
        System.out.printf("Average price level: %.2f%n", report.averagePriceLevel);
        List<String> cuisines = new ArrayList<>();
        for (String cuisine : report.mostCommonCuisines) {
            cuisines.add(capitalizeWords(cuisine));
        }
        System.out.println("Most common cuisine(s): " + String.join(", ", cuisines));
    }

    // Part 2, Feature 4: Restaurants at or below a price level.
    public void doRestaurantsByPrice(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }

        // Keep asking until the user enters a whole number from 1 to 4.
        int maxPrice = 0;
        while (maxPrice == 0) {
            System.out.println("Enter a price level (1-4): ");
            try {
                int input = Integer.parseInt(scanner.nextLine().trim());
                if (input >= 1 && input <= 4) {
                    maxPrice = input;
                } else {
                    System.out.println("Invalid selection");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
            }
        }

        List<RestaurantSummary> list = processor.getRestaurantsByPrice(neighborhood, maxPrice);
        if (list.isEmpty()){
            System.out.println("No restaurants found");
            return;
        }
        for (RestaurantSummary r : list) {
            System.out.println(r);
        }
    }

    // Part 2, Feature 5: Top N restaurants by inspection grade and review rating.
    public void doTopRestaurants(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }

        // Keep asking until the user enters a number from 0 to 5.0.
        double minRating = -1;
        while (minRating < 0) {
            System.out.println("Enter a minimum review rating (0-5.0): ");
            try {
                double input = Double.parseDouble(scanner.nextLine().trim());
                if (!Double.isNaN(input) && input >= 0 && input <= 5) {
                    minRating = input;
                } else {
                    System.out.println("Invalid selection");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
            }
        }

        // Keep asking until the user enters A, B, or C (any case).
        String grade = "";
        while (grade.isEmpty()) {
            System.out.println("Enter a minimum inspection grade (A, B, or C): ");
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("A") || input.equals("B") || input.equals("C")) {
                grade = input;
            } else {
                System.out.println("Invalid selection");
            }
        }

        // Keep asking until the user enters a positive whole number.
        int limit = 0;
        while (limit <= 0) {
            System.out.println("Enter the number of restaurants to show: ");
            try {
                int input = Integer.parseInt(scanner.nextLine().trim());
                if (input > 0) {
                    limit = input;
                } else {
                    System.out.println("Invalid selection");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
            }
        }

        List<RestaurantSummary> list = processor.getTopRestaurants(neighborhood, minRating, grade, limit);
        if (list.isEmpty()){
            System.out.println("No restaurants found");
            return;
        }
        for (RestaurantSummary r : list) {
            System.out.println(r);
        }
    }

    // Part 2, Feature 6: Restaurants with a cuisine, grouped by neighborhood.
    public void doRestaurantsByCuisine(Scanner scanner){
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        if (cuisine.isBlank()) {
            System.out.println("Invalid selection");
            return;
        }

        Map<String, List<RestaurantSummary>> byNeighborhood = processor.getRestaurantsByCuisine(cuisine);
        if (byNeighborhood.isEmpty()){
            System.out.println("No restaurants found");
            return;
        }
        for (String neighborhood : byNeighborhood.keySet()) {
            System.out.println(capitalizeWords(neighborhood) + ":");
            for (RestaurantSummary r : byNeighborhood.get(neighborhood)) {
                System.out.println("  " + r);
            }
        }
    }

    /**
     * Makes the first letter of each word uppercase, e.g. "central harlem" becomes
     * "Central Harlem" and "asian/asian fusion" becomes "Asian/Asian Fusion".
     * A new word starts after any character that is not a letter or an apostrophe,
     * so "hell's kitchen" becomes "Hell's Kitchen", not "Hell'S Kitchen".
     * The processor lowercases names so matching ignores case; this only makes
     * them look nicer when printed.
     */
    private static String capitalizeWords(String text) {
        StringBuilder result = new StringBuilder();
        boolean startOfWord = true;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (startOfWord) {
                result.append(Character.toUpperCase(c));
            } else {
                result.append(c);
            }
            startOfWord = !Character.isLetter(c) && c != '\'';
        }
        return result.toString();
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n"
                + "2: Show restaurant info\n"
                + "3: Get restaurants in neighborhood\n"
                + "4: Search by neighborhood and cuisine\n"
                + "5: Best restaurants by cuisine in neighborhood\n"
                + "6: Neighborhood report\n"
                + "7: Restaurants by price level\n"
                + "8: Top N restaurants by inspection grade and rating\n"
                + "9: Restaurants by cuisine\n"
                + "0: Exit");
    }

    public void start() {

        Scanner scanner = new Scanner(System.in);
        while (true){
            showMenu();
            System.out.println("Hello! Please select an option: ");
            try {
                int option = Integer.parseInt(scanner.nextLine().trim());
                if (option == 1){
                    doInspectionForRestaurant(scanner);
                } else if (option == 2){
                    doRestaurantInfo(scanner);
                } else if (option == 3){
                    doRestaurantsInNeighborhood(scanner);
                } else if (option == 4){
                    doSearchByNeighborhoodAndCuisine(scanner);
                } else if (option == 5){
                    doBestRestaurantsByCuisine(scanner);
                } else if (option == 6){
                    doNeighborhoodReport(scanner);
                } else if (option == 7){
                    doRestaurantsByPrice(scanner);
                } else if (option == 8){
                    doTopRestaurants(scanner);
                } else if (option == 9){
                    doRestaurantsByCuisine(scanner);
                } else if (option == 0){
                    break;
                } else {
                    System.out.println("Invalid selection");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
            } catch (IllegalArgumentException | IllegalStateException e) {
                // A bad value in the data files should not end the whole program.
                System.out.println("Error: " + e.getMessage());
            }

        }

    }
}

