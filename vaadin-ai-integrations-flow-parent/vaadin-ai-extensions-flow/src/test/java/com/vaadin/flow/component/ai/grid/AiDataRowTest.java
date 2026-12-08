/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.ai.grid;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.ai.common.QueryPage;
import com.vaadin.flow.component.ai.provider.QueryExecutor;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridSortOrder;
import com.vaadin.flow.data.provider.SortDirection;
import com.vaadin.flow.function.SerializableSupplier;
import com.vaadin.tests.MockUIExtension;

class AiDataRowTest {

    @RegisterExtension
    MockUIExtension ui = new MockUIExtension();

    private Grid<AiDataRow> grid;

    @BeforeEach
    void setUp() {
        grid = new Grid<>();
        ui.add(grid);
        render(() -> List.of(
                row("name", "Alice", "amount", new BigDecimal("10.50")),
                row("name", "Bob", "amount", new BigDecimal("20.25")),
                row("name", "Carol", "amount", null)));
    }

    // --- Equality ---

    @Test
    void equals_differentValue_notEqualWithDifferentHashCode() {
        var row = new AiDataRow(row("name", "Alice", "amount", 10));
        var otherRow = new AiDataRow(row("name", "Alice", "amount", 20));

        Assertions.assertNotEquals(row, otherRow);
        Assertions.assertNotEquals(row.hashCode(), otherRow.hashCode());
    }

    @Test
    void equals_differentColumns_notEqual() {
        var row = new AiDataRow(row("name", "Alice"));
        var widerRow = new AiDataRow(row("name", "Alice", "city", "Turku"));

        Assertions.assertNotEquals(row, widerRow);
        Assertions.assertNotEquals(widerRow, row);
    }

    @Test
    void equals_nullValueInDifferentColumn_notEqual() {
        var row = new AiDataRow(row("name", "Alice", "note", null));
        var otherRow = new AiDataRow(row("name", "Alice", "title", null));

        Assertions.assertNotEquals(row, otherRow);
    }

    @Test
    void equals_sameBinaryContent_equalWithSameHashCode() {
        var row = new AiDataRow(row("photo", new byte[] { 1, 2, 3 }));
        var otherRow = new AiDataRow(row("photo", new byte[] { 1, 2, 3 }));

        Assertions.assertEquals(row, otherRow);
        Assertions.assertEquals(row.hashCode(), otherRow.hashCode());
    }

    @Test
    void equals_differentBinaryContent_notEqual() {
        var row = new AiDataRow(row("photo", new byte[] { 1, 2, 3 }));
        var otherRow = new AiDataRow(row("photo", new byte[] { 4, 5, 6 }));

        Assertions.assertNotEquals(row, otherRow);
    }

    @Test
    void equals_columnsInAnotherOrder_equalWithSameHashCode() {
        var row = new AiDataRow(row("name", "Alice", "city", "Turku"));
        var reorderedRow = new AiDataRow(row("city", "Turku", "name", "Alice"));

        Assertions.assertEquals(row, reorderedRow);
        Assertions.assertEquals(row.hashCode(), reorderedRow.hashCode());
    }

    // --- Rows in a grid ---

    @Test
    void fetchedAgain_rowsAreEqual() {
        var rows = fetchRows();
        var rowsFetchedAgain = fetchRows();

        Assertions.assertEquals(rows, rowsFetchedAgain);
        Assertions.assertEquals(rows.hashCode(), rowsFetchedAgain.hashCode());
    }

    @Test
    void fetchedAgain_rowsHaveSameIds() {
        Assertions.assertEquals(fetchRowIds(), fetchRowIds());
    }

    @Test
    void fetchedAgain_rowWithBinaryValueHasSameId() {
        // A JDBC driver returns a new byte[] for a binary column on every query
        render(() -> List
                .of(row("name", "Alice", "photo", new byte[] { 1, 2, 3 })));

        Assertions.assertEquals(fetchRowIds(), fetchRowIds());
    }

