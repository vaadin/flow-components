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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.dom.DomEvent;
import com.vaadin.flow.internal.JacksonUtils;
import com.vaadin.flow.internal.nodefeature.ElementListenerMap;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.tests.MockUIExtension;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

class GridColumnConfiguratorSupportTest {
    @RegisterExtension
    final MockUIExtension ui = new MockUIExtension();

    private Grid<String> grid;
    private Column<String> firstColumn;
    private Column<String> secondColumn;
    private Column<String> thirdColumn;
    private List<ColumnVisibilityChangeEvent<String>> events;

    @BeforeEach
    void setup() {
        grid = new Grid<>();
        firstColumn = grid.addColumn(item -> item).setHeader("First");
        secondColumn = grid.addColumn(item -> item).setHeader("Second");
        thirdColumn = grid.addColumn(item -> item).setHeader("Third");
        events = new ArrayList<>();
        grid.addColumnVisibilityChangeListener(events::add);
        ui.add(grid);
    }

    @Test
    void noConfigurator_noListSent() {
        ui.fakeClientCommunication();

        Assertions.assertFalse(grid.getElement()
                .hasProperty(GridColumnConfiguratorSupport.ITEMS_PROPERTY));
    }

    @Test
    void noConfigurator_visibilityChangeEventIgnored() {
        Assertions.assertFalse(hasVisibilityChangeListener());

        fireVisibilityChange(change(firstColumn, true));

        Assertions.assertTrue(firstColumn.isVisible());
        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void configuratorAdded_listenerRegisteredAndListSent() {
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertTrue(hasVisibilityChangeListener());
        Assertions.assertEquals(1, getRevision());
        Assertions.assertEquals(0, getLastChangeId());
        Assertions.assertEquals("First, Second, Third", describeItems());
    }

    @Test
    void configuratorCountGoesUpAndDown_listenerKeptWhileAboveZero() {
        addConfigurator();
        addConfigurator();
        ui.fakeClientCommunication();
        removeConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertTrue(hasVisibilityChangeListener());
        Assertions.assertEquals(1, getRevision());

        fireVisibilityChange(change(firstColumn, true));

        Assertions.assertFalse(firstColumn.isVisible());
    }

    @Test
    void configuratorCountGoesToZero_listenerRemovedAndListRemoved() {
        addConfigurator();
        ui.fakeClientCommunication();

        removeConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertFalse(hasVisibilityChangeListener());
        Assertions.assertFalse(grid.getElement()
                .hasProperty(GridColumnConfiguratorSupport.ITEMS_PROPERTY));

        fireVisibilityChange(change(firstColumn, true));

        Assertions.assertTrue(firstColumn.isVisible());
        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void configuratorRemovedWithoutAdd_throws() {
        Assertions.assertThrows(IllegalStateException.class,
                this::removeConfigurator);
    }

    @Test
    void configuratorCountGoesToZero_columnChanges_noListSent() {
        addConfigurator();
        ui.fakeClientCommunication();
        removeConfigurator();

        firstColumn.setVisible(false);
        ui.fakeClientCommunication();

        Assertions.assertFalse(grid.getElement()
                .hasProperty(GridColumnConfiguratorSupport.ITEMS_PROPERTY));
    }

    @Test
    void configuratorRemovedAndAddedAgain_listSentWithNewRevision() {
        addConfigurator();
        ui.fakeClientCommunication();
        removeConfigurator();
        ui.fakeClientCommunication();

        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals(2, getRevision());
        Assertions.assertEquals("First, Second, Third", describeItems());
    }

    @Test
    void columnItem_hasKeyNameAndFlags() {
        secondColumn.setVisible(false);
        thirdColumn.setHideable(false);
        addConfigurator();
        ui.fakeClientCommunication();

        ArrayNode items = getItems();
        Assertions.assertEquals(3, items.size());
        assertColumnItem(items.get(0), firstColumn, "First", false, false);
        assertColumnItem(items.get(1), secondColumn, "Second", true, false);
        assertColumnItem(items.get(2), thirdColumn, "Third", false, true);
    }

    @Test
    void columnVisibleBoundOneWay_hidingDisabled() {
        firstColumn.bindVisible(new ValueSignal<>(true));
        secondColumn.bindVisible(new ValueSignal<>(true), visible -> {
        });
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertTrue(
                getItems().get(0).get("hidingDisabled").booleanValue());
        Assertions.assertFalse(
                getItems().get(1).get("hidingDisabled").booleanValue());
    }

    @Test
    void label_usedAsName() {
        firstColumn.setLabel("First name");
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("First name, Second, Third", describeItems());
    }

    @Test
    void headerComponent_textNotUsed_listedWithEmptyName() {
        firstColumn.setHeader(new Span("First"));
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals(", Second, Third", describeItems());
        Assertions.assertEquals(firstColumn.getInternalId(),
                getItems().get(0).get("key").asString());
    }

    @Test
    void noHeader_listedWithEmptyName() {
        grid.addColumn(item -> item);
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("First, Second, Third, ", describeItems());
    }

    @Test
    void joinedHeaderCells_groupItemWithChildren() {
        grid.prependHeaderRow().join(firstColumn, secondColumn)
                .setText("Group");
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("Group(First, Second), Third", describeItems());
        JsonNode group = getItems().get(0);
        Assertions.assertFalse(group.has("hidden"));
        Assertions.assertFalse(group.has("hidingDisabled"));
        Assertions.assertNotEquals(firstColumn.getInternalId(),
                group.get("key").asString());
    }

    @Test
    void groupLabel_usedAsName() {
        HeaderRow.HeaderCell cell = grid.prependHeaderRow().join(firstColumn,
                secondColumn);
        cell.setText("Group");
        cell.setLabel("Group label");
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("Group label(First, Second), Third",
                describeItems());
    }

    @Test
    void groupWithoutHeader_listedWithEmptyName() {
        grid.prependHeaderRow().join(firstColumn, secondColumn);
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("(First, Second), Third", describeItems());
    }

    @Test
    void nestedGroups_nestedItemsWithUniqueKeys() {
        grid.prependHeaderRow().join(firstColumn, secondColumn)
                .setText("Inner");
        HeaderRow outerRow = grid.prependHeaderRow();
        outerRow.join(outerRow.getCell(firstColumn),
                outerRow.getCell(thirdColumn)).setText("Outer");
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("Outer(Inner(First, Second), Third)",
                describeItems());
        JsonNode outer = getItems().get(0);
        JsonNode inner = outer.get("children").get(0);
        Assertions.assertNotEquals(outer.get("key").asString(),
                inner.get("key").asString());
    }

    @Test
    void prependedHeaderRow_singleColumnGroupsMergedIntoColumns() {
        HeaderRow topRow = grid.prependHeaderRow();
        topRow.getCell(firstColumn).setText("Top");
        addConfigurator();
        ui.fakeClientCommunication();

        // The default header row is closer to the column than the top row
        Assertions.assertEquals("First, Second, Third", describeItems());
        assertColumnItem(getItems().get(0), firstColumn, "First", false, false);
    }

    @Test
    void appendedHeaderRowWithComponents_headerTextAboveUsed() {
        HeaderRow filterRow = grid.appendHeaderRow();
        filterRow.getCell(firstColumn).setComponent(new Span("Filter"));
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("First, Second, Third", describeItems());
        assertColumnItem(getItems().get(0), firstColumn, "First", false, false);
    }

    @Test
    void mergedGroups_labelAtAnyLevelBeforeHeaderText() {
        HeaderRow topRow = grid.prependHeaderRow();
        topRow.getCell(firstColumn).setLabel("Top label");
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("Top label, Second, Third", describeItems());
    }

    @Test
    void mergedGroups_labelClosestToColumnUsed() {
        HeaderRow topRow = grid.prependHeaderRow();
        topRow.getCell(firstColumn).setLabel("Top label");
        firstColumn.setLabel("Column label");
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("Column label, Second, Third", describeItems());
    }

    @Test
    void columnOrderSet_listInNewOrder() {
        grid.setColumnOrder(thirdColumn, firstColumn, secondColumn);
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("Third, First, Second", describeItems());
    }

    @Test
    void userReordersColumns_listInUserOrderAndSentAgain() {
        addConfigurator();
        ui.fakeClientCommunication();

        fireClientColumnReorderEvent(thirdColumn, firstColumn, secondColumn);
        ui.fakeClientCommunication();

        Assertions.assertEquals(2, getRevision());
        Assertions.assertEquals("Third, First, Second", describeItems());
    }

    @Test
    void userReordersColumnsInGroups_nestedItemsInUserOrder() {
        grid.prependHeaderRow().join(firstColumn, secondColumn)
                .setText("Group");
        addConfigurator();

        fireClientColumnReorderEvent(thirdColumn, secondColumn, firstColumn);
        ui.fakeClientCommunication();

        Assertions.assertEquals("Third, Group(Second, First)", describeItems());
    }

    @Test
    void userReordersColumns_gridAttachedAgain_listInUserOrder() {
        addConfigurator();
        fireClientColumnReorderEvent(thirdColumn, firstColumn, secondColumn);
        ui.fakeClientCommunication();

        ui.remove(grid);
        ui.add(grid);
        ui.fakeClientCommunication();

        Assertions.assertEquals("Third, First, Second", describeItems());
    }

    @Test
    void multiSelect_selectionColumnNotListed() {
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        addConfigurator();
        ui.fakeClientCommunication();

        Assertions.assertEquals("First, Second, Third", describeItems());
    }

    @Test
    void userHidesColumns_columnsHiddenAndListSentAgain() {
        addConfigurator();
        ui.fakeClientCommunication();

        fireVisibilityChange(change(firstColumn, true),
                change(secondColumn, true));
        ui.fakeClientCommunication();

        Assertions.assertFalse(firstColumn.isVisible());
        Assertions.assertFalse(secondColumn.isVisible());
        Assertions.assertEquals(1, events.size());
        Assertions.assertTrue(events.get(0).isFromClient());
        Assertions.assertEquals(List.of(firstColumn, secondColumn),
                events.get(0).getColumns());
        Assertions.assertEquals(2, getRevision());
        Assertions.assertTrue(getItems().get(0).get("hidden").booleanValue());
        Assertions.assertTrue(getItems().get(1).get("hidden").booleanValue());
    }

    @Test
    void userShowsColumn_columnShown() {
        firstColumn.setVisible(false);
        events.clear();
        addConfigurator();

        fireVisibilityChange(change(firstColumn, false));

        Assertions.assertTrue(firstColumn.isVisible());
        Assertions.assertTrue(events.get(0).isFromClient());
    }

    @Test
    void listenerRevertsUserChange_listSentAgainWithNewRevision() {
        grid.addColumnVisibilityChangeListener(event -> {
            if (event.isFromClient()) {
                event.getColumns().forEach(column -> column.setVisible(true));
            }
        });
        addConfigurator();
        ui.fakeClientCommunication();

        fireVisibilityChange(change(firstColumn, true));
        ui.fakeClientCommunication();

        Assertions.assertTrue(firstColumn.isVisible());
        Assertions.assertEquals(2, getRevision());
        Assertions.assertFalse(getItems().get(0).get("hidden").booleanValue());
    }

    @Test
    void userChangeWithoutEffect_listSentAgainWithNewRevision() {
        thirdColumn.setHideable(false);
        addConfigurator();
        ui.fakeClientCommunication();

        fireVisibilityChange(change(thirdColumn, true));
        ui.fakeClientCommunication();

        Assertions.assertTrue(thirdColumn.isVisible());
        Assertions.assertTrue(events.isEmpty());
        Assertions.assertEquals(2, getRevision());
        Assertions.assertFalse(getItems().get(2).get("hidden").booleanValue());
    }

    @Test
    void userChange_listSentWithChangeId() {
        addConfigurator();
        ui.fakeClientCommunication();

        fireVisibilityChange(3, change(firstColumn, true));
        ui.fakeClientCommunication();

        Assertions.assertEquals(3, getLastChangeId());
    }

    @Test
    void listenerRevertsUserChange_listSentWithChangeId() {
        grid.addColumnVisibilityChangeListener(event -> {
            if (event.isFromClient()) {
                event.getColumns().forEach(column -> column.setVisible(true));
            }
        });
        addConfigurator();
        ui.fakeClientCommunication();

        fireVisibilityChange(1, change(firstColumn, true));
        ui.fakeClientCommunication();

        Assertions.assertEquals(1, getLastChangeId());
        Assertions.assertFalse(getItems().get(0).get("hidden").booleanValue());
    }

    @Test
    void severalUserChangesInRoundTrip_listSentWithLastChangeId() {
        addConfigurator();
        ui.fakeClientCommunication();

        fireVisibilityChange(1, change(firstColumn, true));
        fireVisibilityChange(2, change(secondColumn, true));
        ui.fakeClientCommunication();

        Assertions.assertEquals(2, getRevision());
        Assertions.assertEquals(2, getLastChangeId());
    }

    @Test
    void lowerChangeId_lastChangeIdKept() {
        addConfigurator();
        fireVisibilityChange(2, change(firstColumn, true));
        fireVisibilityChange(1, change(secondColumn, true));
        ui.fakeClientCommunication();

        Assertions.assertEquals(2, getLastChangeId());
        Assertions.assertFalse(secondColumn.isVisible());
    }

    @Test
    void malformedChangeId_ignoredAndChangesApplied() {
        addConfigurator();
        fireVisibilityChange(1, change(firstColumn, true));

        fireVisibilityChangeWithData(
                JacksonUtils.createArrayNode().add(change(secondColumn, true)),
                JacksonUtils.getMapper().valueToTree("5"));
        fireVisibilityChangeWithData(
                JacksonUtils.createArrayNode().add(change(thirdColumn, true)),
                JacksonUtils.getMapper().valueToTree(2.5));
        ui.fakeClientCommunication();

        Assertions.assertEquals(1, getLastChangeId());
        Assertions.assertFalse(secondColumn.isVisible());
        Assertions.assertFalse(thirdColumn.isVisible());
    }

    @Test
    void gridAttachedAgain_changeIdReset() {
        addConfigurator();
        fireVisibilityChange(4, change(firstColumn, true));
        ui.fakeClientCommunication();

        ui.remove(grid);
        ui.fakeClientCommunication();
        ui.add(grid);
        ui.fakeClientCommunication();

        Assertions.assertEquals(0, getLastChangeId());
    }

    @Test
    void malformedEventData_ignored() {
        addConfigurator();
        ui.fakeClientCommunication();

        fireVisibilityChangeWithData(null);
        fireVisibilityChangeWithData(JacksonUtils.createObjectNode());
        fireVisibilityChangeWithData(
                JacksonUtils.getMapper().valueToTree("changes"));

        ObjectNode keyNotString = JacksonUtils.createObjectNode();
        keyNotString.put("key", 1);
        keyNotString.put("hidden", true);
        ObjectNode hiddenNotBoolean = change(firstColumn, true);
        hiddenNotBoolean.put("hidden", "true");
        ObjectNode keyMissing = JacksonUtils.createObjectNode();
        keyMissing.put("hidden", true);
        ObjectNode hiddenMissing = JacksonUtils.createObjectNode();
        hiddenMissing.put("key", firstColumn.getInternalId());
        ArrayNode changes = JacksonUtils.createArrayNode();
        changes.add("col0");
        changes.add(keyNotString);
        changes.add(hiddenNotBoolean);
        changes.add(keyMissing);
        changes.add(hiddenMissing);
        changes.addNull();
        fireVisibilityChangeWithData(changes);

        Assertions.assertTrue(firstColumn.isVisible());
        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void malformedEntries_validEntriesApplied() {
        addConfigurator();

        ArrayNode changes = JacksonUtils.createArrayNode();
        changes.add("col0");
        changes.add(change(secondColumn, true));
        fireVisibilityChangeWithData(changes);

        Assertions.assertTrue(firstColumn.isVisible());
        Assertions.assertFalse(secondColumn.isVisible());
    }

    @Test
    void unknownKey_ignored() {
        addConfigurator();

        ObjectNode unknown = JacksonUtils.createObjectNode();
        unknown.put("key", "unknown");
        unknown.put("hidden", true);
        fireVisibilityChange(unknown, change(firstColumn, true));

        Assertions.assertFalse(firstColumn.isVisible());
        Assertions.assertEquals(List.of(firstColumn),
                events.get(0).getColumns());
    }

    @Test
    void severalChangesInRoundTrip_listSentOnce() {
        addConfigurator();
        ui.fakeClientCommunication();

        firstColumn.setVisible(false);
        secondColumn.setLabel("Label");
        thirdColumn.setHeader("Header");
        ui.fakeClientCommunication();

        Assertions.assertEquals(2, getRevision());
        Assertions.assertEquals("First, Label, Header", describeItems());
    }

    @Test
    void columnVisibilityChanged_listSentAgain() {
        assertListSentAgainAfter(() -> firstColumn.setVisible(false));
        Assertions.assertTrue(getItems().get(0).get("hidden").booleanValue());
    }

    @Test
    void columnVisibilityBound_listSentAgain() {
        ValueSignal<Boolean> signal = new ValueSignal<>(true);
        assertListSentAgainAfter(() -> firstColumn.bindVisible(signal));
        assertListSentAgainAfter(() -> signal.set(false));
        Assertions.assertTrue(getItems().get(0).get("hidden").booleanValue());
    }

    @Test
    void hideableChanged_listSentAgain() {
        assertListSentAgainAfter(() -> firstColumn.setHideable(false));
        Assertions.assertTrue(
                getItems().get(0).get("hidingDisabled").booleanValue());
    }

    @Test
    void labelChanged_listSentAgain() {
        assertListSentAgainAfter(() -> firstColumn.setLabel("Label"));
        Assertions.assertEquals("Label, Second, Third", describeItems());
    }

    @Test
    void headerTextChanged_listSentAgain() {
        assertListSentAgainAfter(() -> firstColumn.setHeader("Header"));
        Assertions.assertEquals("Header, Second, Third", describeItems());
    }

    @Test
    void columnAdded_listSentAgain() {
        assertListSentAgainAfter(
                () -> grid.addColumn(item -> item).setHeader("Fourth"));
        Assertions.assertEquals("First, Second, Third, Fourth",
                describeItems());
    }

    @Test
    void columnRemoved_listSentAgain() {
        assertListSentAgainAfter(() -> grid.removeColumn(secondColumn));
        Assertions.assertEquals("First, Third", describeItems());
    }

    @Test
    void columnOrderChanged_listSentAgain() {
        assertListSentAgainAfter(() -> grid.setColumnOrder(thirdColumn,
                secondColumn, firstColumn));
        Assertions.assertEquals("Third, Second, First", describeItems());
    }

    @Test
    void headerCellsJoined_listSentAgain() {
        HeaderRow row = grid.prependHeaderRow();
        assertListSentAgainAfter(
                () -> row.join(secondColumn, thirdColumn).setText("Group"));
        Assertions.assertEquals("First, Group(Second, Third)", describeItems());
    }

    @Test
    void selectionModeChanged_listSentAgain() {
        assertListSentAgainAfter(
                () -> grid.setSelectionMode(Grid.SelectionMode.MULTI));
        Assertions.assertEquals("First, Second, Third", describeItems());
    }

    @Test
    void gridAttachedAgain_listSentAgain() {
        addConfigurator();
        ui.fakeClientCommunication();

        ui.remove(grid);
        ui.fakeClientCommunication();
        ui.add(grid);
        ui.fakeClientCommunication();

        Assertions.assertEquals(2, getRevision());
        Assertions.assertEquals("First, Second, Third", describeItems());
    }

    private void assertListSentAgainAfter(Runnable change) {
        addConfigurator();
        ui.fakeClientCommunication();
        int revision = getRevision();

        change.run();
        ui.fakeClientCommunication();

        Assertions.assertEquals(revision + 1, getRevision());
    }

    private void addConfigurator() {
        grid.getColumnConfiguratorSupport().addConfigurator();
    }

    private void removeConfigurator() {
        grid.getColumnConfiguratorSupport().removeConfigurator();
    }

    private boolean hasVisibilityChangeListener() {
        return grid.getElement().getNode().getFeature(ElementListenerMap.class)
                .getExpressions(
                        GridColumnConfiguratorSupport.VISIBILITY_CHANGE_EVENT)
                .contains(GridColumnConfiguratorSupport.CHANGES_EVENT_DATA);
    }

    private static ObjectNode change(Column<?> column, boolean hidden) {
        ObjectNode change = JacksonUtils.createObjectNode();
        change.put("key", column.getInternalId());
        change.put("hidden", hidden);
        return change;
    }

    private void fireVisibilityChange(ObjectNode... changes) {
        ArrayNode array = JacksonUtils.createArrayNode();
        for (ObjectNode change : changes) {
            array.add(change);
        }
        fireVisibilityChangeWithData(array);
    }

    private void fireVisibilityChange(long id, ObjectNode... changes) {
        ArrayNode array = JacksonUtils.createArrayNode();
        for (ObjectNode change : changes) {
            array.add(change);
        }
        fireVisibilityChangeWithData(array,
                JacksonUtils.getMapper().valueToTree(id));
    }

    private void fireVisibilityChangeWithData(JsonNode changes) {
        fireVisibilityChangeWithData(changes, null);
    }

    private void fireVisibilityChangeWithData(JsonNode changes, JsonNode id) {
        ObjectNode eventData = JacksonUtils.createObjectNode();
        if (changes != null) {
            eventData.set(GridColumnConfiguratorSupport.CHANGES_EVENT_DATA,
                    changes);
        }
        if (id != null) {
            eventData.set(GridColumnConfiguratorSupport.ID_EVENT_DATA, id);
        }
        grid.getElement().getNode().getFeature(ElementListenerMap.class)
                .fireEvent(new DomEvent(grid.getElement(),
                        GridColumnConfiguratorSupport.VISIBILITY_CHANGE_EVENT,
                        eventData));
    }

    @SafeVarargs
    private void fireClientColumnReorderEvent(Column<String>... columns) {
        ArrayNode columnIds = JacksonUtils.createArrayNode();
        for (Column<String> column : columns) {
            columnIds.add(column.getInternalId());
        }
        ComponentUtil.fireEvent(grid,
                new ColumnReorderEvent<>(grid, true, columnIds));
    }

    private JsonNode getList() {
        return (JsonNode) grid.getElement()
                .getPropertyRaw(GridColumnConfiguratorSupport.ITEMS_PROPERTY);
    }

    private int getRevision() {
        return getList().get("revision").intValue();
    }

    private long getLastChangeId() {
        return getList().get("lastChangeId").longValue();
    }

    private ArrayNode getItems() {
        return (ArrayNode) getList().get("items");
    }

    private static void assertColumnItem(JsonNode item, Column<?> column,
            String name, boolean hidden, boolean hidingDisabled) {
        Assertions.assertEquals(column.getElement().getProperty("_flowId"),
                item.get("key").asString());
        Assertions.assertEquals(name, item.get("name").asString());
        Assertions.assertEquals(hidden, item.get("hidden").booleanValue());
        Assertions.assertEquals(hidingDisabled,
                item.get("hidingDisabled").booleanValue());
        Assertions.assertFalse(item.has("children"));
    }

    /**
     * Describes the items as names, with the children of a group in parentheses
     * after its name.
     */
    private String describeItems() {
        return describe(getItems());
    }

    private static String describe(JsonNode items) {
        List<String> descriptions = new ArrayList<>();
        items.forEach(item -> {
            String name = item.get("name").asString();
            descriptions.add(item.has("children")
                    ? name + "(" + describe(item.get("children")) + ")"
                    : name);
        });
        return descriptions.stream().collect(Collectors.joining(", "));
    }
}
