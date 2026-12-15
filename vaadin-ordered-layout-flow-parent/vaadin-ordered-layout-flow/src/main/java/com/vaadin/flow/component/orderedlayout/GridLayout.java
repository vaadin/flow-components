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
package com.vaadin.flow.component.orderedlayout;

import java.util.Objects;

import com.vaadin.flow.component.ClickNotifier;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.Unit;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.dom.Style;

/**
 * A layout component that arranges its components in a two-dimensional grid of
 * columns and rows, using CSS Grid Layout.
 * <p>
 * Components are placed into the grid cells automatically, in the order they
 * were added, from the start of a row to its end, starting a new row when the
 * previous one is full. Without any configuration the layout has a single
 * column.
 * <p>
 * Use {@link #setColumns(int)} for a fixed number of equally wide columns:
 *
 * <pre>
 * GridLayout layout = new GridLayout(3);
 * layout.add(first, second, third, fourth);
 * </pre>
 *
 * Use {@link #setResponsiveColumns(String)} to create as many columns as fit
 * into the available width:
 *
 * <pre>
 * GridLayout layout = new GridLayout();
 * layout.setResponsiveColumns("200px");
 * </pre>
 *
 * Use {@link #setColumns(String...)} and {@link #setRows(String...)} to size
 * each column or row individually:
 *
 * <pre>
 * GridLayout layout = new GridLayout();
 * layout.setColumns("200px", "1fr");
 * layout.setRows("auto", "1fr", "auto");
 * </pre>
 *
 * A component can span several columns or rows, see
 * {@link #setColspan(int, HasElement...)},
 * {@link #setColspanFull(HasElement...)} and
 * {@link #setRowspan(int, HasElement...)}, and it can be placed into a specific
 * cell with {@link #setColumn(int, HasElement...)} and
 * {@link #setRow(int, HasElement...)}.
 * <p>
 * The settings for a component are stored in the component itself. They are
 * kept when you remove the component from the layout.
 *
 * @see <a href=
 *      "https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_grid_layout">CSS
 *      grid layout on MDN</a>
 * @since 25.5
 */
