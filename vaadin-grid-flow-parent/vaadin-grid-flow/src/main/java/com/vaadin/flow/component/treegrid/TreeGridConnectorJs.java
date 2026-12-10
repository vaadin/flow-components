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
package com.vaadin.flow.component.treegrid;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;
import com.vaadin.flow.js.OptionalElement;

import tools.jackson.databind.node.ArrayNode;

/**
 * The functions of the tree grid connector module that {@link TreeGrid} calls,
 * for {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. Each
 * call is owned by the tree grid element, unless stated otherwise.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-grid/treeGridConnector.ts")
interface TreeGridConnectorJs extends JsModuleInvokers {

    /**
     * Installs the tree grid connector on the tree grid. Not owned by the tree
     * grid, so that it runs before the tree grid's other calls.
     *
     * @param treeGrid
     *            the tree grid element
     */
    void initLazy(@OptionalElement Element treeGrid);

    void reset(Element treeGrid);

    void scrollToItem(Element treeGrid, String itemKey, ArrayNode indexPath);
}
