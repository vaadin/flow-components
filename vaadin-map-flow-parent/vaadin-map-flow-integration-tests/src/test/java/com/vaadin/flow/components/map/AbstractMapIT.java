/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.components.map;

import com.vaadin.tests.AbstractComponentIT;

/**
 * Base class for the map integration tests.
 * <p>
 * The map loads its background tiles from OpenStreetMap by default, and some
 * views use sources with other remote URLs. The strict Content Security Policy
 * of the test application blocks images from other origins, so these
 * {@code img-src} violations are expected. The tests check the map state, not
 * the images.
 */
public abstract class AbstractMapIT extends AbstractComponentIT {

    @Override
    protected boolean isExpectedCspViolation(CspViolation violation) {
        return "img-src".equals(violation.directive())
                && violation.blockedUri() != null
                && violation.blockedUri().startsWith("https://");
    }
}
