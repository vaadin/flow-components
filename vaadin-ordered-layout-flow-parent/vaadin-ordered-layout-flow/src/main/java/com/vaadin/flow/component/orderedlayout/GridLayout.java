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

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.vaadin.flow.component.ClickNotifier;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.Unit;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.dom.Style;

/**
 * A layout component that arranges its components in a two-dimensional grid of
 * columns and rows.
 * <p>
 * Components are placed into the cells of the grid automatically, in the order
 * they were added, from the start of a row to its end. The layout adds a new
 * row when the previous one is full. Without any configuration the layout has a
 * single column.
 * <p>
 * Use {@link #setColumns(Integer)} for a fixed number of equally wide columns:
 *
 * <pre>
 * GridLayout layout = new GridLayout(3);
 * layout.add(first, second, third, fourth);
 * </pre>
 *
 * Use {@link #setMinimumColumnWidth(String)} to make the number of columns
 * depend on the width of the layout:
 *
 * <pre>
 * GridLayout layout = new GridLayout();
 * layout.setMinimumColumnWidth("200px");
 * </pre>
 *
 * Columns are equally wide and rows are as high as their content by default.
 * Use {@link #setColumnWidth(int, String)},
 * {@link #setColumnFlexGrow(int, double)}, {@link #setRowHeight(int, String)}
 * and {@link #setRowFlexGrow(int, double)} to size individual columns and rows:
 *
 * <pre>
 * GridLayout layout = new GridLayout(2);
 * layout.setColumnWidth(0, "200px");
 * </pre>
 *
 * A component can span several columns or rows, see
 * {@link #setColspan(Component, int)}, {@link #setColspanFull(Component...)}
 * and {@link #setRowspan(Component, int)}, and it can be placed into a specific
 * cell with {@link #setColumn(Component, Integer)} and
 * {@link #setRow(Component, Integer)}.
 * <p>
 * Columns and rows are numbered from {@code 0}.
 * <p>
 * The settings for a component are stored in the component itself. They are
 * kept when you remove the component from the layout.
 *
 * @since 25.5
 */
