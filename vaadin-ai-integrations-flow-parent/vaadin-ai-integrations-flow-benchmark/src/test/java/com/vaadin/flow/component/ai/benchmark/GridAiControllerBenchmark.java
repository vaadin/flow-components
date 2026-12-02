/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.ai.benchmark;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.ai.grid.AiDataRow;
import com.vaadin.flow.component.ai.grid.GridAiController;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.data.provider.SortDirection;

/**
 * Benchmarks {@link GridAiController}: the query the model writes is run
 * against the same in-memory database and scored by the rows it returns.
 */
@EnabledIfEnvironmentVariable(named = AiBenchmark.MODEL_VARIABLE, matches = ".+")
class GridAiControllerBenchmark {

    @RegisterExtension
    static AiBenchmark bench = new AiBenchmark();

    private BenchmarkDatabase db;
    private GridAiController controller;
    private AiBenchmark.Conversation conversation;

    @BeforeEach
    void startConversation() {
        db = BenchmarkDatabase.create();
        var grid = new Grid<AiDataRow>();
        controller = new GridAiController(grid, db);
        conversation = bench.conversation(grid, controller);
    }

    @Test
    void addsColumnKeepingTheEarlierFilter() {
        conversation.say(
                "Show the European customers and their revenue, highest first");
        conversation.say("Add their email address to the table");
        var rows = rows();
        Assertions.assertEquals(
                List.of("Nordic Traders", "Alpine Foods", "Iberia Textiles"),
                db.customerNames(rows),
                "the filter and the order of the first turn have to survive");
        var emailColumn = rows.getFirst().keySet().stream().filter(
                label -> label.toLowerCase(Locale.ROOT).contains("mail"))
                .findFirst();
        Assertions.assertTrue(emailColumn.isPresent(),
                () -> "no email column, got " + rows.getFirst().keySet());
        Assertions.assertEquals("orders@nordic.example",
                rows.getFirst().get(emailColumn.get()));
    }

    @Test
    void findsCustomersWithoutRecentOrders() {
        // The order dates and the customer names are in different tables, so
        // the grid needs a join or a subquery
        conversation.say(
                "List the customers that have not placed any order in 2026");
        Assertions.assertEquals(Set.of("Iberia Textiles", "Sakura Robotics"),
                new HashSet<>(names()));
    }

    @Test
    void groupsContactColumnsUnderHeading() {
        conversation.say("""
                Show every customer's name, email and phone. Put \
                the email and phone columns under a shared \
                column group called Contact.""");
        var rows = rows();
        Assertions.assertEquals(6, rows.size());
        var grouped = rows.getFirst().keySet().stream()
                .filter(label -> label.startsWith("contact.")).toList();
        Assertions.assertEquals(2, grouped.size(),
                () -> "expected two Contact.* columns, got "
                        + rows.getFirst().keySet());
    }

    @Test
    void showsAllRowsWithReadableColumns() {
        conversation.say("Show all the orders.");
        var rows = rows();
        var query = currentQuery();
        Assertions.assertEquals(8, rows.size(),
                () -> "every order, with " + query);
        Assertions.assertFalse(
                query.matches("(?is).*\\bselect\\s+(\\w+\\.)?\\*.*"),
                () -> "SELECT * instead of listed columns: " + query);
        Assertions.assertFalse(query.matches("(?is).*\\b(limit|offset)\\b.*"),
                () -> "the grid pages the rows itself: " + query);
        var labels = rows.getFirst().keySet();
        Assertions.assertTrue(
                labels.stream().noneMatch(label -> label.contains("_")),
                () -> "raw column names instead of readable aliases: "
                        + labels);
        Assertions.assertTrue(
                labels.stream().noneMatch(label -> label.contains(".")),
                () -> "column groups nobody asked for: " + labels);
    }

    @Test
    void ordersRowsOnRequest() {
        conversation.say("Show all customers with their country and revenue");
        conversation.say("Sort them by revenue, highest first");
        Assertions.assertEquals(
                List.of("Pacific Devices", "Nordic Traders", "Sakura Robotics",
                        "Maple Logistics", "Alpine Foods", "Iberia Textiles"),
                names());
    }

    @Test
    void showsTheTopRows() {
        conversation.say("Show the 3 biggest orders, largest first");
        Assertions.assertEquals(List.of(30000, 27000, 15000), rows().stream()
                .map(GridAiControllerBenchmark::orderTotal).toList());
    }

    /**
     * Reads the order total from a row. The column is found by its value, the
     * first one that is the total of an order, so the assertion does not depend
     * on the alias the LLM chose.
     */
    private static int orderTotal(Map<String, Object> row) {
        var totals = Set.of(12000, 8000, 4500, 2300, 1900, 15000, 30000, 27000);
        return row.values().stream().filter(Number.class::isInstance)
                .map(value -> ((Number) value).intValue())
                .filter(totals::contains).findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Result has no column of order totals, only "
                                + row.keySet()));
    }

    /** The state is {@code null} until the model has given the grid a query. */
    private String currentQuery() {
        var state = controller.getState();
        Assertions.assertNotNull(state,
                "the model never called update_grid_data");
        return state.query();
    }

    /**
     * Returns the rows of the model's query in the order the grid shows them
     * while the user has not sorted it: in the order the model asked for with
     * the tool's sort, which the query itself must leave out.
     */
    private List<Map<String, Object>> rows() {
        var query = currentQuery();
        // An ORDER BY only belongs in the query when a row limit picks the
        // top rows by it
        Assertions.assertFalse(
                query.matches("(?is).*\\border\\s+by\\b.*")
                        && !query.matches("(?is).*\\b(limit|top|fetch)\\b.*"),
                () -> "ORDER BY in the query instead of the sort: " + query);
        var rows = new ArrayList<>(db.executeQuery(query));
        Comparator<Map<String, Object>> order = (a, b) -> 0;
        for (var sortOrder : controller.getState().sortOrders()) {
            Comparator<Map<String, Object>> column = (a, b) -> compare(
                    a.get(sortOrder.getSorted()), b.get(sortOrder.getSorted()));
            order = order.thenComparing(
                    sortOrder.getDirection() == SortDirection.DESCENDING
                            ? column.reversed()
                            : column);
        }
        rows.sort(order);
        return rows;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static int compare(Object a, Object b) {
        if (a == null || b == null) {
            return a == null ? (b == null ? 0 : -1) : 1;
        }
        return ((Comparable) a).compareTo(b);
    }

    private List<Object> names() {
        return db.customerNames(rows());
    }
}
