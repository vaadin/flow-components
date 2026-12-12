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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.data.renderer.Renderer;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.tests.MockUIExtension;

class GridColumnVisibilityChangeTest {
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
        firstColumn = grid.addColumn(item -> item);
        secondColumn = grid.addColumn(item -> item);
        thirdColumn = grid.addColumn(item -> item);
        events = new ArrayList<>();
        grid.addColumnVisibilityChangeListener(events::add);
        ui.add(grid);
    }

    @Test
    void hideColumn_eventFired() {
        firstColumn.setVisible(false);

        assertSingleEvent(false, firstColumn);
        Assertions.assertFalse(firstColumn.isVisible());
    }

    @Test
    void showColumn_eventFired() {
        firstColumn.setVisible(false);
        events.clear();

        firstColumn.setVisible(true);

        assertSingleEvent(false, firstColumn);
        Assertions.assertTrue(firstColumn.isVisible());
    }

    @Test
    void setSameVisibility_noEventFired() {
        firstColumn.setVisible(true);

        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void hideColumns_oneEventPerColumn() {
        firstColumn.setVisible(false);
        secondColumn.setVisible(false);

        Assertions.assertEquals(2, events.size());
        Assertions.assertEquals(List.of(firstColumn),
                events.get(0).getColumns());
        Assertions.assertEquals(List.of(secondColumn),
                events.get(1).getColumns());
    }

    @Test
    void listenerReadsNewVisibility() {
        List<Boolean> visibilityInListener = new ArrayList<>();
        grid.addColumnVisibilityChangeListener(
                event -> visibilityInListener.add(firstColumn.isVisible()));

        firstColumn.setVisible(false);

        Assertions.assertEquals(List.of(false), visibilityInListener);
    }

    @Test
    void hideRemovedColumn_noEventFired() {
        grid.removeColumn(firstColumn);

        firstColumn.setVisible(false);

        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void hideColumnInDetachedGrid_eventFired() {
        grid.removeFromParent();

        firstColumn.setVisible(false);

        assertSingleEvent(false, firstColumn);
    }

    @Test
    void hideColumnInGroup_eventFired() {
        grid.appendHeaderRow();
        grid.prependHeaderRow().join(firstColumn, secondColumn);

        firstColumn.setVisible(false);

        assertSingleEvent(false, firstColumn);
    }

    @Test
    void removeListener_noEventFired() {
        var removedListenerEvents = new ArrayList<ColumnVisibilityChangeEvent<String>>();
        grid.addColumnVisibilityChangeListener(removedListenerEvents::add)
                .remove();

        firstColumn.setVisible(false);

        Assertions.assertTrue(removedListenerEvents.isEmpty());
    }

    @Test
    void addNullListener_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> grid.addColumnVisibilityChangeListener(null));
    }

    @Test
    void eventColumns_unmodifiable() {
        firstColumn.setVisible(false);

        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> events.get(0).getColumns().clear());
    }

    @Test
    void bindVisible_signalChanges_eventFired() {
        var visibleSignal = new ValueSignal<>(true);
        firstColumn.bindVisible(visibleSignal);
        Assertions.assertTrue(events.isEmpty());

        visibleSignal.set(false);

        assertSingleEvent(false, firstColumn);
        Assertions.assertFalse(firstColumn.isVisible());
    }

    @Test
    void bindVisible_initialValueHidesColumn_eventFired() {
        firstColumn.bindVisible(new ValueSignal<>(false));

        assertSingleEvent(false, firstColumn);
        Assertions.assertFalse(firstColumn.isVisible());
    }

    @Test
    void bindVisible_initialValueSameAsVisibility_noEventFired() {
        firstColumn.bindVisible(new ValueSignal<>(true));

        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void bindVisible_signalSetToSameValue_noEventFired() {
        var visibleSignal = new ValueSignal<>(true);
        firstColumn.bindVisible(visibleSignal);

        visibleSignal.set(true);

        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void bindVisibleTwoWay_signalChanges_eventFired() {
        var visibleSignal = new ValueSignal<>(true);
        firstColumn.bindVisible(visibleSignal, visibleSignal::set);

        visibleSignal.set(false);

        assertSingleEvent(false, firstColumn);
    }

    @Test
    void bindVisibleTwoWay_setVisible_eventFired() {
        var visibleSignal = new ValueSignal<>(true);
        firstColumn.bindVisible(visibleSignal, visibleSignal::set);

        firstColumn.setVisible(false);

        assertSingleEvent(false, firstColumn);
        Assertions.assertFalse(visibleSignal.peek());
    }

    @Test
    void bindVisibleTwoWay_setVisibleIgnoredByCallback_noEventFired() {
        var visibleSignal = new ValueSignal<>(true);
        firstColumn.bindVisible(visibleSignal, value -> {
        });

        firstColumn.setVisible(false);

        Assertions.assertTrue(events.isEmpty());
        Assertions.assertTrue(firstColumn.isVisible());
    }

    @Test
    void userHidesColumns_oneEventFromClient() {
        setColumnsVisibleFromClient(firstColumn, false, thirdColumn, false);

        assertSingleEvent(true, firstColumn, thirdColumn);
        Assertions.assertFalse(firstColumn.isVisible());
        Assertions.assertTrue(secondColumn.isVisible());
        Assertions.assertFalse(thirdColumn.isVisible());
    }

    @Test
    void userShowsAndHidesColumns_oneEventFromClientInRequestOrder() {
        secondColumn.setVisible(false);
        events.clear();

        setColumnsVisibleFromClient(thirdColumn, false, secondColumn, true);

        assertSingleEvent(true, thirdColumn, secondColumn);
        Assertions.assertTrue(secondColumn.isVisible());
        Assertions.assertFalse(thirdColumn.isVisible());
    }

    @Test
    void userShowsColumnHiddenByServer_columnShown() {
        firstColumn.setVisible(false);
        events.clear();

        setColumnsVisibleFromClient(firstColumn, true);

        assertSingleEvent(true, firstColumn);
        Assertions.assertTrue(firstColumn.isVisible());
    }

    @Test
    void userChangesUnknownColumn_ignored() {
        Map<String, Boolean> changes = new LinkedHashMap<>();
        changes.put("unknown", false);
        changes.put(secondColumn.getInternalId(), false);

        grid.setColumnsVisibleFromClient(changes);

        assertSingleEvent(true, secondColumn);
    }

    @Test
    void userChangesRemovedColumn_ignored() {
        String columnId = firstColumn.getInternalId();
        grid.removeColumn(firstColumn);

        grid.setColumnsVisibleFromClient(Map.of(columnId, false));

        Assertions.assertTrue(events.isEmpty());
        Assertions.assertTrue(firstColumn.isVisible());
    }

    @Test
    void userChangesWithNullVisibility_ignored() {
        Map<String, Boolean> changes = new HashMap<>();
        changes.put(firstColumn.getInternalId(), null);

        grid.setColumnsVisibleFromClient(changes);

        Assertions.assertTrue(events.isEmpty());
        Assertions.assertTrue(firstColumn.isVisible());
    }

    @Test
    void userHidesNotHideableColumn_ignored() {
        firstColumn.setHideable(false);

        setColumnsVisibleFromClient(firstColumn, false, secondColumn, false);

        assertSingleEvent(true, secondColumn);
        Assertions.assertTrue(firstColumn.isVisible());
    }

    @Test
    void userShowsNotHideableColumn_ignored() {
        firstColumn.setVisible(false);
        firstColumn.setHideable(false);
        events.clear();

        setColumnsVisibleFromClient(firstColumn, true);

        Assertions.assertTrue(events.isEmpty());
        Assertions.assertFalse(firstColumn.isVisible());
    }

    @Test
    void userSetsSameVisibility_noEventFired() {
        setColumnsVisibleFromClient(firstColumn, true, secondColumn, true);

        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void userHidesColumnBoundOneWay_ignored() {
        var visibleSignal = new ValueSignal<>(true);
        firstColumn.bindVisible(visibleSignal);

        setColumnsVisibleFromClient(firstColumn, false);

        Assertions.assertTrue(events.isEmpty());
        Assertions.assertTrue(firstColumn.isVisible());
        Assertions.assertTrue(visibleSignal.peek());
    }

    @Test
    void userHidesColumnBoundTwoWay_signalUpdatedAndOneEventFromClient() {
        var visibleSignal = new ValueSignal<>(true);
        firstColumn.bindVisible(visibleSignal, visibleSignal::set);

        setColumnsVisibleFromClient(firstColumn, false, secondColumn, false);

        assertSingleEvent(true, firstColumn, secondColumn);
        Assertions.assertFalse(visibleSignal.peek());
        Assertions.assertFalse(firstColumn.isVisible());
    }

    @Test
    void userHidesColumnBoundTwoWay_callbackIgnoresValue_noEventFired() {
        var writtenValues = new ArrayList<Boolean>();
        var visibleSignal = new ValueSignal<>(true);
        firstColumn.bindVisible(visibleSignal, writtenValues::add);

        setColumnsVisibleFromClient(firstColumn, false);

        Assertions.assertEquals(List.of(false), writtenValues);
        Assertions.assertTrue(events.isEmpty());
        Assertions.assertTrue(firstColumn.isVisible());
    }

    @Test
    void userHidesColumn_setVisibleOverrideCalled() {
        var overrideCalls = new ArrayList<Boolean>();
        Column<String> column = grid.addColumn(item -> item,
                (renderer, columnId) -> new VisibilityTrackingColumn(grid,
                        columnId, renderer, overrideCalls));

        setColumnsVisibleFromClient(column, false);

        Assertions.assertEquals(List.of(false), overrideCalls);
        assertSingleEvent(true, column);
    }

    @Test
    void userHidesColumn_setVisibleOverrideSkipsSuper_noEventFired() {
        Column<String> column = grid.addColumn(item -> item,
                (renderer, columnId) -> new Column<>(grid, columnId, renderer) {
                    @Override
                    public void setVisible(boolean visible) {
                        // Vetoes every change
                    }
                });

        setColumnsVisibleFromClient(column, false);

        Assertions.assertTrue(events.isEmpty());
        Assertions.assertTrue(column.isVisible());
    }

    @Test
    void userHidesColumn_listenerRevertsChange_serverEventFired() {
        grid.addColumnVisibilityChangeListener(event -> {
            if (event.isFromClient()) {
                event.getColumns().forEach(column -> column.setVisible(true));
            }
        });

        setColumnsVisibleFromClient(firstColumn, false);

        Assertions.assertEquals(2, events.size());
        Assertions.assertTrue(events.get(0).isFromClient());
        Assertions.assertFalse(events.get(1).isFromClient());
        Assertions.assertEquals(List.of(firstColumn),
                events.get(1).getColumns());
        Assertions.assertTrue(firstColumn.isVisible());
    }

    @Test
    void userHidesColumns_serverChangeAfterwards_eventNotFromClient() {
        setColumnsVisibleFromClient(firstColumn, false);
        events.clear();

        secondColumn.setVisible(false);

        assertSingleEvent(false, secondColumn);
    }

    private void setColumnsVisibleFromClient(Object... columnsAndVisibility) {
        Map<String, Boolean> changes = new LinkedHashMap<>();
        for (int i = 0; i < columnsAndVisibility.length; i += 2) {
            changes.put(((Column<?>) columnsAndVisibility[i]).getInternalId(),
                    (Boolean) columnsAndVisibility[i + 1]);
        }
        grid.setColumnsVisibleFromClient(changes);
    }

    @SafeVarargs
    private void assertSingleEvent(boolean fromClient,
            Column<String>... columns) {
        Assertions.assertEquals(1, events.size());
        Assertions.assertEquals(fromClient, events.get(0).isFromClient());
        Assertions.assertEquals(List.of(columns), events.get(0).getColumns());
        Assertions.assertSame(grid, events.get(0).getSource());
    }

    private static class VisibilityTrackingColumn extends Column<String> {
        private final List<Boolean> calls;

        VisibilityTrackingColumn(Grid<String> grid, String columnId,
                Renderer<String> renderer, List<Boolean> calls) {
            super(grid, columnId, renderer);
            this.calls = calls;
        }

        @Override
        public void setVisible(boolean visible) {
            calls.add(visible);
            super.setVisible(visible);
        }
    }
}
