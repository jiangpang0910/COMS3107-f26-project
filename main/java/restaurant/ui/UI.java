package restaurant.ui;

import restaurant.common.*;
import restaurant.data.*;
import restaurant.processor.*;

import java.util.List;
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

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood\n0: Exit");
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
                } else if (option == 0){
                    break;
                } else {
                    System.out.println("Invalid selection");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
            }

        }

    }
}

