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
package com.vaadin.flow.component.textfield.tests;

import org.junit.Assert;
import org.junit.Test;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;

import com.vaadin.flow.component.textfield.testbench.TextFieldElement;
import com.vaadin.flow.testutil.TestPath;
import com.vaadin.testbench.TestBenchElement;
import com.vaadin.tests.AbstractComponentIT;

@TestPath("vaadin-text-field/shortcut-value")
public class ShortcutValueIT extends AbstractComponentIT {

    @Test
    public void typeAndPressShortcut_shortcutSeesTypedValue() {
        open();
        TextFieldElement textField = $(TextFieldElement.class).waitForSingle();
        textField.focus();
        SendKeysHelper.sendKeys(getDriver(), "typed");

        SendKeysHelper.sendKeys(getDriver(), Keys.CONTROL, Keys.ALT, "s");

        TestBenchElement value = $(TestBenchElement.class).id("value");
        try {
            waitUntil(driver -> "typed".equals(value.getText()));
        } catch (TimeoutException e) {
            Assert.assertEquals("The shortcut should see the typed value",
                    "typed", value.getText());
        }
        Assert.assertTrue("The text field should keep the focus",
                textField.hasAttribute("focused"));
    }
}
