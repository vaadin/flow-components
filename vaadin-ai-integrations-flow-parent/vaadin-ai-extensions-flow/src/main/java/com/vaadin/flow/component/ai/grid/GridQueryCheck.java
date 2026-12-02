/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.ai.grid;

import java.util.regex.Pattern;

/**
 * Checks whether a grid query orders its rows itself, which the grid leaves to
 * the sort of the {@code update_grid_data} tool.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
final class GridQueryCheck {

    private static final Pattern QUOTED_OR_COMMENT = Pattern.compile(
            "'[^']*'|\"[^\"]*\"|`[^`]*`|\\[[^\\]]*+(?:]][^\\]]*+)*+]|--[^\\n]*|/\\*.*?\\*/",
            Pattern.DOTALL);

    private static final Pattern INNERMOST_PARENTHESES = Pattern
            .compile("\\([^()]*\\)");

    private static final Pattern ORDER_BY = Pattern.compile("\\border\\s+by\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern ROW_LIMIT = Pattern.compile(
            "\\b(?:limit|offset|fetch|select\\s+(?:(?:all|distinct)\\s+)?top)\\b",
            Pattern.CASE_INSENSITIVE);

    private GridQueryCheck() {
        // Static methods only
    }

    /**
     * Returns whether the given query orders its rows without limiting them: it
     * has an ORDER BY of its own, but no LIMIT, OFFSET, FETCH or TOP. With a
     * row limit, the ORDER BY decides which rows the query returns, such as the
     * 5 biggest orders, and stays valid when the query is wrapped in a
     * subquery, also on SQL Server. Without one, it only orders the rows, which
     * the grid does with its sort. An ORDER BY or a row limit of a subquery or
     * of a window function is not one of the query.
     *
     * @param sql
     *            the query to check
     * @return {@code true} if the query has an ORDER BY of its own and no row
     *         limit, {@code false} otherwise
     */
    static boolean ordersRowsWithoutLimit(String sql) {
        var outer = outerLevel(sql);
        return ORDER_BY.matcher(outer).find()
                && !ROW_LIMIT.matcher(outer).find();
    }

    /**
     * Returns the given query with its quoted identifiers, string literals,
     * comments and the parts in parentheses left out. For a query that is in
     * parentheses as a whole, returns that of the query inside of them.
     */
    private static String outerLevel(String sql) {
        var bare = QUOTED_OR_COMMENT.matcher(sql).replaceAll(" ");
        var outer = bare;
        String previous;
        do {
            // Each round leaves out the innermost parentheses
            previous = outer;
            outer = INNERMOST_PARENTHESES.matcher(outer).replaceAll(" ");
        } while (!outer.equals(previous));
        var inner = bare.strip();
        if (outer.isBlank() && inner.length() > 2) {
            return outerLevel(inner.substring(1, inner.length() - 1));
        }
        return outer;
    }
}
