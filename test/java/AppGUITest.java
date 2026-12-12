import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;
import restaurant.ui.AppGUI;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.*;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests for AppGUI. They drive the real Swing components (sidebar, text fields,
 * Search button, results table, status line) without showing the window.
 *
 * Most tests use the small fixture in Part2TestData:
 *   Uptown (10001, 10002): alpha, Beta, Cafe, Deli, Zeta
 *   Downtown (10003):      Other
 * Deli has no inspection, so its grade and score are N/A.
 */
class AppGUITest {

    private static final String[] FEATURES = {
            "Inspection for Restaurant", "Restaurant Info", "Restaurants in Neighborhood",
            "Neighborhood & Cuisine", "Best by Cuisine", "Neighborhood Report",
            "Restaurants by Price", "Top N Restaurants", "Restaurants by Cuisine"};

    private static final String[] SUMMARY_COLUMNS =
            {"Name", "Street", "Zip", "Cuisine", "Rating", "Price", "Grade", "Score"};

    private static final Color ERROR_COLOR = new Color(0xB0, 0x00, 0x20);
    private static final Color EMPTY_COLOR = new Color(0x8A, 0x5A, 0x00);
    private static final Color SUCCESS_COLOR = new Color(0x1B, 0x5E, 0x20);

    private AppGUI gui;

    static {
        // On macOS, stop the test JVM from showing a Dock icon or taking focus
        // while the tests build (but never show) the window. Must run before AWT starts.
        System.setProperty("apple.awt.UIElement", "true");
    }

    @BeforeAll
    static void needsADisplay() {
        // JFrame cannot be created in a headless JVM (e.g. some CI servers).
        assumeFalse(GraphicsEnvironment.isHeadless(), "GUI tests need a display");
    }

    @BeforeEach
    void openGui() {
        gui = edt(() -> new AppGUI(Part2TestData.processor()));
    }

    @AfterEach
    void closeGui() {
        if (gui != null) {
            edt(() -> {
                gui.dispose();
                return null;
            });
        }
    }

    // =================================================================== window

    @Nested
    class Window {
        @Test
        void rejectsANullProcessor() {
            assertThrows(IllegalArgumentException.class, () -> edt(() -> new AppGUI(null)));
        }

        @Test
        void hasTitleSizeAndCloseBehaviour() {
            assertEquals("NYC Restaurant Explorer", gui.getTitle());
            assertEquals(JFrame.EXIT_ON_CLOSE, gui.getDefaultCloseOperation());
            assertEquals(new Dimension(1200, 680), gui.getSize());
            assertEquals(new Dimension(900, 480), gui.getMinimumSize());
            assertFalse(gui.isVisible(), "the constructor should not show the window");
        }

        @Test
        void sidebarListsEveryFeatureInOrder() {
            JList<?> sidebar = sidebar();
            ListModel<?> model = sidebar.getModel();
            assertEquals(FEATURES.length, model.getSize());
            for (int i = 0; i < FEATURES.length; i++) {
                assertEquals(FEATURES[i], model.getElementAt(i));
            }
            assertEquals(ListSelectionModel.SINGLE_SELECTION, sidebar.getSelectionMode());
        }

        @Test
        void firstFeatureIsSelectedAndShownAtStart() {
            assertEquals(0, sidebar().getSelectedIndex());
            assertEquals("Inspection for Restaurant", visiblePage().title());
        }

        @Test
        void selectingEachSidebarItemShowsItsOwnPage() {
            String[] pageTitles = {
                    "Inspection for Restaurant", "Restaurant Info", "Restaurants in Neighborhood",
                    "Search by Neighborhood and Cuisine", "Best Restaurants by Cuisine",
                    "Neighborhood Report", "Restaurants by Price Level",
                    "Top N Restaurants by Grade and Rating", "Restaurants by Cuisine"};
            for (int i = 0; i < FEATURES.length; i++) {
                Page page = open(FEATURES[i]);
                assertEquals(pageTitles[i], page.title());
                assertEquals(1, visibleCardCount(), "exactly one page should be visible");
            }
        }

        @Test
        void everyPageStartsEmptyWithNoStatus() {
            for (String feature : FEATURES) {
                Page page = open(feature);
                assertEquals(" ", page.status(), feature);
                if (page.table() != null) {
                    assertEquals(0, page.rowCount(), feature);
                } else {
                    assertEquals("", page.detailText(), feature);
                }
            }
        }

        @Test
        void eachPageHasTheRightFormFields() {
            assertEquals(List.of("Restaurant name:"), open("Inspection for Restaurant").labels());
            assertEquals(List.of("Restaurant name:"), open("Restaurant Info").labels());
            assertEquals(List.of("Neighborhood:"), open("Restaurants in Neighborhood").labels());
            assertEquals(List.of("Neighborhood:", "Cuisine:"), open("Neighborhood & Cuisine").labels());
            assertEquals(List.of("Neighborhood:"), open("Best by Cuisine").labels());
            assertEquals(List.of("Neighborhood:"), open("Neighborhood Report").labels());
            assertEquals(List.of("Neighborhood:", "Max price level (1-4):"),
                    open("Restaurants by Price").labels());
            assertEquals(List.of("Neighborhood:", "Min review rating (0-5.0):",
                            "Min inspection grade (A, B, C):", "Number of restaurants (N):"),
                    open("Top N Restaurants").labels());
            assertEquals(List.of("Cuisine:"), open("Restaurants by Cuisine").labels());
        }

        @Test
        void inspectionPageUsesAReadOnlyTextAreaInsteadOfATable() {
            Page page = open("Inspection for Restaurant");
            assertNull(page.table());
            assertFalse(page.detail().isEditable());
        }

        @Test
        void tablesHaveTheExpectedColumns() {
            assertArrayEquals(SUMMARY_COLUMNS, open("Restaurant Info").columns());
            assertArrayEquals(SUMMARY_COLUMNS, open("Restaurants in Neighborhood").columns());
            assertArrayEquals(SUMMARY_COLUMNS, open("Neighborhood & Cuisine").columns());
            assertArrayEquals(SUMMARY_COLUMNS, open("Restaurants by Price").columns());
            assertArrayEquals(SUMMARY_COLUMNS, open("Top N Restaurants").columns());
            assertArrayEquals(withFirst("Best for"), open("Best by Cuisine").columns());
            assertArrayEquals(withFirst("Neighborhood"), open("Restaurants by Cuisine").columns());
            assertArrayEquals(new String[]{"Metric", "Value"}, open("Neighborhood Report").columns());
        }

