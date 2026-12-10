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

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * The functions of the context menu connector module, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. A call is
 * held while the element it takes is hidden or not attached.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-context-menu/contextMenuConnector.ts")
interface ContextMenuConnectorJs extends JsModuleInvokers {

    /**
     * Installs the context menu connector, <code>$connector</code>, on the
     * context menu element. Not held while the menu is hidden, so that it runs
     * before the other calls for the menu.
     *
     * @param contextMenu
     *            the context menu element
     */
    void initLazy(@OptionalElement Element contextMenu);

    /**
     * Generates the items of the context menu from the children of the given
     * container node.
     *
     * @param contextMenu
     *            the context menu element
     * @param appId
     *            the id of the application
     * @param nodeId
     *            the id of the node that contains the item elements
     */
    void generateItems(Element contextMenu, String appId, int nodeId);

    /**
     * Shows or hides the checkmark of an item in a menu that stays open after a
     * click.
     *
     * @param item
     *            the menu item element
     * @param checked
     *            whether the item is checked
     */
    void setChecked(Element item, boolean checked);
}
