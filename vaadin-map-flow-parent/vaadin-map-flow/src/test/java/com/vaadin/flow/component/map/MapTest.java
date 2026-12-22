/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.map;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.map.configuration.Coordinate;
import com.vaadin.flow.component.map.configuration.layer.FeatureLayer;
import com.vaadin.flow.component.map.configuration.layer.Layer;
import com.vaadin.flow.component.map.configuration.layer.TileLayer;
import com.vaadin.flow.component.map.configuration.source.OSMSource;
import com.vaadin.flow.component.shared.HasThemeVariant;
import com.vaadin.flow.internal.JacksonUtils;

import tools.jackson.databind.JsonNode;

class MapTest {
    @Test
    void defaults() {
        Map map = new Map();

        Assertions.assertEquals(2, map.getConfiguration().getLayers().size());
        Layer backgroundLayer = map.getConfiguration().getLayers().get(0);
        Layer featureLayer = map.getConfiguration().getLayers().get(1);

        Assertions.assertTrue(backgroundLayer instanceof TileLayer);
        Assertions.assertTrue(
                ((TileLayer) backgroundLayer).getSource() instanceof OSMSource);
        Assertions.assertTrue(featureLayer instanceof FeatureLayer);

        Assertions.assertNotNull(map.getControls());

        Assertions.assertNotNull(map.getControls().getAttribution());
        Assertions.assertTrue(map.getControls().getAttribution().isVisible());

        Assertions.assertNotNull(map.getControls().getScale());
        Assertions.assertFalse(map.getControls().getScale().isVisible());

        Assertions.assertNotNull(map.getControls().getZoom());
        Assertions.assertTrue(map.getControls().getZoom().isVisible());
    }

    @Test
    void setBackgroundLayer_replacesDefaultLayer() {
        Map map = new Map();
        TileLayer newBackgroundLayer = new TileLayer();
        map.setBackgroundLayer(newBackgroundLayer);

        Assertions.assertEquals(2, map.getConfiguration().getLayers().size());
        Assertions.assertTrue(map.getConfiguration().getLayers()
                .contains(newBackgroundLayer));
    }

    @Test
    void setBackgroundLayer_prependsLayer() {
        Map map = new Map();
        TileLayer newBackgroundLayer = new TileLayer();
        map.setBackgroundLayer(newBackgroundLayer);

        Assertions.assertEquals(2, map.getConfiguration().getLayers().size());
        Assertions.assertEquals(0,
                map.getConfiguration().getLayers().indexOf(newBackgroundLayer));
    }

    @Test
    void setBackgroundLayer_doesNotAcceptNull() {
        Map map = new Map();

        Assertions.assertThrows(NullPointerException.class,
                () -> map.setBackgroundLayer(null));
    }

    @Test
    void getCenter_delegatesToInternalView() {
        Map map = new Map();
        map.getView().setCenter(new Coordinate(1, 2));

        Assertions.assertEquals(1, map.getCenter().getX(), 0);
        Assertions.assertEquals(2, map.getCenter().getY(), 0);
    }

    @Test
    void setCenter_delegatesToInternalView() {
        Map map = new Map();
        map.setCenter(new Coordinate(1, 2));

        Assertions.assertEquals(1, map.getView().getCenter().getX(), 0);
        Assertions.assertEquals(2, map.getView().getCenter().getY(), 0);
    }

    @Test
    void getZoom_delegatesToInternalView() {
        Map map = new Map();
        map.getView().setZoom(15);

        Assertions.assertEquals(15, map.getZoom(), 0);
    }

    @Test
    void setZoom_delegatesToInternalView() {
        Map map = new Map();
        map.setZoom(15);

        Assertions.assertEquals(15, map.getView().getZoom(), 0);
    }

    @Test
    void implementsHasThemeVariant() {
        Assertions
                .assertTrue(HasThemeVariant.class.isAssignableFrom(Map.class));
    }

    @Test
    void versionsFile_declaresCommercialReactComponentsAtWebComponentVersion()
            throws IOException {
        JsonNode versions;
        try (InputStream stream = getClass().getClassLoader()
                .getResourceAsStream(
                        "META-INF/VAADIN/versions/vaadin-map-flow-versions.json")) {
            Assertions.assertNotNull(stream, "versions file not found");
            versions = JacksonUtils.readTree(
                    new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }

        List<JsonNode> reactEntries = StreamSupport
                .stream(versions.spliterator(), false)
                .filter(entry -> "react".equals(entry.get("mode").asString()))
                .toList();
        Assertions.assertEquals(1, reactEntries.size());
        JsonNode reactEntry = reactEntries.get(0);
        Assertions.assertEquals("@vaadin/react-components-pro",
                reactEntry.get("npmName").asString());
        Assertions.assertEquals(List.of("@vaadin/map"), StreamSupport
                .stream(reactEntry.get("exclusions").spliterator(), false)
                .map(JsonNode::asString).toList());
        // The module also declares ol and proj4, which have versions of their
        // own, so the React components must take the version of @vaadin/map
        Assertions.assertEquals(versions.get("map").get("jsVersion").asString(),
                reactEntry.get("jsVersion").asString());
    }
}
