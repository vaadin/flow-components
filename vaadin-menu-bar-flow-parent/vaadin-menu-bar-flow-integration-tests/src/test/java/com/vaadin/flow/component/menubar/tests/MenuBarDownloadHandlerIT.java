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
package com.vaadin.flow.component.menubar.tests;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.vaadin.flow.component.menubar.testbench.MenuBarButtonElement;
import com.vaadin.flow.component.menubar.testbench.MenuBarElement;
import com.vaadin.flow.testutil.TestPath;
import com.vaadin.testbench.TestBenchElement;
import com.vaadin.tests.AbstractComponentIT;

@TestPath("vaadin-menu-bar/download-handler")
public class MenuBarDownloadHandlerIT extends AbstractComponentIT {

    private MenuBarElement menuBar;

    @Before
    public void init() {
        open();
        menuBar = $(MenuBarElement.class).first();
        // Replace the client-side download helper and window.open with shims
        // that only record how the click delivers the file, so no save dialog
        // or new tab opens
        executeScript("""
                window.__delivery = null;
                window.Vaadin.Flow.download.start = url => {
                  window.__delivery = { via: 'save', url };
                };
                window.open = url => {
                  window.__delivery = { via: 'new-tab', url };
                  return {};
                };
                """);
    }

    @Test
    public void clickRootItem_downloadsFileFromHandler() {
        Assert.assertEquals(
                "save|200|attachment|"
                        + MenuBarDownloadHandlerPage.DOWNLOAD_BODY,
                clickAndDownload(menuBar.getButtons().get(0)));
    }

    @Test
    public void clickRootItemDisabledOnClick_downloadsFileWhileDisabled() {
        MenuBarButtonElement button = menuBar.getButtons().get(1);

        Assert.assertEquals(
                "save|200|attachment|"
                        + MenuBarDownloadHandlerPage.DOWNLOAD_BODY,
                clickAndDownload(button));
        Assert.assertFalse(button.isEnabled());
    }

    @Test
    public void clickSubMenuItem_downloadsFileFromHandler() {
        TestBenchElement subItem = menuBar.getButtons().get(2).openSubMenu()
                .getMenuItems().get(0);

        Assert.assertEquals(
                "save|200|attachment|"
                        + MenuBarDownloadHandlerPage.DOWNLOAD_BODY,
                clickAndDownload(subItem));
    }

    @Test
    public void clickNewTabRootItem_opensInlineFileInNewTab() {
        Assert.assertEquals(
                "new-tab|200|inline|"
                        + MenuBarDownloadHandlerPage.DOWNLOAD_BODY,
                clickAndDownload(menuBar.getButtons().get(3)));
    }

    /**
     * Clicks the element and fetches the URL that the click delivers the file
     * from. Returns how the file is delivered ({@code save} or
     * {@code new-tab}), the response status, the {@code Content-Disposition}
     * type and the body, separated by {@code |}.
     */
    private String clickAndDownload(TestBenchElement element) {
        element.click();
        Assert.assertNotNull("Click did not deliver the file",
                executeScript("return window.__delivery;"));

        executeScript(
                """
                        window.__download = null;
                        const delivery = window.__delivery;
                        fetch(delivery.url).then(r => r.text().then(t => {
                          const disposition = r.headers.get('Content-Disposition') ?? '';
                          window.__download = delivery.via + '|' + r.status + '|'
                              + disposition.split(';')[0] + '|' + t;
                        }));
                        """);
        return (String) waitUntil(
                driver -> executeScript("return window.__download;"));
    }
}
