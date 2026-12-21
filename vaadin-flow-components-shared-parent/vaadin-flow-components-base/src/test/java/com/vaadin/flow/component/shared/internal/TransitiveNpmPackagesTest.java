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
package com.vaadin.flow.component.shared.internal;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.internal.JacksonUtils;

import tools.jackson.databind.JsonNode;

class TransitiveNpmPackagesTest {

    private static final String VERSIONS_FILE = "META-INF/VAADIN/versions/vaadin-flow-components-base-versions.json";

    @Test
    void versionsFile_declaresOnlyFreeReactComponentsWithBundledPackages()
            throws IOException {
        List<JsonNode> reactEntries = StreamSupport
                .stream(readVersionsFile().spliterator(), false)
                .filter(entry -> "react".equals(entry.get("mode").asString()))
                .toList();

        Assertions.assertEquals(1, reactEntries.size());
        JsonNode reactEntry = reactEntries.get(0);
        Assertions.assertEquals("@vaadin/react-components",
                reactEntry.get("npmName").asString());
        Assertions
                .assertEquals(
                        List.of("@vaadin/a11y-base", "@vaadin/component-base",
                                "@vaadin/field-base", "@vaadin/input-container",
                                "@vaadin/lit-renderer", "@vaadin/overlay",
                                "@vaadin/tooltip"),
                        StreamSupport
                                .stream(reactEntry.get("exclusions")
                                        .spliterator(), false)
                                .map(JsonNode::asString).toList());
    }

    private JsonNode readVersionsFile() throws IOException {
        try (InputStream stream = getClass().getClassLoader()
                .getResourceAsStream(VERSIONS_FILE)) {
            Assertions.assertNotNull(stream, VERSIONS_FILE + " not found");
            return JacksonUtils.readTree(
                    new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
    }
}
