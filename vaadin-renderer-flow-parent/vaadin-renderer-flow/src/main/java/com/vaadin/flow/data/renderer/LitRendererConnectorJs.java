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

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.internal.nodefeature.ReturnChannelRegistration;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsModuleInvokers;

import tools.jackson.databind.node.ArrayNode;

/**
 * The functions of the Lit renderer module that {@link LitRenderer} calls, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. The
 * module is loaded with the views that use the renderer, so a renderer is set
 * before the calls on the element that follow it. Each method skips the call if
 * the element that owns the renderer does not exist on the client.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./lit-renderer.ts")
interface LitRendererConnectorJs extends JsModuleInvokers {

    /**
     * Sets a renderer that compiles the template from a string.
     *
     * @param container
     *            the element that owns the renderer
     * @param rendererName
     *            the name of the renderer property of the element, for example
     *            {@code renderer}
     * @param templateExpression
     *            the content of the Lit template literal
     * @param returnChannel
     *            the channel through which the template calls the functions of
     *            the renderer on the server
     * @param clientCallables
     *            the names of the functions of the renderer
     * @param propertyNamespace
     *            the prefix of the item properties of the renderer, which also
     *            identifies the renderer
     * @param appId
     *            the id of the application
     */
    @JsExpression("if ($0) this.setLitRenderer($0, $1, $2, $3, $4, $5, $6)")
    void setLitRenderer(Element container, String rendererName,
            String templateExpression, ReturnChannelRegistration returnChannel,
            ArrayNode clientCallables, String propertyNamespace, String appId);

    /**
     * Sets a renderer that runs a template declared in the bundle.
     *
     * @param container
     *            the element that owns the renderer
     * @param rendererName
     *            the name of the renderer property of the element, for example
     *            {@code renderer}
     * @param template
     *            the declared template
     * @param returnChannel
     *            the channel through which the template calls the functions of
     *            the renderer on the server
     * @param clientCallables
     *            the names of the functions of the renderer
     * @param propertyNamespace
     *            the prefix of the item properties of the renderer, which also
     *            identifies the renderer
     * @param appId
     *            the id of the application
     */
    @JsExpression("if ($0) this.setCompiledLitRenderer($0, $1, $2, $3, $4, $5, $6)")
    void setCompiledLitRenderer(Element container, String rendererName,
            CompiledLitTemplate template,
            ReturnChannelRegistration returnChannel, ArrayNode clientCallables,
            String propertyNamespace, String appId);

    /**
     * Removes the renderer, unless another renderer replaced it.
     *
     * @param container
     *            the element that owns the renderer
     * @param rendererName
     *            the name of the renderer property of the element
     * @param propertyNamespace
     *            the prefix of the item properties of the renderer, which
     *            identifies the renderer to remove
     */
    @JsExpression("if ($0) this.unsetLitRenderer($0, $1, $2)")
    void unsetLitRenderer(Element container, String rendererName,
            String propertyNamespace);
}