    @Test
    void fetchedAgain_selectedRowIsSelected() {
        grid.select(fetchRows().getFirst());

        var rows = fetchRows();
        Assertions.assertTrue(grid.getSelectionModel().isSelected(rows.get(0)));
        Assertions
                .assertFalse(grid.getSelectionModel().isSelected(rows.get(1)));
    }

    @Test
    void sorted_selectedRowIsSelected() {
        grid.select(fetchRows().getFirst());

        grid.sort(GridSortOrder.desc(grid.getColumnByKey("name")).build());

        var rows = fetchRows();
        Assertions.assertTrue(
                grid.getSelectionModel().isSelected(rows.getLast()));
        Assertions.assertFalse(
                grid.getSelectionModel().isSelected(rows.getFirst()));
    }

    @Test
    void multiSelect_selectRowFetchedAgain_oneItemSelected() {
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.select(fetchRows().getFirst());

        grid.select(fetchRows().getFirst());

        Assertions.assertEquals(1, grid.getSelectedItems().size());
    }

    @Test
    void multiSelect_deselectRowFetchedAgain_noItemSelected() {
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.select(fetchRows().getFirst());

        grid.deselect(fetchRows().getFirst());

        Assertions.assertTrue(grid.getSelectedItems().isEmpty());
    }

    @Test
    void refreshItem_rowFetchedAgain_replacesLoadedRow() {
        loadRowsToClient();

        var row = fetchRows().getFirst();
        grid.getDataProvider().refreshItem(row);

        Assertions.assertSame(row, grid.getLazyDataView().getItem(0));
    }

    @Test
    void rowsEqualInEveryColumn_selectedTogether() {
        render(() -> List.of(row("name", "Alice"), row("name", "Alice")));
        var rows = fetchRows();

        grid.select(rows.get(0));

        Assertions.assertTrue(grid.getSelectionModel().isSelected(rows.get(1)));
    }

    private void render(SerializableSupplier<List<Map<String, Object>>> rows) {
        new GridAiController(grid, new NewRowsQueryExecutor(rows))
                .restoreState(new GridState("SELECT * FROM customers"));
    }

    private void loadRowsToClient() {
        grid.getDataCommunicator().setViewportRange(0, 50);
        ui.fakeClientCommunication();
    }

    private List<AiDataRow> fetchRows() {
        return grid.getLazyDataView().getItems().toList();
    }

    private List<Object> fetchRowIds() {
        var dataProvider = grid.getDataProvider();
        return fetchRows().stream().map(dataProvider::getId).toList();
    }

    private static Map<String, Object> row(Object... keysAndValues) {
        var map = new LinkedHashMap<String, Object>();
        for (var i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    /**
     * Creates the rows again for every query, as a database does, and applies
     * the first sort order and the range of the requested page.
     */
    private static class NewRowsQueryExecutor implements QueryExecutor {
        private final SerializableSupplier<List<Map<String, Object>>> rows;

        NewRowsQueryExecutor(
                SerializableSupplier<List<Map<String, Object>>> rows) {
            this.rows = rows;
        }

        @Override
        public String getSchema() {
            return "test schema";
        }

        @Override
        public List<Map<String, Object>> executeQuery(String query) {
            return rows.get();
        }

        @Override
        public List<Map<String, Object>> executeQuery(String query,
                QueryPage page) {
            var result = rows.get().stream();
            if (!page.sortOrders().isEmpty()) {
                var sortOrder = page.sortOrders().getFirst();
                Comparator<Map<String, Object>> comparator = Comparator
                        .comparing(row -> row.get(sortOrder.getSorted())
                                .toString());
                result = result.sorted(
                        sortOrder.getDirection() == SortDirection.DESCENDING
                                ? comparator.reversed()
                                : comparator);
            }
            return result.skip(page.offset()).limit(page.limit()).toList();
        }

        @Override
        public int count(String query) {
            return rows.get().size();
        }
    }
}
