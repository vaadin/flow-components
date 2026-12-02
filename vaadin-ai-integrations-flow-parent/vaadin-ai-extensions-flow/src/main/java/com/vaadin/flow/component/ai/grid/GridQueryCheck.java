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

    private GridQueryCheck() {
        // Static methods only
    }

    /**
     * Returns whether the given query has an ORDER BY of its own, outside of
     * quoted identifiers, string literals, comments and parentheses. An ORDER
     * BY of a subquery or of a window function is not one of the query. A query
     * that is in parentheses as a whole is checked inside of them.
     *
     * @param sql
     *            the query to check
     * @return {@code true} if the query orders its rows itself, {@code false}
     *         otherwise
     */
    static boolean ordersRows(String sql) {
        var bare = QUOTED_OR_COMMENT.matcher(sql).replaceAll(" ");
        var outer = bare;
        String previous;
        do {
            // Each round leaves out the innermost parentheses
            previous = outer;
            outer = INNERMOST_PARENTHESES.matcher(outer).replaceAll(" ");
        } while (!outer.equals(previous));
        if (outer.isBlank()) {
            // In parentheses as a whole: check inside the outermost ones
            var inner = bare.strip();
            return inner.length() > 2
                    && ordersRows(inner.substring(1, inner.length() - 1));
        }
        return ORDER_BY.matcher(outer).find();
    }
}
