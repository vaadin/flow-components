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

import java.util.List;
import java.util.Objects;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.grid.Grid.Column;

/**
 * Event fired when columns of a {@link Grid} are shown or hidden, either by the
 * user or from the server side, for example with
 * {@link Column#setVisible(boolean)} or a signal bound with
 * {@link Column#bindVisible(com.vaadin.flow.signals.Signal)}. The event is
 * fired once per change, after the visibility of the columns has been updated.
 * Use {@link #isFromClient()} to find out whether the user made the change.
 *
 * @param <T>
 *            the grid bean type
 *
 * @see Grid#addColumnVisibilityChangeListener(com.vaadin.flow.component.ComponentEventListener)
 *
 * @since 25.5
 */
public class ColumnVisibilityChangeEvent<T> extends ComponentEvent<Grid<T>> {

    private final List<Column<T>> columns;

    /**
     * Creates a new column visibility change event.
     *
     * @param source
     *            the grid that fired the event
     * @param fromClient
     *            {@code true} if the user showed or hid the columns,
     *            {@code false} if the visibility was changed from the server
     *            side
     * @param columns
     *            the columns whose visibility changed, not {@code null}
     */
    public ColumnVisibilityChangeEvent(Grid<T> source, boolean fromClient,
            List<Column<T>> columns) {
        super(source, fromClient);
        this.columns = List.copyOf(
                Objects.requireNonNull(columns, "Columns cannot be null"));
    }

    /**
     * Gets the columns whose visibility changed. Use {@link Column#isVisible()}
     * to get the new visibility of a column.
     *
     * @return an unmodifiable list of the columns whose visibility changed,
     *         never {@code null}
     */
    public List<Column<T>> getColumns() {
        return columns;
    }
}
