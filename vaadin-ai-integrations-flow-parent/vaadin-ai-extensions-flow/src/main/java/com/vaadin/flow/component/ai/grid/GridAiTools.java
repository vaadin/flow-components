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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.vaadin.flow.component.ai.extensions.AiExtensionsLicense;
import com.vaadin.flow.component.ai.provider.LlmProvider;
import com.vaadin.flow.component.ai.provider.ToolException;
import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.provider.SortDirection;

import tools.jackson.databind.JsonNode;

/**
 * Factory for creating reusable grid {@link LlmProvider.ToolSpec} instances.
 * <p>
 * The tools use a {@code gridId} parameter to identify which grid to operate
 * on, allowing a single set of tools to manage multiple grids (e.g., in a
 * dashboard). Callers provide a {@link Callbacks} implementation for state
 * retrieval and mutation, keeping this class decoupled from {@code Grid}.
 * </p>
 * <p>
 * Intended only for internal use and can be removed in the future.
 * </p>
 *
 * @author Vaadin Ltd
 * @since 25.3
 */
public final class GridAiTools {

    /**
     * Tail of the error a tool returns when it failed for a reason the LLM was
     * given no detail about, because the cause was not a {@link ToolException}
     * and so is not safe to pass on. Repeating the call unchanged can only fail
     * the same way, which is what the LLM did without this; a rewritten attempt
     * is still worth one try, since the cause is often something the LLM can
     * avoid by itself, such as an identifier the database reserves.
     */
    private static final String RETRY_ONCE = " No details about the cause are "
            + "available. Do not repeat the same query: change it and try "
            + "once more, or report the failure if you cannot.";

    private static final Logger LOGGER = LoggerFactory
            .getLogger(GridAiTools.class);

    private GridAiTools() {
    }

    /**
     * Callback interface for grid state access and mutation.
     */
    public interface Callbacks extends Serializable {

        /**
         * Returns the current state of a grid as a JSON string. Should throw if
         * the grid is not found.
         *
         * @param gridId
         *            the grid ID
         * @return the grid state as JSON
         */
        String getState(String gridId);

        /**
         * Handles a SQL query and the order of its rows for the given grid.
         * Implementations should validate both and store them for deferred
         * rendering. Should throw if the grid is not found or the query or the
         * order is invalid: a {@link ToolException} relays its message to the
         * LLM so it can correct the call, any other exception is replaced with
         * a generic error message.
         *
         * @param gridId
         *            the grid ID
         * @param query
         *            the SQL SELECT query
         * @param sortOrders
         *            the order of the rows, by result column name, most
         *            significant first; empty for no particular order
         */
        void updateData(String gridId, String query,
                List<QuerySortOrder> sortOrders);

        /**
         * Returns the set of available grid IDs.
         *
         * @return the grid IDs, never {@code null}
         */
        Set<String> getGridIds();
    }

    /**
     * Resolves the grid ID from the tool arguments. If {@code gridId} is not
     * provided and there is exactly one grid, that grid's ID is used.
     */
    private static String resolveGridId(JsonNode args, Callbacks callbacks) {
        var idNode = args.get("gridId");
        if (idNode != null && !idNode.isNull()) {
            return idNode.asString();
        }
        var ids = callbacks.getGridIds();
        if (ids.size() == 1) {
            return ids.iterator().next();
        }
        if (ids.isEmpty()) {
            throw new ToolException("No grids available.");
        }
        throw new ToolException("gridId is required when multiple grids exist. "
                + "Available grid IDs: " + ids);
    }

    /**
     * Creates a tool that returns the current grid state.
     *
     * @param callbacks
     *            the callbacks for grid state access, not {@code null}
     * @return the tool definition, never {@code null}
     */
    static LlmProvider.ToolSpec getGridState(Callbacks callbacks) {
        Objects.requireNonNull(callbacks, "callbacks must not be null");
        return new LlmProvider.ToolSpec() {
            @Override
            public String getName() {
                return "get_grid_state";
            }

            @Override
            public String getDescription() {
                return "Returns the current grid state including the SQL "
                        + "query and the sort order of its rows.";
            }

            @Override
            public String getParametersSchema() {
                return """
                        {
                          "type": "object",
                          "properties": {
                            "gridId": {
                              "type": "string",
                              "description": "The ID of the grid. Optional when there is only one grid."
                            }
                          }
                        }""";
            }

            @Override
            public String execute(JsonNode arguments) {
                try {
                    LOGGER.info("get_grid_state called");
                    var gridId = resolveGridId(arguments, callbacks);
                    return callbacks.getState(gridId);
                } catch (ToolException e) {
                    LOGGER.warn("get_grid_state validation failed", e);
                    return "Error getting grid state: " + e.getMessage();
                } catch (Exception e) {
                    LOGGER.error("get_grid_state failed", e);
                    return "Error getting grid state.";
                }
            }
        };
    }

