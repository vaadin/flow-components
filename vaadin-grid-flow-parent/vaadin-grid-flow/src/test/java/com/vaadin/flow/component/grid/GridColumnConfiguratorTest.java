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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.component.grid.GridColumnConfigurator.ListOrder;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.dom.DomEvent;
import com.vaadin.flow.internal.JacksonUtils;
import com.vaadin.flow.internal.nodefeature.ElementListenerMap;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.tests.MockUIExtension;

import tools.jackson.databind.JsonNode;

class GridColumnConfiguratorTest {
    @RegisterExtension
    final MockUIExtension ui = new MockUIExtension();

    private Grid<String> grid;
    private Column<String> nameColumn;
    private Column<String> emailColumn;
    private Column<String> cityColumn;
    private GridColumnConfigurator configurator;
    private List<ColumnVisibilityChangeEvent<String>> events;

    @BeforeEach
    void setup() {
        grid = new Grid<>();
        nameColumn = grid.addColumn(item -> item).setHeader("Name");
        emailColumn = grid.addColumn(item -> item).setHeader("Email");
        cityColumn = grid.addColumn(item -> item).setHeader("City");
        events = new ArrayList<>();
        grid.addColumnVisibilityChangeListener(events::add);

        configurator = new GridColumnConfigurator(grid);
        ui.add(grid);
        ui.add(configurator);
    }

    @Test
    void setGrid_getGrid() {
        Assertions.assertNull(new GridColumnConfigurator().getGrid());
        Assertions.assertSame(grid, configurator.getGrid());

        var otherGrid = new Grid<String>();
        configurator.setGrid(otherGrid);
        Assertions.assertSame(otherGrid, configurator.getGrid());

        configurator.setGrid(null);
        Assertions.assertNull(configurator.getGrid());
    }

    @Test
    void setTitleVisible_isTitleVisible() {
        Assertions.assertFalse(configurator.isTitleVisible());

        configurator.setTitleVisible(true);
        Assertions.assertTrue(configurator.isTitleVisible());
        Assertions.assertTrue(
                configurator.getElement().getProperty("titleVisible", false));

        configurator.setTitleVisible(false);
        Assertions.assertFalse(configurator.isTitleVisible());
        Assertions.assertFalse(
                configurator.getElement().getProperty("titleVisible", false));
    }

    @Test
    void setHeadingLevel_getHeadingLevel() {
        Assertions.assertNull(configurator.getHeadingLevel());

        configurator.setHeadingLevel(2);
        Assertions.assertEquals(2, configurator.getHeadingLevel());
        Assertions.assertEquals(2,
                configurator.getElement().getProperty("headingLevel", 0));

        configurator.setHeadingLevel(null);
        Assertions.assertNull(configurator.getHeadingLevel());
        Assertions.assertFalse(
                configurator.getElement().hasProperty("headingLevel"));
    }

    @Test
    void setSearchFieldVisible_isSearchFieldVisible() {
        Assertions.assertFalse(configurator.isSearchFieldVisible());

        configurator.setSearchFieldVisible(true);
        Assertions.assertTrue(configurator.isSearchFieldVisible());
        Assertions.assertTrue(configurator.getElement()
                .getProperty("searchFieldVisible", false));

        configurator.setSearchFieldVisible(false);
        Assertions.assertFalse(configurator.isSearchFieldVisible());
        Assertions.assertFalse(configurator.getElement()
                .getProperty("searchFieldVisible", false));
    }

    @Test
    void setSortButtonVisible_isSortButtonVisible() {
        Assertions.assertFalse(configurator.isSortButtonVisible());

        configurator.setSortButtonVisible(true);
        Assertions.assertTrue(configurator.isSortButtonVisible());
        Assertions.assertTrue(configurator.getElement()
                .getProperty("sortButtonVisible", false));

        configurator.setSortButtonVisible(false);
        Assertions.assertFalse(configurator.isSortButtonVisible());
        Assertions.assertFalse(configurator.getElement()
                .getProperty("sortButtonVisible", false));
    }

