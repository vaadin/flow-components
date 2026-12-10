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
package com.vaadin.flow.component.contextmenu;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * The functions of the context menu target connector module, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. A call is
 * held while its target element is hidden or not attached.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-context-menu/contextMenuTargetConnector.ts")
interface ContextMenuTargetConnectorJs extends JsModuleInvokers {

    /**
     * Installs the target connector, <code>$contextMenuTargetConnector</code>,
     * on the target element, and sets the event that opens the context menu.
     *
     * @param target
     *            the target element
     * @param openOn
     *            the name of the event that opens the context menu
     * @return the pending result of the call
     */
    PendingJavaScriptResult init(Element target, String openOn);

    /**
     * Removes the target connector from the target element, if it has one.
     *
     * @param target
     *            the target element
     */
    void removeConnector(Element target);

    /**
     * Opens the context menu with the event that opened it on the target.
     *
     * @param target
     *            the target element
     * @param contextMenu
     *            the context menu element
     */
    void openMenu(Element target, @OptionalElement Element contextMenu);
}
