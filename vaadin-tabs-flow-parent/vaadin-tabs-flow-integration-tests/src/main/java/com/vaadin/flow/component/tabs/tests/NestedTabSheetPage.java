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
package com.vaadin.flow.component.tabs.tests;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.router.Route;

@Route("vaadin-tabs/nested-tabsheet")
public class NestedTabSheetPage extends Div {

    public NestedTabSheetPage() {
        var innerTabSheet = new TabSheet();
        innerTabSheet.add("Inner tab", new Span("Inner tab content"));

        var outerTabSheet = new TabSheet();
        outerTabSheet.setId("outer-tabsheet");
        outerTabSheet.add("Outer tab one", innerTabSheet);
        outerTabSheet.add("Outer tab two", new Span("Outer tab two content"));
        add(outerTabSheet);
    }
}
