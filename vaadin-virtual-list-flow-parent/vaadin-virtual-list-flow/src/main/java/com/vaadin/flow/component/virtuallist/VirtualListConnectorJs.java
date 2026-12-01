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
package com.vaadin.flow.component.virtuallist;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The functions of the virtual list connector module that {@link VirtualList}
 * calls, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. The
 * module is loaded with the views that use the component, so a call runs before
 * the calls on the virtual list element that follow it and use the connector.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-virtual-list/virtualListConnector.ts")
interface VirtualListConnectorJs extends JsModuleInvokers {

    /**
     * Installs the virtual list connector, <code>$connector</code>, on the
     * virtual list element, if the element exists on the client.
     *
     * @param virtualList
     *            the virtual list element
     */
    @JsExpression("if ($0) this.initLazy($0)")
    void initLazy(Element virtualList);
}
