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
import com.vaadin.flow.js.JsModuleInvokers;
import com.vaadin.flow.js.OptionalElement;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The functions of the map connector module, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. A call
 * that takes a map element is held while that element is hidden or not
 * attached.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-map/mapConnector.ts")
interface MapConnectorJs extends JsModuleInvokers {

    /**
     * Installs the map connector, <code>$connector</code>, on the map element.
     * Not held while the map is hidden, so that it runs before the other calls
     * for the map.
     *
     * @param map
     *            the map element
     */
    void init(@OptionalElement Element map);

    /**
     * Synchronizes changed configuration objects into the OpenLayers instances
     * of the map.
     *
     * @param map
     *            the map element
     * @param changes
     *            the changed configuration objects
     */
    void synchronize(Element map, JsonNode changes);

    /**
     * Adjusts the view of the map to fit the given features.
     *
     * @param map
     *            the map element
     * @param featureIds
     *            the ids of the features to fit
     * @param options
     *            the padding and duration options
     */
    void zoomToFit(Element map, ArrayNode featureIds, ObjectNode options);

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