    /**
     * Creates a tool that updates the grid data with a SQL query. If the
     * handler throws a {@link ToolException}, its message is returned to the
     * LLM; any other exception is replaced with a generic error.
     *
     * @param callbacks
     *            the callbacks for grid mutation, not {@code null}
     * @return the tool definition, never {@code null}
     */
    static LlmProvider.ToolSpec updateGridData(Callbacks callbacks) {
        Objects.requireNonNull(callbacks, "callbacks must not be null");
        return new LlmProvider.ToolSpec() {
            @Override
            public String getName() {
                return "update_grid_data";
            }

            @Override
            public String getDescription() {
                return """
                        Updates the grid data using a SQL SELECT query. \
                        The grid creates columns from query result column names/aliases.

                        SQL RULES:
                        - ALWAYS list specific columns — NEVER use SELECT *
                        - ALWAYS give every column a human-readable AS alias
                        - Do NOT use LIMIT or OFFSET for paging: the grid pages the rows itself
                        - Do NOT use ORDER BY to order the rows: the grid rejects it. Pass the order in sort instead
                        - Only when the user asks for a number of top rows (for example "the 5 biggest orders"),
                          pick them with ORDER BY and a row limit (LIMIT, or TOP on SQL Server), and still pass the order in sort
                        - Use double quotes for aliases with spaces or dots
                        - Use ONLY tables and columns from get_database_schema()
                        Shape (placeholders, not real names):
                        SELECT ColumnA AS "Readable A", ColumnB AS "Readable B" FROM TableName

                        SORTING:
                        sort lists result columns by their alias, most significant first.
                        Example: sort [{"column": "Readable B", "direction": "desc"}]
                        To change only the order, call again with the same query and a new sort.
                        Leave sort out when the user asks for no particular order.

                        COLUMN GROUPING (only when the user asks for grouping):
                        When the user mentions "grouped under X" in their request:
                        1. Select ONLY the columns mentioned for grouping
                        2. Alias each column as "X.ReadableName" (with the group prefix and a dot)
                        3. Do NOT include columns that are not part of a group
                        Example request: "ColumnA and ColumnB grouped under GroupName"
                        Correct SQL: SELECT ColumnA AS "GroupName.Readable A", ColumnB AS "GroupName.Readable B" FROM TableName
                        Result: A "GroupName" header spanning both columns.
                        Do NOT use "X.Name" format unless the user asks for grouping.
                        """;
            }

            @Override
            public String getParametersSchema() {
                return """
                        {
                          "type": "object",
                          "properties": {
                            "gridId": {
                              "type": "string",
                              "description": "The ID of the grid. Optional when there is only one grid."
                            },
                            "query": {
                              "type": "string",
                              "description": "SQL SELECT query with specific columns and AS aliases. No SELECT *. No ORDER BY or LIMIT/OFFSET, except ORDER BY with a row limit that picks top rows."
                            },
                            "sort": {
                              "type": "array",
                              "description": "The order of the rows, most significant column first. Omit for no particular order.",
                              "items": {
                                "type": "object",
                                "properties": {
                                  "column": {
                                    "type": "string",
                                    "description": "The alias of a column in the query result"
                                  },
                                  "direction": {
                                    "type": "string",
                                    "enum": ["asc", "desc"]
                                  }
                                },
                                "required": ["column", "direction"]
                              }
                            }
                          },
                          "required": ["query"]
                        }""";
            }

            @Override
            public String execute(JsonNode arguments) {
                try {
                    LOGGER.info("update_grid_data called with: {}", arguments);
                    var gridId = resolveGridId(arguments, callbacks);
                    var query = arguments.get("query").asString();
                    var sortOrders = parseSortOrders(arguments.get("sort"));
                    LOGGER.info("update_grid_data gridId={} query={} sort={}",
                            gridId, query, sortOrders);
                    callbacks.updateData(gridId, query, sortOrders);
                    return "Grid '" + gridId
                            + "' data update queued successfully";
                } catch (ToolException e) {
                    LOGGER.warn("update_grid_data validation failed", e);
                    return "Error updating grid data: " + e.getMessage();
                } catch (Exception e) {
                    LOGGER.error("update_grid_data failed", e);
                    return "Error updating grid data." + RETRY_ONCE;
                }
            }
        };
    }

    /**
     * Reads the sort orders of the {@code sort} argument, which is a list of
     * objects with a {@code column} and a {@code direction} of {@code asc} or
     * {@code desc}. A missing or {@code null} argument is no particular order.
     */
    private static List<QuerySortOrder> parseSortOrders(JsonNode sort) {
        if (sort == null || sort.isNull()) {
            return List.of();
        }
        if (!sort.isArray()) {
            throw new ToolException(
                    "sort must be a list of {column, direction} objects.");
        }
        var sortOrders = new ArrayList<QuerySortOrder>();
        for (var item : sort) {
            var column = item.get("column");
            var direction = item.get("direction");
            if (column == null || !column.isString()
                    || column.asString().isBlank() || direction == null
                    || !direction.isString()) {
                throw new ToolException(
                        "Each sort item needs a column and a direction.");
            }
            sortOrders.add(new QuerySortOrder(column.asString(),
                    switch (direction.asString().toLowerCase(Locale.ROOT)) {
                    case "asc" -> SortDirection.ASCENDING;
                    case "desc" -> SortDirection.DESCENDING;
                    default -> throw new ToolException(
                            "The sort direction must be asc or desc.");
                    }));
        }
        return List.copyOf(sortOrders);
    }

    /**
     * Creates all grid tools for the given callbacks.
     *
     * @param callbacks
     *            the callbacks for grid state access and mutation, not
     *            {@code null}
     * @return a list of all grid tools, never {@code null}
     */
    public static List<LlmProvider.ToolSpec> createAll(Callbacks callbacks) {
        AiExtensionsLicense.check();
        Objects.requireNonNull(callbacks, "callbacks must not be null");
        return List.of(getGridState(callbacks), updateGridData(callbacks));
    }
}