        @Test
        void tableCellsCannotBeEditedAndColumnsCannotBeReordered() {
            Page page = open("Restaurants in Neighborhood");
            page.search("Uptown");
            assertTrue(page.rowCount() > 0);
            JTable table = page.table();
            for (int c = 0; c < table.getColumnCount(); c++) {
                int column = c;
                assertFalse(edt(() -> table.editCellAt(0, column)), "column " + c + " should be read-only");
            }
            assertFalse(table.getTableHeader().getReorderingAllowed());
        }

        @Test
        void tableColumnsFillTheWindowWidth() {
            assertNotEquals(JTable.AUTO_RESIZE_OFF, open("Restaurants by Cuisine").table().getAutoResizeMode());
        }
    }

    // ======================================================== original features

    @Nested
    class InspectionForRestaurant {
        @Test
        void showsTheInspectionDetails() {
            Page page = open("Inspection for Restaurant");
            page.search("alpha");
            String text = page.detailText();
            assertTrue(text.contains("Restaurant:      alpha"), text);
            assertTrue(text.contains("Location:        Broadway, Manhattan 10001"), text);
            assertTrue(text.contains("Grade:           A"), text);
            assertTrue(text.contains("Score:           10"), text);
            assertTrue(text.contains("Violation:"), text);
            page.assertStatus("Inspection found", SUCCESS_COLOR);
        }

        @Test
        void matchesIgnoringCaseAndSurroundingSpaces() {
            Page page = open("Inspection for Restaurant");
            page.search("   ALPHA   ");
            assertTrue(page.detailText().contains("Restaurant:      alpha"));
            page.assertStatus("Inspection found", SUCCESS_COLOR);
        }

        @Test
        void scrollsTheDetailBackToTheTop() {
            Page page = open("Inspection for Restaurant");
            page.search("alpha");
            assertEquals(0, page.detail().getCaretPosition());
        }

        @Test
        void unknownRestaurantShowsNoDataFound() {
            Page page = open("Inspection for Restaurant");
            page.search("Nobody");
            page.assertStatus("No data found", EMPTY_COLOR);
            assertEquals("", page.detailText());
        }

        @Test
        void restaurantWithRatingButNoInspectionShowsNoDataFound() {
            Page page = open("Inspection for Restaurant");
            page.search("Deli");
            page.assertStatus("No data found", EMPTY_COLOR);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t", "     "})
        void blankNameIsAnInvalidSelection(String blank) {
            Page page = open("Inspection for Restaurant");
            page.search(blank);
            page.assertInvalid(0, "enter a restaurant name");
        }

        @Test
        void aNotFoundSearchClearsThePreviousDetail() {
            Page page = open("Inspection for Restaurant");
            page.search("alpha");
            assertFalse(page.detailText().isEmpty());
            page.search("Nobody");
            assertEquals("", page.detailText());
        }

        @Test
        void anInvalidSearchClearsThePreviousDetail() {
            Page page = open("Inspection for Restaurant");
            page.search("alpha");
            page.search("");
            assertEquals("", page.detailText());
        }
    }

    @Nested
    class RestaurantInfo {
        @Test
        void showsOneRowWithEveryColumn() {
            Page page = open("Restaurant Info");
            page.search("zeta");
            assertEquals(1, page.rowCount());
            assertArrayEquals(new Object[]{"Zeta", "Broadway", "10001", "Pizza", "4", "2", "B", "20"},
                    page.row(0));
            page.assertStatus("1 restaurant found", SUCCESS_COLOR);
        }

        @Test
        void restaurantWithoutInspectionShowsNotAvailable() {
            Page page = open("Restaurant Info");
            page.search("DELI");
            assertArrayEquals(new Object[]{"Deli", "N/A", "10001", "Deli", "2", "2", "N/A", "N/A"},
                    page.row(0));
        }

        @Test
        void restaurantOutsideEveryNeighborhoodIsStillFound() {
            Page page = open("Restaurant Info");
            page.search("Unknown ZIP");
            assertEquals("Unknown ZIP", page.cell(0, 0));
        }

        @Test
        void unknownRestaurantShowsNoDataFound() {
            Page page = open("Restaurant Info");
            page.search("Nobody");
            page.assertStatus("No data found", EMPTY_COLOR);
            assertEquals(0, page.rowCount());
        }

        @Test
        void partialNamesDoNotMatch() {
            Page page = open("Restaurant Info");
            page.search("alp");
            page.assertStatus("No data found", EMPTY_COLOR);
        }

        @Test
        void blankNameIsAnInvalidSelection() {
            Page page = open("Restaurant Info");
            page.search("  ");
            page.assertInvalid(0, "enter a restaurant name");
        }
    }

    @Nested
    class RestaurantsInNeighborhood {
        @Test
        void listsEveryRestaurantSortedByName() {
            Page page = open("Restaurants in Neighborhood");
            page.search("Uptown");
            assertEquals(List.of("alpha", "Beta", "Cafe", "Deli", "Zeta"), page.column(0));
            page.assertStatus("5 restaurants found", SUCCESS_COLOR);
        }

        @Test
        void matchesIgnoringCaseAndSpaces() {
            Page page = open("Restaurants in Neighborhood");
            page.search("  uPtOwN ");
            assertEquals(5, page.rowCount());
        }

        @Test
        void singleResultUsesSingularWording() {
            Page page = open("Restaurants in Neighborhood");
            page.search("Downtown");
            page.assertStatus("1 restaurant found", SUCCESS_COLOR);
        }

        @Test
        void unknownNeighborhoodShowsNoDataFound() {
            Page page = open("Restaurants in Neighborhood");
            page.search("Atlantis");
            page.assertStatus("No data found", EMPTY_COLOR);
            assertEquals(0, page.rowCount());
        }

        @Test
        void blankNeighborhoodIsAnInvalidSelection() {
            Page page = open("Restaurants in Neighborhood");
            page.search("");
            page.assertInvalid(0, "enter a neighborhood name");
        }

        @Test
        void aNewSearchReplacesTheOldRowsInsteadOfAppending() {
            Page page = open("Restaurants in Neighborhood");
            page.search("Uptown");
            page.search("Downtown");
            assertEquals(List.of("Other"), page.column(0));
        }
    }

    // ============================================================= new features

