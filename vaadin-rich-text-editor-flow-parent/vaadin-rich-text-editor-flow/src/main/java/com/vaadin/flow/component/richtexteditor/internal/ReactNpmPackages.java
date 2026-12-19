/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.richtexteditor.internal;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Declares the npm package of the React components that brings the web
 * component of this module, so that a React application that uses the module
 * installs it.
 * <p>
 * The versions file of this module declares the package for the React mode, at
 * the version of the web component, which the React components are released
 * with. A React application installs the web component through it, so the web
 * component is left out of its {@code package.json} while its version stays
 * locked.
 * <p>
 * Every module whose web component the package brings declares it the same way,
 * listing only its own web component. An application that uses none of those
 * modules does not get the package at all.
 * <p>
 * The class carries no state and is never instantiated. It is still
 * {@link Serializable}, as every class the components ship is expected to be.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
final class ReactNpmPackages implements Serializable {

    /**
     * The npm package of the React components, mapped to the web component of
     * this module that it brings.
     */
    static final Map<String, List<String>> REACT_COMPONENTS = Map.of(
            "@vaadin/react-components-pro",
            List.of("@vaadin/rich-text-editor"));

    private ReactNpmPackages() {
    }
}
