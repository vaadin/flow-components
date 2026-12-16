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
package com.vaadin.flow.component.combobox.test;

import static com.vaadin.flow.component.combobox.test.FilteringPage.COMBOBOX_WITH_FILTERED_ITEMS_ID;
import static com.vaadin.flow.component.combobox.test.FilteringPage.SWITCH_TO_IN_MEMORY_ITEMS_BUTTON_ID;
import static com.vaadin.flow.component.combobox.test.FilteringPage.SWITCH_TO_UNKNOWN_ITEM_COUNT_BUTTON_ID;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;

import com.vaadin.flow.component.combobox.testbench.ComboBoxElement;
import com.vaadin.flow.testutil.TestPath;

@TestPath("vaadin-combo-box/filtering")
public class FilteringIT extends AbstractComboBoxIT {

    private ComboBoxElement box;
    private ComboBoxElement comboBoxWithFilteredItems;

    @Before
    public void init() {
        open();
        waitUntil(driver -> findElements(By.tagName("vaadin-combo-box"))
                .size() > 0);
        box = $(ComboBoxElement.class).first();

        comboBoxWithFilteredItems = $(ComboBoxElement.class)
                .id(COMBOBOX_WITH_FILTERED_ITEMS_ID);
    }

    @Test
    public void itemsLessThanPageSize_clientSideFiltering() {
        box.openPopup();
        assertClientSideFilter(true);
    }

    @Test
    public void autoOpenDisabled_openAfterFiltering_enterSelectsMatchingItem() {
        var combo = $(ComboBoxElement.class).id("auto-open-disabled");
        combo.sendKeys("A");
        combo.waitForLoadingFinished();
        Assert.assertFalse(combo.isPopupOpen());

        combo.sendKeys(Keys.ARROW_DOWN);
        assertRendered(combo, "A");
        combo.sendKeys(Keys.ENTER);

        Assert.assertEquals("A", $("div").id("message").getText());
    }

    @Test
    public void clientSideFiltering_lowerCaseContains() {
        box.openPopup();
        List<String> filteredItems = setFilterAndGetImmediateResults("item 20");
        Assert.assertEquals(
                "Expected one item to match the client-side filtering 'item 20'.",
                1, filteredItems.size());
        Assert.assertEquals("Unexpected item to match the filter.", "Item 20",
                filteredItems.get(0));

        filteredItems = setFilterAndGetImmediateResults("M 10");
        Assert.assertEquals(
                "Expected one item to match the client-side filtering 'M 10'.",
                1, filteredItems.size());
        Assert.assertEquals("Unexpected item to match the filter.", "Item 10",
                filteredItems.get(0));
    }

    @Test
    public void itemsMoreThanPageSize_serverSideFiltering() {
        clickButton("add-items");
        box.openPopup();
        assertClientSideFilter(false);
    }

    @Test
    public void loadItems_addItemsToCrossPageSize_switchToServerSideFiltering() {
        box.openPopup();
        clickButton("add-items");
        box.openPopup();
        assertRendered(box, "Item 8");
        assertClientSideFilter(false);
    }

    @Test
    public void removeItemsToCrossPageSize_switchToClientSideFiltering() {
        clickButton("add-items");
        box.openPopup();
        clickButton("remove-items");
        box.openPopup();
        assertClientSideFilter(true);
    }

    @Test
    public void useItemFilterWithLessThanPageSize_serverSideFiltering() {
        clickButton("item-filter");
        box.openPopup();

        List<String> items = setFilterAndGetImmediateResults("tem 3");
        Assert.assertEquals("Expected server-side filtering, so there "
                + "should be no filtered items until server has responded.", 0,
                items.size());

        items = setFilterAndGetImmediateResults("Item 2");
        Assert.assertEquals("Expected server-side filtering, so there "
                + "should be no filtered items until server has responded.", 0,
                items.size());

        waitUntil(driver -> getNonEmptyOverlayContents(box).size() == 11);

        getNonEmptyOverlayContents(box).forEach(item -> Assert.assertTrue(
                "Unexpected item found after filtering.",
                item.startsWith("Item 2")));
    }

    @Test
    public void biggerPageSize_clientSideFilteringWithMoreItems() {
        box = $(ComboBoxElement.class).id("page-size-60");

        clickButton("add-items");
        box.openPopup();
        assertClientSideFilter(true, "3", 15);

        clickButton("add-items");
        box.openPopup();
        assertClientSideFilter(false, "3", 17);
    }

    @Test
    public void changeFilterFromEmptyAndBackToEmptyWithinDebounceTimeout_itemsLoaded() {
        clickButton("add-items");
        box.openPopup();
        box.setFilter("0");
        box.setFilter("");
        waitUntil(driver -> getNonEmptyOverlayContents(box).size() > 0);
        assertRendered(box, "Item 0");
    }

    @Test
    public void setFilter_close_filterReset() {
        comboBoxWithFilteredItems.openPopup();

        comboBoxWithFilteredItems.setFilter("444");
        waitForItems(comboBoxWithFilteredItems, items -> items.size() == 1
                && "Item 444".equals(getItemLabel(items, 0)));

        comboBoxWithFilteredItems.closePopup();
        waitForItems(comboBoxWithFilteredItems, items -> items.size() == 500);

        comboBoxWithFilteredItems.openPopup();
        waitForItems(comboBoxWithFilteredItems,
                items -> items.size() == 500
                        && "Item 0".equals(getItemLabel(items, 0))
                        && "Item 49".equals(getItemLabel(items, 49)));
    }