    @Nested
    class NeighborhoodAndCuisine {
        @Test
        void listsMatchingRestaurantsSortedByName() {
            Page page = open("Neighborhood & Cuisine");
            page.search("Uptown", "Pizza");
            assertEquals(List.of("alpha", "Beta", "Zeta"), page.column(0));
            page.assertStatus("3 restaurants found", SUCCESS_COLOR);
        }

        @Test
        void cuisineMatchesIgnoringCase() {
            Page page = open("Neighborhood & Cuisine");
            page.search("uptown", "  PIZZA ");
            assertEquals(3, page.rowCount());
        }

        @Test
        void noMatchShowsNoRestaurantsFound() {
            Page page = open("Neighborhood & Cuisine");
            page.search("Downtown", "Cafe");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
        }

        @Test
        void unknownNeighborhoodShowsNoRestaurantsFound() {
            Page page = open("Neighborhood & Cuisine");
            page.search("Atlantis", "Pizza");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
        }

        @Test
        void blankNeighborhoodIsFlaggedFirst() {
            Page page = open("Neighborhood & Cuisine");
            page.search("", "");
            page.assertInvalid(0, "enter a neighborhood name");
            assertFalse(page.isFlagged(1), "only the first bad field is flagged");
        }

        @Test
        void blankCuisineIsAnInvalidSelection() {
            Page page = open("Neighborhood & Cuisine");
            page.search("Uptown", " ");
            page.assertInvalid(1, "enter a cuisine type");
        }
    }

    @Nested
    class BestByCuisine {
        @Test
        void showsTheBestRestaurantsForEachCuisineGrouped() {
            Page page = open("Best by Cuisine");
            page.search("Uptown");
            // Group name only on the first row of each group; ties (alpha and Beta, both 5) both shown.
            assertEquals(List.of("Cafe", "Deli", "Pizza", ""), page.column(0));
            assertEquals(List.of("Cafe", "Deli", "alpha", "Beta"), page.column(1));
            page.assertStatus("4 restaurants found in 3 cuisines", SUCCESS_COLOR);
        }

        @Test
        void singleGroupUsesSingularWording() {
            Page page = open("Best by Cuisine");
            page.search("Downtown");
            page.assertStatus("1 restaurant found in 1 cuisine", SUCCESS_COLOR);
            assertEquals("Pizza", page.cell(0, 0));
        }

        @Test
        void unknownNeighborhoodShowsNoRestaurantsFound() {
            Page page = open("Best by Cuisine");
            page.search("Atlantis");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
        }

        @Test
        void blankNeighborhoodIsAnInvalidSelection() {
            Page page = open("Best by Cuisine");
            page.search("");
            page.assertInvalid(0, "enter a neighborhood name");
        }
    }

    @Nested
    class NeighborhoodReportPage {
        @Test
        void showsEveryMetric() {
            Page page = open("Neighborhood Report");
            page.search("uptown");
            assertEquals(List.of("Number of restaurants", "Average review rating",
                    "Average inspection score", "Average price level", "Most common cuisine"), page.column(0));
            // ratings 4,5,5,3,2; scores 20,10,30,0 (Deli has none); prices 2,4,1,3,2; 3 pizza places
            assertEquals(List.of(5, "3.80", "15.00", "2.40", "Pizza"), page.column(1));
            page.assertStatus("Report for Uptown", SUCCESS_COLOR);
        }

        @Test
        void unknownNeighborhoodShowsNoRestaurantsFound() {
            Page page = open("Neighborhood Report");
            page.search("Atlantis");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
            assertEquals(0, page.rowCount());
        }

        @Test
        void blankNeighborhoodIsAnInvalidSelection() {
            Page page = open("Neighborhood Report");
            page.search("   ");
            page.assertInvalid(0, "enter a neighborhood name");
        }
    }

    @Nested
    class RestaurantsByPrice {
        @Test
        void listsRestaurantsAtOrBelowThePriceMostExpensiveFirst() {
            Page page = open("Restaurants by Price");
            page.search("Uptown", "2");
            assertEquals(List.of("2", "2", "1"), page.column(5));
            assertEquals(List.of("Deli", "Zeta", "Beta"), page.column(0));
            page.assertStatus("3 restaurants found", SUCCESS_COLOR);
        }

        @Test
        void boundaryPricesOneAndFourAreAccepted() {
            Page page = open("Restaurants by Price");
            page.search("Uptown", "1");
            assertEquals(List.of("Beta"), page.column(0));
            page.search("Uptown", "4");
            assertEquals(5, page.rowCount());
            assertEquals("4", page.cell(0, 5));
        }

        @Test
        void priceWithSurroundingSpacesIsAccepted() {
            Page page = open("Restaurants by Price");
            page.search("Uptown", "  3  ");
            assertEquals(4, page.rowCount());
        }

        @Test
        void noMatchShowsNoRestaurantsFound() {
            Page page = open("Restaurants by Price");
            page.search("Atlantis", "4");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "0", "5", "-1", "10", "abc", "2.5", "2.0", "$$",
                "1e1", "4 4", "99999999999", "one"})
        void outOfRangeOrNonNumericPriceIsAnInvalidSelection(String price) {
            Page page = open("Restaurants by Price");
            page.search("Uptown", price);
            page.assertInvalid(1, "price level must be a whole number from 1 to 4");
            assertEquals(0, page.rowCount());
        }

        @Test
        void blankNeighborhoodIsFlaggedBeforeABadPrice() {
            Page page = open("Restaurants by Price");
            page.search("", "9");
            page.assertInvalid(0, "enter a neighborhood name");
            assertFalse(page.isFlagged(1));
        }
    }

    @Nested
    class TopNRestaurants {
        @Test
        void appliesRatingAndGradeThresholds() {
            Page page = open("Top N Restaurants");
            page.search("Uptown", "4", "B", "10");
            assertEquals(List.of("alpha", "Zeta"), page.column(0));
            page.assertStatus("2 restaurants found", SUCCESS_COLOR);
        }

        @Test
        void stopsAtN() {
            Page page = open("Top N Restaurants");
            page.search("Uptown", "0", "C", "1");
            assertEquals(1, page.rowCount());
            page.assertStatus("1 restaurant found", SUCCESS_COLOR);
        }

