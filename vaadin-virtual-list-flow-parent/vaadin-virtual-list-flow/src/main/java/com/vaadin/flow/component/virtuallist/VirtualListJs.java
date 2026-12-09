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
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * The JavaScript that {@link VirtualList} runs in the browser, for
 * {@link Element#executeJs(Class)}.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
interface VirtualListJs extends JsInvokers {

    /**
     * Initializes the virtual list connector on the virtual list element, if
     * the element exists. Called on the page rather than on the virtual list
     * element, with
     * {@link com.vaadin.flow.component.page.Page#executeJs(Class)}.
     *
     * @param virtualList
     *            the virtual list element
     */
    // Not held for the element, so that it is queued before the element's
    // own calls, which need what it sets up. It carries no component data.
    @JsExpression("if ($0) window.Vaadin.Flow.virtualListConnector.initLazy($0)")
    void initConnector(@OptionalElement Element virtualList);
}
