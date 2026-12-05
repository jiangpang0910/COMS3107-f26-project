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
 * Graphical user interface for the NYC restaurant app.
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

    private void addFeature(List<String> names, String name, FeatureView view) {
        names.add(name);
        cardPanel.add(view.panel, name);
    }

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

    /** Returns the trimmed text, or null (after flagging the field) if it is blank. */
    private static String required(FeatureView v, JTextField field, String hint) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            v.showInvalid(field, hint);
            return null;
        }
        return text;
    }

    /** Returns the int in [min, max], or null (after flagging the field) if invalid. */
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

    /** Returns a review rating in [0, 5.0], or null (after flagging the field) if invalid. */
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

    /** Returns "A", "B" or "C", or null (after flagging the field) if invalid. */
    private static String gradeValue(FeatureView v, JTextField field) {
        String text = field.getText().trim().toUpperCase();
        if (text.equals("A") || text.equals("B") || text.equals("C")) {
            return text;
        }
        v.showInvalid(field, "inspection grade must be A, B, or C");
        return null;
    }

    // ------------------------------------------------------------------- results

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

    private static Object[] summaryRow(RestaurantSummary s) {
        return new Object[]{s.restaurant, s.street, s.zip, s.cuisine,
                s.rating, s.priceLevel, s.inspectionGrade, s.inspectionScore};
    }

    private static String countLabel(int count) {
        return count + (count == 1 ? " restaurant found" : " restaurants found");
    }

    private static String[] withGroupColumn(String groupName) {
        String[] columns = new String[SUMMARY_COLUMNS.length + 1];
        columns[0] = groupName;
        System.arraycopy(SUMMARY_COLUMNS, 0, columns, 1, SUMMARY_COLUMNS.length);
        return columns;
    }

    /** "central harlem" -> "Central Harlem"; only used for display. */
    private static String titleCase(String text) {
        StringBuilder out = new StringBuilder(text.length());
        boolean capitalizeNext = true;
        for (char ch : text.toCharArray()) {
            out.append(capitalizeNext ? Character.toUpperCase(ch) : ch);
            capitalizeNext = !Character.isLetterOrDigit(ch) && ch != '\'';
        }
        return out.toString();
    }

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

    /** The form, results and status line for a single feature. */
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

        /** Adds a labelled text field to the form; Enter in the field runs the search. */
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

        /** Places the Search button after the last field and wires it to the action. */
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

        void showInvalid(JTextField field, String hint) {
            clearResults();
            field.setBorder(BorderFactory.createLineBorder(ERROR_COLOR, 2));
            field.requestFocusInWindow();
            field.selectAll();
            setStatus(INVALID + " - " + hint, ERROR_COLOR);
        }

        void showEmpty(String message) {
            clearResults();
            setStatus(message, EMPTY_COLOR);
        }

        void showFound(String message) {
            setStatus(message, SUCCESS_COLOR);
        }

        void showRows(List<Object[]> rows) {
            clearResults();
            for (Object[] row : rows) {
                model.addRow(row);
            }
        }

        void showDetail(String text) {
            detail.setText(text);
            detail.setCaretPosition(0);
        }

        private void clearResults() {
            if (model != null) {
                model.setRowCount(0);
            }
            if (detail != null) {
                detail.setText("");
            }
        }

        private void setStatus(String text, Color color) {
            status.setText(text);
            status.setForeground(color);
        }
    }

    // ---------------------------------------------------------------------- main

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
