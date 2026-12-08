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

import com.vaadin.flow.component.grid.testbench.GridColumnConfiguratorElement;
import com.vaadin.flow.component.grid.testbench.GridElement;
import com.vaadin.flow.testutil.TestPath;
import com.vaadin.testbench.TestBenchElement;
import com.vaadin.tests.AbstractComponentIT;

@TestPath("vaadin-grid/column-configurator-popover")
public class GridColumnConfiguratorPopoverIT extends AbstractComponentIT {

    private GridElement grid;
    private TestBenchElement button;

    @Before
    public void init() {
        open();
        grid = $(GridElement.class).first();
        button = grid.$("button").id("columns-button");
    }

    @Test
    public void buttonShownAtEndOfHeader() {
        var headerCell = grid.getHeaderCell(0);
        var gridEnd = grid.getLocation().getX() + grid.getSize().getWidth();
        var buttonEnd = button.getLocation().getX()
                + button.getSize().getWidth();

        Assert.assertEquals(headerCell.getLocation().getY(),
                button.getLocation().getY(), 2);
        Assert.assertEquals(gridEnd, buttonEnd, 20);
        Assert.assertEquals(5, grid.getVisibleColumns().size());
    }

    @Test
    public void clickButton_configuratorOpensWithFocusOnFirstColumn() {
        button.click();

        var configurator = $(GridColumnConfiguratorElement.class)
                .waitForFirst();
        Assert.assertEquals(
                List.of("First name", "Last name", "Email", "Age", "Gender"),
                configurator.getColumnNames());
        waitUntil(driver -> configurator.getColumnCheckbox("Last name")
                .$("input").first().isFocused());
    }

    @Test
    public void hideColumnFromPopover_columnHiddenInGrid() {
        button.click();
        var configurator = $(GridColumnConfiguratorElement.class)
                .waitForFirst();

        configurator.getColumnCheckbox("Email").setChecked(false);

        waitUntil(driver -> grid.getVisibleColumns().size() == 4);
        Assert.assertTrue(button.isDisplayed());
    }
}
