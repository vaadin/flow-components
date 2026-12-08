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

@TestPath("vaadin-grid/column-configurator")
public class GridColumnConfiguratorIT extends AbstractComponentIT {

    private GridElement grid;
    private GridColumnConfiguratorElement configurator;
    private TestBenchElement eventLog;

    @Before
    public void init() {
        open();
        grid = $(GridElement.class).first();
        configurator = $(GridColumnConfiguratorElement.class).first();
        eventLog = $("div").id("event-log");
    }

    @Test
    public void columnsListedWithVisibility() {
        Assert.assertEquals(List.of("Name", "First name", "Last name", "Email",
                "Age", "Gender"), configurator.getColumnNames());
        Assert.assertTrue(configurator.getColumnCheckbox("Email").isChecked());
        Assert.assertFalse(configurator.getColumnCheckbox("Age").isChecked());
        Assert.assertFalse(
                configurator.getColumnCheckbox("First name").isEnabled());
    }

    @Test
    public void hideColumn_columnHiddenInGrid() {
        configurator.getColumnCheckbox("Email").setChecked(false);

        waitUntil(driver -> "client: email=false".equals(eventLog.getText()));
        assertFirstRow("Jorma", "Testaaja", "Male");
    }

    @Test
    public void showInitiallyHiddenColumn_columnShownInGrid() {
        configurator.getColumnCheckbox("Age").setChecked(true);

        waitUntil(driver -> "client: age=true".equals(eventLog.getText()));
        assertFirstRow("Jorma", "Testaaja", "jorma@testaaja.com", "2018",
                "Male");
    }

    @Test
    public void hideAllColumns_hideableColumnsHiddenInGrid() {
        configurator.getAllColumnsCheckbox().setChecked(false);

        waitUntil(driver -> eventLog.getText().startsWith("client: "));
        assertFirstRow("Jorma");
    }

    @Test
    public void hideColumnOnServer_checkboxUnchecked() {
        clickElementWithJs("hide-last-name");

        waitUntil(driver -> !configurator.getColumnCheckbox("Last name")
                .isChecked());
    }

    @Test
    public void addColumnOnServer_columnListed() {
        clickElementWithJs("add-column");

        waitUntil(driver -> configurator.getColumnNames().contains("Id"));
    }

    @Test
    public void serverShowsColumnAgain_checkboxCheckedAgain() {
        clickElementWithJs("keep-email-visible");

        configurator.getColumnCheckbox("Email").setChecked(false);

        waitUntil(driver -> "client: email=true".equals(eventLog.getText()));
        Assert.assertTrue(configurator.getColumnCheckbox("Email").isChecked());
        assertFirstRow("Jorma", "Testaaja", "jorma@testaaja.com", "Male");
    }

    @Test
    public void sortListWithButton_listOrderUpdatedOnServer() {
        configurator.getSortButton().click();
        clickElementWithJs("log-list-order");

        Assert.assertEquals("ALPHABETIC",
                $("div").id("list-order-log").getText());
    }

    @Test
    public void setListOrderOnServer_columnsListedAlphabetically() {
        clickElementWithJs("sort-list-alphabetically");

        Assert.assertEquals(List.of("Age", "Email", "Gender", "Name",
                "First name", "Last name"), configurator.getColumnNames());
    }

    private void assertFirstRow(String... expected) {
        Assert.assertEquals(List.of(expected), grid.getCells(0).stream()
                .map(TestBenchElement::getText).toList());
    }
}
