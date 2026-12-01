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
package com.vaadin.flow.data.renderer;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * The JavaScript that {@link ComponentRenderer} runs in the browser, for
 * {@link com.vaadin.flow.dom.Element#executeJs(Class)}. The functions that set
 * and remove a renderer are in {@link LitRendererConnectorJs}.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
interface LitRendererJs extends JsInvokers {

    /**
     * Patches the virtual container of a {@link ComponentRenderer}. Called on
     * the container.
     */
    @JsExpression("Vaadin.FlowComponentHost.patchVirtualContainer(this);")
    void patchVirtualContainer();
}
