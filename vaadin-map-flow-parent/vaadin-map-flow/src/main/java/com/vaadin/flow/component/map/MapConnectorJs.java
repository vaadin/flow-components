/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.map;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The functions of the map connector module that {@link Map} calls, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. The
 * module is loaded with the views that use the map, so a call runs before the
 * calls that follow it, such as the calls on the map element that use the
 * connector.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-map/mapConnector.ts")
interface MapConnectorJs extends JsModuleInvokers {

    /**
     * Initializes the map connector, <code>$connector</code>, on the map
     * element, if the element exists on the client.
     *
     * @param map
     *            the map element
     */
    @JsExpression("if ($0) this.init($0)")
    void init(Element map);

    /**
     * Sets the user projection for all maps in the UI.
     *
     * @param projection
     *            the user projection to use for all public facing API
     */
    void setUserProjection(String projection);

    /**
     * Defines a custom coordinate projection for all maps in the UI.
     *
     * @param projectionName
     *            the name of the projection
     * @param wksDefinition
     *            the Well Known Text (WKS) definition of the projection
     */
    void defineProjection(String projectionName, String wksDefinition);
}
