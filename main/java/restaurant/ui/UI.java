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

    /**
     * Menu option 1: asks for a restaurant name and prints its inspection.
     * Prints "Invalid selection" if the name is blank and "No data found"
     * if no inspection matches; the name is case-insensitive.
     *
     * <p><b>Feature:</b> Part 1, option 1 (Show inspection for restaurant).
     *
     * @param scanner reads the user's input from the console
     */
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

    /**
     * Menu option 2: asks for a restaurant name and prints its summary
     * (cuisine, rating, price level, inspection grade).
     * Prints "Invalid selection" if the name is blank and "No data found"
     * if no restaurant matches; the name is case-insensitive.
     *
     * <p><b>Feature:</b> Part 1, option 2 (Show restaurant info).
     *
     * @param scanner reads the user's input from the console
     */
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

    /**
     * Menu option 3: asks for a neighborhood and prints every restaurant in it.
     * Prints "Invalid selection" if the name is blank and "No data found"
     * if the neighborhood has no restaurants; the name is case-insensitive.
     *
     * <p><b>Feature:</b> Part 1, option 3 (Get restaurants in neighborhood).
     *
     * @param scanner reads the user's input from the console
     */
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

    /**
     * Menu option 4: asks for a neighborhood and a cuisine,
     * then prints the matching restaurants A to Z by name.
     * Prints "Invalid selection" if either input is blank and
     * "No restaurants found" if nothing matches.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 1 (Search by Neighborhood and Cuisine).
     *
     * @param scanner reads the user's input from the console
     */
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

    /**
     * Menu option 5: asks for a neighborhood, then prints the
     * highest-rated restaurant(s) under a heading for each cuisine.
     * Prints "Invalid selection" if the neighborhood is blank and
     * "No restaurants found" if it has no restaurants.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 2 (Best Restaurants by Cuisine in Neighborhood).
     *
     * @param scanner reads the user's input from the console
     */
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

    /**
     * Menu option 6: asks for a neighborhood, then prints its
     * report: restaurant count, average rating, average inspection score
     * ("N/A" if none), average price level and most common cuisine(s).
     * Prints "Invalid selection" if the neighborhood is blank and
     * "No restaurants found" if it has no restaurants.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 3 (Neighborhood Report).
     *
     * @param scanner reads the user's input from the console
     */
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

    /**
     * Menu option 7: asks for a neighborhood and a price level
     * (1 to 4), then prints restaurants at or below that level, most expensive first.
     * Re-asks with "Invalid selection" until the price level is a whole number
     * from 1 to 4. Prints "Invalid selection" if the neighborhood is blank and
     * "No restaurants found" if nothing qualifies.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 4 (Restaurants by Price Level).
     *
     * @param scanner reads the user's input from the console
     */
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

    /**
     * Menu option 8: asks for a neighborhood, a minimum rating,
     * a minimum grade and N, then prints up to N restaurants that meet both minimums.
     * Re-asks with "Invalid selection" until the rating is a number from 0 to 5,
     * the grade is A, B or C (any case), and N is a positive whole number.
     * Prints "Invalid selection" if the neighborhood is blank and
     * "No restaurants found" if nothing qualifies.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @param scanner reads the user's input from the console
     */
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

    /**
     * Menu option 9: asks for a cuisine, then prints its
     * restaurants under a heading for each neighborhood; neighborhoods and the
     * restaurants in each are sorted A to Z.
     * Prints "Invalid selection" if the cuisine is blank and
     * "No restaurants found" if no restaurant has that cuisine.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 6 (Restaurants by Cuisine).
     *
     * @param scanner reads the user's input from the console
     */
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
     * Capitalizes the first letter of each word for display.
     * For example "central harlem" becomes
     * "Central Harlem" and "asian/asian fusion" becomes "Asian/Asian Fusion".
     * A new word starts after any character that is not a letter or an apostrophe,
     * so "hell's kitchen" becomes "Hell's Kitchen", not "Hell'S Kitchen".
     * The processor lowercases names so matching ignores case; this only makes
     * them look nicer when printed.
     *
     * <p><b>Feature:</b> Part 2.1, Features 2 (Best Restaurants by Cuisine in Neighborhood), 3 (Neighborhood Report) and 6 (Restaurants by Cuisine). Used to display cuisine and neighborhood names.
     *
     * @param text the text to capitalize, e.g. "central harlem"
     * @return the same text with each word's first letter in uppercase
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

    /**
     * Prints the main menu: options 1 to 9 and 0 to exit.
     *
     * <p><b>Feature:</b> All features: Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
     */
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

    /**
     * Runs the main menu loop until the user enters 0.
     * Shows the menu, reads an option and calls the matching do... method.
     * Anything other than 0 to 9 prints "Invalid selection" and shows the menu
     * again. An IllegalArgumentException or IllegalStateException from a feature
     * is printed as "Error: ..." instead of ending the program.
     *
     * <p><b>Feature:</b> All features: Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
     */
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

