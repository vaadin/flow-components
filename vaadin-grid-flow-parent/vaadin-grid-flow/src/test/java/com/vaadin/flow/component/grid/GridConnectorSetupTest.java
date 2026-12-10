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

import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.internal.PendingJavaScriptInvocation;
import com.vaadin.flow.component.internal.UIInternals.JavaScriptInvocation;
import com.vaadin.flow.js.JsCall;
import com.vaadin.tests.MockUIExtension;

class GridConnectorSetupTest {
    @RegisterExtension
    MockUIExtension ui = new MockUIExtension();

    @Test
    void attach_connectorSetUpBeforeTheGridCallsMadeEarlier() {
        Grid<String> grid = new Grid<>();
        Grid.callConnector(grid.getElement(), connector -> connector
                .setSelectionMode(grid.getElement(), "MULTI"));
        ui.add(grid);

        List<String> calls = dumpGridJsCalls();
        Assertions.assertEquals("initLazy", calls.get(0), calls.toString());
        Assertions.assertTrue(calls.contains("setSelectionMode"),
                calls.toString());
    }

    @Test
    void hiddenGrid_connectorSetUpBeforeTheGridCalls() {
        Grid<String> grid = new Grid<>();
        grid.setVisible(false);
        // Scheduled before attach, and needs the connector
        Grid.callConnector(grid.getElement(), connector -> connector
                .setSelectionMode(grid.getElement(), "MULTI"));
        ui.add(grid);

        Assertions.assertEquals(List.of("initLazy"), dumpGridJsCalls(),
                "the setup call should be sent while the grid is hidden, and the grid's own calls held");

        grid.setVisible(true);
        Assertions.assertTrue(dumpGridJsCalls().contains("setSelectionMode"),
                "the grid's calls should be sent once it is shown");
    }

    private List<String> dumpGridJsCalls() {
        return ui.dumpPendingJavaScriptInvocations().stream()
                .map(PendingJavaScriptInvocation::getInvocation)
                .map(JavaScriptInvocation::getJsCall).filter(Objects::nonNull)
                .filter(call -> call.definitionType() == GridConnectorJs.class)
                .map(JsCall::methodName).toList();
    }
}
