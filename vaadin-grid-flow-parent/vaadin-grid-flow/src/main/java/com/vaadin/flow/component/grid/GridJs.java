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

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * The JavaScript that {@link Grid} and its columns run in the browser, for
 * {@link Element#executeJs(Class)}. Unless stated otherwise, the methods are
 * called on the grid element. The calls to the grid connector are in
 * {@link GridConnectorJs}.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
interface GridJs extends JsInvokers {

    /**
     * Sets the internal id of a column on its client-side element, looked up by
     * its node id.
     *
     * @param appId
     *            the id of the application the column belongs to
     * @param nodeId
     *            the node id of the column element
     * @param columnId
     *            the internal id of the column
     */
    @JsExpression("Vaadin.Flow.clients[$0].getByNodeId($1)._flowId = $2")
    void setColumnFlowId(String appId, int nodeId, String columnId);

    /**
     * Scrolls to the last row of the grid.
     */
    @JsExpression("this.scrollToIndex(this._flatSize)")
    void scrollToEnd();

    /**
     * Assigns a tooltip text generator that returns the column-specific or the
     * row-specific tooltip text of an item. Called on the tooltip element of
     * the grid.
     */
    @JsExpression("""
            this.generator = ({ item, column }) => {
                const { gridtooltips } = item ?? {};
                if (gridtooltips) {
                    return (column ? gridtooltips[column._flowId] : null) ?? gridtooltips.row;
                }
            }
            """)
    void initTooltipGenerator();
}