    @Test
    void setListOrder_getListOrder() {
        Assertions.assertEquals(ListOrder.ACTUAL, configurator.getListOrder());

        configurator.setListOrder(ListOrder.ALPHABETIC);
        Assertions.assertEquals(ListOrder.ALPHABETIC,
                configurator.getListOrder());
        Assertions.assertEquals("alphabetic",
                configurator.getElement().getProperty("listOrder"));

        configurator.setListOrder(ListOrder.ACTUAL);
        Assertions.assertEquals(ListOrder.ACTUAL, configurator.getListOrder());
        Assertions.assertEquals("actual",
                configurator.getElement().getProperty("listOrder"));
    }

    @Test
    void setListOrder_null_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> configurator.setListOrder(null));
    }

    @Test
    void userSortsList_listOrderUpdated() {
        configurator.getElement().setProperty("listOrder", "alphabetic");
        Assertions.assertEquals(ListOrder.ALPHABETIC,
                configurator.getListOrder());
    }

    @Test
    void clientSendsUnknownListOrder_actualOrderReturned() {
        configurator.getElement().setProperty("listOrder", "random");
        Assertions.assertEquals(ListOrder.ACTUAL, configurator.getListOrder());
    }

    @Test
    void setAllColumnsCheckboxVisible_isAllColumnsCheckboxVisible() {
        Assertions.assertFalse(configurator.isAllColumnsCheckboxVisible());

        configurator.setAllColumnsCheckboxVisible(true);
        Assertions.assertTrue(configurator.isAllColumnsCheckboxVisible());
        Assertions.assertTrue(configurator.getElement()
                .getProperty("allColumnsCheckboxVisible", false));

        configurator.setAllColumnsCheckboxVisible(false);
        Assertions.assertFalse(configurator.isAllColumnsCheckboxVisible());
        Assertions.assertFalse(configurator.getElement()
                .getProperty("allColumnsCheckboxVisible", false));
    }

    @Test
    void setColumnOptionsVisible_isColumnOptionsVisible() {
        Assertions.assertFalse(configurator.isColumnOptionsVisible());

        configurator.setColumnOptionsVisible(true);
        Assertions.assertTrue(configurator.isColumnOptionsVisible());
        Assertions.assertTrue(configurator.getElement()
                .getProperty("columnOptionsVisible", false));

        configurator.setColumnOptionsVisible(false);
        Assertions.assertFalse(configurator.isColumnOptionsVisible());
    }

    @Test
    void setResizeStep_getResizeStep() {
        Assertions.assertEquals(50, configurator.getResizeStep());

        configurator.setResizeStep(20);
        Assertions.assertEquals(20, configurator.getResizeStep());
        Assertions.assertEquals(20,
                configurator.getElement().getProperty("resizeStep", 0));
    }

    @Test
    void setResizeStep_notPositive_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> configurator.setResizeStep(0));
    }

    @Test
    void attach_gridElementSetAsTarget() {
        Assertions.assertEquals(List.of(grid.getElement()), getTargets());
    }

    @Test
    void reattach_gridElementSetAsTargetAgain() {
        getTargets();

        ui.remove(configurator);
        ui.add(configurator);
        Assertions.assertEquals(List.of(grid.getElement()), getTargets());
    }

    @Test
    void reattachGrid_gridElementSetAsTargetAgain() {
        getTargets();

        ui.remove(grid);
        ui.add(grid);
        Assertions.assertEquals(List.of(grid.getElement()), getTargets());
    }

    @Test
    void detachGrid_targetCleared() {
        getTargets();

        ui.remove(grid);
        var targets = getTargets();
        Assertions.assertEquals(1, targets.size());
        Assertions.assertNull(targets.get(0));
    }

    @Test
    void replaceGrid_newGridElementSetAsTarget() {
        getTargets();

        var otherGrid = new Grid<String>();
        ui.add(otherGrid);
        configurator.setGrid(otherGrid);
        Assertions.assertEquals(List.of(otherGrid.getElement()), getTargets());
    }

    @Test
    void removeGrid_targetCleared() {
        getTargets();

        configurator.setGrid(null);
        var targets = getTargets();
        Assertions.assertEquals(1, targets.size());
        Assertions.assertNull(targets.get(0));
    }

    @Test
    void addToFooter_getFooterComponents() {
        Assertions.assertEquals(0, configurator.getFooterComponents().length);

        var first = new Span("First");
        var second = new Span("Second");
        configurator.addToFooter(first, second);

        Assertions.assertArrayEquals(new Component[] { first, second },
                configurator.getFooterComponents());
        Assertions.assertEquals("footer",
                first.getElement().getAttribute("slot"));
    }

    @Test
    void addToFooter_null_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> configurator.addToFooter((Component) null));
    }

    @Test
    void focus_focusCalledOnClient() {
        configurator.focus();

        Assertions.assertEquals(1,
                ui.dumpJsCalls(configurator.getElement(), "focus").size());
    }

    @Test
    void setI18n_getI18n() {
        Assertions.assertNull(configurator.getI18n());

        var i18n = new GridColumnConfiguratorI18n().setTitle("Sarakkeet")
                .setAllColumns("Kaikki sarakkeet");
        configurator.setI18n(i18n);

        Assertions.assertSame(i18n, configurator.getI18n());
        var json = (JsonNode) configurator.getElement().getPropertyRaw("i18n");
        Assertions.assertEquals("Sarakkeet", json.get("title").asString());
        Assertions.assertEquals("Kaikki sarakkeet",
                json.get("allColumns").asString());
        Assertions.assertEquals(2, json.size());
    }

    @Test
    void setI18n_searchTexts_sentToClient() {
        configurator.setI18n(new GridColumnConfiguratorI18n()
                .setMatchingColumns("Kaikki osumat")
                .setSearchResultNone("Ei osumia").setSearchResultOne("1 osuma")
                .setSearchResultMany("{count} osumaa"));

        var json = (JsonNode) configurator.getElement().getPropertyRaw("i18n");
        Assertions.assertEquals("Kaikki osumat",
                json.get("matchingColumns").asString());
        Assertions.assertEquals("Ei osumia",
                json.get("searchResultNone").asString());
        Assertions.assertEquals("1 osuma",
                json.get("searchResultOne").asString());
        Assertions.assertEquals("{count} osumaa",
                json.get("searchResultMany").asString());
    }

    @Test
    void setI18n_columnOptionTexts_sentToClient() {
        configurator.setI18n(new GridColumnConfiguratorI18n()
                .setColumnOptions("Sarakkeen {column} asetukset")
                .setMoveTowardsStart("Siirrä vasemmalle")
                .setMoveTowardsEnd("Siirrä oikealle").setGrow("Levennä")
                .setShrink("Kavenna").setAutoWidth("Sovita sisältöön")
                .setFreezeToStart("Kiinnitä vasemmalle")
                .setFreezeToEnd("Kiinnitä oikealle")
                .setUnfreeze("Poista kiinnitys"));

        var json = (JsonNode) configurator.getElement().getPropertyRaw("i18n");
        Assertions.assertEquals("Sarakkeen {column} asetukset",
                json.get("columnOptions").asString());
        Assertions.assertEquals("Siirrä vasemmalle",
                json.get("moveTowardsStart").asString());
        Assertions.assertEquals("Siirrä oikealle",
                json.get("moveTowardsEnd").asString());
        Assertions.assertEquals("Levennä", json.get("grow").asString());
        Assertions.assertEquals("Kavenna", json.get("shrink").asString());
        Assertions.assertEquals("Sovita sisältöön",
                json.get("autoWidth").asString());
        Assertions.assertEquals("Kiinnitä vasemmalle",
                json.get("freezeToStart").asString());
        Assertions.assertEquals("Kiinnitä oikealle",
                json.get("freezeToEnd").asString());
        Assertions.assertEquals("Poista kiinnitys",
                json.get("unfreeze").asString());
    }

    @Test
    void setI18n_null_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> configurator.setI18n(null));
    }

    @Test
    void columnsListedByHeaderText() {
        assertItems("Name", "Email", "City");
    }

    @Test
    void noGrid_noItems() {
        configurator.setGrid(null);

        assertItems();
    }

    @Test
    void columnWithLabel_listedByLabel() {
        emailColumn.setLabel("Email address");

        assertItems("Name", "Email address", "City");
    }

    @Test
    void columnWithHeaderComponent_listedByComponentText() {
        emailColumn.setHeader(new Span("Mail"));

        assertItems("Name", "Mail", "City");
    }

    @Test
    void columnWithoutName_notListed() {
        grid.addColumn(item -> item);

        assertItems("Name", "Email", "City");
    }

    @Test
    void columnWithoutHeader_labelSet_listed() {
        grid.addColumn(item -> item).setLabel("Actions");

        assertItems("Name", "Email", "City", "Actions");
    }

    @Test
    void hiddenColumn_itemHidden() {
        emailColumn.setVisible(false);

        assertItems("Name", "Email hidden", "City");
    }

    @Test
    void notHideableColumn_itemHidingDisabled() {
        nameColumn.setHideable(false);

        assertItems("Name hidingDisabled", "Email", "City");
    }

    @Test
    void columnVisibilityBoundToSignal_itemHidingDisabled() {
        var visibleSignal = new ValueSignal<>(true);
        emailColumn.bindVisible(visibleSignal);
        assertItems("Name", "Email hidingDisabled", "City");

        visibleSignal.set(false);
        assertItems("Name", "Email hidden hidingDisabled", "City");
    }

    @Test
    void addColumn_itemAdded() {
        assertItems("Name", "Email", "City");

        grid.addColumn(item -> item).setHeader("Country");

        assertItems("Name", "Email", "City", "Country");
    }

    @Test
    void removeColumn_itemRemoved() {
        assertItems("Name", "Email", "City");

        grid.removeColumn(emailColumn);

        assertItems("Name", "City");
    }

    @Test
    void changeHeader_itemRenamed() {
        assertItems("Name", "Email", "City");

        emailColumn.setHeader("Mail");

        assertItems("Name", "Mail", "City");
    }

    @Test
    void setColumnOrder_itemsInNewOrder() {
        assertItems("Name", "Email", "City");

        grid.setColumnOrder(cityColumn, nameColumn, emailColumn);

        assertItems("City", "Name", "Email");
    }

    @Test
    void userReordersColumns_itemsInNewOrder() {
        ComponentUtil.fireEvent(grid, new ColumnReorderEvent<>(grid, true,
                List.of(emailColumn, cityColumn, nameColumn)));

        assertItems("Email", "City", "Name");
    }

    @Test
    void userReordersColumns_configuratorCreatedLater_itemsInNewOrder() {
        ComponentUtil.fireEvent(grid, new ColumnReorderEvent<>(grid, true,
                List.of(emailColumn, cityColumn, nameColumn)));

        configurator = new GridColumnConfigurator(grid);
        ui.add(configurator);

        assertItems("Email", "City", "Name");
    }

    @Test
    void notAttached_gridNotListenedTo() {
        var listenedGrid = new ListenerCountingGrid();

        new GridColumnConfigurator(listenedGrid);

        Assertions.assertEquals(0, listenedGrid.reorderListeners);
    }

    @Test
    void detach_gridNoLongerListenedTo() {
        var listenedGrid = new ListenerCountingGrid();
        configurator.setGrid(listenedGrid);
        Assertions.assertEquals(1, listenedGrid.reorderListeners);

        ui.remove(configurator);

        Assertions.assertEquals(0, listenedGrid.reorderListeners);
    }

    @Test
    void replaceGrid_oldGridNoLongerListenedTo() {
        var listenedGrid = new ListenerCountingGrid();
        configurator.setGrid(listenedGrid);

        configurator.setGrid(grid);

        Assertions.assertEquals(0, listenedGrid.reorderListeners);
    }

    @Test
    void columnsChangedWhileDetached_attach_itemsUpdated() {
        assertItems("Name", "Email", "City");
        ui.remove(configurator);

        grid.addColumn(item -> item).setHeader("Phone");
        cityColumn.setVisible(false);
        ui.add(configurator);

        assertItems("Name", "Email", "City hidden", "Phone");
    }

    @Test
    void replaceGrid_columnsOfNewGridListed() {
        var otherGrid = new Grid<String>();
        otherGrid.addColumn(item -> item).setHeader("Other");
        configurator.setGrid(otherGrid);
        assertItems("Other");

        grid.addColumn(item -> item).setHeader("Country");
        assertItems("Other");
    }

    @Test
    void treeGrid_userHidesHierarchyColumn_columnHidden() {
        var treeGrid = new TreeGrid<String>();
        var hierarchyColumn = treeGrid.addHierarchyColumn(item -> item)
                .setHeader("Folder");
        treeGrid.addColumn(item -> item).setHeader("Size");
        ui.add(treeGrid);
        configurator.setGrid(treeGrid);
        assertItems("Folder", "Size");

        fireItemsVisibilityChange(true, "Folder");

        Assertions.assertFalse(hierarchyColumn.isVisible());
        assertItems("Folder hidden", "Size");
    }

    @Test
    void appendHeaderRow_columnsListedByDefaultHeader() {
        var filterRow = grid.appendHeaderRow();
        filterRow.getCell(nameColumn).setText("Filter");

        assertItems("Name", "Email", "City");
    }

    @Test
    void prependHeaderRow_columnsListedByDefaultHeader() {
        var topRow = grid.prependHeaderRow();
        topRow.getCell(nameColumn).setText("Person");

        assertItems("Name", "Email", "City");
    }

    @Test
    void joinHeaderCells_columnsListedInGroup() {
        var topRow = grid.prependHeaderRow();
        topRow.join(emailColumn, cityColumn).setText("Contact");

        assertItems("Name", "Contact", "  Email", "  City");
    }

    @Test
    void joinHeaderCellsWithoutText_columnsListedWithoutGroup() {
        grid.prependHeaderRow().join(emailColumn, cityColumn);

        assertItems("Name", "Email", "City");
    }

    @Test
    void userHidesColumn_columnHidden() {
        fireItemsVisibilityChange(true, "Email");

        Assertions.assertFalse(emailColumn.isVisible());
        assertItems("Name", "Email hidden", "City");
    }

    @Test
    void userShowsColumn_columnVisible() {
        emailColumn.setVisible(false);

        fireItemsVisibilityChange(false, "Email");

        Assertions.assertTrue(emailColumn.isVisible());
    }

    @Test
    void userHidesColumns_singleEventFromClient() {
        fireItemsVisibilityChange(true, "Email", "City");

        Assertions.assertEquals(1, events.size());
        Assertions.assertTrue(events.get(0).isFromClient());
        Assertions.assertEquals(List.of(emailColumn, cityColumn),
                events.get(0).getColumns());
    }

    @Test
    void userHidesHiddenColumn_noEvent() {
        emailColumn.setVisible(false);
        events.clear();

        fireItemsVisibilityChange(true, "Email");

        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void userHidesNotHideableColumn_columnStaysVisible() {
        var emailKey = getKey("Email");
        emailColumn.setHideable(false);

        fireItemsVisibilityChange(true, List.of(emailKey));

        Assertions.assertTrue(emailColumn.isVisible());
        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void userHidesColumnBoundToSignal_columnStaysVisible() {
        var emailKey = getKey("Email");
        emailColumn.bindVisible(new ValueSignal<>(true));

        fireItemsVisibilityChange(true, List.of(emailKey));

        Assertions.assertTrue(emailColumn.isVisible());
        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void columnVisibilityBoundWithWriteCallback_itemHidingEnabled() {
        var visibleSignal = new ValueSignal<>(true);
        emailColumn.bindVisible(visibleSignal, visibleSignal::set);

        assertItems("Name", "Email", "City");
    }

    @Test
    void userHidesColumnBoundWithWriteCallback_signalUpdated() {
        var visibleSignal = new ValueSignal<>(true);
        emailColumn.bindVisible(visibleSignal, visibleSignal::set);

        fireItemsVisibilityChange(true, "Email");

        Assertions.assertFalse(visibleSignal.peek());
        Assertions.assertFalse(emailColumn.isVisible());
        Assertions.assertEquals(1, events.size());
        Assertions.assertTrue(events.get(0).isFromClient());
        Assertions.assertEquals(List.of(emailColumn),
                events.get(0).getColumns());
        assertItems("Name", "Email hidden", "City");
    }

    @Test
    void userHidesColumns_oneBoundWithWriteCallback_singleEventFromClient() {
        var visibleSignal = new ValueSignal<>(true);
        emailColumn.bindVisible(visibleSignal, visibleSignal::set);

        fireItemsVisibilityChange(true, "Email", "City");

        Assertions.assertEquals(1, events.size());
        Assertions.assertTrue(events.get(0).isFromClient());
        Assertions.assertEquals(List.of(emailColumn, cityColumn),
                events.get(0).getColumns());
    }

    @Test
    void userShowsColumnBoundWithWriteCallback_signalUpdated() {
        var visibleSignal = new ValueSignal<>(false);
        emailColumn.bindVisible(visibleSignal, visibleSignal::set);

        fireItemsVisibilityChange(false, "Email");

        Assertions.assertTrue(visibleSignal.peek());
        Assertions.assertTrue(emailColumn.isVisible());
    }

    @Test
    void writeCallbackKeepsSignal_userHidesColumn_columnStaysVisible() {
        var visibleSignal = new ValueSignal<>(true);
        var requests = new ArrayList<Boolean>();
        emailColumn.bindVisible(visibleSignal, requests::add);

        fireItemsVisibilityChange(true, "Email");

        Assertions.assertEquals(List.of(false), requests);
        Assertions.assertTrue(emailColumn.isVisible());
        Assertions.assertTrue(events.isEmpty());
        assertItems("Name", "Email", "City");
    }

    @Test
    void notHideableColumnBoundWithWriteCallback_userHidesColumn_callbackNotInvoked() {
        var emailKey = getKey("Email");
        var visibleSignal = new ValueSignal<>(true);
        var requests = new ArrayList<Boolean>();
        emailColumn.bindVisible(visibleSignal, requests::add);
        emailColumn.setHideable(false);

        fireItemsVisibilityChange(true, List.of(emailKey));

        Assertions.assertTrue(requests.isEmpty());
    }

    @Test
    void userHidesUnknownColumn_ignored() {
        fireItemsVisibilityChange(true, List.of("unknown"));

        Assertions.assertTrue(events.isEmpty());
        assertItems("Name", "Email", "City");
    }

    @Test
    void invalidEventData_ignored() {
        var data = JacksonUtils.createObjectNode();
        data.put("event.detail.keys", "foo");
        data.put("event.detail.hidden", "bar");

        fireDomEvent(data);

        Assertions.assertTrue(events.isEmpty());
        assertItems("Name", "Email", "City");
    }

    @Test
    void noGrid_userHidesColumn_ignored() {
        var emailKey = getKey("Email");
        configurator.setGrid(null);

        fireItemsVisibilityChange(true, List.of(emailKey));

        Assertions.assertTrue(emailColumn.isVisible());
    }

    /**
     * Gets the grid elements that were set as the target of the client-side
     * configurator since the last call.
     */
    private List<Object> getTargets() {
        return ui
                .dumpJsCalls(configurator.getElement(),
                        GridColumnConfiguratorJs.class)
                .stream().map(call -> call.arguments().get(0)).toList();
    }

    private void assertItems(String... expected) {
        var actual = new ArrayList<String>();
        describeItems(getItems(), "", actual);
        Assertions.assertEquals(List.of(expected), actual);
    }

    private static void describeItems(JsonNode items, String indent,
            List<String> result) {
        for (var item : items) {
            var description = indent + item.get("name").asString();
            if (item.path("hidden").asBoolean()) {
                description += " hidden";
            }
            if (item.path("hidingDisabled").asBoolean()) {
                description += " hidingDisabled";
            }
            result.add(description);
            if (item.has("children")) {
                describeItems(item.get("children"), indent + "  ", result);
            }
        }
    }

    private static class ListenerCountingGrid extends Grid<String> {
        private int reorderListeners;

        @Override
        public Registration addColumnReorderListener(
                ComponentEventListener<ColumnReorderEvent<String>> listener) {
            var registration = super.addColumnReorderListener(listener);
            reorderListeners++;
            return () -> {
                registration.remove();
                reorderListeners--;
            };
        }
    }

    private JsonNode getItems() {
        ui.fakeClientCommunication();
        return (JsonNode) configurator.getElement().getPropertyRaw("_items");
    }

    private String getKey(String name) {
        return getItems().findParents("name").stream()
                .filter(item -> item.get("name").asString().equals(name))
                .findFirst().orElseThrow().get("key").asString();
    }

    private void fireItemsVisibilityChange(boolean hidden, String... names) {
        fireItemsVisibilityChange(hidden,
                List.of(names).stream().map(this::getKey).toList());
    }

    private void fireItemsVisibilityChange(boolean hidden, List<String> keys) {
        var data = JacksonUtils.createObjectNode();
        var keysNode = data.putArray("event.detail.keys");
        keys.forEach(keysNode::add);
        data.put("event.detail.hidden", hidden);
        fireDomEvent(data);
    }

    private void fireDomEvent(JsonNode data) {
        configurator.getElement().getNode().getFeature(ElementListenerMap.class)
                .fireEvent(new DomEvent(configurator.getElement(),
                        "items-visibility-change", data));
    }
}
