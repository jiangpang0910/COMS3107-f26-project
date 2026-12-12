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
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Part 2.3: one shared form for the original and new restaurant features. */
public class AppGUI extends JFrame {
    private static final String[] FEATURES = {
            "Inspection for Restaurant", "Restaurant Info", "Restaurants in Neighborhood",
            "Neighborhood & Cuisine", "Best by Cuisine", "Neighborhood Report",
            "Restaurants by Price", "Top N Restaurants", "Restaurants by Cuisine"};
    private static final String[] TITLES = {
            "Inspection for Restaurant", "Restaurant Info", "Restaurants in Neighborhood",
            "Search by Neighborhood and Cuisine", "Best Restaurants by Cuisine",
            "Neighborhood Report", "Restaurants by Price Level",
            "Top N Restaurants by Grade and Rating", "Restaurants by Cuisine"};
    private static final String[] SUMMARY_COLUMNS =
            {"Name", "Street", "Zip", "Cuisine", "Rating", "Price", "Grade", "Score"};
    private static final String NO_DATA = "No data found";
    private static final String NO_RESTAURANTS = "No restaurants found";
    private static final Color ERROR_COLOR = new Color(0xB0, 0x00, 0x20);
    private static final Color EMPTY_COLOR = new Color(0x8A, 0x5A, 0x00);
    private static final Color SUCCESS_COLOR = new Color(0x1B, 0x5E, 0x20);

    private RestaurantProcessor processor;
    private final JList<String> sidebar = new JList<>(FEATURES);
    private final JPanel page = new JPanel(new BorderLayout(0, 12));
    private final JPanel form = new JPanel(new GridBagLayout());
    private final JLabel title = new JLabel();
    private final JLabel status = new JLabel(" ");
    private final JButton searchButton = new JButton("Search");
    private final List<JTextField> fields = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel();
    private final JTable table = new JTable(model);
    private final JTextArea detail = new JTextArea();
    private final JScrollPane results = new JScrollPane();
    private Border normalBorder;
    private int feature;
    private boolean busy;
    private boolean closed;

    public AppGUI(RestaurantProcessor processor) {
        super("NYC Restaurant Explorer");
        if (processor == null) {
            throw new IllegalArgumentException("Processor must not be null.");
        }
        this.processor = processor;
        buildWindow();
    }

    private AppGUI() {
        super("NYC Restaurant Explorer");
        buildWindow();
        loadData();
    }

