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

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.grid.AbstractRow.AbstractCell;
import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.component.grid.HeaderRow.HeaderCell;

/**
 * One row of {@link HeaderCell}s in a Grid.
 *
 * @author Vaadin Ltd.
 * @since 1.0
 */
public class HeaderRow extends AbstractRow<HeaderCell> {

    /**
     * A header cell in a Grid.
     *
     * @author Vaadin Ltd.
     */
    public static class HeaderCell extends AbstractCell {

        /**
         * Creates a new HeaderCell which wraps the given column element.
         *
         * @param column
         *            the column element
         */
        HeaderCell(AbstractColumn<?> column) {
            super(column);
            if (column.getHeaderText() == null
                    && column.getHeaderComponent() == null) {
                column.setHeaderText("");
            }
        }

        @Override
        public String getText() {
            return getColumn().getHeaderText();
        }

        @Override
        public void setText(String text) {
            getColumn().setHeaderText(text);
        }

        @Override
        public Component getComponent() {
            return getColumn().getHeaderComponent();
        }

        @Override
        public void setComponent(Component component) {
            getColumn().setHeaderComponent(component);
        }

        @Override
        public void setPartName(String partName) {
            getColumn().setHeaderPartName(partName);
        }

        @Override
        public String getPartName() {
            return getColumn().getHeaderPartName();
        }

        /**
         * Gets the human-friendly name of the column or column group behind
         * this cell.
         *
         * @return the label, or {@code null} if no label is set
         * @see #setLabel(String)
         * @since 25.5
         */
        public String getLabel() {
            return getColumn().getLabel();
        }

        /**
         * Sets the human-friendly name of the column or column group behind
         * this cell, which is used where the columns of the grid are listed by
         * name, for example in a column configurator. Use it to name a group of
         * columns, such as "Address" over joined cells for the street and the
         * city. For a single column, this is the same as
         * {@link Column#setLabel(String)}.
         * <p>
         * When no label is set, the text of the cell is used as the name
         * instead. Text inside a component set with
         * {@link #setComponent(Component)} is not used.
         * <p>
         * By default, no label is set.
         *
         * @param label
         *            the label, or {@code null} to remove it
         * @since 25.5
         */
        public void setLabel(String label) {
            getColumn().setLabel(label);
        }
    }

    /**
     * Creates a new header row from the layer of column elements.
     *
     * @param layer
     *            the column layer
     */
    HeaderRow(ColumnLayer layer) {
        super(layer, HeaderCell::new);
    }

    /**
     * Joins the cells corresponding the given columns in the row.
     *
     * @param columnsToMerge
     *            the columns of the cells that should be merged
     * @return the merged cell
     * @see #join(Collection)
     */
    public HeaderCell join(Column<?>... columnsToMerge) {
        return join(Arrays.stream(columnsToMerge).map(this::getCell)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
    }

    /**
     * Replaces the given cells with a new cell that takes the full space of the
     * joined cells.
     * <p>
     * The cells to join must be adjacent cells in this row, and this row must
     * be the out-most row.
     *
     * @param cells
     *            the cells to join
     * @return the merged cell
     */
    public HeaderCell join(Collection<HeaderCell> cells) {
        Grid<?> grid = layer.getGrid();
        if (equals(grid.getDefaultHeaderRow())) {
            throw new UnsupportedOperationException(
                    """
                            Cells cannot be joined on the first created header row. \
                            This row is used as the default row for setting column \
                            headers and for displaying sorting indicators, so each cell \
                            in it should have maximum one related column.\
                            """);
        }
        return super.join(cells);
    }

    @Override
    protected boolean isOutmostRow() {
        List<ColumnLayer> layers = layer.getGrid().getColumnLayers();

        for (int i = layers.size() - 1; i >= 0; i--) {
            ColumnLayer layer = layers.get(i);
            if (layer.isHeaderRow()) {
                return equals(layer.asHeaderRow());
            }
        }
        return false;
    }

}
