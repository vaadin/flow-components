/*
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package com.vaadin.flow.component.grid;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.renderer.IconRenderer;
import com.vaadin.flow.internal.JacksonUtils;
import com.vaadin.tests.MockUIExtension;

import tools.jackson.databind.node.ArrayNode;

class GridColumnOrderTest {
    @RegisterExtension
    final MockUIExtension ui = new MockUIExtension();

    private Grid<String> grid;
    private Grid.Column<String> firstColumn;
    private Grid.Column<String> secondColumn;
    private Grid.Column<String> thirdColumn;
    private Grid.Column<String> fourthColumn;

    @BeforeEach
    void setup() {
        grid = new Grid<>();
        firstColumn = grid.addColumn(str -> str).setKey("firstColumn");
        secondColumn = grid.addColumn(str -> str).setKey("secondColumn");
        thirdColumn = grid.addColumn(str -> str).setKey("thirdColumn");
        IconRenderer<String> renderer = new IconRenderer<>(
                generator -> new Span(":D"));
        fourthColumn = grid.addColumn(renderer).setKey("fourthColumn");
    }

    @Test
    void setColumnOrder_doesNothingOnEmptyInput() {
        grid.removeAllColumns();
        grid.setColumnOrder();
        assertArrayEquals(new Object[0], grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_failsWhenColumnIsPresentTwoTimes() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> grid.setColumnOrder(firstColumn, secondColumn,
                        firstColumn, thirdColumn, fourthColumn));
    }

    @Test
    void setColumnOrder_failsOnColumnFromAnotherGrid() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> grid.setColumnOrder(firstColumn, secondColumn,
                        thirdColumn, fourthColumn,
                        new Grid<String>().addColumn(s -> null)));
    }

    @Test
    void setColumnOrder_simpleCase() {
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_reorderPlusRemoval() {
        grid.removeColumns(secondColumn, thirdColumn);
        grid.setColumnOrder(fourthColumn, firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, firstColumn },
                grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_doesNothingOnCurrentColumnOrdering() {
        grid.setColumnOrder(grid.getColumns());
        assertArrayEquals(new Object[] { firstColumn, secondColumn, thirdColumn,
                fourthColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_failsOnMissingColumns() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> grid.setColumnOrder(firstColumn, secondColumn));
    }

    @Test
    void setColumnOrder_simpleCaseWithHeader() {
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        // verify that the Grid wrapped <grid-column> elements in
        // <grid-column-group> elements
        assertEquals(4, grid.getChildren()
                .filter(it -> it instanceof ColumnGroup).count());
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_simpleCaseWithTenHeadersAndFooters() {
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        grid.appendFooterRow();
        // verify that the Grid wrapped <grid-column> elements in
        // <grid-column-group> elements
        assertEquals(4, grid.getChildren()
                .filter(it -> it instanceof ColumnGroup).count());
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_headerFooterMultiSelect() {
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        // verify that the Grid wrapped <grid-column> elements in
        // <grid-column-group> elements
        assertEquals(4, grid.getChildren()
                .filter(it -> it instanceof ColumnGroup).count());
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_headerFooterSingleSelect() {
        grid.setSelectionMode(Grid.SelectionMode.SINGLE);
        grid.appendHeaderRow();
        grid.appendHeaderRow();
        // verify that the Grid wrapped <grid-column> elements in
        // <grid-column-group> elements
        assertEquals(4, grid.getChildren()
                .filter(it -> it instanceof ColumnGroup).count());
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_simpleCaseWithFooter() {
        grid.appendFooterRow();
        grid.appendFooterRow();
        // verify that the Grid wrapped <grid-column> elements in
        // <grid-column-group> elements
        assertEquals(4, grid.getChildren()
                .filter(it -> it instanceof ColumnGroup).count());
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_firesColumnReorderEvent() {
        final AtomicReference<ColumnReorderEvent> event = new AtomicReference<>();
        grid.addColumnReorderListener(event::set);
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertNotNull(event.get());
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn },
                event.get().getColumns().toArray());
        assertFalse(event.get().isFromClient());
        assertSame(grid, event.get().getSource());
    }

    @Test
    void clientColumnReorderEvent_columnsInClientOrder() {
        secondColumn.setVisible(false);
        final AtomicReference<ColumnReorderEvent<String>> event = new AtomicReference<>();
        grid.addColumnReorderListener(event::set);

        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        assertArrayEquals(new Object[] { fourthColumn, secondColumn,
                firstColumn, thirdColumn }, event.get().getColumns().toArray());
        assertTrue(event.get().isFromClient());
    }

    @Test
    void clientColumnReorderListener_setColumnOrder_newOrderApplied() {
        final List<List<Grid.Column<String>>> orders = new ArrayList<>();
        grid.addColumnReorderListener(event -> orders.add(event.getColumns()));
        grid.addColumnReorderListener(event -> {
            if (event.isFromClient()) {
                List<Grid.Column<String>> columns = new ArrayList<>(
                        event.getColumns());
                Collections.swap(columns, 1, 2);
                grid.setColumnOrder(columns);
            }
        });

        fireClientColumnReorderEvent(firstColumn, secondColumn, thirdColumn,
                fourthColumn);

        List<Grid.Column<String>> expected = List.of(firstColumn, thirdColumn,
                secondColumn, fourthColumn);
        assertEquals(expected, grid.getColumns());
        assertEquals(expected, orders.get(orders.size() - 1));
    }

    @Test
    void joiningHeadersWorkAfterReordering1() {
        grid.appendHeaderRow();
        final HeaderRow header = grid.prependHeaderRow();
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertEquals(
                "(fourthColumn), (thirdColumn), (secondColumn), (firstColumn)",
                dumpColumnHierarchyFromDOM());
        header.join(fourthColumn, thirdColumn);
        assertEquals(
                "(fourthColumn, thirdColumn), (secondColumn), (firstColumn)",
                dumpColumnHierarchyFromDOM());
    }

    @Test
    void joiningHeadersWorkAfterReordering2() {
        grid.appendHeaderRow();
        final HeaderRow header = grid.prependHeaderRow();
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertEquals(
                "(fourthColumn), (thirdColumn), (secondColumn), (firstColumn)",
                dumpColumnHierarchyFromDOM());
        header.join(secondColumn, firstColumn);
        assertEquals(
                "(fourthColumn), (thirdColumn), (secondColumn, firstColumn)",
                dumpColumnHierarchyFromDOM());
    }

    @Test
    void joiningHeadersWorkAfterReordering3() {
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertEquals("fourthColumn, thirdColumn, secondColumn, firstColumn",
                dumpColumnHierarchyFromDOM());
        grid.appendHeaderRow();
        final HeaderRow header = grid.prependHeaderRow();
        header.join(secondColumn, firstColumn);
        assertEquals(
                "(fourthColumn), (thirdColumn), (secondColumn, firstColumn)",
                dumpColumnHierarchyFromDOM());
    }

    @Test
    void joiningHeadersWorkAfterReordering4() {
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertEquals("fourthColumn, thirdColumn, secondColumn, firstColumn",
                dumpColumnHierarchyFromDOM());
        grid.appendHeaderRow();
        final HeaderRow header = grid.prependHeaderRow();
        header.join(secondColumn, thirdColumn);
        assertEquals(
                "(fourthColumn), (thirdColumn, secondColumn), (firstColumn)",
                dumpColumnHierarchyFromDOM());
    }

    @Test
    void setColumnOrder_simpleJoinedHeader() {
        grid.appendHeaderRow();
        grid.prependHeaderRow().join(firstColumn, secondColumn);
        grid.setColumnOrder(firstColumn, secondColumn, thirdColumn,
                fourthColumn);
        assertArrayEquals(new Object[] { firstColumn, secondColumn, thirdColumn,
                fourthColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_simpleJoinedFooter() {
        grid.appendFooterRow();
        grid.appendFooterRow().join(firstColumn, secondColumn);
        grid.setColumnOrder(firstColumn, secondColumn, thirdColumn,
                fourthColumn);
        assertArrayEquals(new Object[] { firstColumn, secondColumn, thirdColumn,
                fourthColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_joinedHeader2() {
        grid.appendHeaderRow();
        grid.prependHeaderRow().join(firstColumn, secondColumn);
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_impossibleOrderingWithJoinedHeaders() {
        grid.appendHeaderRow();
        grid.prependHeaderRow().join(firstColumn, secondColumn);
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> grid.setColumnOrder(fourthColumn, secondColumn,
                        thirdColumn, firstColumn));
    }

    @Test
    void setColumnOrder_joinedHeader3() {
        grid.appendHeaderRow();
        grid.prependHeaderRow().join(secondColumn, thirdColumn);
        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
        grid.setColumnOrder(thirdColumn, secondColumn, firstColumn,
                fourthColumn);
        assertArrayEquals(new Object[] { thirdColumn, secondColumn, firstColumn,
                fourthColumn }, grid.getColumns().toArray());
        grid.setColumnOrder(firstColumn, fourthColumn, secondColumn,
                thirdColumn);
        assertArrayEquals(new Object[] { firstColumn, fourthColumn,
                secondColumn, thirdColumn }, grid.getColumns().toArray());
    }

    @Test
    void setColumnOrder_ignoresNonColumnChildren() {
        grid.setEmptyStateComponent(new Div());

        grid.setColumnOrder(fourthColumn, thirdColumn, secondColumn,
                firstColumn);
        assertArrayEquals(new Object[] { fourthColumn, thirdColumn,
                secondColumn, firstColumn }, grid.getColumns().toArray());
    }

    @Test
    void clientColumnReorderEvent_getColumnsInClientOrder() {
        secondColumn.setVisible(false);

        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        assertEquals(
                List.of(fourthColumn, secondColumn, firstColumn, thirdColumn),
                grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_columnElementsInClientOrder() {
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        assertEquals("fourthColumn, secondColumn, firstColumn, thirdColumn",
                dumpColumnHierarchyFromDOM());
    }

    @Test
    void clientColumnReorderEvent_listenerGetsColumnsInClientOrder() {
        final List<List<Grid.Column<String>>> orders = new ArrayList<>();
        grid.addColumnReorderListener(event -> orders.add(grid.getColumns()));

        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        assertEquals(List.of(
                List.of(fourthColumn, secondColumn, firstColumn, thirdColumn)),
                orders);
    }

    @Test
    void clientColumnReorderEvent_noServerColumnReorderEventFired() {
        final List<ColumnReorderEvent<String>> events = new ArrayList<>();
        grid.addColumnReorderListener(events::add);

        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        assertEquals(1, events.size());
        assertTrue(events.get(0).isFromClient());
    }

    @Test
    void serverColumnReorderEvent_getColumnsUnchanged() {
        ComponentUtil.fireEvent(grid, new ColumnReorderEvent<>(grid, false,
                List.of(fourthColumn, secondColumn, firstColumn, thirdColumn)));

        assertEquals(
                List.of(firstColumn, secondColumn, thirdColumn, fourthColumn),
                grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_setColumnOrder_getColumnsInNewOrder() {
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        grid.setColumnOrder(thirdColumn, firstColumn, secondColumn,
                fourthColumn);

        assertEquals(
                List.of(thirdColumn, firstColumn, secondColumn, fourthColumn),
                grid.getColumns());
    }

    @Test
    void joinedHeaderCells_clientColumnReorderEvent_getColumnsInClientOrder() {
        grid.appendHeaderRow();
        grid.prependHeaderRow().join(firstColumn, secondColumn);

        fireClientColumnReorderEvent(thirdColumn, fourthColumn, secondColumn,
                firstColumn);

        assertEquals(
                List.of(thirdColumn, fourthColumn, secondColumn, firstColumn),
                grid.getColumns());
    }

    @Test
    void joinedHeaderCells_clientOrderSplitsGroup_getColumnsKeepsGroup() {
        grid.appendHeaderRow();
        grid.prependHeaderRow().join(firstColumn, secondColumn);

        fireClientColumnReorderEvent(secondColumn, thirdColumn, firstColumn,
                fourthColumn);

        assertEquals(
                List.of(secondColumn, firstColumn, thirdColumn, fourthColumn),
                grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_hideColumn_getColumnsInClientOrder() {
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        firstColumn.setVisible(false);

        assertEquals(
                List.of(fourthColumn, secondColumn, firstColumn, thirdColumn),
                grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_addColumn_newColumnAfterClientOrder() {
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        Grid.Column<String> fifthColumn = grid.addColumn(str -> str);

        assertEquals(List.of(fourthColumn, secondColumn, firstColumn,
                thirdColumn, fifthColumn), grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_removeColumn_getColumnsInClientOrder() {
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        grid.removeColumn(secondColumn);

        assertEquals(List.of(fourthColumn, firstColumn, thirdColumn),
                grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_joinHeaderCells_getColumnsInClientOrder() {
        grid.appendHeaderRow();
        HeaderRow headerRow = grid.prependHeaderRow();
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        headerRow.join(secondColumn, firstColumn);

        assertEquals(
                List.of(fourthColumn, secondColumn, firstColumn, thirdColumn),
                grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_multiSelect_getColumnsInClientOrder() {
        ui.add(grid);
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        grid.setSelectionMode(Grid.SelectionMode.MULTI);

        assertEquals(
                List.of(fourthColumn, secondColumn, firstColumn, thirdColumn),
                grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_withoutNewColumn_newColumnKeepsItsPlace() {
        Grid.Column<String> fifthColumn = grid.addColumn(str -> str);

        // The browser sent the order before it got the fifth column
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        assertEquals(List.of(fourthColumn, secondColumn, firstColumn,
                thirdColumn, fifthColumn), grid.getColumns());
    }

    @Test
    void clientColumnReorderEvent_reattach_columnElementsInClientOrder() {
        ui.add(grid);
        fireClientColumnReorderEvent(fourthColumn, secondColumn, firstColumn,
                thirdColumn);

        ui.remove(grid);
        ui.add(grid);

        assertEquals("fourthColumn, secondColumn, firstColumn, thirdColumn",
                dumpColumnHierarchyFromDOM());
        assertEquals(
                List.of(fourthColumn, secondColumn, firstColumn, thirdColumn),
                grid.getColumns());
    }

    @SafeVarargs
    private void fireClientColumnReorderEvent(Grid.Column<String>... columns) {
        ArrayNode columnIds = JacksonUtils.createArrayNode();
        for (Grid.Column<String> column : columns) {
            columnIds.add(column.getInternalId());
        }
        ComponentUtil.fireEvent(grid,
                new ColumnReorderEvent<>(grid, true, columnIds));
    }

    private String dumpColumnHierarchyFromDOM() {
        return dumpColumnHierarchyFromDOM(grid);
    }

    private String dumpColumnHierarchyFromDOM(Component component) {
        return component.getChildren().map(child -> {
            if (child instanceof Grid.Column) {
                return ((Grid.Column) child).getKey();
            } else {
                return "(" + dumpColumnHierarchyFromDOM(child) + ")";
            }
        }).collect(Collectors.joining(", "));
    }
}
