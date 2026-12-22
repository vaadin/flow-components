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
package com.vaadin.flow.component.grid.it;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.vaadin.flow.component.grid.testbench.GridColumnElement;
import com.vaadin.flow.component.grid.testbench.GridElement;
import com.vaadin.flow.component.grid.testbench.GridElement.ColumnScope;
import com.vaadin.flow.testutil.TestPath;
import com.vaadin.tests.AbstractComponentIT;

@TestPath("vaadin-grid/multi-select-cell-contents")
public class GridMultiSelectCellContentsIT extends AbstractComponentIT {

    private GridElement grid;

    @Before
    public void init() {
        open();
        grid = $(GridElement.class).single();
        waitUntil(driver -> grid.getRowCount() > 0);
    }

    @Test
    public void isSelectionColumn() {
        List<GridColumnElement> columns = grid.getVisibleColumns();

        Assert.assertEquals(3, columns.size());
        Assert.assertTrue(columns.get(0).isSelectionColumn());
        Assert.assertFalse(columns.get(1).isSelectionColumn());
        Assert.assertFalse(columns.get(2).isSelectionColumn());
    }

    @Test
    public void getVisibleColumns_dataScope_excludesSelectionColumn() {
        List<GridColumnElement> columns = grid
                .getVisibleColumns(ColumnScope.DATA);

        Assert.assertEquals(List.of("Name", "Age"), columns.stream()
                .map(column -> column.getHeaderCell().getText()).toList());
        Assert.assertEquals(grid.getVisibleColumns(),
                grid.getVisibleColumns(ColumnScope.ALL));
    }

    @Test
    public void getAllCellContents_includesSelectionColumn() {
        List<List<String>> cells = grid.getAllCellContents();

        Assert.assertEquals(10, cells.size());
        Assert.assertEquals(List.of("", "Person 0", "0"), cells.get(0));
        Assert.assertEquals(cells, grid.getAllCellContents(ColumnScope.ALL));
    }

    @Test
    public void getAllCellContents_dataScope_excludesSelectionColumn() {
        List<List<String>> cells = grid.getAllCellContents(ColumnScope.DATA);

        Assert.assertEquals(10, cells.size());
        for (int row = 0; row < cells.size(); row++) {
            Assert.assertEquals(List.of("Person " + row, String.valueOf(row)),
                    cells.get(row));
        }
    }

    @Test
    public void getCellContents_dataScope_excludesSelectionColumn() {
        List<List<String>> cells = grid.getCellContents(2, 3, ColumnScope.DATA);

        Assert.assertEquals(
                List.of(List.of("Person 2", "2"), List.of("Person 3", "3")),
                cells);
    }

    @Test
    public void getVisibleCellContents_dataScope_excludesSelectionColumn() {
        List<List<String>> cells = grid
                .getVisibleCellContents(ColumnScope.DATA);

        Assert.assertTrue("Grid should show more than one visible row",
                cells.size() > 1);
        Assert.assertEquals(List.of("Person 0", "0"), cells.get(0));
        Assert.assertEquals(List.of("", "Person 0", "0"),
                grid.getVisibleCellContents().get(0));
    }
}
