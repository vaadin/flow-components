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
package com.vaadin.flow.component.grid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.renderer.CompiledLitTemplate;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.tests.MockUIExtension;

class GridItemDetailsDataTest {

    @RegisterExtension
    private MockUIExtension ui = new MockUIExtension();

    private Grid<String> grid;
    private List<String> detailsItems = new ArrayList<>();

    @JsDefinition
    interface DetailsTemplates extends JsSnippets {

        @JsExpression("return html`${item.details}`;")
        CompiledLitTemplate details();
    }

    @BeforeEach
    void setup() {
        grid = new Grid<>();
        grid.setItems("Item 0", "Item 1", "Item 2");
        grid.addColumn(item -> item);
    }

    @Test
    void litRenderer_detailsDataGeneratedOnlyForVisibleDetails() {
        grid.setItemDetailsRenderer(LitRenderer
                .<String> of(JsSnippets.of(DetailsTemplates.class).details())
                .withProperty("details", item -> {
                    detailsItems.add(item);
                    return "Details of " + item;
                }));

        assertDetailsDataGeneratedOnlyForVisibleDetails();
    }

    @Test
    void componentRenderer_detailsDataGeneratedOnlyForVisibleDetails() {
        grid.setItemDetailsRenderer(new ComponentRenderer<>(item -> {
            detailsItems.add(item);
            return new Span("Details of " + item);
        }));

        assertDetailsDataGeneratedOnlyForVisibleDetails();
    }

    @Test
    void replaceRenderer_detailsDataGeneratedForVisibleDetails() {
        grid.setItemDetailsRenderer(new ComponentRenderer<>(
                item -> new Span("Details of " + item)));
        ui.add(grid);
        grid.setDetailsVisible("Item 1", true);
        ui.fakeClientCommunication();

        grid.setItemDetailsRenderer(new ComponentRenderer<>(item -> {
            detailsItems.add(item);
            return new Span("New details of " + item);
        }));
        ui.fakeClientCommunication();

        Assertions.assertEquals(List.of("Item 1"), detailsItems);
    }

    @Test
    void replaceRenderer_itemRemoved_detailsDataNotGeneratedForRemovedItem() {
        grid.setItemDetailsRenderer(new ComponentRenderer<>(
                item -> new Span("Details of " + item)));
        ui.add(grid);
        grid.setDetailsVisible("Item 1", true);
        ui.fakeClientCommunication();

        grid.setItems("Item 0", "Item 2");
        ui.fakeClientCommunication();

        grid.setItemDetailsRenderer(new ComponentRenderer<>(item -> {
            detailsItems.add(item);
            return new Span("New details of " + item);
        }));
        ui.fakeClientCommunication();

        Assertions.assertEquals(List.of(), detailsItems);
    }

    @Test
    void removeRenderer_detailsOpenedClearedForVisibleDetails() {
        grid.setItemDetailsRenderer(new ComponentRenderer<>(
                item -> new Span("Details of " + item)));
        ui.add(grid);
        grid.setDetailsVisible("Item 1", true);
        ui.fakeClientCommunication();

        var detailsOpened = new HashMap<String, Boolean>();
        // Runs after the details generator, so it sees the data sent to the
        // client
        grid.addDataGenerator((item, json) -> detailsOpened.put(item,
                json.has("detailsOpened")));
        grid.setItemDetailsRenderer(null);
        ui.fakeClientCommunication();

        Assertions.assertEquals(Map.of("Item 1", false), detailsOpened);
    }

    private void assertDetailsDataGeneratedOnlyForVisibleDetails() {
        ui.add(grid);
        ui.fakeClientCommunication();
        Assertions.assertEquals(List.of(), detailsItems);

        grid.setDetailsVisible("Item 0", true);
        ui.fakeClientCommunication();
        Assertions.assertEquals(List.of("Item 0"), detailsItems);
    }
}
