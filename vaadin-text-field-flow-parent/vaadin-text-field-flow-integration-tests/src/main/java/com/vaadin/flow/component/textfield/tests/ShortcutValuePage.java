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

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.Route;

/**
 * View for testing that a keyboard shortcut sees the value of a focused text
 * field. The value change mode is given as the query string.
 */
@Route("vaadin-text-field/shortcut-value")
public class ShortcutValuePage extends Div implements AfterNavigationObserver {

    private final TextField textField = new TextField();

    public ShortcutValuePage() {
        Span value = new Span();
        value.setId("value");

        NativeButton button = new NativeButton("Show value",
                event -> value.setText(textField.getValue()));
        button.addClickShortcut(Key.KEY_S, KeyModifier.CONTROL,
                KeyModifier.ALT);

        add(textField, button, value);
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        String mode = event.getLocation().getQueryParameters().getQueryString();
        if (!mode.isBlank()) {
            textField.setValueChangeMode(ValueChangeMode.valueOf(mode));
        }
    }
}
