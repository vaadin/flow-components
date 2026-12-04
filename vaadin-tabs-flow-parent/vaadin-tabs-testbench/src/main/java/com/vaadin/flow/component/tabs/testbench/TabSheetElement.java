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
package com.vaadin.flow.component.tabs.testbench;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;

import com.vaadin.testbench.TestBenchElement;
import com.vaadin.testbench.elementsbase.Element;

/**
 * A TestBench element representing a <code>&lt;vaadin-tabsheet&gt;</code>
 * element.
 */
@Element("vaadin-tabsheet")
public class TabSheetElement extends TestBenchElement {

    /**
     * Selects the tab with the given index.
     *
     * @param selectedTab
     *            the index of the tab to select
     */
    public void setSelectedTabIndex(int selectedTab) {
        setProperty("selected", selectedTab);
    }

    /**
     * Gets the index of the currently selected tab.
     *
     * @return the index of the currently selected tab
     */
    public int getSelectedTabIndex() {
        return getPropertyInteger("selected");
    }

    /**
     * Gets the tab element for the currently selected tab.
     *
     * @return a tab element for the currently selected tab
     */
    public TabElement getSelectedTabElement() {
        return getTabs().getSelectedTabElement();
    }

    /**
     * Gets the tab element for the tab with the given text.
     *
     * @param text
     *            the text to look for in the tabs
     * @return the first tab element which matches the given text
     * @throws NoSuchElementException
     *             if no match was found
     */
    public TabElement getTabElement(String text) throws NoSuchElementException {
        return getTabs().getTabElement(text);
    }

    /**
     * Gets the index of the tab with the given text.
     *
     * @param text
     *            the text to look for in the tabs
     * @return the index of the first tab element which matches the given text
     *         or -1 if no match was found
     */
    public int getTab(String text) {
        return getTabs().getTab(text);
    }

    /**
     * Gets the content related to the currently selected tab. Only the tab
     * sheet's own content is considered, not the content of tab sheets nested
     * inside it.
     *
     * @return the content of the currently selected tab.
     * @throws NoSuchElementException
     *             if no content is visible (no selection)
     */
    public TestBenchElement getContent() throws NoSuchElementException {
        return findElement(By.cssSelector(":scope > [tab]:not([hidden])"));
    }

    /**
     * Gets the tabs element.
     *
     * @return the tabs element
     */
    public TabsElement getTabs() {
        return $(TabsElement.class).first();
    }

    /**
     * Returns the labels of all tab elements, in the order they appear.
     *
     * @return a list of tab labels, one for every tab. Not null, may be empty.
     */
    public List<String> getTabLabels() {
        return getTabs().getTabLabels();
    }
}