@Tag(Tag.DIV)
public class GridLayout extends Component
        implements HasComponents, HasSize, HasStyle, ClickNotifier<GridLayout> {

    private static final String DEFAULT_SPACING = "var(--vaadin-gap-s, 8px)";
    private static final String FLEXIBLE_TRACK = "minmax(0, %sfr)";

    private static final String COLUMNS_PROPERTY = "grid-template-columns";
    private static final String ROWS_PROPERTY = "grid-template-rows";
    private static final String AUTO_ROWS_PROPERTY = "grid-auto-rows";
    private static final String AUTO_FLOW_PROPERTY = "grid-auto-flow";
    private static final String COLUMN_GAP_PROPERTY = "column-gap";
    private static final String ROW_GAP_PROPERTY = "row-gap";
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

    private static final double DEFAULT_COLUMN_FLEX_GROW = 1;
    private static final double DEFAULT_ROW_FLEX_GROW = 0;

    private Integer columns;
    private String minimumColumnWidth;
    private String minimumRowHeight;
    private String spacing = DEFAULT_SPACING;
    private String columnSpacing;
    private String rowSpacing;
    private final Map<Integer, String> columnWidths = new HashMap<>();
    private final Map<Integer, Double> columnFlexGrows = new HashMap<>();
    private final Map<Integer, String> rowHeights = new HashMap<>();
    private final Map<Integer, Double> rowFlexGrows = new HashMap<>();

    /**
     * Creates an empty layout with a single column.
     */
    public GridLayout() {
        getStyle().set("display", "grid");
        updateSpacing();
    }

    /**
     * Creates an empty layout with the given number of equally wide columns.
     *
     * @param columns
     *            the number of columns, at least {@code 1}
     * @throws IllegalArgumentException
     *             if the number of columns is less than {@code 1}
     * @see #setColumns(Integer)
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
     * Gets the number of columns, as set with {@link #setColumns(Integer)}.
     * <p>
     * By default the number of columns is not set.
     *
     * @return the number of columns, or {@code null} if it is not set
     */
    public Integer getColumns() {
        return columns;
    }

    /**
     * Sets the number of columns. The columns share the width of the layout
     * equally, regardless of their content, unless you size them individually
     * with {@link #setColumnWidth(int, String)} or
     * {@link #setColumnFlexGrow(int, double)}.
     * <p>
     * If a {@link #setMinimumColumnWidth(String) minimum column width} is set,
     * this is the maximum number of columns: the layout has fewer columns when
     * it is too narrow for all of them.
     * <p>
     * If the number of columns is not set, the layout has as many columns as
     * fit with the minimum column width, or a single column if no minimum
     * column width is set either.
     *
     * @param columns
     *            the number of columns, at least {@code 1}, or {@code null} to
     *            not set it
     * @throws IllegalArgumentException
     *             if the number of columns is less than {@code 1}
     */
    public void setColumns(Integer columns) {
        if (columns != null && columns < 1) {
            throw new IllegalArgumentException(
                    "The number of columns must be at least 1");
        }
        this.columns = columns;
        updateColumns();
    }

    /**
     * Gets the minimum width of the columns.
     * <p>
     * By default no minimum column width is set.
     *
     * @return the minimum column width, or {@code null} if it is not set
     */
    public String getMinimumColumnWidth() {
        return minimumColumnWidth;
    }

    /**
     * Sets the minimum width of the columns. This makes the number of columns
     * depend on the width of the layout: the layout has as many equally wide
     * columns as fit when each of them is at least this wide, but not more than
     * the {@link #setColumns(Integer) number of columns}, if that is set. The
     * columns grow to share the width that is left over. A layout that is
     * narrower than the minimum column width has a single column that takes the
     * full width of the layout.
     * <p>
     * For example, a layout with three columns and a minimum column width of
     * 300 pixels has three columns on a wide screen, two columns when three no
     * longer fit, and a single column on a phone.
     * <p>
     * While a minimum column width is set, all columns are equally wide:
     * {@link #setColumnWidth(int, String)} and
     * {@link #setColumnFlexGrow(int, double)} have no effect.
     * <p>
     * A component that spans more columns than fit makes the layout wider than
     * the available space. Use {@link #setColspanFull(Component...)} for
     * components that should take a full row.
     *
     * @param minimumColumnWidth
     *            the minimum column width as a CSS length, such as
     *            {@code "200px"} or {@code "15rem"}, or {@code null} to remove
     *            it
     */
    public void setMinimumColumnWidth(String minimumColumnWidth) {
        this.minimumColumnWidth = minimumColumnWidth;
        updateColumns();
    }

    /**
     * Sets the minimum width of the columns, see
     * {@link #setMinimumColumnWidth(String)}.
     *
     * @param minimumColumnWidth
     *            the minimum column width
     * @param unit
     *            the unit of the minimum column width, not {@code null}
     */
    public void setMinimumColumnWidth(float minimumColumnWidth, Unit unit) {
        setMinimumColumnWidth(toCssSize(minimumColumnWidth, unit));
    }

    /**
     * Gets the width of the given column, as set with
     * {@link #setColumnWidth(int, String)}.
     * <p>
     * By default a column has no set width.
     *
     * @param column
     *            the index of the column, where {@code 0} is the first column
     * @return the width of the column, or {@code null} if it has no set width
     */
    public String getColumnWidth(int column) {
        return columnWidths.get(checkIndex(column));
    }

    /**
     * Sets the width of the given column. A column with a set width does not
     * grow or shrink with the layout, so
     * {@link #setColumnFlexGrow(int, double)} has no effect for it.
     * <p>
     * For example, to get a sidebar of 200 pixels and a second column that
     * takes the rest of the width:
     *
     * <pre>
     * GridLayout layout = new GridLayout(2);
     * layout.setColumnWidth(0, "200px");
     * </pre>
     *
     * This has no effect for a column that the layout does not have, see
     * {@link #setColumns(Integer)}, and while a
     * {@link #setMinimumColumnWidth(String) minimum column width} is set.
     *
     * @param column
     *            the index of the column, where {@code 0} is the first column
     * @param width
     *            the width as a CSS length, such as {@code "200px"} or
     *            {@code "15rem"}, or {@code null} to remove the set width
     * @throws IllegalArgumentException
     *             if the column index is negative
     */
    public void setColumnWidth(int column, String width) {
        setOrRemove(columnWidths, checkIndex(column), width);
        updateColumns();
    }

    /**
     * Sets the width of the given column, see
     * {@link #setColumnWidth(int, String)}.
     *
     * @param column
     *            the index of the column, where {@code 0} is the first column
     * @param width
     *            the width
     * @param unit
     *            the unit of the width, not {@code null}
     * @throws IllegalArgumentException
     *             if the column index is negative
     */
    public void setColumnWidth(int column, float width, Unit unit) {
        setColumnWidth(column, toCssSize(width, unit));
    }

    /**
     * Gets the flex grow of the given column.
     * <p>
     * The default is {@code 1}.
     *
     * @param column
     *            the index of the column, where {@code 0} is the first column
     * @return the flex grow of the column
     */
    public double getColumnFlexGrow(int column) {
        return columnFlexGrows.getOrDefault(checkIndex(column),
                DEFAULT_COLUMN_FLEX_GROW);
    }

    /**
     * Sets the flex grow of the given column. It defines how much of the width
     * of the layout the column takes, in proportion to the other columns: a
     * column with a flex grow of {@code 2} is twice as wide as a column with a
     * flex grow of {@code 1}. Columns with a
     * {@link #setColumnWidth(int, String) set width} are left out of the
     * calculation.
     * <p>
     * A column with a flex grow of {@code 0} is as wide as its widest
     * component.
     * <p>
     * This has no effect for a column that the layout does not have, see
     * {@link #setColumns(Integer)}, and while a
     * {@link #setMinimumColumnWidth(String) minimum column width} is set.
     *
     * @param column
     *            the index of the column, where {@code 0} is the first column
     * @param flexGrow
     *            the flex grow, not negative
     * @throws IllegalArgumentException
     *             if the column index or the flex grow is negative
     */
    public void setColumnFlexGrow(int column, double flexGrow) {
        setOrRemove(columnFlexGrows, checkIndex(column),
                checkFlexGrow(flexGrow) == DEFAULT_COLUMN_FLEX_GROW ? null
                        : flexGrow);
        updateColumns();
    }

    /**
     * Gets the height of the given row, as set with
     * {@link #setRowHeight(int, String)}.
     * <p>
     * By default a row has no set height.
     *
     * @param row
     *            the index of the row, where {@code 0} is the first row
     * @return the height of the row, or {@code null} if it has no set height
     */
    public String getRowHeight(int row) {
        return rowHeights.get(checkIndex(row));
    }

    /**
     * Sets the height of the given row. A row with a set height does not grow
     * with its content or with the layout, so
     * {@link #setRowFlexGrow(int, double)} and
     * {@link #setMinimumRowHeight(String)} have no effect for it.
     *
     * @param row
     *            the index of the row, where {@code 0} is the first row
     * @param height
     *            the height as a CSS length, such as {@code "64px"} or
     *            {@code "4rem"}, or {@code null} to remove the set height
     * @throws IllegalArgumentException
     *             if the row index is negative
     */
    public void setRowHeight(int row, String height) {
        setOrRemove(rowHeights, checkIndex(row), height);
        updateRows();
    }

    /**
     * Sets the height of the given row, see {@link #setRowHeight(int, String)}.
     *
     * @param row
     *            the index of the row, where {@code 0} is the first row
     * @param height
     *            the height
     * @param unit
     *            the unit of the height, not {@code null}
     * @throws IllegalArgumentException
     *             if the row index is negative
     */
    public void setRowHeight(int row, float height, Unit unit) {
        setRowHeight(row, toCssSize(height, unit));
    }

    /**
     * Gets the flex grow of the given row.
     * <p>
     * The default is {@code 0}.
     *
     * @param row
     *            the index of the row, where {@code 0} is the first row
     * @return the flex grow of the row
     */
    public double getRowFlexGrow(int row) {
        return rowFlexGrows.getOrDefault(checkIndex(row),
                DEFAULT_ROW_FLEX_GROW);
    }

    /**
     * Sets the flex grow of the given row. A row with a flex grow of {@code 0}
     * is as high as its highest component. The other rows share the height of
     * the layout that is left over, in proportion to their flex grow. This
     * requires that the layout has a set height.
     * <p>
     * For example, to get a header and a footer that are as high as their
     * content, and a row between them that takes the rest of the height:
     *
     * <pre>
     * GridLayout layout = new GridLayout(header, content, footer);
     * layout.setHeightFull();
     * layout.setRowFlexGrow(1, 1);
     * </pre>
     *
     * @param row
     *            the index of the row, where {@code 0} is the first row
     * @param flexGrow
     *            the flex grow, not negative
     * @throws IllegalArgumentException
     *             if the row index or the flex grow is negative
     */
    public void setRowFlexGrow(int row, double flexGrow) {
        setOrRemove(rowFlexGrows, checkIndex(row),
                checkFlexGrow(flexGrow) == DEFAULT_ROW_FLEX_GROW ? null
                        : flexGrow);
        updateRows();
    }

    /**
     * Gets the minimum height of the rows.
     * <p>
     * By default no minimum row height is set.
     *
     * @return the minimum row height, or {@code null} if it is not set
     */
    public String getMinimumRowHeight() {
        return minimumRowHeight;
    }

    /**
     * Sets the minimum height of the rows. A row is still higher than this if
     * its content needs more space.
     * <p>
     * This has no effect for rows with a {@link #setRowHeight(int, String) set
     * height} or a {@link #setRowFlexGrow(int, double) flex grow}.
     *
     * @param minimumRowHeight
     *            the minimum row height as a CSS length, such as
     *            {@code "100px"} or {@code "6rem"}, or {@code null} to remove
     *            it
     */
    public void setMinimumRowHeight(String minimumRowHeight) {
        this.minimumRowHeight = minimumRowHeight;
        updateRows();
    }

    /**
     * Sets the minimum height of the rows, see
     * {@link #setMinimumRowHeight(String)}.
     *
     * @param minimumRowHeight
     *            the minimum row height
     * @param unit
     *            the unit of the minimum row height, not {@code null}
     */
    public void setMinimumRowHeight(float minimumRowHeight, Unit unit) {
        setMinimumRowHeight(toCssSize(minimumRowHeight, unit));
    }

    /**
     * Gets whether the layout is dense.
     * <p>
     * By default the layout is not dense.
     *
     * @return {@code true} if components fill empty cells that come before
     *         them, {@code false} if they keep their order
     * @see #setDenseLayout(boolean)
     */
    public boolean isDenseLayout() {
        return DENSE.equals(getStyle().get(AUTO_FLOW_PROPERTY));
    }

    /**
     * Sets whether the layout is dense.
     * <p>
     * When components span several columns or rows, a component may not fit
     * into the rest of a row, which leaves empty cells. In a dense layout,
     * components that come later fill these cells. This avoids holes in the
     * layout, but components can show up in a different order than they were
     * added in. Keyboard navigation and screen readers still use the order in
     * which the components were added.
     *
     * @param denseLayout
     *            {@code true} to let components fill empty cells that come
     *            before them, {@code false} to always keep the order of the
     *            components
     */
    public void setDenseLayout(boolean denseLayout) {
        setOrRemove(getStyle(), AUTO_FLOW_PROPERTY, denseLayout ? DENSE : null);
    }

    /**
     * Gets the spacing between the components, as set with
     * {@link #setSpacing(String)}.
     * <p>
     * The default is {@code "var(--vaadin-gap-s, 8px)"}, which is the same
     * spacing that {@link HorizontalLayout} and {@link VerticalLayout} have by
     * default.
     *
     * @return the spacing, never {@code null}
     */
    public String getSpacing() {
        return spacing;
    }

    /**
     * Sets the spacing between the components, which is the space between the
     * columns and between the rows. There is no spacing around the outer edges
     * of the layout.
     * <p>
     * Use {@link #setColumnSpacing(String)} and {@link #setRowSpacing(String)}
     * to use a different spacing between the columns or between the rows.
     *
     * @param spacing
     *            the spacing as a CSS length, such as {@code "1rem"} or
     *            {@code "var(--vaadin-gap-l)"}, or {@code null} to reset it to
     *            its default
     */
    public void setSpacing(String spacing) {
        this.spacing = spacing == null ? DEFAULT_SPACING : spacing;
        updateSpacing();
    }

    /**
     * Sets the spacing between the components, see {@link #setSpacing(String)}.
     * Use a spacing of {@code 0} to remove the spacing.
     *
     * @param spacing
     *            the spacing
     * @param unit
     *            the unit of the spacing, not {@code null}
     */
    public void setSpacing(float spacing, Unit unit) {
        setSpacing(toCssSize(spacing, unit));
    }

    /**
     * Gets the spacing between the columns, as set with
     * {@link #setColumnSpacing(String)}.
     * <p>
     * By default no column spacing is set, and the columns use the spacing from
     * {@link #getSpacing()}.
     *
     * @return the column spacing, or {@code null} if it is not set
     */
    public String getColumnSpacing() {
        return columnSpacing;
    }

    /**
     * Sets the spacing between the columns. This overrides the spacing set with
     * {@link #setSpacing(String)} for the columns.
     *
     * @param columnSpacing
     *            the column spacing as a CSS length, or {@code null} to use the
     *            spacing from {@link #getSpacing()}
     */
    public void setColumnSpacing(String columnSpacing) {
        this.columnSpacing = columnSpacing;
        updateSpacing();
    }

    /**
     * Sets the spacing between the columns, see
     * {@link #setColumnSpacing(String)}.
     *
     * @param columnSpacing
     *            the column spacing
     * @param unit
     *            the unit of the column spacing, not {@code null}
     */
    public void setColumnSpacing(float columnSpacing, Unit unit) {
        setColumnSpacing(toCssSize(columnSpacing, unit));
    }

    /**
     * Gets the spacing between the rows, as set with
     * {@link #setRowSpacing(String)}.
     * <p>
     * By default no row spacing is set, and the rows use the spacing from
     * {@link #getSpacing()}.
     *
     * @return the row spacing, or {@code null} if it is not set
     */
    public String getRowSpacing() {
        return rowSpacing;
    }

    /**
     * Sets the spacing between the rows. This overrides the spacing set with
     * {@link #setSpacing(String)} for the rows.
     *
     * @param rowSpacing
     *            the row spacing as a CSS length, or {@code null} to use the
     *            spacing from {@link #getSpacing()}
     */
    public void setRowSpacing(String rowSpacing) {
        this.rowSpacing = rowSpacing;
        updateSpacing();
    }

    /**
     * Sets the spacing between the rows, see {@link #setRowSpacing(String)}.
     *
     * @param rowSpacing
     *            the row spacing
     * @param unit
     *            the unit of the row spacing, not {@code null}
     */
    public void setRowSpacing(float rowSpacing, Unit unit) {
        setRowSpacing(toCssSize(rowSpacing, unit));
    }

    /**
     * Gets the horizontal alignment that components have inside their cells,
     * unless they have an individual alignment.
     * <p>
     * The default alignment is {@link Alignment#STRETCH}.
     *
     * @return the default horizontal alignment, never {@code null}
     */
    public Alignment getDefaultHorizontalComponentAlignment() {
        return Alignment.toAlignment(getStyle().get(JUSTIFY_ITEMS_PROPERTY),
                Alignment.STRETCH);
    }

    /**
     * Sets the horizontal alignment that components have inside their cells.
     * Use {@link #setHorizontalComponentAlignment(Alignment, Component...)} to
     * align individual components differently.
     * <p>
     * With {@link Alignment#STRETCH}, a component without a set width is as
     * wide as its cell. With the other alignments, it is as wide as its
     * content.
     *
     * @param alignment
     *            the default horizontal alignment, or {@code null} to reset it
     *            to its default
     */
    public void setDefaultHorizontalComponentAlignment(Alignment alignment) {
        setAlignment(getStyle(), JUSTIFY_ITEMS_PROPERTY, alignment);
    }

    /**
     * Gets the vertical alignment that components have inside their cells,
     * unless they have an individual alignment.
     * <p>
     * The default alignment is {@link Alignment#STRETCH}.
     *
     * @return the default vertical alignment, never {@code null}
     */
    public Alignment getDefaultVerticalComponentAlignment() {
        return Alignment.toAlignment(getStyle().get(ALIGN_ITEMS_PROPERTY),
                Alignment.STRETCH);
    }

    /**
     * Sets the vertical alignment that components have inside their cells. Use
     * {@link #setVerticalComponentAlignment(Alignment, Component...)} to align
     * individual components differently.
     * <p>
     * With {@link Alignment#STRETCH}, a component without a set height is as
     * high as its cell. With the other alignments, it is as high as its
     * content.
     *
     * @param alignment
     *            the default vertical alignment, or {@code null} to reset it to
     *            its default
     */
    public void setDefaultVerticalComponentAlignment(Alignment alignment) {
        setAlignment(getStyle(), ALIGN_ITEMS_PROPERTY, alignment);
    }

    /**
     * Gets the individual horizontal alignment of the given component.
     * <p>
     * The default is {@link Alignment#AUTO}, which means that the component
     * uses the alignment of the layout, see
     * {@link #getDefaultHorizontalComponentAlignment()}.
     *
     * @param component
     *            the component to get the alignment of, not {@code null}
     * @return the horizontal alignment of the component, never {@code null}
     */
    public Alignment getHorizontalComponentAlignment(Component component) {
        return Alignment.toAlignment(
                getItemStyle(component).get(JUSTIFY_SELF_PROPERTY),
                Alignment.AUTO);
    }

    /**
     * Sets the horizontal alignment of individual components inside their
     * cells. This overrides the alignment set with
     * {@link #setDefaultHorizontalComponentAlignment(Alignment)} for these
     * components.
     *
     * @param alignment
     *            the horizontal alignment, or {@code null} to make the
     *            components use the alignment of the layout again
     * @param components
     *            the components to align
     */
    public void setHorizontalComponentAlignment(Alignment alignment,
            Component... components) {
        for (Component component : components) {
            setAlignment(getItemStyle(component), JUSTIFY_SELF_PROPERTY,
                    alignment);
        }
    }

    /**
     * Gets the individual vertical alignment of the given component.
     * <p>
     * The default is {@link Alignment#AUTO}, which means that the component
     * uses the alignment of the layout, see
     * {@link #getDefaultVerticalComponentAlignment()}.
     *
     * @param component
     *            the component to get the alignment of, not {@code null}
     * @return the vertical alignment of the component, never {@code null}
     */
    public Alignment getVerticalComponentAlignment(Component component) {
        return Alignment.toAlignment(
                getItemStyle(component).get(ALIGN_SELF_PROPERTY),
                Alignment.AUTO);
    }

    /**
     * Sets the vertical alignment of individual components inside their cells.
     * This overrides the alignment set with
     * {@link #setDefaultVerticalComponentAlignment(Alignment)} for these
     * components.
     *
     * @param alignment
     *            the vertical alignment, or {@code null} to make the components
     *            use the alignment of the layout again
     * @param components
     *            the components to align
     */
    public void setVerticalComponentAlignment(Alignment alignment,
            Component... components) {
        for (Component component : components) {
            setAlignment(getItemStyle(component), ALIGN_SELF_PROPERTY,
                    alignment);
        }
    }

    /**
     * Gets the number of columns that the given component spans, as set with
     * {@link #setColspan(Component, int)}.
     * <p>
     * The default is {@code 1}. This is also the result for a component that
     * spans all columns, see {@link #isColspanFull(Component)}.
     *
     * @param component
     *            the component to get the colspan of, not {@code null}
     * @return the number of columns that the component spans
     */
    public int getColspan(Component component) {
        return getSpan(component, COLUMN_END_PROPERTY);
    }

    /**
     * Sets the number of columns that the given component spans.
     * <p>
     * If the component spans more columns than the layout has, the layout adds
     * columns for it. To make a component take a full row regardless of the
     * number of columns, use {@link #setColspanFull(Component...)} instead.
     * <p>
     * This overrides {@link #setColspanFull(Component...)} for the component.
     *
     * @param component
     *            the component to set the colspan for, not {@code null}
     * @param colspan
     *            the number of columns to span, at least {@code 1}
     * @throws IllegalArgumentException
     *             if the colspan is less than {@code 1}
     */
    public void setColspan(Component component, int colspan) {
        if (colspan < 1) {
            throw new IllegalArgumentException(
                    "The colspan must be at least 1");
        }
        Style style = getItemStyle(component);
        if (isColspanFull(component)) {
            style.remove(COLUMN_START_PROPERTY);
        }
        setSpan(style, COLUMN_END_PROPERTY, colspan);
    }

    /**
     * Gets whether the given component spans all columns, as set with
     * {@link #setColspanFull(Component...)}.
     * <p>
     * By default a component does not span all columns.
     *
     * @param component
     *            the component to check, not {@code null}
     * @return {@code true} if the component spans all columns, {@code false}
     *         otherwise
     */
    public boolean isColspanFull(Component component) {
        return LAST_LINE
                .equals(getItemStyle(component).get(COLUMN_END_PROPERTY));
    }

    /**
     * Makes the given components span all columns, so that each of them takes a
     * full row. This also works when the number of columns changes with the
     * width of the layout, see {@link #setMinimumColumnWidth(String)}.
     * <p>
     * This overrides {@link #setColspan(Component, int)} and
     * {@link #setColumn(Component, Integer)} for these components. Calling one
     * of those methods afterwards makes the component no longer span all
     * columns.
     *
     * @param components
     *            the components that should span all columns
     */
    public void setColspanFull(Component... components) {
        for (Component component : components) {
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
     *            the component to get the rowspan of, not {@code null}
     * @return the number of rows that the component spans
     */
    public int getRowspan(Component component) {
        return getSpan(component, ROW_END_PROPERTY);
    }

    /**
     * Sets the number of rows that the given component spans.
     *
     * @param component
     *            the component to set the rowspan for, not {@code null}
     * @param rowspan
     *            the number of rows to span, at least {@code 1}
     * @throws IllegalArgumentException
     *             if the rowspan is less than {@code 1}
     */
    public void setRowspan(Component component, int rowspan) {
        if (rowspan < 1) {
            throw new IllegalArgumentException(
                    "The rowspan must be at least 1");
        }
        setSpan(getItemStyle(component), ROW_END_PROPERTY, rowspan);
    }

    /**
     * Gets the column that the given component starts in, as set with
     * {@link #setColumn(Component, Integer)}.
     * <p>
     * By default no column is set, and the layout chooses the column.
     *
     * @param component
     *            the component to get the column of, not {@code null}
     * @return the index of the column, where {@code 0} is the first column, or
     *         {@code null} if the layout chooses the column
     */
    public Integer getColumn(Component component) {
        return getIndex(component, COLUMN_START_PROPERTY);
    }

    /**
     * Sets the column that the given component starts in. Use this together
     * with {@link #setRow(Component, Integer)} to place a component into a
     * specific cell.
     * <p>
     * A component with a set column and a set row can share its cells with
     * other components. In that case, components that were added later are
     * shown on top.
     * <p>
     * This overrides {@link #setColspanFull(Component...)} for the component.
     *
     * @param component
     *            the component to set the column for, not {@code null}
     * @param column
     *            the index of the column, where {@code 0} is the first column,
     *            or {@code null} to let the layout choose the column
     * @throws IllegalArgumentException
     *             if the column index is negative
     */
    public void setColumn(Component component, Integer column) {
        Style style = getItemStyle(component);
        if (column != null) {
            checkIndex(column);
        }
        if (isColspanFull(component)) {
            style.remove(COLUMN_END_PROPERTY);
        }
        setIndex(style, COLUMN_START_PROPERTY, column);
    }

    /**
     * Gets the row that the given component starts in, as set with
     * {@link #setRow(Component, Integer)}.
     * <p>
     * By default no row is set, and the layout chooses the row.
     *
     * @param component
     *            the component to get the row of, not {@code null}
     * @return the index of the row, where {@code 0} is the first row, or
     *         {@code null} if the layout chooses the row
     */
    public Integer getRow(Component component) {
        return getIndex(component, ROW_START_PROPERTY);
    }

    /**
     * Sets the row that the given component starts in. Use this together with
     * {@link #setColumn(Component, Integer)} to place a component into a
     * specific cell.
     * <p>
     * A component with a set column and a set row can share its cells with
     * other components. In that case, components that were added later are
     * shown on top.
     *
     * @param component
     *            the component to set the row for, not {@code null}
     * @param row
     *            the index of the row, where {@code 0} is the first row, or
     *            {@code null} to let the layout choose the row
     * @throws IllegalArgumentException
     *             if the row index is negative
     */
    public void setRow(Component component, Integer row) {
        Style style = getItemStyle(component);
        if (row != null) {
            checkIndex(row);
        }
        setIndex(style, ROW_START_PROPERTY, row);
    }

    private void updateColumns() {
        getStyle().set(COLUMNS_PROPERTY, getColumnsTemplate());
    }

    private String getColumnsTemplate() {
        if (minimumColumnWidth != null) {
            String minimum = "min(%s, 100%%)".formatted(minimumColumnWidth);
            if (columns != null) {
                // A column that is wider than 1 / (columns + 1) of the layout
                // fits at most "columns" times, whatever the spacing is.
                minimum = "max(%s, 100%% / %d + 0.1%%)".formatted(minimum,
                        columns + 1);
            }
            return "repeat(auto-fill, minmax(%s, 1fr))".formatted(minimum);
        }
        int count = columns == null ? 1 : columns;
        boolean equalColumns = true;
        StringBuilder template = new StringBuilder();
        for (int column = 0; column < count; column++) {
            equalColumns &= !columnWidths.containsKey(column)
                    && !columnFlexGrows.containsKey(column);
            template.append(column == 0 ? "" : " ")
                    .append(getTrack(columnWidths.get(column),
                            getColumnFlexGrow(column), "auto"));
        }
        if (!equalColumns) {
            return template.toString();
        }
        // Unlike a plain 1fr, the flexible track keeps the columns equal when
        // the content of one of them is larger than its share.
        return columns == null ? null
                : "repeat(%d, %s)".formatted(count,
                        FLEXIBLE_TRACK.formatted(1));
    }

    private void updateRows() {
        String defaultRow = minimumRowHeight == null ? "auto"
                : "minmax(%s, auto)".formatted(minimumRowHeight);
        int count = Math.max(getRowCount(rowHeights),
                getRowCount(rowFlexGrows));
        StringBuilder template = new StringBuilder();
        for (int row = 0; row < count; row++) {
            template.append(row == 0 ? "" : " ").append(getTrack(
                    rowHeights.get(row), getRowFlexGrow(row), defaultRow));
        }
        getStyle().set(ROWS_PROPERTY, count == 0 ? null : template.toString());
        getStyle().set(AUTO_ROWS_PROPERTY,
                minimumRowHeight == null ? null : defaultRow);
    }

    private void updateSpacing() {
        getStyle().set(COLUMN_GAP_PROPERTY,
                columnSpacing == null ? spacing : columnSpacing);
        getStyle().set(ROW_GAP_PROPERTY,
                rowSpacing == null ? spacing : rowSpacing);
    }

    private static int getRowCount(Map<Integer, ?> rowSettings) {
        return rowSettings.keySet().stream().mapToInt(row -> row + 1).max()
                .orElse(0);
    }

    private static String getTrack(String size, double flexGrow,
            String contentSized) {
        if (size != null) {
            return size;
        }
        if (flexGrow == 0) {
            return contentSized;
        }
        // Print whole numbers without a decimal point
        return FLEXIBLE_TRACK.formatted(flexGrow == Math.rint(flexGrow)
                ? String.valueOf((long) flexGrow)
                : String.valueOf(flexGrow));
    }

    private static int checkIndex(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("The index can not be negative");
        }
        return index;
    }

    private static double checkFlexGrow(double flexGrow) {
        if (!(flexGrow >= 0) || Double.isInfinite(flexGrow)) {
            throw new IllegalArgumentException(
                    "The flex grow must be a number that is not negative");
        }
        return flexGrow;
    }

    private static String toCssSize(float size, Unit unit) {
        Objects.requireNonNull(unit, "The unit can not be null");
        return HasSize.getCssSize(size, unit);
    }

    private static Style getItemStyle(Component component) {
        Objects.requireNonNull(component, "The component can not be null");
        return component.getElement().getStyle();
    }

    private static <T> void setOrRemove(Map<Integer, T> settings, int index,
            T value) {
        if (value == null) {
            settings.remove(index);
        } else {
            settings.put(index, value);
        }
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

    private static int getSpan(Component component, String property) {
        String value = getItemStyle(component).get(property);
        if (value == null || !value.startsWith(SPAN_PREFIX)) {
            return 1;
        }
        Integer span = parseInt(value.substring(SPAN_PREFIX.length()));
        return span == null ? 1 : span;
    }

    private static void setSpan(Style style, String property, int span) {
        setOrRemove(style, property, span == 1 ? null : SPAN_PREFIX + span);
    }

    private static Integer getIndex(Component component, String property) {
        // The style holds a grid line number, which starts from 1
        Integer line = parseInt(getItemStyle(component).get(property));
        return line == null || line < 1 ? null : Integer.valueOf(line - 1);
    }

    private static void setIndex(Style style, String property, Integer index) {
        setOrRemove(style, property,
                index == null ? null : String.valueOf(index + 1));
    }

    private static Integer parseInt(String value) {
        try {
            return value == null ? null : Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            // The style was set to something else through the Style API
            return null;
        }
    }
}