    private void buildWindow() {
        sidebar.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sidebar.setFixedCellWidth(230);
        sidebar.setFixedCellHeight(34);
        sidebar.setBackground(new Color(0xF3, 0xF4, 0xF6));
        sidebar.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        DefaultListCellRenderer cell = new DefaultListCellRenderer();
        sidebar.setCellRenderer((list, value, index, selected, focused) -> {
            JLabel label = (JLabel) cell.getListCellRendererComponent(list, value, index, selected, focused);
            label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            return label;
        });
        sidebar.setSelectedIndex(0);
        sidebar.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !busy) {
                showFeature(sidebar.getSelectedIndex());
            }
        });

        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(title);
        header.add(Box.createVerticalStrut(14));
        header.add(form);

        table.setDefaultEditor(Object.class, null);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        detail.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        detail.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        status.setFont(status.getFont().deriveFont(Font.BOLD));
        searchButton.addActionListener(event -> search());

        page.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        page.add(header, BorderLayout.NORTH);
        page.add(results, BorderLayout.CENTER);
        page.add(status, BorderLayout.SOUTH);
        JPanel center = new JPanel(new BorderLayout());
        center.add(page, BorderLayout.CENTER);
        JPanel content = new JPanel(new BorderLayout());
        content.add(new JScrollPane(sidebar), BorderLayout.WEST);
        content.add(center, BorderLayout.CENTER);
        setContentPane(content);
        showFeature(0);
        setBusy(processor == null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 680);
        setMinimumSize(new Dimension(900, 480));
        setLocationRelativeTo(null);
    }

    private void showFeature(int selected) {
        feature = selected;
        title.setText(TITLES[selected]);
        fields.clear();
        form.removeAll();
        clearResults();
        setStatus(" ", Color.DARK_GRAY);

        if (selected <= 1) {
            addField("Restaurant name");
        } else if (selected == 8) {
            addField("Cuisine");
        } else {
            addField("Neighborhood");
        }
        if (selected == 3) {
            addField("Cuisine");
        } else if (selected == 6) {
            addField("Max price level (1-4)");
        } else if (selected == 7) {
            addField("Min review rating (0-5.0)");
            addField("Min inspection grade (A, B, C)");
            addField("Number of restaurants (N)");
        }
        GridBagConstraints button = new GridBagConstraints();
        button.gridx = 2;
        button.gridy = fields.size() - 1;
        button.insets = new Insets(3, 0, 3, 0);
        form.add(searchButton, button);

        String[] columns = SUMMARY_COLUMNS;
        if (selected == 4) {
            columns = withGroupColumn("Best for");
        } else if (selected == 5) {
            columns = new String[]{"Metric", "Value"};
        } else if (selected == 8) {
            columns = withGroupColumn("Neighborhood");
        }
        model.setColumnIdentifiers(columns);
        sizeColumns();
        results.setViewportView(selected == 0 ? detail : table);
        page.revalidate();
        page.repaint();
    }

    private void addField(String label) {
        JTextField field = new JTextField(22);
        field.addActionListener(event -> searchButton.doClick(0));
        normalBorder = field.getBorder();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = fields.size();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 0, 3, 10);
        form.add(new JLabel(label + ":"), c);
        c.gridx = 1;
        form.add(field, c);
        fields.add(field);
    }

    private void search() {
        if (busy) {
            return;
        }
        clearResults();
        for (JTextField field : fields) {
            field.setBorder(normalBorder);
        }
        String[] input = new String[fields.size()];
        for (int i = 0; i < fields.size(); i++) {
            input[i] = fields.get(i).getText().trim();
        }
        if (input[0].isEmpty()) {
            String hint = feature <= 1 ? "enter a restaurant name"
                    : feature == 8 ? "enter a cuisine type" : "enter a neighborhood name";
            showInvalid(0, hint);
            return;
        }
        if (feature == 3 && input[1].isEmpty()) {
            showInvalid(1, "enter a cuisine type");
            return;
        }

        Integer price;
        if (feature == 6) {
            price = readInteger(1, 1, 4, "price level must be a whole number from 1 to 4");
        } else {
            price = 0;
        }
        if (price == null) {
            return;
        }
        Double rating;
        if (feature == 7) {
            rating = readRating(1);
        } else {
            rating = 0.0;
        }
        if (rating == null) {
            return;
        }
        String grade = feature == 7 ? input[2].toUpperCase() : "";
        if (feature == 7 && !grade.equals("A") && !grade.equals("B") && !grade.equals("C")) {
            showInvalid(2, "inspection grade must be A, B, or C");
            return;
        }
        Integer count;
        if (feature == 7) {
            count = readInteger(3, 1, Integer.MAX_VALUE, "number of restaurants must be a positive whole number");
        } else {
            count = 0;
        }
        if (count == null) {
            return;
        }

        int selected = feature;
        setBusy(true);
        setStatus("Searching...", Color.DARK_GRAY);
        startWorker(() -> {
            try {
                Runnable display = findResults(selected, input, price, rating, grade, count);
                finishSearch(display);
            } catch (RuntimeException error) {
                finishSearch(() -> setStatus("Error: " + error.getMessage(), ERROR_COLOR));
            }
        });
    }

    // Processor calls run on the worker; the returned action displays their results.
    private Runnable findResults(int selected, String[] input, int price,
                                 double rating, String grade, int count) {
        switch (selected) {
            case 0: {
                Optional<Inspection> inspection = processor.getInspectionForRestaurant(input[0]);
                return () -> showInspection(inspection);
            }
            case 1: {
                Optional<RestaurantSummary> summary = processor.getRestaurantInfo(input[0]);
                return () -> {
                    if (summary.isEmpty()) {
                        showEmpty(NO_DATA);
                    } else {
                        showSummaries(List.of(summary.get()), NO_DATA);
                    }
                };
            }
            case 2: {
                List<RestaurantSummary> restaurants = processor.getRestaurantsInNeighborhood(input[0]);
                return () -> showSummaries(restaurants, NO_DATA);
            }
            // Part 2.1, Features 1-6.
            case 3: {
                List<RestaurantSummary> restaurants =
                        processor.getRestaurantsByNeighborhoodAndCuisine(input[0], input[1]);
                return () -> showSummaries(restaurants, NO_RESTAURANTS);
            }
            case 4: {
                Map<String, List<RestaurantSummary>> groups = processor.getBestRestaurantsByCuisine(input[0]);
                return () -> showGrouped(groups, "cuisine", "cuisines");
            }
            case 5: {
                NeighborhoodReport report = processor.getNeighborhoodReport(input[0]);
                return () -> showReport(report, input[0]);
            }
            case 6: {
                List<RestaurantSummary> restaurants = processor.getRestaurantsByPrice(input[0], price);
                return () -> showSummaries(restaurants, NO_RESTAURANTS);
            }
            case 7: {
                List<RestaurantSummary> restaurants = processor.getTopRestaurants(input[0], rating, grade, count);
                return () -> showSummaries(restaurants, NO_RESTAURANTS);
            }
            case 8: {
                Map<String, List<RestaurantSummary>> groups = processor.getRestaurantsByCuisine(input[0]);
                return () -> showGrouped(groups, "neighborhood", "neighborhoods");
            }
            default:
                throw new IllegalArgumentException("Unknown feature.");
        }
    }

    private void finishSearch(Runnable display) {
        SwingUtilities.invokeLater(() -> {
            if (closed) {
                return;
            }
            try {
                display.run();
            } finally {
                setBusy(false);
            }
        });
    }

    private void loadData() {
        setStatus("Loading...", Color.DARK_GRAY);
        startWorker(() -> {
            try {
                RestaurantProcessor loaded = new RestaurantProcessor(
                        new RatingReader("ratings.csv"), new InspectionReader("inspections.csv"),
                        new ZipCodeReader("nyc-zip-codes.csv"));
                finishSearch(() -> {
                    processor = loaded;
                    setStatus("Ready", SUCCESS_COLOR);
                });
            } catch (RuntimeException error) {
                finishSearch(() -> setStatus("Could not load the data files: " + error.getMessage()
                        + ". Run from the folder containing the CSV files.", ERROR_COLOR));
            }
        });
    }

    private void startWorker(Runnable work) {
        Thread worker = new Thread(work, "restaurant-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private void setBusy(boolean value) {
        busy = value;
        boolean enabled = !value && processor != null;
        sidebar.setEnabled(enabled);
        searchButton.setEnabled(enabled);
        for (JTextField field : fields) {
            field.setEnabled(enabled);
        }
    }

    private Integer readInteger(int index, int minimum, int maximum, String hint) {
        try {
            int value = Integer.parseInt(fields.get(index).getText().trim());
            if (value >= minimum && value <= maximum) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // The invalid-input message is shared with the range check.
        }
        showInvalid(index, hint);
        return null;
    }

    private Double readRating(int index) {
        try {
            double value = Double.parseDouble(fields.get(index).getText().trim());
            if (value >= 0 && value <= 5) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // The invalid-input message is shared with the range check.
        }
        showInvalid(index, "review rating must be a number from 0 to 5.0");
        return null;
    }

    private void showInvalid(int index, String hint) {
        JTextField field = fields.get(index);
        field.setBorder(BorderFactory.createLineBorder(ERROR_COLOR, 2));
        field.requestFocusInWindow();
        field.selectAll();
        setStatus("Invalid selection - " + hint, ERROR_COLOR);
    }

    private void showInspection(Optional<Inspection> result) {
        if (result.isEmpty()) {
            showEmpty(NO_DATA);
            return;
        }
        Inspection i = result.get();
        detail.setText("Restaurant:      " + i.restaurant
                + "\nLocation:        " + i.street + ", " + i.borough + " " + i.zip
                + "\nGrade:           " + i.grade + "\nScore:           " + i.score
                + "\nGrade date:      " + i.gradeDate + "\nCritical flag:   " + i.flag
                + "\n\nViolation:\n" + i.violation);
        detail.setCaretPosition(0);
        setStatus("Inspection found", SUCCESS_COLOR);
    }

    private void showReport(NeighborhoodReport report, String neighborhood) {
        if (report == null) {
            showEmpty(NO_RESTAURANTS);
            return;
        }
        List<String> cuisines = new ArrayList<>();
        for (String cuisine : report.mostCommonCuisines) {
            cuisines.add(titleCase(cuisine));
        }
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"Number of restaurants", report.restaurantCount});
        rows.add(new Object[]{"Average review rating", String.format("%.2f", report.averageRating)});
        rows.add(new Object[]{"Average inspection score", report.averageInspectionScore == null
                ? "N/A" : String.format("%.2f", report.averageInspectionScore)});
        rows.add(new Object[]{"Average price level", String.format("%.2f", report.averagePriceLevel)});
        rows.add(new Object[]{cuisines.size() == 1 ? "Most common cuisine" : "Most common cuisines",
                String.join(", ", cuisines)});
        showRows(rows);
        setStatus("Report for " + titleCase(neighborhood), SUCCESS_COLOR);
    }

    private void showSummaries(List<RestaurantSummary> restaurants, String emptyMessage) {
        if (restaurants == null || restaurants.isEmpty()) {
            showEmpty(emptyMessage);
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            rows.add(summaryRow(restaurant));
        }
        showRows(rows);
        setStatus(countLabel(rows.size()), SUCCESS_COLOR);
    }

    private void showGrouped(Map<String, List<RestaurantSummary>> groups, String singular, String plural) {
        if (groups == null || groups.isEmpty()) {
            showEmpty(NO_RESTAURANTS);
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        for (String group : groups.keySet()) {
            boolean first = true;
            for (RestaurantSummary restaurant : groups.get(group)) {
                Object[] row = new Object[SUMMARY_COLUMNS.length + 1];
                row[0] = first ? titleCase(group) : "";
                Object[] summary = summaryRow(restaurant);
                for (int i = 0; i < summary.length; i++) {
                    row[i + 1] = summary[i];
                }
                rows.add(row);
                first = false;
            }
        }
        if (rows.isEmpty()) {
            showEmpty(NO_RESTAURANTS);
            return;
        }
        showRows(rows);
        setStatus(countLabel(rows.size()) + " in " + groups.size() + " "
                + (groups.size() == 1 ? singular : plural), SUCCESS_COLOR);
    }

    private void showRows(List<Object[]> rows) {
        String[] columns = new String[model.getColumnCount()];
        for (int i = 0; i < columns.length; i++) {
            columns[i] = model.getColumnName(i);
        }
        model.setDataVector(rows.toArray(new Object[rows.size()][]), columns);
        sizeColumns();
    }

    private void sizeColumns() {
        for (int i = 0; i < table.getColumnCount(); i++) {
            int width;
            switch (table.getColumnName(i)) {
                case "Name": width = 220; break;
                case "Street": width = 190; break;
                case "Cuisine":
                case "Best for": width = 140; break;
                case "Neighborhood": width = 160; break;
                case "Metric": width = 220; break;
                case "Value": width = 500; break;
                default: width = 65;
            }
            table.getColumnModel().getColumn(i).setPreferredWidth(width);
        }
    }

    private static Object[] summaryRow(RestaurantSummary s) {
        return new Object[]{s.restaurant, s.street, s.zip, s.cuisine,
                s.rating, s.priceLevel, s.inspectionGrade, s.inspectionScore};
    }

    private static String[] withGroupColumn(String name) {
        String[] columns = new String[SUMMARY_COLUMNS.length + 1];
        columns[0] = name;
        for (int i = 0; i < SUMMARY_COLUMNS.length; i++) {
            columns[i + 1] = SUMMARY_COLUMNS[i];
        }
        return columns;
    }

    private static String countLabel(int count) {
        return count + (count == 1 ? " restaurant found" : " restaurants found");
    }

    private static String titleCase(String text) {
        StringBuilder result = new StringBuilder();
        boolean capitalize = true;
        for (char c : text.toCharArray()) {
            result.append(capitalize ? Character.toUpperCase(c) : c);
            capitalize = !Character.isLetterOrDigit(c) && c != '\'';
        }
        return result.toString();
    }

    private void clearResults() {
        model.setRowCount(0);
        detail.setText("");
    }

    private void showEmpty(String message) {
        clearResults();
        setStatus(message, EMPTY_COLOR);
    }

    private void setStatus(String message, Color color) {
        status.setText(message);
        status.setForeground(color);
    }

    @Override
    public void dispose() {
        closed = true;
        super.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Keep Swing's default look and feel.
            }
            new AppGUI().setVisible(true);
        });
    }
}
