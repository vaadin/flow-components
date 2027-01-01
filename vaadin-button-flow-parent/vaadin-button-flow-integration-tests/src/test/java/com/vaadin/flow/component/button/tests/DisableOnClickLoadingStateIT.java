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
package com.vaadin.flow.component.button.tests;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.vaadin.flow.component.button.testbench.ButtonElement;
import com.vaadin.flow.testutil.TestPath;
import com.vaadin.tests.AbstractComponentIT;

@TestPath("vaadin-button/disable-on-click-loading-state")
public class DisableOnClickLoadingStateIT extends AbstractComponentIT {

    private ButtonElement button;

    @Before
    public void init() {
        open();
        button = $(ButtonElement.class).single();
    }

    @Test
    public void click_showsLoadingStateUntilEnabled() {
        Assert.assertNull(button.getPropertyString("loadingIndicator"));

        button.click();
        Assert.assertFalse(button.isEnabled());
        Assert.assertEquals("Saving",
                button.getPropertyString("loadingIndicator"));

        clickNativeButton("enable");
        Assert.assertTrue(button.isEnabled());
        Assert.assertNull(button.getPropertyString("loadingIndicator"));
    }

    @Test
    public void untilResponseWithSpinner_click_showsSpinnerUntilResponse() {
        clickNativeButton("until-response-with-spinner");

        getCommandExecutor().disableWaitForVaadin();
        button.click();
        Assert.assertFalse(button.isEnabled());
        Assert.assertEquals("", button.getPropertyString("loadingIndicator"));

        waitUntil(driver -> button.isEnabled(), 5);
        getCommandExecutor().enableWaitForVaadin();
        Assert.assertNull(button.getPropertyString("loadingIndicator"));
    }

    @Test
    public void withoutLoadingState_click_noLoadingState() {
        clickNativeButton("without-loading-state");

        button.click();
        Assert.assertFalse(button.isEnabled());
        Assert.assertNull(button.getPropertyString("loadingIndicator"));
    }

    @Test
    public void click_detachAndAttach_showsLoadingStateUntilEnabled() {
        button.click();

        clickNativeButton("detach");
        clickNativeButton("attach");
        button = $(ButtonElement.class).single();
        Assert.assertFalse(button.isEnabled());
        Assert.assertEquals("Saving",
                button.getPropertyString("loadingIndicator"));

        clickNativeButton("enable");
        Assert.assertTrue(button.isEnabled());
        Assert.assertNull(button.getPropertyString("loadingIndicator"));
    }

    private void clickNativeButton(String id) {
        $("button").id(id).click();
    }
}
