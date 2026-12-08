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

@TestPath("vaadin-grid/column-configurator-options")
public class GridColumnConfiguratorOptionsIT extends AbstractComponentIT {

    private GridElement grid;
    private GridColumnConfiguratorElement configurator;
    private TestBenchElement reorderLog;
    private TestBenchElement resizeLog;
    private TestBenchElement freezeLog;

    @Before
    public void init() {
        open();
        grid = $(GridElement.class).first();
        configurator = $(GridColumnConfiguratorElement.class).first();
        reorderLog = $("div").id("reorder-log");
        resizeLog = $("div").id("resize-log");
        freezeLog = $("div").id("freeze-log");
    }

    @Test
    public void optionsListedByWhatGridAllows() {
        Assert.assertEquals(
                List.of("Move left", "Move right", "Grow", "Shrink",
                        "Auto width"),
                getOptionTexts(configurator.openColumnOptions("First name")));
        Assert.assertEquals(
                List.of("Move left", "Move right", "Freeze to left",
                        "Freeze to right"),
                getOptionTexts(configurator.openColumnOptions("Email")));
        Assert.assertEquals(List.of("Move left", "Move right"),
                getOptionTexts(configurator.openColumnOptions("Age")));
    }

    @Test
    public void moveColumn_columnMovedInGridAndList() {
        configurator.selectColumnOption("Email", "Move right");

        waitUntil(driver -> "firstName, lastName, age, email"
                .equals(reorderLog.getText()));
        assertHeaders("First name", "Last name", "Age", "Email");
        waitUntil(driver -> List
                .of("Name", "First name", "Last name", "Age", "Email")
                .equals(configurator.getColumnNames()));
    }

    @Test
    public void moveColumn_optionsStayOpen() {
        configurator.selectColumnOption("Email", "Move right");
        waitUntil(driver -> !reorderLog.getText().isEmpty());

        var options = configurator.getColumnOptions();
        Assert.assertEquals(List.of("Move left", "Move right", "Freeze to left",
                "Freeze to right"), getOptionTexts(options));
        Assert.assertTrue(options.get(1).hasAttribute("disabled"));
    }

    @Test
    public void moveColumnInGroup_columnMovedInGridAndList() {
        configurator.selectColumnOption("First name", "Move right");

        waitUntil(driver -> "lastName, firstName, email, age"
                .equals(reorderLog.getText()));
        assertHeaders("Last name", "First name", "Email", "Age");
        waitUntil(driver -> List
                .of("Name", "Last name", "First name", "Email", "Age")
                .equals(configurator.getColumnNames()));
    }

    @Test
    public void moveColumnGroup_columnsMovedInGridAndList() {
        configurator.selectColumnOption("Name", "Move right");

        waitUntil(driver -> "email, firstName, lastName, age"
                .equals(reorderLog.getText()));
        assertHeaders("Email", "First name", "Last name", "Age");
        waitUntil(driver -> List
                .of("Email", "Name", "First name", "Last name", "Age")
                .equals(configurator.getColumnNames()));
    }

    @Test
    public void moveColumn_columnsReorderedOnServer() {
        configurator.selectColumnOption("Email", "Move right");
        waitUntil(driver -> !reorderLog.getText().isEmpty());

        $("button").id("log-column-order").click();

        Assert.assertEquals("firstName, lastName, age, email",
                $("div").id("column-order-log").getText());
    }

    @Test
    public void moveColumn_reattachGrid_orderKept() {
        configurator.selectColumnOption("Email", "Move right");
        waitUntil(driver -> !reorderLog.getText().isEmpty());

        reattachGrid();

        assertHeaders("First name", "Last name", "Age", "Email");
        Assert.assertEquals(
                List.of("Name", "First name", "Last name", "Age", "Email"),
                configurator.getColumnNames());
    }

    @Test
    public void freezeColumn_reattachGrid_columnStaysAtStart() {
        configurator.selectColumnOption("Email", "Freeze to left");
        waitUntil(driver -> !freezeLog.getText().isEmpty());

        reattachGrid();

        assertHeaders("Email", "First name", "Last name", "Age");
        Assert.assertTrue(grid.getHeaderCell(1, 0).hasAttribute("frozen"));
    }

    @Test
    public void growColumn_widthUpdatedOnServer() {
        configurator.selectColumnOption("First name", "Grow");

        waitUntil(driver -> "firstName=180px".equals(resizeLog.getText()));
    }

    @Test
    public void shrinkColumn_widthUpdatedOnServer() {
        configurator.selectColumnOption("First name", "Shrink");

        waitUntil(driver -> "firstName=120px".equals(resizeLog.getText()));
    }

    @Test
    public void freezeColumn_columnFrozenOnServerAndMovedToStart() {
        configurator.selectColumnOption("Email", "Freeze to left");

        waitUntil(driver -> "email: frozen=true, frozenToEnd=false"
                .equals(freezeLog.getText()));
        Assert.assertEquals("email, firstName, lastName, age",
                reorderLog.getText());
        assertHeaders("Email", "First name", "Last name", "Age");
        waitUntil(driver -> List
                .of("Email", "Name", "First name", "Last name", "Age")
                .equals(configurator.getColumnNames()));
    }

    @Test
    public void freezeColumnToEnd_columnFrozenOnServerAndMovedToEnd() {
        configurator.selectColumnOption("Email", "Freeze to right");

        waitUntil(driver -> "email: frozen=false, frozenToEnd=true"
                .equals(freezeLog.getText()));
        assertHeaders("First name", "Last name", "Age", "Email");
    }

    @Test
    public void unfreezeColumn_columnUnfrozenOnServer() {
        configurator.selectColumnOption("Email", "Freeze to left");
        waitUntil(driver -> !freezeLog.getText().isEmpty());

        configurator.selectColumnOption("Email", "Unfreeze");

        waitUntil(driver -> "email: frozen=false, frozenToEnd=false"
                .equals(freezeLog.getText()));
    }

    @Test
    public void footerShownBelowList() {
        var footer = configurator.$("span").id("footer");

        Assert.assertTrue(footer.isDisplayed());
        Assert.assertTrue(footer.getLocation().getY() > configurator
                .getColumnCheckbox("Age").getLocation().getY());
    }

    @Test
    public void footerKeptWhenListChanges() {
        configurator.selectColumnOption("Email", "Move right");
        waitUntil(driver -> !reorderLog.getText().isEmpty());

        Assert.assertTrue(configurator.$("span").id("footer").isDisplayed());
    }

    @Test
    public void focus_firstColumnCheckboxFocused() {
        clickElementWithJs("focus-configurator");

        waitUntil(driver -> configurator.getColumnCheckbox("Name").$("input")
                .first().isFocused());
    }

    private void reattachGrid() {
        var toggle = $("button").id("toggle-grid");
        toggle.click();
        waitUntil(driver -> !$(GridElement.class).exists());
        toggle.click();
        grid = $(GridElement.class).waitForFirst();
    }

    private void assertHeaders(String... expected) {
        var headers = grid.getVisibleColumns().stream()
                .map(column -> column.getHeaderCell().getText()).toList();
        Assert.assertEquals(List.of(expected), headers);
    }

    private static List<String> getOptionTexts(List<TestBenchElement> options) {
        return options.stream().map(TestBenchElement::getText).toList();
    }
}
