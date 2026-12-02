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
package com.vaadin.flow.component.popover;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The functions of the popover configuration module that {@link Popover} calls,
 * for {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. Each
 * method sets a default for all popovers in the UI.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-popover/popover.ts")
interface PopoverConfigurationJs extends JsModuleInvokers {

    /**
     * Sets the default hide delay of all popovers.
     *
     * @param hideDelay
     *            the default hide delay
     */
    void setDefaultHideDelay(int hideDelay);

    /**
     * Sets the default focus delay of all popovers.
     *
     * @param focusDelay
     *            the default focus delay
     */
    void setDefaultFocusDelay(int focusDelay);

    /**
     * Sets the default hover delay of all popovers.
     *
     * @param hoverDelay
     *            the default hover delay
     */
    void setDefaultHoverDelay(int hoverDelay);
}
