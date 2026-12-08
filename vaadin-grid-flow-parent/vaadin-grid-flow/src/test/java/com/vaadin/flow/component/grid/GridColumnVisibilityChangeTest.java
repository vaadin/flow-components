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

import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.tests.MockUIExtension;

class GridColumnVisibilityChangeTest {
    @RegisterExtension
    final MockUIExtension ui = new MockUIExtension();

    private Grid<String> grid;
    private Column<String> column;
    private List<ColumnVisibilityChangeEvent<String>> events;

    @BeforeEach
    void setup() {
        grid = new Grid<>();
        column = grid.addColumn(item -> item);
        events = new ArrayList<>();
        grid.addColumnVisibilityChangeListener(events::add);
        ui.add(grid);
    }

    @Test
    void hideColumn_eventFired() {
        column.setVisible(false);

        Assertions.assertEquals(1, events.size());
        Assertions.assertEquals(List.of(column), events.get(0).getColumns());
        Assertions.assertFalse(events.get(0).isFromClient());
    }

    @Test
    void showColumn_eventFired() {
        column.setVisible(false);
        events.clear();

        column.setVisible(true);

        Assertions.assertEquals(1, events.size());
        Assertions.assertEquals(List.of(column), events.get(0).getColumns());
    }

    @Test
    void setSameVisibility_noEventFired() {
        column.setVisible(true);

        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void hideRemovedColumn_noEventFired() {
        grid.removeColumn(column);

        column.setVisible(false);

        Assertions.assertTrue(events.isEmpty());
    }

    @Test
    void removeListener_noEventFired() {
        var removedListenerEvents = new ArrayList<ColumnVisibilityChangeEvent<String>>();
        grid.addColumnVisibilityChangeListener(removedListenerEvents::add)
                .remove();

        column.setVisible(false);

        Assertions.assertTrue(removedListenerEvents.isEmpty());
    }

    @Test
    void addNullListener_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> grid.addColumnVisibilityChangeListener(null));
    }

    @Test
    void bindVisible_signalChanges_eventFired() {
        var visibleSignal = new ValueSignal<>(true);
        column.bindVisible(visibleSignal);
        ui.fakeClientCommunication();
        Assertions.assertTrue(events.isEmpty());

        visibleSignal.set(false);
        ui.fakeClientCommunication();

        Assertions.assertEquals(1, events.size());
        Assertions.assertEquals(List.of(column), events.get(0).getColumns());
        Assertions.assertFalse(events.get(0).isFromClient());
    }
}