    @Test
    public void configureFilterInDataProvider_setDataProvider_serverSideFiltering() {
        box = $(ComboBoxElement.class).id("filterable-data-provider");
        box.openPopup();
        assertRendered(box, "foo");
        List<String> filteredItems = setFilterAndGetImmediateResults("f");
        Assert.assertEquals("Expected server-side filtering, so there "
                + "should be no filtered items until server has responded.", 0,
                filteredItems.size());

        waitUntil(driver -> getNonEmptyOverlayContents(box).size() == 1);
        waitUntil(driver -> getOverlayContents(box).get(0).equals("filtered"));
        assertRendered(box, "filtered");
    }

    @Test
    public void configureEmptyFilterToReturnNoItems_useCaseWorks() {
        box = $(ComboBoxElement.class).id("empty-filter-returns-none");
        box.openPopup();

        assertItemsNotLoaded();

        box.setFilter("foo");
        waitUntil(driver -> getNonEmptyOverlayContents(box).size() == 1);
        assertRendered(box, "Item 0");

        box.setFilter("");
        assertItemsNotLoaded();
    }

    @Test
    public void unknownItemCountLazyLoadingFiltering_applyFilter_allPagesContainFilteredItems() {
        clickButton(SWITCH_TO_UNKNOWN_ITEM_COUNT_BUTTON_ID);
        verifyFilteredItems(comboBoxWithFilteredItems);
    }

    @Test
    public void inMemoryItemsFiltering_applyFilter_allPagesContainFilteredItems() {
        clickButton(SWITCH_TO_IN_MEMORY_ITEMS_BUTTON_ID);
        verifyFilteredItems(comboBoxWithFilteredItems);
    }

    @Test
    public void definedItemCountLazyLoadingFiltering_applyFilter_allPagesContainFilteredItems() {
        verifyFilteredItems(comboBoxWithFilteredItems);
    }

    private void verifyFilteredItems(ComboBoxElement comboBoxElement) {
        comboBoxElement.openPopup();
        comboBoxElement.setFilter("1");

        // Verify items on page 1
        waitForItems(comboBoxElement,
                items -> "Item 1".equals(getItemLabel(items, 0))
                        && "Item 10".equals(getItemLabel(items, 1))
                        && "Item 130".equals(getItemLabel(items, 49)));

        scrollToItem(comboBoxElement, 49);

        // Verify items on page 2
        waitForItems(comboBoxElement,
                items -> "Item 131".equals(getItemLabel(items, 50))
                        && "Item 180".equals(getItemLabel(items, 99)));

        scrollToItem(comboBoxElement, 99);

        // Verify items on page 3
        waitForItems(comboBoxElement,
                items -> "Item 181".equals(getItemLabel(items, 100))
                        && "Item 321".equals(getItemLabel(items, 149)));

        scrollToItem(comboBoxElement, 175);

        // Verify items on page 4
        waitForItems(comboBoxElement,
                items -> "Item 331".equals(getItemLabel(items, 150))
                        && "Item 491".equals(getItemLabel(items, 175)));

        int loaded = getLoadedItems(comboBoxElement).size();
        int pageSize = comboBoxElement.getPropertyInteger("pageSize");
        Assert.assertTrue(
                "Expected items to remain loaded after scrolling but was "
                        + loaded,
                loaded > 0);
        Assert.assertTrue("Loaded items should stay within ~2 pages ("
                + (pageSize * 2) + ") but was " + loaded,
                loaded <= pageSize * 2);
    }

    private void assertItemsNotLoaded() {
        try {
            waitUntil(driver -> {
                if (getLoadedItems(box).size() > 0) {
                    Assert.fail("Expected no items to be loaded when "
                            + "opening the ComboBox with empty filter.");
                }
                return false;
            }, 1);
        } catch (Exception e) {
            // Success
        }
    }

    private void assertClientSideFilter(boolean clientSide) {
        assertClientSideFilter(clientSide, "3", 13);
    }

    private void assertClientSideFilter(boolean clientSide, String filter,
            int expectedCount) {

        List<String> items = setFilterAndGetImmediateResults(filter);

        if (clientSide) {
            Assert.assertEquals("Unexpected amount of filtered items. "
                    + "Expected the items to be already filtered synchronously in client-side.",
                    expectedCount, items.size());
            items.forEach(item -> {
                Assert.assertTrue(
                        "Found an item which doesn't match the filter. "
                                + "Expected the items to be already filtered synchronously in client-side.",
                        item.contains(filter));
            });
        } else {
            Assert.assertEquals("Expected server-side filtering, so there "
                    + "should be no filtered items until server has responded.",
                    0, items.size());

            waitUntil(driver -> getNonEmptyOverlayContents(box).size() > 0);
            getNonEmptyOverlayContents(box).forEach(rendered -> {
                Assert.assertTrue(
                        "Item which doesn't match the filter was found after server-side filtering.",
                        rendered.contains(filter));
            });
        }
    }

    private List<String> setFilterAndGetImmediateResults(String filter) {
        /*
         * If combo box is doing client-side filtering, filteredItems is changed
         * synchronously after changing the filter.
         */
        String script = String.format("const box = arguments[0];" //
                + "box.filter = '%s';" //
                + "return box.filteredItems.map(item => item.label);", filter);
        return (List<String>) executeScript(script, box);
    }
}
