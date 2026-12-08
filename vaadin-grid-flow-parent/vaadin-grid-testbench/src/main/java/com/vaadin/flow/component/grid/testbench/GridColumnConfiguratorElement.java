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
package com.vaadin.flow.component.grid.testbench;

import java.util.List;

import com.vaadin.flow.component.checkbox.testbench.CheckboxElement;
import com.vaadin.testbench.TestBenchElement;
import com.vaadin.testbench.elementsbase.Element;

/**
 * A TestBench element representing a
 * <code>&lt;vaadin-grid-column-configurator&gt;</code> element.
 */
@Element("vaadin-grid-column-configurator")
public class GridColumnConfiguratorElement extends TestBenchElement {

    /**
     * Gets the names of the listed columns and column groups, in the order they
     * are listed.
     *
     * @return the names of the listed columns and column groups
     */
    @SuppressWarnings("unchecked")
    public List<String> getColumnNames() {
        return (List<String>) executeScript(
                """
                        const [configurator] = arguments;
                        return [...configurator.querySelectorAll(':scope > li vaadin-checkbox')]
                            .map((checkbox) => checkbox.label);
                        """,
                this);
    }

    /**
     * Gets the checkbox that shows and hides the column or the column group
     * with the given name.
     *
     * @param name
     *            the name of the column or the column group
     * @return the checkbox, or {@code null} if no such column is listed
     */
    public CheckboxElement getColumnCheckbox(String name) {
        var checkbox = (TestBenchElement) executeScript(
                """
                        const [configurator, name] = arguments;
                        return [...configurator.querySelectorAll(':scope > li vaadin-checkbox')]
                            .find((checkbox) => checkbox.label === name) || null;
                        """,
                this, name);
        return checkbox == null ? null : checkbox.wrap(CheckboxElement.class);
    }

    /**
     * Gets the button that opens the options of the column or the column group
     * with the given name.
     *
     * @param name
     *            the name of the column or the column group
     * @return the button, or {@code null} if no such column is listed or the
     *         column has no options
     */
    public TestBenchElement getColumnOptionsButton(String name) {
        return (TestBenchElement) executeScript(
                """
                        const [configurator, name] = arguments;
                        const checkbox = [...configurator.querySelectorAll(':scope > li vaadin-checkbox')]
                            .find((checkbox) => checkbox.label === name);
                        return checkbox?.parentElement.querySelector('vaadin-button') || null;
                        """,
                this, name);
    }

    /**
     * Opens the options of the column or the column group with the given name,
     * unless they are open already.
     *
     * @param name
     *            the name of the column or the column group
     * @return the options, in the order they are listed
     */
    public List<TestBenchElement> openColumnOptions(String name) {
        var button = getColumnOptionsButton(name);
        if (!"true".equals(button.getDomAttribute("aria-expanded"))) {
            closeColumnOptions();
            button.click();
            waitUntil(driver -> "true"
                    .equals(button.getDomAttribute("aria-expanded")));
        }
        return getColumnOptions();
    }

    /**
     * Opens the options of the column or the column group with the given name,
     * and selects the option with the given text.
     *
     * @param name
     *            the name of the column or the column group
     * @param option
     *            the text of the option
     */
    public void selectColumnOption(String name, String option) {
        openColumnOptions(name).stream()
                .filter(item -> option.equals(item.getText())).findFirst()
                .orElseThrow().click();
    }

    /**
     * Gets the options of the column whose options are open.
     *
     * @return the options, in the order they are listed, or an empty list if no
     *         options are open
     */
    @SuppressWarnings("unchecked")
    public List<TestBenchElement> getColumnOptions() {
        return (List<TestBenchElement>) executeScript(
                """
                        const [configurator] = arguments;
                        const menu = configurator.querySelector(':scope > vaadin-context-menu');
                        return menu?.opened ? [...menu.querySelectorAll('vaadin-context-menu-item')] : [];
                        """,
                this);
    }

    /**
     * Closes the options of the column whose options are open.
     */
    public void closeColumnOptions() {
        executeScript(
                """
                        const [configurator] = arguments;
                        configurator.querySelector(':scope > vaadin-context-menu')?.close();
                        """,
                this);
    }

    /**
     * Gets the checkbox that shows and hides all listed columns.
     *
     * @return the checkbox for all columns
     */
    public CheckboxElement getAllColumnsCheckbox() {
        return $(CheckboxElement.class).withAttribute("slot", "toggle-all")
                .first();
    }

    /**
     * Gets the button that sorts the list of columns alphabetically.
     *
     * @return the sort button
     */
    public TestBenchElement getSortButton() {
        return $("vaadin-button").withAttribute("slot", "sort-button").first();
    }
}
