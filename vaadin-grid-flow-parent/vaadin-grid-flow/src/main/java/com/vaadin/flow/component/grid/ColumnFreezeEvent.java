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
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;
import com.vaadin.flow.component.grid.Grid.Column;

import tools.jackson.databind.node.ArrayNode;

/**
 * Event fired when the user freezes or unfreezes columns of a Grid.
 *
 * @param <T>
 *            the grid bean type
 *
 * @see Grid#addColumnFreezeListener(com.vaadin.flow.component.ComponentEventListener)
 *
 * @since 25.5
 */
@DomEvent("column-freeze-columns")
public class ColumnFreezeEvent<T> extends ComponentEvent<Grid<T>> {

    private final List<Column<T>> columns;

    /**
     * Creates a new column freeze event.
     *
     * @param source
     *            the component that fired the event
     * @param fromClient
     *            {@code true} if the event was originally fired on the client,
     *            {@code false} if the event originates from server-side logic
     * @param columnIds
     *            the internal ids of the columns that the user froze or
     *            unfroze; ids that match no column are left out
     */
    public ColumnFreezeEvent(Grid<T> source, boolean fromClient,
            @EventData("event.detail.columns") ArrayNode columnIds) {
        super(source, fromClient);
        this.columns = columnIds.valueStream()
                .map(id -> source.getColumnByInternalId(id.asString()))
                .filter(Objects::nonNull).toList();
    }

    /**
     * Gets the columns that the user froze or unfroze. Use
     * {@link Column#isFrozen()} and {@link Column#isFrozenToEnd()} to get the
     * new state of a column.
     *
     * @return an unmodifiable list of the changed columns, not {@code null}
     */
    public List<Column<T>> getColumns() {
        return columns;
    }
}
