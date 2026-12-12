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

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.signals.BindingActiveException;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.tests.AbstractSignalsTest;

class GridColumnSignalTest extends AbstractSignalsTest {

    private Grid<String> grid;
    private Column<String> column;

    @BeforeEach
    void setup() {
        grid = new Grid<>();
        column = grid.addColumn(item -> item);
    }

    @Test
    void bindVisible_userCannotHide() {
        UI.getCurrent().add(grid);
        column.bindVisible(new ValueSignal<>(true));

        Assertions.assertTrue(column.isHideable());
        Assertions.assertFalse(column.isUserHideable());
    }

    @Test
    void bindVisible_setVisible_throws() {
        UI.getCurrent().add(grid);
        column.bindVisible(new ValueSignal<>(true));

        Assertions.assertThrows(BindingActiveException.class,
                () -> column.setVisible(false));
    }

    @Test
    void bindVisibleTwoWay_synchronizesWhileAttached() {
        var signal = new ValueSignal<>(false);
        UI.getCurrent().add(grid);

        column.bindVisible(signal, signal::set);
        Assertions.assertFalse(column.isVisible());

        signal.set(true);
        Assertions.assertTrue(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_appliesInitialValueWhileDetached() {
        var signal = new ValueSignal<>(false);

        column.bindVisible(signal, signal::set);

        Assertions.assertFalse(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_doesNotSynchronizeWhileDetached() {
        var signal = new ValueSignal<>(false);

        column.bindVisible(signal, signal::set);
        signal.set(true);

        Assertions.assertFalse(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_resynchronizesAfterAttach() {
        var signal = new ValueSignal<>(false);

        column.bindVisible(signal, signal::set);
        signal.set(true);
        UI.getCurrent().add(grid);

        Assertions.assertTrue(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_resynchronizesAfterReattach() {
        var signal = new ValueSignal<>(false);
        UI.getCurrent().add(grid);
        column.bindVisible(signal, signal::set);

        grid.removeFromParent();
        signal.set(true);
        Assertions.assertFalse(column.isVisible());

        UI.getCurrent().add(grid);
        Assertions.assertTrue(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_rebindWhileBound_throws() {
        UI.getCurrent().add(grid);
        column.bindVisible(new ValueSignal<>(true), value -> {
        });

        Assertions.assertThrows(BindingActiveException.class,
                () -> column.bindVisible(new ValueSignal<>(true), value -> {
                }));
        Assertions.assertThrows(BindingActiveException.class,
                () -> column.bindVisible(new ValueSignal<>(true)));
    }

    @Test
    void bindVisibleTwoWay_nullSignal_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> column.bindVisible(null, value -> {
                }));
    }

    @Test
    void bindVisibleTwoWay_nullWriteCallback_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> column.bindVisible(new ValueSignal<>(true), null));
    }

    @Test
    void bindVisibleTwoWay_nullWriteCallback_notBound() {
        UI.getCurrent().add(grid);
        Assertions.assertThrows(NullPointerException.class,
                () -> column.bindVisible(new ValueSignal<>(true), null));

        column.setVisible(false);
        Assertions.assertFalse(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_setterWhileBoundCallsWriteCallback() {
        var signal = new ValueSignal<>(true);
        UI.getCurrent().add(grid);
        column.bindVisible(signal, signal::set);

        column.setVisible(false);

        Assertions.assertFalse(signal.peek());
        Assertions.assertFalse(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_setterWhileBoundRevertsWhenCallbackIgnoresValue() {
        var signal = new ValueSignal<>(true);
        var writtenValues = new ArrayList<Boolean>();
        UI.getCurrent().add(grid);
        column.bindVisible(signal, writtenValues::add);

        column.setVisible(false);

        Assertions.assertEquals(List.of(false), writtenValues);
        Assertions.assertTrue(signal.peek());
        Assertions.assertTrue(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_signalChangeDoesNotCallWriteCallback() {
        var signal = new ValueSignal<>(true);
        var writtenValues = new ArrayList<Boolean>();
        UI.getCurrent().add(grid);
        column.bindVisible(signal, writtenValues::add);

        signal.set(false);

        Assertions.assertTrue(writtenValues.isEmpty());
        Assertions.assertFalse(column.isVisible());
    }

    @Test
    void bindVisibleTwoWay_userCanHide() {
        UI.getCurrent().add(grid);
        column.bindVisible(new ValueSignal<>(true), value -> {
        });

        Assertions.assertTrue(column.isUserHideable());
    }

    @Test
    void bindVisibleTwoWay_notHideable_userCannotHide() {
        UI.getCurrent().add(grid);
        column.bindVisible(new ValueSignal<>(true), value -> {
        });
        column.setHideable(false);

        Assertions.assertFalse(column.isUserHideable());
    }

    @Test
    void bindVisibleTwoWay_signalShowsColumn_sameSideEffectsAsSetVisible() {
        var signal = new ValueSignal<>(false);
        var events = new ArrayList<ColumnVisibilityChangeEvent<String>>();
        grid.addColumnVisibilityChangeListener(events::add);
        UI.getCurrent().add(grid);
        column.bindVisible(signal, signal::set);
        events.clear();

        signal.set(true);

        Assertions.assertEquals(1, events.size());
        Assertions.assertFalse(events.get(0).isFromClient());
        Assertions.assertEquals(List.of(column), events.get(0).getColumns());
    }
}
