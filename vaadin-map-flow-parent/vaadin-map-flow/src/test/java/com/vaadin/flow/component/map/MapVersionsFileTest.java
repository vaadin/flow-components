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

import com.vaadin.flow.internal.JacksonUtils;

import tools.jackson.databind.JsonNode;

class MapVersionsFileTest {

    private static final String VERSIONS_FILE = "META-INF/VAADIN/versions/vaadin-map-flow-versions.json";

    @Test
    void versionsFile_declaresCommercialReactComponentsAtWebComponentVersion()
            throws IOException {
        JsonNode versions;
        try (InputStream stream = getClass().getClassLoader()
                .getResourceAsStream(VERSIONS_FILE)) {
            Assertions.assertNotNull(stream, VERSIONS_FILE + " not found");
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
        // ol and proj4 are not bundled, they are installed as they are
        Assertions.assertEquals(List.of("@vaadin/map"), StreamSupport
                .stream(reactEntry.get("exclusions").spliterator(), false)
                .map(JsonNode::asString).toList());
        // ol and proj4 have versions of their own, so the React components
        // must take the version of @vaadin/map
        Assertions.assertEquals(versions.get("map").get("jsVersion").asString(),
                reactEntry.get("jsVersion").asString());
    }
}
