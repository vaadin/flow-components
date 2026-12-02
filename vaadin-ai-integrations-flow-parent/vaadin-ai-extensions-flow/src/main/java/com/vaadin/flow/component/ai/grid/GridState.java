/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.ai.grid;

import java.io.Serializable;
import java.util.List;

import com.vaadin.flow.data.provider.QuerySortOrder;

/**
 * Serializable grid state for persistence across sessions. Captured via
 * {@link GridAiController#getState()} and restored via
 * {@link GridAiController#restoreState(GridState)}.
 *
 * @param query
 *            the SQL query that populates the grid
 * @param sortOrders
 *            the order of the rows that the LLM asked for, by result column,
 *            used while the user has not sorted the grid by a column; an empty
 *            list for no particular order (since 25.5)
 * @author Vaadin Ltd
 * @since 25.3
 */
public record GridState(String query,
        List<QuerySortOrder> sortOrders) implements Serializable {

    /**
     * Creates a grid state.
     *
     * @param query
     *            the SQL query that populates the grid
     * @param sortOrders
     *            the order of the rows, or {@code null} for no particular order
     * @since 25.5
     */
    public GridState {
        sortOrders = sortOrders == null ? List.of() : List.copyOf(sortOrders);
    }

    /**
     * Creates a grid state without a particular order of the rows.
     *
     * @param query
     *            the SQL query that populates the grid
     */
    public GridState(String query) {
        this(query, List.of());
    }
}
