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

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.openqa.selenium.By;

import com.vaadin.flow.component.grid.testbench.GridElement;
import com.vaadin.flow.testutil.TestPath;
import com.vaadin.tests.AbstractComponentIT;

/**
 * Tests reorder of columns
 */
@TestPath("vaadin-grid/grid-order-columns")
public class GridOrderColumnsIT extends AbstractComponentIT {

    private GridElement grid;

    @Before
    public void init() {
        open();
        grid = $(GridElement.class).first();
    }

    @Test
    public void gridOrder_123() {
        findElement(By.id("button-123")).click();
        assertColumnHeaders("Col1", "Col2", "Col3");
    }

    @Test
    public void gridOrder_321() {
        findElement(By.id("button-321")).click();
        assertColumnHeaders("Col3", "Col2", "Col1");
    }

    @Test
    public void gridOrder_31() {
        findElement(By.id("button-31")).click();
        assertColumnHeaders("Col3", "Col1");
    }

    @Test
    public void gridOrder_321_123() {
        findElement(By.id("button-321")).click();
        assertColumnHeaders("Col3", "Col2", "Col1");
        findElement(By.id("button-123")).click();
        assertColumnHeaders("Col1", "Col2", "Col3");
    }

    @Test
    public void clientReorderColumns_serverResetOrder() {
        // This will visually reorder the columns (the same as dragging the
        // columns to a different order in UI = doesn't affect the column
        // elements' DOM order)
        findElement(By.id("button-visual-order")).click();
        // Make sure the order is as expected
        assertColumnHeaders("Col2", "Col1", "Col3");
        // Reorder the columns back to the initial order = the order in which
        // the physical column elements are still in the DOM
        findElement(By.id("button-123")).click();
        // See that the visual order matches expected
        assertColumnHeaders("Col1", "Col2", "Col3");
    }

    @Test
    public void clientReorderColumns_reorderListenerReceivesNewOrder() {
        findElement(By.id("button-visual-order")).click();
        executeScript(
                "arguments[0].dispatchEvent(new CustomEvent('column-reorder'))",
                grid);
        Assert.assertEquals("2, 1, 3, 4",
                $("span").id("column-order").getText());
    }

    @Test
    public void clientReorderColumns_getColumnsInClientOrder() {
        reorderColumnsInBrowser();

        assertColumnHeaders("Col2", "Col1", "Col3");
        findElement(By.id("button-get-columns")).click();
        Assert.assertEquals("2, 1, 3, 4", $("span").id("columns").getText());
    }

    @Test
    public void clientReorderColumns_reattach_clientOrderKept() {
        reorderColumnsInBrowser();

        findElement(By.id("button-reattach")).click();
        grid = $(GridElement.class).first();

        assertColumnHeaders("Col2", "Col1", "Col3");
    }

    @Test
    public void clientReorderColumns_addColumn_clientOrderKept() {
        reorderColumnsInBrowser();

        findElement(By.id("button-add-column")).click();

        assertColumnHeaders("Col2", "Col1", "Col3", "Col5");
    }

    /**
     * Reorders the columns in the browser and sends the new order to the
     * server, as dragging a column header does.
     */
    private void reorderColumnsInBrowser() {
        findElement(By.id("button-visual-order")).click();
        executeScript(
                "arguments[0].dispatchEvent(new CustomEvent('column-reorder'))",
                grid);
    }

    private void assertColumnHeaders(String... headers) {
        for (int i = 0; i < headers.length; i++) {
            Assert.assertEquals("Unexpected header for column " + i, headers[i],
                    grid.getHeaderCell(0, i).getText());
        }
    }
}