        @Test
        void lowercaseGradeAndSpacesAreAccepted() {
            Page page = open("Top N Restaurants");
            page.search(" uptown ", " 4 ", " b ", " 10 ");
            assertEquals(List.of("alpha", "Zeta"), page.column(0));
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "5", "5.0", "4.5", ".5", "0.0", "3", "1e0", "4.", "+3"})
        void acceptsRatingsFromZeroToFive(String rating) {
            Page page = open("Top N Restaurants");
            page.search("Uptown", rating, "C", "10");
            assertFalse(page.status().startsWith("Invalid selection"), rating + " -> " + page.status());
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "-1", "-0.5", "5.1", "5.0001", "6", "abc", "NaN", "Infinity",
                "4,5", "four"})
        void badRatingIsAnInvalidSelection(String rating) {
            Page page = open("Top N Restaurants");
            page.search("Uptown", rating, "A", "3");
            page.assertInvalid(1, "review rating must be a number from 0 to 5.0");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "D", "F", "Z", "AB", "A+", "1", "P", "N/A"})
        void badGradeIsAnInvalidSelection(String grade) {
            Page page = open("Top N Restaurants");
            page.search("Uptown", "4", grade, "3");
            page.assertInvalid(2, "inspection grade must be A, B, or C");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "0", "-1", "abc", "1.5", "2147483648", "three"})
        void badCountIsAnInvalidSelection(String n) {
            Page page = open("Top N Restaurants");
            page.search("Uptown", "4", "A", n);
            page.assertInvalid(3, "number of restaurants must be a positive whole number");
        }

        @Test
        void largestIntCountIsAccepted() {
            Page page = open("Top N Restaurants");
            page.search("Uptown", "0", "C", String.valueOf(Integer.MAX_VALUE));
            // Deli (no inspection) and Cafe (grade Z) never qualify, whatever the rating.
            assertEquals(List.of("alpha", "Beta", "Zeta"), page.column(0));
        }

        @Test
        void fieldsAreCheckedInOrderAndOnlyTheFirstBadOneIsFlagged() {
            Page page = open("Top N Restaurants");
            page.search("", "9", "Z", "0");
            page.assertInvalid(0, "enter a neighborhood name");
            page.search("Uptown", "9", "Z", "0");
            page.assertInvalid(1, "review rating must be a number from 0 to 5.0");
            assertFalse(page.isFlagged(0), "fixed field should lose its red border");
            page.search("Uptown", "4", "Z", "0");
            page.assertInvalid(2, "inspection grade must be A, B, or C");
            page.search("Uptown", "4", "A", "0");
            page.assertInvalid(3, "number of restaurants must be a positive whole number");
        }

        @Test
        void noMatchShowsNoRestaurantsFound() {
            Page page = open("Top N Restaurants");
            page.search("Downtown", "5", "A", "10");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
        }
    }

    @Nested
    class RestaurantsByCuisine {
        @Test
        void groupsByNeighborhoodAlphabetically() {
            Page page = open("Restaurants by Cuisine");
            page.search("pizza");
            assertEquals(List.of("Downtown", "Uptown", "", ""), page.column(0));
            assertEquals(List.of("Other", "alpha", "Beta", "Zeta"), page.column(1));
            page.assertStatus("4 restaurants found in 2 neighborhoods", SUCCESS_COLOR);
        }

        @Test
        void restaurantsWhoseZipIsInNoNeighborhoodAreLeftOut() {
            Page page = open("Restaurants by Cuisine");
            page.search("Pizza");
            assertFalse(page.column(1).contains("Unknown ZIP"));
        }

        @Test
        void singleGroupUsesSingularWording() {
            Page page = open("Restaurants by Cuisine");
            page.search("CAFE");
            page.assertStatus("1 restaurant found in 1 neighborhood", SUCCESS_COLOR);
        }

        @Test
        void unknownCuisineShowsNoRestaurantsFound() {
            Page page = open("Restaurants by Cuisine");
            page.search("Martian");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
        }

        @Test
        void blankCuisineIsAnInvalidSelection() {
            Page page = open("Restaurants by Cuisine");
            page.search("");
            page.assertInvalid(0, "enter a cuisine type");
        }
    }

    // ===================================================== shared form behaviour

    @Nested
    class FormBehaviour {
        @Test
        void pressingEnterInAnyFieldRunsTheSearch() {
            Page page = open("Top N Restaurants");
            page.type("Uptown", "4", "B", "10");
            for (int i = 0; i < 4; i++) {
                page.clear();
                page.pressEnter(i);
                assertEquals(2, page.rowCount(), "Enter in field " + i);
            }
        }

        @Test
        void invalidFieldGetsARedBorderThatIsRemovedOnTheNextSearch() {
            Page page = open("Restaurants by Price");
            Object normal = page.field(1).getBorder();
            page.search("Uptown", "9");
            assertTrue(page.isFlagged(1));
            page.search("Uptown", "2");
            assertFalse(page.isFlagged(1));
            assertSame(normal, page.field(1).getBorder());
        }

        @Test
        void invalidFieldTextIsSelectedSoTheUserCanRetypeIt() {
            Page page = open("Restaurants by Price");
            page.search("Uptown", "abc");
            JTextField price = page.field(1);
            assertEquals("abc", price.getSelectedText());
        }

        @Test
        void invalidInputDoesNotClearWhatTheUserTyped() {
            Page page = open("Restaurants by Price");
            page.search("Uptown", "abc");
            assertEquals("Uptown", page.field(0).getText());
            assertEquals("abc", page.field(1).getText());
        }

        @Test
        void invalidInputClearsPreviousResults() {
            Page page = open("Restaurants by Price");
            page.search("Uptown", "4");
            assertEquals(5, page.rowCount());
            page.search("Uptown", "5");
            assertEquals(0, page.rowCount());
        }

        @Test
        void emptyResultClearsPreviousResults() {
            Page page = open("Restaurants by Cuisine");
            page.search("Pizza");
            page.search("Martian");
            assertEquals(0, page.rowCount());
        }

        @Test
        void recoveringFromAnInvalidSearchShowsResultsAndSuccessColour() {
            Page page = open("Restaurants by Price");
            page.search("Uptown", "0");
            page.assertInvalid(1, "price level must be a whole number from 1 to 4");
            page.search("Uptown", "1");
            page.assertStatus("1 restaurant found", SUCCESS_COLOR);
        }

        @Test
        void switchingFeaturesResetsTheSharedFormAndResults() {
            Page price = open("Restaurants by Price");
            price.search("Uptown", "2");
            Page cuisine = open("Restaurants by Cuisine");
            cuisine.search("Martian");
            Page priceAgain = open("Restaurants by Price");
            assertEquals(0, priceAgain.rowCount());
            assertEquals("", priceAgain.field(0).getText());
            assertEquals(" ", priceAgain.status());
        }

        @Test
        void repeatingTheSameSearchGivesTheSameResult() {
            Page page = open("Best by Cuisine");
            page.search("Uptown");
            List<Object> first = page.column(1);
            page.search("Uptown");
            assertEquals(first, page.column(1));
        }

        @Test
        void inputsArePassedToTheProcessorTrimmedAndParsed() {
            RecordingProcessor recorder = new RecordingProcessor();
            AppGUI other = edt(() -> new AppGUI(recorder));
            try {
                Page page = open(other, "Top N Restaurants");
                page.search("  Uptown  ", " 4.5 ", " b ", " 7 ");
                assertEquals(List.of("Uptown", 4.5, "B", 7), recorder.lastTopArgs);

                page = open(other, "Restaurants by Price");
                page.search(" Downtown ", " 3 ");
                assertEquals(List.of("Downtown", 3), recorder.lastPriceArgs);

                page = open(other, "Neighborhood & Cuisine");
                page.search(" Uptown ", " Pizza ");
                assertEquals(List.of("Uptown", "Pizza"), recorder.lastNeighborhoodCuisineArgs);
            } finally {
                edt(() -> {
                    other.dispose();
                    return null;
                });
            }
        }

        @Test
        void invalidInputNeverReachesTheProcessor() {
            RecordingProcessor recorder = new RecordingProcessor();
            AppGUI other = edt(() -> new AppGUI(recorder));
            try {
                open(other, "Top N Restaurants").search("Uptown", "9", "A", "1");
                open(other, "Restaurants by Price").search("Uptown", "9");
                open(other, "Restaurants by Cuisine").search("");
                assertEquals(0, recorder.calls);
            } finally {
                edt(() -> {
                    other.dispose();
                    return null;
                });
            }
        }
    }

    @Nested
    class BackgroundWork {
        @Test
        void slowSearchLeavesSwingResponsiveAndPreventsAnotherSearch() throws Exception {
            CountDownLatch started = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            AtomicBoolean ranOnSwingThread = new AtomicBoolean();
            RestaurantProcessor slow = new StubProcessor() {
                @Override
                public List<RestaurantSummary> getRestaurantsByPrice(String n, int p) {
                    ranOnSwingThread.set(SwingUtilities.isEventDispatchThread());
                    started.countDown();
                    try {
                        if (!release.await(5, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Timed out waiting for the test");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(e);
                    }
                    return List.of(summary("Result"));
                }
            };
            AppGUI other = edt(() -> new AppGUI(slow));
            try {
                Page page = open(other, "Restaurants by Price");
                page.type("Uptown", "2");
                edt(() -> {
                    find(page.form(), JButton.class).get(0).doClick(0);
                    return null;
                });
                assertTrue(started.await(2, TimeUnit.SECONDS));
                assertFalse(ranOnSwingThread.get());
                CountDownLatch responsive = new CountDownLatch(1);
                SwingUtilities.invokeLater(responsive::countDown);
                assertTrue(responsive.await(2, TimeUnit.SECONDS), "Swing should still process events");
                assertFalse(edt(() -> sidebar(other).isEnabled()));
                assertFalse(edt(() -> page.field(0).isEnabled()));
                assertFalse(edt(() -> find(page.form(), JButton.class).get(0).isEnabled()));
                assertEquals("Searching...", page.status());
                release.countDown();
                page.waitForSearch();
                assertEquals("Result", page.cell(0, 0));
                assertTrue(edt(() -> sidebar(other).isEnabled()));
                assertTrue(edt(() -> page.field(0).isEnabled()));
            } finally {
                release.countDown();
                edt(() -> { other.dispose(); return null; });
            }
        }

        @Test
        void processorErrorReenablesTheFormForAnotherSearch() {
            RestaurantProcessor unreliable = new StubProcessor() {
                private int calls;

                @Override
                public List<RestaurantSummary> getRestaurantsByPrice(String n, int p) {
                    if (calls++ == 0) {
                        throw new IllegalStateException("Try again");
                    }
                    return List.of(summary("Recovered"));
                }
            };
            AppGUI other = edt(() -> new AppGUI(unreliable));
            try {
                Page page = open(other, "Restaurants by Price");
                page.search("Uptown", "2");
                page.assertStatus("Error: Try again", ERROR_COLOR);
                page.search("Uptown", "2");
                assertEquals("Recovered", page.cell(0, 0));
            } finally {
                edt(() -> { other.dispose(); return null; });
            }
        }
    }

    // ========================================== what the processor might return

    @Nested
    class UnusualProcessorResults {
        private AppGUI stubbed;

        @AfterEach
        void close() {
            if (stubbed != null) {
                edt(() -> {
                    stubbed.dispose();
                    return null;
                });
            }
        }

        private Page openStubbed(RestaurantProcessor processor, String feature) {
            stubbed = edt(() -> new AppGUI(processor));
            return open(stubbed, feature);
        }

        @Test
        void processorIllegalStateIsShownAsAnErrorAndClearsResults() {
            Page page = openStubbed(new ThrowingProcessor(new IllegalStateException("Invalid Review rating: x")),
                    "Neighborhood Report");
            page.search("Uptown");
            page.assertStatus("Error: Invalid Review rating: x", ERROR_COLOR);
            assertEquals(0, page.rowCount());
        }

        @Test
        void processorIllegalArgumentIsShownAsAnError() {
            Page page = openStubbed(new ThrowingProcessor(new IllegalArgumentException("bad input")),
                    "Restaurants by Price");
            page.search("Uptown", "2");
            page.assertStatus("Error: bad input", ERROR_COLOR);
        }

        @Test
        void everyFeatureSurvivesAProcessorError() {
            ThrowingProcessor processor = new ThrowingProcessor(new IllegalStateException("boom"));
            String[][] inputs = {
                    {"x"}, {"x"}, {"x"}, {"x", "y"}, {"x"}, {"x"}, {"x", "2"}, {"x", "4", "A", "3"}, {"x"}};
            stubbed = edt(() -> new AppGUI(processor));
            for (int i = 0; i < FEATURES.length; i++) {
                Page page = open(stubbed, FEATURES[i]);
                page.search(inputs[i]);
                page.assertStatus("Error: boom", ERROR_COLOR);
            }
        }

        @Test
        void errorClearsAnInspectionDetailShownEarlier() {
            AtomicReference<RuntimeException> failure = new AtomicReference<>();
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public Optional<Inspection> getInspectionForRestaurant(String dba) {
                    if (failure.get() != null) {
                        throw failure.get();
                    }
                    return Optional.of(Part2TestData.inspection("alpha", "10", "A"));
                }
            };
            Page page = openStubbed(processor, "Inspection for Restaurant");
            page.search("alpha");
            assertFalse(page.detailText().isEmpty());
            failure.set(new IllegalStateException("broken"));
            page.search("alpha");
            assertEquals("", page.detailText());
            page.assertStatus("Error: broken", ERROR_COLOR);
        }

        @Test
        void nullListIsTreatedAsNoResults() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public List<RestaurantSummary> getRestaurantsInNeighborhood(String n) {
                    return null;
                }
            };
            Page page = openStubbed(processor, "Restaurants in Neighborhood");
            page.search("Uptown");
            page.assertStatus("No data found", EMPTY_COLOR);
        }

        @Test
        void groupsThatAreAllEmptyAreTreatedAsNoResults() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String c) {
                    Map<String, List<RestaurantSummary>> map = new TreeMap<>();
                    map.put("uptown", new ArrayList<>());
                    map.put("downtown", new ArrayList<>());
                    return map;
                }
            };
            Page page = openStubbed(processor, "Restaurants by Cuisine");
            page.search("Pizza");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
            assertEquals(0, page.rowCount());
        }

        @Test
        void emptyGroupsAreSkippedButStillCounted() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public Map<String, List<RestaurantSummary>> getBestRestaurantsByCuisine(String n) {
                    Map<String, List<RestaurantSummary>> map = new TreeMap<>();
                    map.put("cafe", new ArrayList<>());
                    map.put("pizza", List.of(summary("P1")));
                    return map;
                }
            };
            Page page = openStubbed(processor, "Best by Cuisine");
            page.search("Uptown");
            assertEquals(List.of("Pizza"), page.column(0));
            page.assertStatus("1 restaurant found in 2 cuisines", SUCCESS_COLOR);
        }

        @Test
        void nullGroupMapIsTreatedAsNoResults() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public Map<String, List<RestaurantSummary>> getBestRestaurantsByCuisine(String n) {
                    return null;
                }
            };
            Page page = openStubbed(processor, "Best by Cuisine");
            page.search("Uptown");
            page.assertStatus("No restaurants found", EMPTY_COLOR);
        }

        @Test
        void groupNamesAreTitleCasedForDisplay() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String c) {
                    Map<String, List<RestaurantSummary>> map = new TreeMap<>();
                    map.put("bedford-stuyvesant", List.of(summary("A")));
                    map.put("hell's kitchen", List.of(summary("B")));
                    map.put("upper west side", List.of(summary("C")));
                    map.put("", List.of(summary("D")));
                    return map;
                }
            };
            Page page = openStubbed(processor, "Restaurants by Cuisine");
            page.search("Pizza");
            assertEquals(List.of("", "Bedford-Stuyvesant", "Hell's Kitchen", "Upper West Side"), page.column(0));
        }

        @Test
        void reportWithoutInspectionScoresShowsNotAvailable() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public NeighborhoodReport getNeighborhoodReport(String n) {
                    return new NeighborhoodReport(2, 4.256, null, 1.5, List.of("pizza"));
                }
            };
            Page page = openStubbed(processor, "Neighborhood Report");
            page.search("hell's kitchen");
            assertEquals(List.of(2, "4.26", "N/A", "1.50", "Pizza"), page.column(1));
            page.assertStatus("Report for Hell's Kitchen", SUCCESS_COLOR);
        }

        @Test
        void reportWithATieListsEveryMostCommonCuisine() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public NeighborhoodReport getNeighborhoodReport(String n) {
                    return new NeighborhoodReport(4, 4.0, 12.0, 2.0,
                            List.of("chinese", "latin american"));
                }
            };
            Page page = openStubbed(processor, "Neighborhood Report");
            page.search("Uptown");
            assertEquals("Most common cuisines", page.cell(4, 0));
            assertEquals("Chinese, Latin American", page.cell(4, 1));
        }

        @Test
        void reportWithNoCuisinesShowsAnEmptyValue() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public NeighborhoodReport getNeighborhoodReport(String n) {
                    return new NeighborhoodReport(1, 0, 0.0, 1, List.of());
                }
            };
            Page page = openStubbed(processor, "Neighborhood Report");
            page.search("Uptown");
            assertEquals("Most common cuisines", page.cell(4, 0));
            assertEquals("", page.cell(4, 1));
            assertEquals("0.00", page.cell(2, 1));
        }

        @Test
        void nullValuesInASummaryDoNotBreakTheTable() {
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public Optional<RestaurantSummary> getRestaurantInfo(String s) {
                    return Optional.of(new RestaurantSummary("X", null, null, null, null, null, null, null));
                }
            };
            Page page = openStubbed(processor, "Restaurant Info");
            page.search("X");
            assertEquals("X", page.cell(0, 0));
            assertNull(page.cell(0, 1));
            page.assertStatus("1 restaurant found", SUCCESS_COLOR);
        }

        @Test
        void largeResultsAreAllShown() {
            List<RestaurantSummary> many = new ArrayList<>();
            for (int i = 0; i < 5000; i++) {
                many.add(summary("R" + i));
            }
            RestaurantProcessor processor = new StubProcessor() {
                @Override
                public List<RestaurantSummary> getRestaurantsInNeighborhood(String n) {
                    return many;
                }
            };
            Page page = openStubbed(processor, "Restaurants in Neighborhood");
            page.search("Everywhere");
            assertEquals(5000, page.rowCount());
            page.assertStatus("5000 restaurants found", SUCCESS_COLOR);
        }
    }

    // ================================================== real CSV files (smoke)

    @Nested
    class WithTheRealData {
        private AppGUI real;

        @BeforeEach
        void load() {
            assumeTrue(new File("ratings.csv").exists() && new File("inspections.csv").exists()
                            && new File("nyc-zip-codes.csv").exists(),
                    "run the tests from the project root to include the real-data checks");
            real = edt(() -> new AppGUI(new RestaurantProcessor(new RatingReader("ratings.csv"),
                    new InspectionReader("inspections.csv"), new ZipCodeReader("nyc-zip-codes.csv"))));
        }

        @AfterEach
        void close() {
            if (real != null) {
                edt(() -> {
                    real.dispose();
                    return null;
                });
            }
        }

        @Test
        void startupShowsLoadingThenEnablesTheForm() throws Exception {
            java.lang.reflect.Constructor<AppGUI> constructor = AppGUI.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AppGUI loading = edt(() -> {
                AppGUI frame = constructor.newInstance();
                assertFalse(sidebar(frame).isEnabled());
                assertEquals("Loading...", new Page(visibleCard(frame)).status());
                return frame;
            });
            try {
                Page page = new Page(edt(() -> visibleCard(loading)));
                page.waitForSearch();
                page.assertStatus("Ready", SUCCESS_COLOR);
                assertTrue(edt(() -> sidebar(loading).isEnabled()));
            } finally {
                edt(() -> { loading.dispose(); return null; });
            }
        }

        @Test
        void everyFeatureWorksForCentralHarlemWithoutAnError() {
            String[][] inputs = {
                    {"Shake Shack"}, {"Shake Shack"}, {"Central Harlem"}, {"Central Harlem", "Pizza"},
                    {"Central Harlem"}, {"Central Harlem"}, {"Central Harlem", "2"},
                    {"Central Harlem", "4", "A", "5"}, {"Pizza"}};
            for (int i = 0; i < FEATURES.length; i++) {
                Page page = open(real, FEATURES[i]);
                page.search(inputs[i]);
                assertEquals(SUCCESS_COLOR, page.statusColor(),
                        FEATURES[i] + " should succeed but said: " + page.status());
            }
        }

        @Test
        void topNNeverReturnsMoreThanN() {
            Page page = open(real, "Top N Restaurants");
            page.search("Central Harlem", "0", "C", "3");
            assertEquals(3, page.rowCount());
        }
    }

    // ===================================================================== helpers

    private static String[] withFirst(String column) {
        String[] columns = new String[SUMMARY_COLUMNS.length + 1];
        columns[0] = column;
        System.arraycopy(SUMMARY_COLUMNS, 0, columns, 1, SUMMARY_COLUMNS.length);
        return columns;
    }

    private static RestaurantSummary summary(String name) {
        return new RestaurantSummary(name, "Street", "10001", "Pizza", "4", "2", "A", "10");
    }

    /** Runs the code on the Swing event thread and returns its result. */
    static <T> T edt(Callable<T> code) {
        if (SwingUtilities.isEventDispatchThread()) {
            try {
                return code.call();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    result.set(code.call());
                } catch (Throwable t) {
                    failure.set(t);
                }
            });
        } catch (InterruptedException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
        Throwable t = failure.get();
        if (t instanceof RuntimeException) {
            throw (RuntimeException) t;
        }
        if (t instanceof Error) {
            throw (Error) t;
        }
        if (t != null) {
            throw new RuntimeException(t);
        }
        return result.get();
    }

    private JList<?> sidebar() {
        return sidebar(gui);
    }

    private static JList<?> sidebar(AppGUI frame) {
        return edt(() -> find(frame.getContentPane(), JList.class).get(0));
    }

    private Page open(String feature) {
        return open(gui, feature);
    }

    private static Page open(AppGUI frame, String feature) {
        return edt(() -> {
            JList<?> sidebar = find(frame.getContentPane(), JList.class).get(0);
            int index = Arrays.asList(FEATURES).indexOf(feature);
            assertTrue(index >= 0, "unknown feature " + feature);
            sidebar.setSelectedIndex(index);
            return new Page(visibleCard(frame));
        });
    }

    private Page visiblePage() {
        return edt(() -> new Page(visibleCard(gui)));
    }

    private int visibleCardCount() {
        return edt(() -> {
            int count = 0;
            for (Component card : cardPanel(gui).getComponents()) {
                if (card.isVisible()) {
                    count++;
                }
            }
            return count;
        });
    }

    private static JPanel cardPanel(AppGUI frame) {
        BorderLayout layout = (BorderLayout) frame.getContentPane().getLayout();
        return (JPanel) layout.getLayoutComponent(BorderLayout.CENTER);
    }

    private static JPanel visibleCard(AppGUI frame) {
        for (Component card : cardPanel(frame).getComponents()) {
            if (card.isVisible()) {
                return (JPanel) card;
            }
        }
        throw new AssertionError("no page is visible");
    }

    /** Every component of the given type inside root (including root), in tree order. */
    static <T> List<T> find(Component root, Class<T> type) {
        List<T> found = new ArrayList<>();
        if (type.isInstance(root)) {
            found.add(type.cast(root));
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                found.addAll(find(child, type));
            }
        }
        return found;
    }

    /** One feature page, found through its Swing components. All access goes through the EDT. */
    static final class Page {
        private final JPanel card;

        Page(JPanel card) {
            this.card = card;
        }

        private JPanel form() {
            // The form is the GridBagLayout panel in the header.
            for (JPanel panel : find(card, JPanel.class)) {
                if (panel.getLayout() instanceof GridBagLayout) {
                    return panel;
                }
            }
            throw new AssertionError("no form");
        }

        private JLabel statusLabel() {
            BorderLayout layout = (BorderLayout) card.getLayout();
            return (JLabel) layout.getLayoutComponent(BorderLayout.SOUTH);
        }

        String title() {
            return edt(() -> {
                BorderLayout layout = (BorderLayout) card.getLayout();
                Container header = (Container) layout.getLayoutComponent(BorderLayout.NORTH);
                return ((JLabel) header.getComponent(0)).getText();
            });
        }

        List<String> labels() {
            return edt(() -> {
                List<String> labels = new ArrayList<>();
                for (Component c : form().getComponents()) {
                    if (c instanceof JLabel) {
                        labels.add(((JLabel) c).getText());
                    }
                }
                return labels;
            });
        }

        JTextField field(int index) {
            return edt(() -> find(form(), JTextField.class).get(index));
        }

        int fieldCount() {
            return edt(() -> find(form(), JTextField.class).size());
        }

        void type(String... values) {
            edt(() -> {
                List<JTextField> fields = find(form(), JTextField.class);
                assertEquals(fields.size(), values.length, "one value per field");
                for (int i = 0; i < values.length; i++) {
                    fields.get(i).setText(values[i]);
                }
                return null;
            });
        }

        /** Types the values into the fields and clicks Search. */
        void search(String... values) {
            type(values);
            edt(() -> {
                find(form(), JButton.class).get(0).doClick(0);
                return null;
            });
            waitForSearch();
        }

        void pressEnter(int fieldIndex) {
            edt(() -> {
                find(form(), JTextField.class).get(fieldIndex).postActionEvent();
                return null;
            });
            waitForSearch();
        }

        void waitForSearch() {
            long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
            while (!edt(() -> find(form(), JButton.class).get(0).isEnabled())) {
                assertTrue(System.nanoTime() < deadline, "search did not finish");
                try {
                    Thread.sleep(5);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(e);
                }
            }
        }

        /** Empties the results table directly, keeping the typed text. */
        void clear() {
            edt(() -> {
                TableModel model = model();
                if (model instanceof javax.swing.table.DefaultTableModel) {
                    ((javax.swing.table.DefaultTableModel) model).setRowCount(0);
                }
                return null;
            });
        }

        boolean isFlagged(int fieldIndex) {
            return edt(() -> {
                javax.swing.border.Border border = find(form(), JTextField.class).get(fieldIndex).getBorder();
                return border instanceof javax.swing.border.LineBorder
                        && ERROR_COLOR.equals(((javax.swing.border.LineBorder) border).getLineColor());
            });
        }

        String status() {
            return edt(() -> statusLabel().getText());
        }

        Color statusColor() {
            return edt(() -> statusLabel().getForeground());
        }

        void assertStatus(String text, Color color) {
            assertEquals(text, status());
            assertEquals(color, statusColor(), "colour of status \"" + text + "\"");
        }

        /** Checks the "Invalid selection" message and that exactly the given field is flagged. */
        void assertInvalid(int fieldIndex, String hint) {
            assertStatus("Invalid selection - " + hint, ERROR_COLOR);
            for (int i = 0; i < fieldCount(); i++) {
                assertEquals(i == fieldIndex, isFlagged(i), "red border on field " + i);
            }
            if (table() != null) {
                assertEquals(0, rowCount(), "invalid input should leave no results");
            } else {
                assertEquals("", detailText(), "invalid input should leave no detail");
            }
        }

        JTable table() {
            return edt(() -> {
                List<JTable> tables = find(card, JTable.class);
                return tables.isEmpty() ? null : tables.get(0);
            });
        }

        private TableModel model() {
            JTable table = find(card, JTable.class).isEmpty() ? null : find(card, JTable.class).get(0);
            return table == null ? null : table.getModel();
        }

        JTextArea detail() {
            return edt(() -> find(card, JTextArea.class).get(0));
        }

        String detailText() {
            return edt(() -> find(card, JTextArea.class).get(0).getText());
        }

        String[] columns() {
            return edt(() -> {
                TableModel model = model();
                String[] names = new String[model.getColumnCount()];
                for (int i = 0; i < names.length; i++) {
                    names[i] = model.getColumnName(i);
                }
                return names;
            });
        }

        int rowCount() {
            return edt(() -> model().getRowCount());
        }

        Object cell(int row, int column) {
            return edt(() -> model().getValueAt(row, column));
        }

        Object[] row(int row) {
            return edt(() -> {
                TableModel model = model();
                Object[] values = new Object[model.getColumnCount()];
                for (int c = 0; c < values.length; c++) {
                    values[c] = model.getValueAt(row, c);
                }
                return values;
            });
        }

        List<Object> column(int column) {
            return edt(() -> {
                TableModel model = model();
                List<Object> values = new ArrayList<>();
                for (int r = 0; r < model.getRowCount(); r++) {
                    values.add(model.getValueAt(r, column));
                }
                return values;
            });
        }
    }

    // ============================================================ test processors

    /** A processor with no data; tests override the one method they need. */
    static class StubProcessor extends RestaurantProcessor {
        StubProcessor() {
            super(new RatingReader("unused") {
                @Override
                public List<restaurant.common.Rating> readRatings() {
                    return List.of();
                }
            }, new InspectionReader("unused") {
                @Override
                public List<Inspection> readInspections() {
                    return List.of();
                }
            }, new ZipCodeReader("unused") {
                @Override
                public List<restaurant.common.ZipCode> readZipCodes() {
                    return List.of();
                }
            });
        }
    }

    /** Every feature throws the given exception. */
    static class ThrowingProcessor extends StubProcessor {
        private final RuntimeException failure;

        ThrowingProcessor(RuntimeException failure) {
            this.failure = failure;
        }

        @Override public Optional<Inspection> getInspectionForRestaurant(String d) { throw failure; }
        @Override public Optional<RestaurantSummary> getRestaurantInfo(String s) { throw failure; }
        @Override public List<RestaurantSummary> getRestaurantsInNeighborhood(String n) { throw failure; }
        @Override public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(String n, String c) { throw failure; }
        @Override public Map<String, List<RestaurantSummary>> getBestRestaurantsByCuisine(String n) { throw failure; }
        @Override public NeighborhoodReport getNeighborhoodReport(String n) { throw failure; }
        @Override public List<RestaurantSummary> getRestaurantsByPrice(String n, int p) { throw failure; }
        @Override public List<RestaurantSummary> getTopRestaurants(String n, double r, String g, int l) { throw failure; }
        @Override public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String c) { throw failure; }
    }

    /** Remembers the arguments the GUI passed and returns no results. */
    static class RecordingProcessor extends StubProcessor {
        int calls;
        List<Object> lastTopArgs;
        List<Object> lastPriceArgs;
        List<Object> lastNeighborhoodCuisineArgs;

        @Override public Optional<Inspection> getInspectionForRestaurant(String d) { calls++; return Optional.empty(); }
        @Override public Optional<RestaurantSummary> getRestaurantInfo(String s) { calls++; return Optional.empty(); }
        @Override public List<RestaurantSummary> getRestaurantsInNeighborhood(String n) { calls++; return Collections.emptyList(); }
        @Override public NeighborhoodReport getNeighborhoodReport(String n) { calls++; return null; }
        @Override public Map<String, List<RestaurantSummary>> getBestRestaurantsByCuisine(String n) { calls++; return Map.of(); }
        @Override public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String c) { calls++; return Map.of(); }

        @Override
        public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(String n, String c) {
            calls++;
            lastNeighborhoodCuisineArgs = List.of(n, c);
            return Collections.emptyList();
        }

        @Override
        public List<RestaurantSummary> getRestaurantsByPrice(String n, int p) {
            calls++;
            lastPriceArgs = List.of(n, p);
            return Collections.emptyList();
        }

        @Override
        public List<RestaurantSummary> getTopRestaurants(String n, double r, String g, int l) {
            calls++;
            lastTopArgs = List.of(n, r, g, l);
            return Collections.emptyList();
        }
    }
}
