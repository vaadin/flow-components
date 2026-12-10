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
package com.vaadin.flow.component.grid;

import java.io.Serializable;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;
import com.vaadin.flow.js.OptionalElement;

import tools.jackson.databind.node.ArrayNode;

/**
 * The functions of the grid connector module that {@link Grid} calls, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. Each call
 * is owned by the grid element, unless stated otherwise.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-grid/gridConnector.ts")
interface GridConnectorJs extends JsModuleInvokers {

    /**
     * Installs the grid connector, <code>$connector</code>, on the grid. Not
     * owned by the grid, so that it runs before the grid's other calls.
     *
     * @param grid
     *            the grid element
     */
    void initLazy(@OptionalElement Element grid);

    void reset(Element grid);

    void setSelectionMode(Element grid, String selectionMode);

    PendingJavaScriptResult setSorterDirections(Element grid,
            ArrayNode directions);

    void updateSize(Element grid, int size);

    void set(Element grid, int startIndex, ArrayNode items);

    void clear(Element grid, int startIndex, int length);

    void confirm(Element grid, int updateId);

    void updateFlatData(Element grid, ArrayNode items);

    void updateUniqueItemIdPath(Element grid, String path);

    void doSelection(Element grid, ArrayNode items, boolean userOriginated);

    void doDeselection(Element grid, ArrayNode items, boolean userOriginated);

    void setHeaderRenderer(Element grid, @OptionalElement Element column,
            Serializable content, boolean showSorter, String sorterPath);

    void setFooterRenderer(Element grid, @OptionalElement Element column,
            Serializable content);

    void scrollToItem(Element grid, String itemKey, ArrayNode indexes);
}
