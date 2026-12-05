package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Graphical user interface for the NYC restaurant app (Part 2.3).
 *
 * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
 *
 * A sidebar on the left lists every feature; selecting one shows its form on the
 * right. Each form validates its input, calls the RestaurantProcessor, and shows
 * the results in a table (or a detail view for inspections).
 *
 * Run this class's main method from the project root so the CSV files can be found.
 */
public class AppGUI extends JFrame {

    private static final String[] SUMMARY_COLUMNS =
            {"Name", "Street", "Zip", "Cuisine", "Rating", "Price", "Grade", "Score"};

    private static final String INVALID = "Invalid selection";
    private static final String NO_DATA = "No data found";
    private static final String NO_RESTAURANTS = "No restaurants found";

    private static final Color ERROR_COLOR = new Color(0xB0, 0x00, 0x20);
    private static final Color EMPTY_COLOR = new Color(0x8A, 0x5A, 0x00);
    private static final Color SUCCESS_COLOR = new Color(0x1B, 0x5E, 0x20);

    private final RestaurantProcessor processor;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);

    /**
     * Builds the main window: the sidebar on the left and one page per feature on the right.
     *
     * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
     *
     * @param processor the processor every feature page calls for its data
     * @throws IllegalArgumentException if processor is null
     */
    public AppGUI(RestaurantProcessor processor) {
        super("NYC Restaurant Explorer");
        if (processor == null) {
            throw new IllegalArgumentException("Processor must not be null.");
        }
        this.processor = processor;

        List<String> names = new ArrayList<>();
        addFeature(names, "Inspection for Restaurant", buildInspectionView());
        addFeature(names, "Restaurant Info", buildRestaurantInfoView());
        addFeature(names, "Restaurants in Neighborhood", buildNeighborhoodView());
        addFeature(names, "Neighborhood & Cuisine", buildNeighborhoodCuisineView());
        addFeature(names, "Best by Cuisine", buildBestByCuisineView());
        addFeature(names, "Neighborhood Report", buildReportView());
        addFeature(names, "Restaurants by Price", buildPriceView());
        addFeature(names, "Top N Restaurants", buildTopNView());
        addFeature(names, "Restaurants by Cuisine", buildByCuisineView());

        JList<String> sidebar = buildSidebar(names);

        JPanel content = new JPanel(new BorderLayout());
        content.add(sidebar, BorderLayout.WEST);
        content.add(cardPanel, BorderLayout.CENTER);
        setContentPane(content);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 680);
        setMinimumSize(new Dimension(900, 480));
        setLocationRelativeTo(null);
    }

    // ---------------------------------------------------------------- layout

    /**
     * Registers a feature page so the sidebar can switch to it.
     *
     * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
     *
     * @param names the sidebar's list of feature names; name is added to it
     * @param name  the feature's sidebar label, also used as its page key
     * @param view  the feature's page
     */
    private void addFeature(List<String> names, String name, FeatureView view) {
        names.add(name);
        cardPanel.add(view.panel, name);
    }

    /**
     * Builds the sidebar list; clicking an item shows that feature's page.
     * Adds an "ORIGINAL FEATURES" heading above item 0 and a "NEW FEATURES" heading
     * above item 3, and selects the first feature at start.
     *
     * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
     *
     * @param names the feature names, in sidebar order
     * @return the sidebar list
     */
    private JList<String> buildSidebar(List<String> names) {
        JList<String> list = new JList<>(names.toArray(new String[0]));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellWidth(230);
        list.setBackground(new Color(0xF3, 0xF4, 0xF6));
        list.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0xD0, 0xD3, 0xD8)),
                BorderFactory.createEmptyBorder(8, 0, 8, 0)));
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object value, int index,
                                                          boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        l, value, index, selected, focused);
                Border padding = BorderFactory.createEmptyBorder(8, 14, 8, 14);
                if (index == 0 || index == 3) {
                    String heading = index == 0 ? "ORIGINAL FEATURES" : "NEW FEATURES";
                    JPanel cell = new JPanel(new BorderLayout());
                    cell.setOpaque(false);
                    JLabel header = new JLabel(heading);
                    header.setFont(header.getFont().deriveFont(Font.BOLD, 10f));
                    header.setForeground(Color.GRAY);
                    header.setBorder(BorderFactory.createEmptyBorder(index == 0 ? 2 : 14, 14, 2, 14));
                    label.setBorder(padding);
                    cell.add(header, BorderLayout.NORTH);
                    cell.add(label, BorderLayout.CENTER);
                    return cell;
                }
                label.setBorder(padding);
                return label;
            }
        });
        list.addListSelectionListener(e -> {
            String selected = list.getSelectedValue();
            if (!e.getValueIsAdjusting() && selected != null) {
                cards.show(cardPanel, selected);
            }
        });
        list.setSelectedIndex(0);
        return list;
    }

    // ---------------------------------------------------------- original features

    /**
     * Page for Part 1 option 1: a restaurant's health inspection.
     * Shows the inspection as text, "No data found" if there is none, and
     * "Invalid selection" if the name is blank. The name is case-insensitive.
     *
     * <p><b>Feature:</b> Part 1, option 1 (Show inspection for restaurant), GUI page.
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildInspectionView() {
        FeatureView v = new FeatureView("Inspection for Restaurant",
                "Show the health inspection for a restaurant (case-insensitive).", null);
        JTextField name = v.addField("Restaurant name");
        v.onSearch(() -> {
            String n = required(v, name, "enter a restaurant name");
            if (n == null) {
                return;
            }
            Optional<Inspection> result = processor.getInspectionForRestaurant(n);
            if (result.isEmpty()) {
                v.showEmpty(NO_DATA);
                return;
            }
            Inspection i = result.get();
            v.showDetail("Restaurant:      " + i.restaurant
                    + "\nLocation:        " + i.street + ", " + i.borough + " " + i.zip
                    + "\nGrade:           " + i.grade
                    + "\nScore:           " + i.score
                    + "\nGrade date:      " + i.gradeDate
                    + "\nCritical flag:   " + i.flag
                    + "\n\nViolation:\n" + i.violation);
            v.showFound("Inspection found");
        });
        return v;
    }

    /**
     * Page for Part 1 option 2: one restaurant's summary as a table row.
     * Shows "No data found" if no restaurant matches and "Invalid selection"
     * if the name is blank. The name is case-insensitive.
     *
     * <p><b>Feature:</b> Part 1, option 2 (Show restaurant info), GUI page.
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildRestaurantInfoView() {
        FeatureView v = new FeatureView("Restaurant Info",
                "Show general information about a restaurant (case-insensitive).", SUMMARY_COLUMNS);
        JTextField name = v.addField("Restaurant name");
        v.onSearch(() -> {
            String n = required(v, name, "enter a restaurant name");
            if (n == null) {
                return;
            }
            Optional<RestaurantSummary> result = processor.getRestaurantInfo(n);
            if (result.isEmpty()) {
                v.showEmpty(NO_DATA);
                return;
            }
            showSummaries(v, List.of(result.get()), NO_DATA);
        });
        return v;
    }

    /**
     * Page for Part 1 option 3: every restaurant in a neighborhood, sorted by name.
     * Shows "No data found" if there are none and "Invalid selection" if the
     * neighborhood is blank.
     *
     * <p><b>Feature:</b> Part 1, option 3 (Get restaurants in neighborhood), GUI page.
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildNeighborhoodView() {
        FeatureView v = new FeatureView("Restaurants in Neighborhood",
                "List every restaurant in a neighborhood, sorted by name.", SUMMARY_COLUMNS);
        JTextField neighborhood = v.addField("Neighborhood");
        v.onSearch(() -> {
            String n = required(v, neighborhood, "enter a neighborhood name");
            if (n == null) {
                return;
            }
            showSummaries(v, processor.getRestaurantsInNeighborhood(n), NO_DATA);
        });
        return v;
    }

    // --------------------------------------------------------------- new features

    /**
     * Page for Feature 1: restaurants of one cuisine in a neighborhood, sorted by name.
     * Shows "No restaurants found" if nothing matches and "Invalid selection" if
     * either field is blank.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 1 (Search by Neighborhood and Cuisine).
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildNeighborhoodCuisineView() {
        FeatureView v = new FeatureView("Search by Neighborhood and Cuisine",
                "Find restaurants of one cuisine in a neighborhood, sorted by name.", SUMMARY_COLUMNS);
        JTextField neighborhood = v.addField("Neighborhood");
        JTextField cuisine = v.addField("Cuisine");
        v.onSearch(() -> {
            String n = required(v, neighborhood, "enter a neighborhood name");
            if (n == null) {
                return;
            }
            String c = required(v, cuisine, "enter a cuisine type");
            if (c == null) {
                return;
            }
            showSummaries(v, processor.getRestaurantsByNeighborhoodAndCuisine(n, c), NO_RESTAURANTS);
        });
        return v;
    }

    /**
     * Page for Feature 2: the highest-rated restaurant(s) for each cuisine in a
     * neighborhood, grouped under a Cuisine column.
     * Shows "No restaurants found" if there are none and "Invalid selection" if the
     * neighborhood is blank.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 2 (Best Restaurants by Cuisine in Neighborhood).
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildBestByCuisineView() {
        FeatureView v = new FeatureView("Best Restaurants by Cuisine",
                "For each cuisine in a neighborhood, show the highest-rated restaurant(s).",
                withGroupColumn("Cuisine"));
        JTextField neighborhood = v.addField("Neighborhood");
        v.onSearch(() -> {
            String n = required(v, neighborhood, "enter a neighborhood name");
            if (n == null) {
                return;
            }
            showGrouped(v, processor.getBestRestaurantsByCuisine(n), "cuisine", "cuisines");
        });
        return v;
    }

    /**
     * Page for Feature 3: a neighborhood's report as a Metric / Value table
     * (count, average rating, average inspection score or "N/A", average price level,
     * most common cuisine(s)).
     * Shows "No restaurants found" if there are none and "Invalid selection" if the
     * neighborhood is blank.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 3 (Neighborhood Report).
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildReportView() {
        FeatureView v = new FeatureView("Neighborhood Report",
                "Summary statistics for the restaurants in a neighborhood.",
                new String[]{"Metric", "Value"});
        JTextField neighborhood = v.addField("Neighborhood");
        v.onSearch(() -> {
            String n = required(v, neighborhood, "enter a neighborhood name");
            if (n == null) {
                return;
            }
            Optional<NeighborhoodReport> result = processor.getNeighborhoodReport(n);
            if (result.isEmpty()) {
                v.showEmpty(NO_RESTAURANTS);
                return;
            }
            NeighborhoodReport report = result.get();
            List<String> cuisines = new ArrayList<>();
            for (String cuisine : report.mostCommonCuisines) {
                cuisines.add(titleCase(cuisine));
            }
            String score = report.averageInspectionScore == null
                    ? "N/A" : String.format("%.2f", report.averageInspectionScore);
            List<Object[]> rows = new ArrayList<>();
            rows.add(new Object[]{"Number of restaurants", report.restaurantCount});
            rows.add(new Object[]{"Average review rating", String.format("%.2f", report.averageRating)});
            rows.add(new Object[]{"Average inspection score", score});
            rows.add(new Object[]{"Average price level", String.format("%.2f", report.averagePriceLevel)});
            rows.add(new Object[]{cuisines.size() == 1 ? "Most common cuisine" : "Most common cuisines",
                    String.join(", ", cuisines)});
            v.showRows(rows);
            v.showFound("Report for " + titleCase(n));
        });
        return v;
    }

    /**
     * Page for Feature 4: restaurants in a neighborhood at or below a price level,
     * most expensive first.
     * Shows "Invalid selection" if the neighborhood is blank or the price level is not
     * a whole number from 1 to 4, and "No restaurants found" if nothing qualifies.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 4 (Restaurants by Price Level).
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildPriceView() {
        FeatureView v = new FeatureView("Restaurants by Price Level",
                "Restaurants in a neighborhood at or below a price level, most expensive first.",
                SUMMARY_COLUMNS);
        JTextField neighborhood = v.addField("Neighborhood");
        JTextField price = v.addField("Max price level (1-4)");
        v.onSearch(() -> {
            String n = required(v, neighborhood, "enter a neighborhood name");
            if (n == null) {
                return;
            }
            Integer p = intInRange(v, price, 1, 4, "price level must be a whole number from 1 to 4");
            if (p == null) {
                return;
            }
            showSummaries(v, processor.getRestaurantsByPrice(n, p), NO_RESTAURANTS);
        });
        return v;
    }

    /**
     * Page for Feature 5: up to N restaurants in a neighborhood with at least the
     * given review rating and inspection grade.
     * Shows "Invalid selection" if the neighborhood is blank, the rating is not a
     * number from 0 to 5.0, the grade is not A, B or C, or N is not a positive whole
     * number; shows "No restaurants found" if nothing qualifies.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildTopNView() {
        FeatureView v = new FeatureView("Top N Restaurants by Grade and Rating",
                "Up to N restaurants with at least the given review rating and inspection grade.",
                SUMMARY_COLUMNS);
        JTextField neighborhood = v.addField("Neighborhood");
        JTextField rating = v.addField("Min review rating (0-5.0)");
        JTextField grade = v.addField("Min inspection grade (A, B, C)");
        JTextField count = v.addField("Number of restaurants (N)");
        v.onSearch(() -> {
            String n = required(v, neighborhood, "enter a neighborhood name");
            if (n == null) {
                return;
            }
            Double r = ratingInRange(v, rating);
            if (r == null) {
                return;
            }
            String g = gradeValue(v, grade);
            if (g == null) {
                return;
            }
            Integer limit = intInRange(v, count, 1, Integer.MAX_VALUE,
                    "number of restaurants must be a positive whole number");
            if (limit == null) {
                return;
            }
            showSummaries(v, processor.getTopRestaurants(n, r, g, limit), NO_RESTAURANTS);
        });
        return v;
    }

    /**
     * Page for Feature 6: every restaurant of a cuisine, grouped under a
     * Neighborhood column; neighborhoods and restaurants are both sorted A to Z.
     * Shows "No restaurants found" if there are none and "Invalid selection" if the
     * cuisine is blank.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 6 (Restaurants by Cuisine).
     *
     * @return the finished page, ready to add to the window
     */
    private FeatureView buildByCuisineView() {
        FeatureView v = new FeatureView("Restaurants by Cuisine",
                "Every restaurant of a cuisine, grouped by neighborhood (both sorted alphabetically).",
                withGroupColumn("Neighborhood"));
        JTextField cuisine = v.addField("Cuisine");
        v.onSearch(() -> {
            String c = required(v, cuisine, "enter a cuisine type");
            if (c == null) {
                return;
            }
            showGrouped(v, processor.getRestaurantsByCuisine(c), "neighborhood", "neighborhoods");
        });
        return v;
    }

    // -------------------------------------------------------------- input checks

    /**
     * Reads a text field that must not be blank.
     *
     * <p><b>Feature:</b> Every GUI page: Part 1 options 1 to 3 and Part 2.1 Features 1 to 6 (validates the name, neighborhood or cuisine field).
     *
     * @param v     the page to show "Invalid selection" on
     * @param field the field to read
     * @param hint  what the user should do, added after "Invalid selection - "
     * @return the trimmed text, or null (after marking the field invalid) if it is blank
     */
    private static String required(FeatureView v, JTextField field, String hint) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            v.showInvalid(field, hint);
            return null;
        }
        return text;
    }

    /**
     * Reads a text field that must hold a whole number from min to max.
     *
     * <p><b>Feature:</b> Part 2.1, Features 4 (Restaurants by Price Level) and 5 (Top N Restaurants by Inspection Grade and Rating). Validates the price level and the N count.
     *
     * @param v     the page to show "Invalid selection" on
     * @param field the field to read
     * @param min   the smallest allowed value
     * @param max   the largest allowed value
     * @param hint  what the user should do, added after "Invalid selection - "
     * @return the number, or null (after marking the field invalid) if it is not
     *         a whole number from min to max
     */
    private static Integer intInRange(FeatureView v, JTextField field, int min, int max, String hint) {
        String text = field.getText().trim();
        try {
            int value = Integer.parseInt(text);
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // falls through to the invalid case
        }
        v.showInvalid(field, hint);
        return null;
    }

    /**
     * Reads a text field that must hold a review rating from 0 to 5.0.
     * Only plain digits with an optional decimal part are accepted, so "-1", "NaN"
     * and "1e0" are all invalid.
     *
     * <p><b>Feature:</b> Part 2.1, Feature 5 (Top N Restaurants by Inspection Grade and Rating). Validates the minimum rating.
     *
     * @param v     the page to show "Invalid selection" on
     * @param field the field to read
     * @return the rating, or null (after marking the field invalid) if it is not
     *         a number from 0 to 5.0
     */
    private static Double ratingInRange(FeatureView v, JTextField field) {
        String text = field.getText().trim();
        if (text.matches("\\d+(\\.\\d+)?|\\.\\d+")) {
            double value = Double.parseDouble(text);
            if (value <= 5.0) {
                return value;
            }
        }
        v.showInvalid(field, "review rating must be a number from 0 to 5.0");
        return null;
    }

    /**
     * Reads a text field that must hold an inspection grade: A, B or C (any case).
     *
     * <p><b>Feature:</b> Part 2.1, Feature 5 (Top N Restaurants by Inspection Grade and Rating). Validates the minimum grade.
     *
     * @param v     the page to show "Invalid selection" on
     * @param field the field to read
     * @return "A", "B" or "C" in uppercase, or null (after marking the field
     *         invalid) if it is anything else
     */
    private static String gradeValue(FeatureView v, JTextField field) {
        String text = field.getText().trim().toUpperCase();
        if (text.equals("A") || text.equals("B") || text.equals("C")) {
            return text;
        }
        v.showInvalid(field, "inspection grade must be A, B, or C");
        return null;
    }

    // ------------------------------------------------------------------- results

    /**
     * Shows a list of restaurants as table rows, or a message if the list is empty.
     *
     * <p><b>Feature:</b> Part 1, options 2 (Show restaurant info), 3 (Get restaurants in neighborhood). Part 2.1, Features 1 (Search by Neighborhood and Cuisine), 4 (Restaurants by Price Level) and 5 (Top N Restaurants by Inspection Grade and Rating).
     *
     * @param v            the page to show the results on
     * @param summaries    the restaurants to show; may be null or empty
     * @param emptyMessage the message for an empty result, e.g. "No restaurants found"
     */
    private static void showSummaries(FeatureView v, List<RestaurantSummary> summaries, String emptyMessage) {
        if (summaries == null || summaries.isEmpty()) {
            v.showEmpty(emptyMessage);
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        for (RestaurantSummary s : summaries) {
            rows.add(summaryRow(s));
        }
        v.showRows(rows);
        v.showFound(countLabel(summaries.size()));
    }

    /**
     * Shows grouped restaurants as table rows; the group name (cuisine or
     * neighborhood) is shown only on the first row of each group.
     * Shows "No restaurants found" if there are no restaurants.
     *
     * <p><b>Feature:</b> Part 2.1, Features 2 (Best Restaurants by Cuisine in Neighborhood) and 6 (Restaurants by Cuisine).
     *
     * @param v               the page to show the results on
     * @param groups          group name to its restaurants; may be null or empty
     * @param groupNoun       the group word for one group, e.g. "cuisine"
     * @param groupNounPlural the group word for several groups, e.g. "cuisines"
     */
    private static void showGrouped(FeatureView v, Map<String, List<RestaurantSummary>> groups,
                                    String groupNoun, String groupNounPlural) {
        if (groups == null || groups.isEmpty()) {
            v.showEmpty(NO_RESTAURANTS);
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        int total = 0;
        for (Map.Entry<String, List<RestaurantSummary>> group : groups.entrySet()) {
            boolean first = true;
            for (RestaurantSummary s : group.getValue()) {
                Object[] summary = summaryRow(s);
                Object[] row = new Object[summary.length + 1];
                row[0] = first ? titleCase(group.getKey()) : "";
                System.arraycopy(summary, 0, row, 1, summary.length);
                rows.add(row);
                first = false;
                total++;
            }
        }
        if (total == 0) {
            v.showEmpty(NO_RESTAURANTS);
            return;
        }
        v.showRows(rows);
        v.showFound(countLabel(total) + " in " + groups.size() + " "
                + (groups.size() == 1 ? groupNoun : groupNounPlural));
    }

    /**
     * Turns one restaurant into a table row in SUMMARY_COLUMNS order.
     *
     * <p><b>Feature:</b> Part 1, options 2 (Show restaurant info), 3 (Get restaurants in neighborhood). Part 2.1, Features 1 (Search by Neighborhood and Cuisine), 2 (Best Restaurants by Cuisine in Neighborhood), 4 (Restaurants by Price Level), 5 (Top N Restaurants by Inspection Grade and Rating) and 6 (Restaurants by Cuisine).
     *
     * @param s the restaurant
     * @return name, street, zip, cuisine, rating, price, grade and score
     */
    private static Object[] summaryRow(RestaurantSummary s) {
        return new Object[]{s.restaurant, s.street, s.zip, s.cuisine,
                s.rating, s.priceLevel, s.inspectionGrade, s.inspectionScore};
    }

    /**
     * Builds the status text for a result count.
     *
     * <p><b>Feature:</b> Part 1, options 2 (Show restaurant info), 3 (Get restaurants in neighborhood). Part 2.1, Features 1 (Search by Neighborhood and Cuisine), 2 (Best Restaurants by Cuisine in Neighborhood), 4 (Restaurants by Price Level), 5 (Top N Restaurants by Inspection Grade and Rating) and 6 (Restaurants by Cuisine).
     *
     * @param count how many restaurants were found
     * @return "1 restaurant found" or "N restaurants found"
     */
    private static String countLabel(int count) {
        return count + (count == 1 ? " restaurant found" : " restaurants found");
    }

    /**
     * Makes the column headers for a grouped table: the group column, then SUMMARY_COLUMNS.
     *
     * <p><b>Feature:</b> Part 2.1, Features 2 (Best Restaurants by Cuisine in Neighborhood) and 6 (Restaurants by Cuisine).
     *
     * @param groupName the first column's header, e.g. "Cuisine"
     * @return the full list of column headers
     */
    private static String[] withGroupColumn(String groupName) {
        String[] columns = new String[SUMMARY_COLUMNS.length + 1];
        columns[0] = groupName;
        System.arraycopy(SUMMARY_COLUMNS, 0, columns, 1, SUMMARY_COLUMNS.length);
        return columns;
    }

    /**
     * Capitalizes the first letter of each word, for display only.
     * For example, "central harlem" becomes "Central Harlem"; a letter right after
     * an apostrophe stays lowercase, so "hell's kitchen" becomes "Hell's Kitchen".
     *
     * <p><b>Feature:</b> Part 2.1, Features 2 (Best Restaurants by Cuisine in Neighborhood), 3 (Neighborhood Report) and 6 (Restaurants by Cuisine). Used to display cuisine and neighborhood names.
     *
     * @param text the text to capitalize
     * @return the same text with each word's first letter in uppercase
     */
    private static String titleCase(String text) {
        StringBuilder out = new StringBuilder(text.length());
        boolean capitalizeNext = true;
        for (char ch : text.toCharArray()) {
            out.append(capitalizeNext ? Character.toUpperCase(ch) : ch);
            capitalizeNext = !Character.isLetterOrDigit(ch) && ch != '\'';
        }
        return out.toString();
    }

    /**
     * Gives the starting width in pixels for a table column.
     *
     * <p><b>Feature:</b> Every GUI page that shows a table (Part 2.3): Part 1 options 2 and 3, Part 2.1 Features 1 to 6.
     *
     * @param column the column header
     * @return the width for that column; 55 for any column not listed
     */
    private static int preferredWidth(String column) {
        switch (column) {
            case "Name": return 220;
            case "Street": return 190;
            case "Cuisine": return 140;
            case "Neighborhood": return 160;
            case "Zip": return 60;
            case "Metric": return 220;
            case "Value": return 500;
            default: return 55;
        }
    }

    // ---------------------------------------------------------- one feature page

    /**
     * One feature's page: a title, a form of text fields with a Search button,
     * a results area and a status line.
     * The results area is a table, or a text area when no columns are given
     * (used by the inspection page).
     *
     * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
     */
    private static final class FeatureView {
        final JPanel panel = new JPanel(new BorderLayout(0, 12));
        private final JPanel form = new JPanel(new GridBagLayout());
        private final JButton searchButton = new JButton("Search");
        private final JLabel status = new JLabel(" ");
        private final List<JTextField> fields = new ArrayList<>();
        private final DefaultTableModel model;
        private final JTextArea detail;
        private Border normalBorder;
        private int formRow = 0;

        /**
         * Builds an empty page with a header, a results area and a status line.
         *
         * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
         *
         * @param title       the page title
         * @param description one line under the title saying what the feature does
         * @param columns     the table's column headers, or null for a text area instead
         */
        FeatureView(String title, String description, String[] columns) {
            panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 20f));
            JLabel descriptionLabel = new JLabel(description);
            descriptionLabel.setForeground(Color.DARK_GRAY);

            JPanel header = new JPanel();
            header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
            header.add(titleLabel);
            header.add(Box.createVerticalStrut(4));
            header.add(descriptionLabel);
            header.add(Box.createVerticalStrut(14));
            form.setAlignmentX(Component.LEFT_ALIGNMENT);
            titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            header.add(form);

            JComponent results;
            if (columns == null) {
                model = null;
                detail = new JTextArea();
                detail.setEditable(false);
                detail.setLineWrap(true);
                detail.setWrapStyleWord(true);
                detail.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
                detail.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
                results = new JScrollPane(detail);
            } else {
                detail = null;
                model = new DefaultTableModel(columns, 0) {
                    @Override
                    public boolean isCellEditable(int row, int column) {
                        return false;
                    }
                };
                JTable table = new JTable(model);
                table.setRowHeight(24);
                table.setFillsViewportHeight(true);
                table.getTableHeader().setReorderingAllowed(false);
                for (int i = 0; i < columns.length; i++) {
                    TableColumn column = table.getColumnModel().getColumn(i);
                    column.setPreferredWidth(preferredWidth(columns[i]));
                }
                results = new JScrollPane(table);
            }

            status.setFont(status.getFont().deriveFont(Font.BOLD));

            panel.add(header, BorderLayout.NORTH);
            panel.add(results, BorderLayout.CENTER);
            panel.add(status, BorderLayout.SOUTH);
        }

        /**
         * Adds a labelled text field to the form; pressing Enter in it runs the search.
         *
         * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
         *
         * @param label the text shown before the field
         * @return the new field
         */
        JTextField addField(String label) {
            JTextField field = new JTextField(22);
            if (normalBorder == null) {
                normalBorder = field.getBorder();
            }
            field.addActionListener(e -> searchButton.doClick());
            fields.add(field);

            GridBagConstraints c = new GridBagConstraints();
            c.gridy = formRow++;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(3, 0, 3, 10);
            c.gridx = 0;
            form.add(new JLabel(label + ":"), c);
            c.gridx = 1;
            form.add(field, c);
            return field;
        }

        /**
         * Adds the Search button after the last field and runs action when it is clicked.
         * Clears any red field borders first. An IllegalArgumentException or
         * IllegalStateException from action is shown as "Error: ..." instead of crashing.
         *
         * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
         *
         * @param action the search to run
         */
        void onSearch(Runnable action) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 2;
            c.gridy = formRow - 1;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(3, 0, 3, 0);
            form.add(searchButton, c);
            searchButton.addActionListener(e -> {
                for (JTextField field : fields) {
                    field.setBorder(normalBorder);
                }
                try {
                    action.run();
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    clearResults();
                    setStatus("Error: " + ex.getMessage(), ERROR_COLOR);
                }
            });
        }

        /**
         * Clears the results, outlines the field in red, and shows
         * "Invalid selection - hint" in the status line.
         *
         * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
         *
         * @param field the field with the bad input
         * @param hint  what the user should do instead
         */
        void showInvalid(JTextField field, String hint) {
            clearResults();
            field.setBorder(BorderFactory.createLineBorder(ERROR_COLOR, 2));
            field.requestFocusInWindow();
            field.selectAll();
            setStatus(INVALID + " - " + hint, ERROR_COLOR);
        }

        /**
         * Clears the results and shows a no-results message.
         *
         * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
         *
         * @param message e.g. "No data found" or "No restaurants found"
         */
        void showEmpty(String message) {
            clearResults();
            setStatus(message, EMPTY_COLOR);
        }

        /**
         * Shows a success message in the status line.
         *
         * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
         *
         * @param message e.g. "3 restaurants found"
         */
        void showFound(String message) {
            setStatus(message, SUCCESS_COLOR);
        }

        /**
         * Replaces the table's rows with the given rows.
         *
         * <p><b>Feature:</b> Every GUI page that shows a table (Part 2.3): Part 1 options 2 and 3, Part 2.1 Features 1 to 6.
         *
         * @param rows the rows to show, one array per row
         */
        void showRows(List<Object[]> rows) {
            clearResults();
            for (Object[] row : rows) {
                model.addRow(row);
            }
        }

        /**
         * Shows text in the text area and scrolls back to the top.
         *
         * <p><b>Feature:</b> Part 1, option 1 (Show inspection for restaurant). It is the only page that shows text instead of a table.
         *
         * @param text the text to show
         */
        void showDetail(String text) {
            detail.setText(text);
            detail.setCaretPosition(0);
        }

        /**
         * Removes every table row and clears the text area.
         *
         * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
         */
        private void clearResults() {
            if (model != null) {
                model.setRowCount(0);
            }
            if (detail != null) {
                detail.setText("");
            }
        }

        /**
         * Sets the status line's text and color.
         *
         * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
         *
         * @param text  the message
         * @param color red for errors, amber for no results, green for success
         */
        private void setStatus(String text, Color color) {
            status.setText(text);
            status.setForeground(color);
        }
    }

    // ---------------------------------------------------------------------- main

    /**
     * Starts the GUI: loads the three CSV files and opens the window.
     * If the files can't be loaded, shows an error dialog instead.
     *
     * <p><b>Feature:</b> All GUI pages (Part 2.3): Part 1 options 1 to 3 and Part 2.1 Features 1 to 6.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // keep the default look and feel
            }

            RestaurantProcessor processor;
            try {
                processor = new RestaurantProcessor(
                        new RatingReader("ratings.csv"),
                        new InspectionReader("inspections.csv"),
                        new ZipCodeReader("nyc-zip-codes.csv"));
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "Could not load the data files: " + e.getMessage()
                                + "\nRun the app from the folder that contains the CSV files.",
                        "Startup error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            new AppGUI(processor).setVisible(true);
        });
    }
}
