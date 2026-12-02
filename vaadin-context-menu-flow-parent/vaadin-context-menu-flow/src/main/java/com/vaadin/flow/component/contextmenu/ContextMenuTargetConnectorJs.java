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
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The functions of the context menu target connector module that
 * {@link ContextMenuBase} calls, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. Both
 * methods run on the page, so that removing the connector from a target and
 * installing it again in the same round trip run in that order.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-context-menu/contextMenuTargetConnector.ts")
interface ContextMenuTargetConnectorJs extends JsModuleInvokers {

    /**
     * Installs the target connector, <code>$contextMenuTargetConnector</code>,
     * on the target element, if the element exists on the client, and sets the
     * event that opens the context menu.
     *
     * @param target
     *            the element of the target
     * @param openOn
     *            the name of the event that opens the context menu
     * @return the pending result of the call
     */
    @JsExpression("""
            if ($0) {
                this.init($0);
                $0.$contextMenuTargetConnector.updateOpenOn($1);
            }""")
    PendingJavaScriptResult init(Element target, String openOn);

    /**
     * Removes the target connector from the target element, if it is installed.
     *
     * @param target
     *            the element of the target
     */
    @JsExpression("$0?.$contextMenuTargetConnector?.removeConnector()")
    void removeConnector(Element target);
}