@Tag(Tag.DIV)
public class GridLayout extends Component
        implements HasComponents, HasSize, HasStyle, ClickNotifier<GridLayout> {

    private static final String DEFAULT_GAP = "var(--vaadin-gap-s, 8px)";

    private static final String COLUMNS_PROPERTY = "grid-template-columns";
    private static final String ROWS_PROPERTY = "grid-template-rows";
    private static final String AUTO_ROWS_PROPERTY = "grid-auto-rows";
    private static final String AUTO_FLOW_PROPERTY = "grid-auto-flow";
    private static final String GAP_PROPERTY = "gap";
    private static final String ALIGN_ITEMS_PROPERTY = "align-items";
    private static final String JUSTIFY_ITEMS_PROPERTY = "justify-items";
    private static final String ALIGN_SELF_PROPERTY = "align-self";
    private static final String JUSTIFY_SELF_PROPERTY = "justify-self";
    private static final String COLUMN_START_PROPERTY = "grid-column-start";
    private static final String COLUMN_END_PROPERTY = "grid-column-end";
    private static final String ROW_START_PROPERTY = "grid-row-start";
    private static final String ROW_END_PROPERTY = "grid-row-end";

    private static final String DENSE = "dense";
    private static final String SPAN_PREFIX = "span ";
    private static final String LAST_LINE = "-1";

    /**
     * Creates an empty layout with a single column.
     */
    public GridLayout() {
        getStyle().set("display", "grid");
        getStyle().set(GAP_PROPERTY, DEFAULT_GAP);
    }

    /**
     * Creates an empty layout with the given number of equally wide columns.
     *
     * @param columns
     *            the number of columns, at least {@code 1}
     * @throws IllegalArgumentException
     *             if the number of columns is less than {@code 1}
     * @see #setColumns(int)
     */
    public GridLayout(int columns) {
        this();
        setColumns(columns);
    }

    /**
     * Creates a layout with a single column and the given components inside it.
     *
     * @param children
     *            the components to add to this layout
     * @see #add(Component...)
     */
    public GridLayout(Component... children) {
        this();
        add(children);
    }

    /**
     * Gets the columns of the layout as a CSS {@code grid-template-columns}
     * value, as set by {@link #setColumns(int)},
     * {@link #setColumns(String...)}, or one of the
     * {@code setResponsiveColumns} methods.
     * <p>
     * By default no columns are set, and the layout has a single column that
     * takes the full width of the layout.
     *
     * @return the CSS value that defines the columns, or {@code null} if no
     *         columns are set
     */
    public String getColumns() {
        return getStyle().get(COLUMNS_PROPERTY);
    }

    /**
     * Sets the number of columns. The columns share the width of the layout
     * equally, regardless of their content.
     * <p>
     * This replaces columns set with {@link #setColumns(String...)} or one of
     * the {@code setResponsiveColumns} methods.
     *
     * @param columns
     *            the number of columns, at least {@code 1}
     * @throws IllegalArgumentException
     *             if the number of columns is less than {@code 1}
     */
    public void setColumns(int columns) {
        getStyle().set(COLUMNS_PROPERTY, equalTracks(columns, "columns"));
    }

    /**
     * Sets the size of each column. The layout gets one column for each given
     * size.
     * <p>
     * A size is any CSS grid track size, for example:
     * <ul>
     * <li>{@code "200px"} or {@code "10rem"}: a fixed width
     * <li>{@code "1fr"}: a share of the space that the other columns leave
     * free. A {@code "2fr"} column gets twice the space of a {@code "1fr"}
     * column
     * <li>{@code "auto"}: the width of the widest component in the column
     * <li>{@code "minmax(100px, 1fr)"}: a share of the free space, but never
     * less than the given minimum
     * </ul>
     * You can also pass a complete CSS {@code grid-template-columns} value as a
     * single argument, such as {@code "repeat(4, 1fr)"}.
     * <p>
     * This replaces columns set with {@link #setColumns(int)} or one of the
     * {@code setResponsiveColumns} methods.
     *
     * @param columns
     *            the sizes of the columns. Pass no sizes or {@code null} to
     *            remove the columns, so that the layout has a single column
     */
    public void setColumns(String... columns) {
        setTracks(COLUMNS_PROPERTY, columns);
    }

    /**
     * Makes the number of columns depend on the width of the layout: the layout
     * gets as many equally wide columns as fit, when each column is at least
     * the given width. The columns then grow to share the width that is left
     * over. A layout that is narrower than the given width has a single column
     * that takes the full width of the layout.
     * <p>
     * This replaces columns set with {@link #setColumns(int)} or
     * {@link #setColumns(String...)}. Use {@link #getColumns()} to get the
     * resulting columns.
     * <p>
     * A component that spans more columns than fit makes the layout add
     * columns, which can break the layout on narrow screens. Prefer
     * {@link #setColspanFull(HasElement...)} for components that should take a
     * full row.
     *
     * @param minColumnWidth
     *            the minimum width of a column as a CSS length, such as
     *            {@code "200px"} or {@code "15rem"}, not {@code null}
     * @see #setResponsiveColumns(String, int)
     */
    public void setResponsiveColumns(String minColumnWidth) {
        Objects.requireNonNull(minColumnWidth,
                "The minimum column width can not be null");
        getStyle().set(COLUMNS_PROPERTY,
                "repeat(auto-fill, minmax(min(%s, 100%%), 1fr))"
                        .formatted(minColumnWidth));
    }

    /**
     * Makes the number of columns depend on the width of the layout, like
     * {@link #setResponsiveColumns(String)}.
     *
     * @param minColumnWidth
     *            the minimum width of a column
     * @param unit
     *            the unit of the minimum width, not {@code null}
     */
    public void setResponsiveColumns(float minColumnWidth, Unit unit) {
        setResponsiveColumns(toCssSize(minColumnWidth, unit));
    }

    /**
     * Makes the number of columns depend on the width of the layout, like
     * {@link #setResponsiveColumns(String)}, but never creates more than the
     * given number of columns.
     * <p>
     * For example, {@code setResponsiveColumns("300px", 3)} gives three columns
     * on a wide screen, two columns when three columns of 300 pixels no longer
     * fit, and a single column on a phone.
     *
     * @param minColumnWidth
     *            the minimum width of a column as a CSS length, such as
     *            {@code "200px"} or {@code "15rem"}, not {@code null}
     * @param maxColumns
     *            the maximum number of columns, at least {@code 1}
     * @throws IllegalArgumentException
     *             if the maximum number of columns is less than {@code 1}
     */
    public void setResponsiveColumns(String minColumnWidth, int maxColumns) {
        Objects.requireNonNull(minColumnWidth,
                "The minimum column width can not be null");
        if (maxColumns < 1) {
            throw new IllegalArgumentException(
                    "The maximum number of columns must be at least 1");
        }
        // A column that is wider than 1 / (maxColumns + 1) of the layout fits
        // at most maxColumns times, whatever the gap is.
        getStyle().set(COLUMNS_PROPERTY,
                "repeat(auto-fill, minmax(max(min(%s, 100%%), 100%% / %d + 0.1%%), 1fr))"
                        .formatted(minColumnWidth, maxColumns + 1));
    }

    /**
     * Makes the number of columns depend on the width of the layout, like
     * {@link #setResponsiveColumns(String, int)}.
     *
     * @param minColumnWidth
     *            the minimum width of a column
     * @param unit
     *            the unit of the minimum width, not {@code null}
     * @param maxColumns
     *            the maximum number of columns, at least {@code 1}
     * @throws IllegalArgumentException
     *             if the maximum number of columns is less than {@code 1}
     */
    public void setResponsiveColumns(float minColumnWidth, Unit unit,
            int maxColumns) {
        setResponsiveColumns(toCssSize(minColumnWidth, unit), maxColumns);
    }

    /**
     * Gets the rows of the layout as a CSS {@code grid-template-rows} value, as
     * set by {@link #setRows(int)} or {@link #setRows(String...)}.
     * <p>
     * By default no rows are set. The layout creates rows as needed and sizes
     * them according to {@link #getAutoRows()}.
     *
     * @return the CSS value that defines the rows, or {@code null} if no rows
     *         are set
     */
    public String getRows() {
        return getStyle().get(ROWS_PROPERTY);
    }

    /**
     * Sets the number of rows. The rows share the height of the layout equally.
     * If the layout has no height set, all rows are as high as the highest row
     * needs to be.
     * <p>
     * You do not need to set rows to have several rows: the layout creates a
     * new row whenever the previous one is full. Rows that are needed in
     * addition to the given number are sized according to
     * {@link #getAutoRows()}.
     * <p>
     * This replaces rows set with {@link #setRows(String...)}.
     *
     * @param rows
     *            the number of rows, at least {@code 1}
     * @throws IllegalArgumentException
     *             if the number of rows is less than {@code 1}
     */
    public void setRows(int rows) {
        getStyle().set(ROWS_PROPERTY, equalTracks(rows, "rows"));
    }

    /**
     * Sets the size of each row. A size is any CSS grid track size, such as
     * {@code "100px"}, {@code "auto"}, {@code "1fr"} or
     * {@code "minmax(100px, auto)"}, see {@link #setColumns(String...)}. You
     * can also pass a complete CSS {@code grid-template-rows} value as a single
     * argument.
     * <p>
     * For example, {@code setRows("auto", "1fr", "auto")} on a layout with a
     * set height gives a header and a footer row that are as high as their
     * content, and a row between them that takes the rest of the height.
     * <p>
     * You do not need to set rows to have several rows: the layout creates a
     * new row whenever the previous one is full. Rows that are needed in
     * addition to the given ones are sized according to {@link #getAutoRows()}.
     * <p>
     * This replaces rows set with {@link #setRows(int)}.
     *
     * @param rows
     *            the sizes of the rows. Pass no sizes or {@code null} to remove
     *            the rows
     */
    public void setRows(String... rows) {
        setTracks(ROWS_PROPERTY, rows);
    }

    /**
     * Gets the size of the rows that the layout creates automatically.
     * <p>
     * By default no size is set, and each such row is as high as its highest
     * component.
     *
     * @return the size of automatically created rows, or {@code null} if no
     *         size is set
     */
    public String getAutoRows() {
        return getStyle().get(AUTO_ROWS_PROPERTY);
    }

    /**
     * Sets the size of the rows that the layout creates automatically. These
     * are all rows that are not defined with {@link #setRows(int)} or
     * {@link #setRows(String...)}.
     * <p>
     * The size is any CSS grid track size, for example:
     * <ul>
     * <li>{@code "150px"}: all rows have the same fixed height
     * <li>{@code "1fr"}: all rows have the same height, which is the height
     * that the highest row needs
     * <li>{@code "minmax(100px, auto)"}: each row is as high as its content,
     * but at least 100 pixels
     * </ul>
     *
     * @param autoRows
     *            the size of automatically created rows, or {@code null} to
     *            make each row as high as its highest component
     */
    public void setAutoRows(String autoRows) {
        setOrRemove(getStyle(), AUTO_ROWS_PROPERTY, autoRows);
    }

    /**
     * Gets whether components are packed densely.
     * <p>
     * By default components are not packed densely.
     *
     * @return {@code true} if components fill empty cells that come before
     *         them, {@code false} if they keep their order
     * @see #setDensePacking(boolean)
     */
    public boolean isDensePacking() {
        return DENSE.equals(getStyle().get(AUTO_FLOW_PROPERTY));
    }

    /**
     * Sets whether components are packed densely.
     * <p>
     * When components span several columns or rows, a component may not fit
     * into the rest of a row, which leaves empty cells. With dense packing,
     * components that come later fill these cells. This avoids holes in the
     * layout, but components can show up in a different order than they were
     * added in. Keyboard navigation and screen readers still use the order in
     * which the components were added.
     *
     * @param densePacking
     *            {@code true} to let components fill empty cells that come
     *            before them, {@code false} to always keep the order of the
     *            components
     */
    public void setDensePacking(boolean densePacking) {
        setOrRemove(getStyle(), AUTO_FLOW_PROPERTY,
                densePacking ? DENSE : null);
    }

    /**
     * Gets the gap between the columns and between the rows.
     * <p>
     * The default is {@code "var(--vaadin-gap-s, 8px)"}, which is the same
     * space that {@link HorizontalLayout} and {@link VerticalLayout} have
     * between their components by default.
     *
     * @return the gap as a CSS value, never {@code null}
     */
    public String getGap() {
        return getStyle().get(GAP_PROPERTY);
    }

    /**
     * Sets the gap between the columns and between the rows. There is no gap
     * around the outer edges of the layout.
     * <p>
     * To use different gaps between the rows and between the columns, pass both
     * values separated by a space, the gap between the rows first:
     * {@code setGap("2rem 1rem")}.
     *
     * @param gap
     *            the gap as a CSS length, such as {@code "1rem"} or
     *            {@code "var(--vaadin-gap-l)"}. Use {@code "0"} for no gap, and
     *            {@code null} to reset the gap to its default
     */
    public void setGap(String gap) {
        getStyle().set(GAP_PROPERTY, gap == null ? DEFAULT_GAP : gap);
    }

    /**
     * Sets the gap between the columns and between the rows. There is no gap
     * around the outer edges of the layout.
     *
     * @param gap
     *            the gap
     * @param unit
     *            the unit of the gap, not {@code null}
     */
    public void setGap(float gap, Unit unit) {
        setGap(toCssSize(gap, unit));
    }

    /**
     * Gets the vertical alignment that components have inside their cells,
     * unless they have an individual alignment.
     * <p>
     * The default alignment is {@link Alignment#STRETCH}.
     *
     * @return the vertical alignment, never {@code null}
     */
    public Alignment getAlignItems() {
        return Alignment.toAlignment(getStyle().get(ALIGN_ITEMS_PROPERTY),
                Alignment.STRETCH);
    }

    /**
     * Sets the vertical alignment that components have inside their cells. Use
     * {@link #setAlignSelf(Alignment, HasElement...)} to align individual
     * components differently.
     * <p>
     * With {@link Alignment#STRETCH}, a component without a set height is as
     * high as its cell. With the other alignments, it is as high as its
     * content.
     *
     * @param alignment
     *            the vertical alignment, or {@code null} to reset it to its
     *            default
     */
    public void setAlignItems(Alignment alignment) {
        setAlignment(getStyle(), ALIGN_ITEMS_PROPERTY, alignment);
    }

    /**
     * Gets the horizontal alignment that components have inside their cells,
     * unless they have an individual alignment.
     * <p>
     * The default alignment is {@link Alignment#STRETCH}.
     *
     * @return the horizontal alignment, never {@code null}
     */
    public Alignment getJustifyItems() {
        return Alignment.toAlignment(getStyle().get(JUSTIFY_ITEMS_PROPERTY),
                Alignment.STRETCH);
    }

    /**
     * Sets the horizontal alignment that components have inside their cells.
     * Use {@link #setJustifySelf(Alignment, HasElement...)} to align individual
     * components differently.
     * <p>
     * With {@link Alignment#STRETCH}, a component without a set width is as
     * wide as its cell. With the other alignments, it is as wide as its
     * content.
     *
     * @param alignment
     *            the horizontal alignment, or {@code null} to reset it to its
     *            default
     */
    public void setJustifyItems(Alignment alignment) {
        setAlignment(getStyle(), JUSTIFY_ITEMS_PROPERTY, alignment);
    }

    /**
     * Gets the individual vertical alignment of the given component.
     * <p>
     * The default is {@link Alignment#AUTO}, which means that the component
     * uses the alignment of the layout, see {@link #getAlignItems()}.
     *
     * @param component
     *            the component to get the alignment of, not {@code null}
     * @return the vertical alignment of the component, never {@code null}
     */
    public Alignment getAlignSelf(HasElement component) {
        return Alignment.toAlignment(
                getItemStyle(component).get(ALIGN_SELF_PROPERTY),
                Alignment.AUTO);
    }

    /**
     * Sets the vertical alignment of individual components inside their cells.
     * This overrides the alignment set with {@link #setAlignItems(Alignment)}
     * for these components.
     *
     * @param alignment
     *            the vertical alignment, or {@code null} to make the components
     *            use the alignment of the layout again
     * @param components
     *            the components to align
     */
    public void setAlignSelf(Alignment alignment, HasElement... components) {
        for (HasElement component : components) {
            setAlignment(getItemStyle(component), ALIGN_SELF_PROPERTY,
                    alignment);
        }
    }

    /**
     * Gets the individual horizontal alignment of the given component.
     * <p>
     * The default is {@link Alignment#AUTO}, which means that the component
     * uses the alignment of the layout, see {@link #getJustifyItems()}.
     *
     * @param component
     *            the component to get the alignment of, not {@code null}
     * @return the horizontal alignment of the component, never {@code null}
     */
    public Alignment getJustifySelf(HasElement component) {
        return Alignment.toAlignment(
                getItemStyle(component).get(JUSTIFY_SELF_PROPERTY),
                Alignment.AUTO);
    }

    /**
     * Sets the horizontal alignment of individual components inside their
     * cells. This overrides the alignment set with
     * {@link #setJustifyItems(Alignment)} for these components.
     *
     * @param alignment
     *            the horizontal alignment, or {@code null} to make the
     *            components use the alignment of the layout again
     * @param components
     *            the components to align
     */
    public void setJustifySelf(Alignment alignment, HasElement... components) {
        for (HasElement component : components) {
            setAlignment(getItemStyle(component), JUSTIFY_SELF_PROPERTY,
                    alignment);
        }
    }

    /**
     * Gets the number of columns that the given component spans, as set with
     * {@link #setColspan(int, HasElement...)}.
     * <p>
     * The default is {@code 1}. This is also the result for a component that
     * spans all columns, see {@link #isColspanFull(HasElement)}.
     *
     * @param component
     *            the component to get the column span of, not {@code null}
     * @return the number of columns that the component spans
     */
    public int getColspan(HasElement component) {
        return getSpan(component, COLUMN_END_PROPERTY);
    }

    /**
     * Sets the number of columns that the given components span.
     * <p>
     * If a component spans more columns than the layout has, the layout adds
     * columns for it. To make a component take a full row regardless of the
     * number of columns, use {@link #setColspanFull(HasElement...)} instead.
     * <p>
     * This overrides {@link #setColspanFull(HasElement...)} for these
     * components.
     *
     * @param colspan
     *            the number of columns to span, at least {@code 1}
     * @param components
     *            the components to set the column span for
     * @throws IllegalArgumentException
     *             if the column span is less than {@code 1}
     */
    public void setColspan(int colspan, HasElement... components) {
        if (colspan < 1) {
            throw new IllegalArgumentException(
                    "The column span must be at least 1");
        }
        for (HasElement component : components) {
            Style style = getItemStyle(component);
            if (isColspanFull(component)) {
                style.remove(COLUMN_START_PROPERTY);
            }
            setSpan(style, COLUMN_END_PROPERTY, colspan);
        }
    }

    /**
     * Gets whether the given component spans all columns, as set with
     * {@link #setColspanFull(HasElement...)}.
     * <p>
     * By default a component does not span all columns.
     *
     * @param component
     *            the component to check, not {@code null}
     * @return {@code true} if the component spans all columns, {@code false}
     *         otherwise
     */
    public boolean isColspanFull(HasElement component) {
        return LAST_LINE
                .equals(getItemStyle(component).get(COLUMN_END_PROPERTY));
    }

    /**
     * Makes the given components span all columns, so that each of them takes a
     * full row. This also works when the number of columns changes with the
     * width of the layout, see {@link #setResponsiveColumns(String)}.
     * <p>
     * This overrides {@link #setColspan(int, HasElement...)} and
     * {@link #setColumn(int, HasElement...)} for these components. Calling one
     * of those methods afterwards makes the component no longer span all
     * columns.
     *
     * @param components
     *            the components that should span all columns
     */
    public void setColspanFull(HasElement... components) {
        for (HasElement component : components) {
            Style style = getItemStyle(component);
            style.set(COLUMN_START_PROPERTY, "1");
            style.set(COLUMN_END_PROPERTY, LAST_LINE);
        }
    }

    /**
     * Gets the number of rows that the given component spans.
     * <p>
     * The default is {@code 1}.
     *
     * @param component
     *            the component to get the row span of, not {@code null}
     * @return the number of rows that the component spans
     */
    public int getRowspan(HasElement component) {
        return getSpan(component, ROW_END_PROPERTY);
    }

    /**
     * Sets the number of rows that the given components span.
     *
     * @param rowspan
     *            the number of rows to span, at least {@code 1}
     * @param components
     *            the components to set the row span for
     * @throws IllegalArgumentException
     *             if the row span is less than {@code 1}
     */
    public void setRowspan(int rowspan, HasElement... components) {
        if (rowspan < 1) {
            throw new IllegalArgumentException(
                    "The row span must be at least 1");
        }
        for (HasElement component : components) {
            setSpan(getItemStyle(component), ROW_END_PROPERTY, rowspan);
        }
    }

    /**
     * Gets the column that the given component starts in.
     * <p>
     * The default is {@code 0}, which means that the layout chooses the column.
     *
     * @param component
     *            the component to get the column of, not {@code null}
     * @return the number of the column, where {@code 1} is the first column, or
     *         {@code 0} if the layout chooses the column
     */
    public int getColumn(HasElement component) {
        return getLine(component, COLUMN_START_PROPERTY);
    }

    /**
     * Sets the column that the given components start in. Use this together
     * with {@link #setRow(int, HasElement...)} to place a component into a
     * specific cell.
     * <p>
     * A component with a set column and a set row can share its cells with
     * other components. In that case, components that were added later are
     * shown on top.
     * <p>
     * This overrides {@link #setColspanFull(HasElement...)} for these
     * components.
     *
     * @param column
     *            the number of the column, where {@code 1} is the first column,
     *            or {@code 0} to let the layout choose the column
     * @param components
     *            the components to set the column for
     * @throws IllegalArgumentException
     *             if the column is negative
     */
    public void setColumn(int column, HasElement... components) {
        if (column < 0) {
            throw new IllegalArgumentException(
                    "The column can not be negative");
        }
        for (HasElement component : components) {
            Style style = getItemStyle(component);
            if (isColspanFull(component)) {
                style.remove(COLUMN_END_PROPERTY);
            }
            setLine(style, COLUMN_START_PROPERTY, column);
        }
    }

    /**
     * Gets the row that the given component starts in.
     * <p>
     * The default is {@code 0}, which means that the layout chooses the row.
     *
     * @param component
     *            the component to get the row of, not {@code null}
     * @return the number of the row, where {@code 1} is the first row, or
     *         {@code 0} if the layout chooses the row
     */
    public int getRow(HasElement component) {
        return getLine(component, ROW_START_PROPERTY);
    }

    /**
     * Sets the row that the given components start in. Use this together with
     * {@link #setColumn(int, HasElement...)} to place a component into a
     * specific cell.
     * <p>
     * A component with a set column and a set row can share its cells with
     * other components. In that case, components that were added later are
     * shown on top.
     *
     * @param row
     *            the number of the row, where {@code 1} is the first row, or
     *            {@code 0} to let the layout choose the row
     * @param components
     *            the components to set the row for
     * @throws IllegalArgumentException
     *             if the row is negative
     */
    public void setRow(int row, HasElement... components) {
        if (row < 0) {
            throw new IllegalArgumentException("The row can not be negative");
        }
        for (HasElement component : components) {
            setLine(getItemStyle(component), ROW_START_PROPERTY, row);
        }
    }

    private void setTracks(String property, String[] tracks) {
        if (tracks == null || tracks.length == 0) {
            getStyle().remove(property);
            return;
        }
        for (String track : tracks) {
            Objects.requireNonNull(track, "A track size can not be null");
        }
        getStyle().set(property, String.join(" ", tracks));
    }

    private static String equalTracks(int count, String name) {
        if (count < 1) {
            throw new IllegalArgumentException(
                    "The number of " + name + " must be at least 1");
        }
        // Unlike a plain 1fr, this keeps the tracks equal when the content of
        // one of them is larger than its share.
        return "repeat(%d, minmax(0, 1fr))".formatted(count);
    }

    private static String toCssSize(float size, Unit unit) {
        Objects.requireNonNull(unit, "The unit can not be null");
        return HasSize.getCssSize(size, unit);
    }

    private static Style getItemStyle(HasElement component) {
        Objects.requireNonNull(component, "The component can not be null");
        return component.getElement().getStyle();
    }

    private static void setOrRemove(Style style, String property,
            String value) {
        if (value == null) {
            style.remove(property);
        } else {
            style.set(property, value);
        }
    }

    private static void setAlignment(Style style, String property,
            Alignment alignment) {
        setOrRemove(style, property,
                alignment == null ? null : alignment.getFlexValue());
    }

    private static int getSpan(HasElement component, String property) {
        String value = getItemStyle(component).get(property);
        if (value == null || !value.startsWith(SPAN_PREFIX)) {
            return 1;
        }
        return parseInt(value.substring(SPAN_PREFIX.length()), 1);
    }

    private static void setSpan(Style style, String property, int span) {
        setOrRemove(style, property, span == 1 ? null : SPAN_PREFIX + span);
    }

    private static int getLine(HasElement component, String property) {
        return parseInt(getItemStyle(component).get(property), 0);
    }

    private static void setLine(Style style, String property, int line) {
        setOrRemove(style, property, line == 0 ? null : String.valueOf(line));
    }

    private static int parseInt(String value, int defaultValue) {
        try {
            return value == null ? defaultValue
                    : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            // The style was set to something else through the Style API
            return defaultValue;
        }
    }
}
