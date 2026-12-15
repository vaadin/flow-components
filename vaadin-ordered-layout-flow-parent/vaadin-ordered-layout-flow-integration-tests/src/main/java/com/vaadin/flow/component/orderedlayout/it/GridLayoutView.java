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
package com.vaadin.flow.component.orderedlayout.it;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.GridLayout;
import com.vaadin.flow.router.Route;

/**
 * View for the {@link GridLayout}.
 */
@Route("vaadin-ordered-layout/grid-layout")
public class GridLayoutView extends Div {

    public GridLayoutView() {
        GridLayout layout = new GridLayout();
        layout.setId("grid-layout");
        layout.setColumns(4);
        layout.setMinimumColumnWidth("200px");
        layout.setMinimumRowHeight("80px");
        layout.setDenseLayout(true);

        Div header = createItem("Header (full row)");
        layout.add(header);
        layout.setColspanFull(header);

        Div tall = createItem("Tall (2 rows)");
        layout.add(tall);
        layout.setRowspan(tall, 2);

        for (int i = 1; i <= 5; i++) {
            layout.add(createItem("Item " + i));
        }

        Div centered = createItem("Centered");
        layout.add(centered);
        layout.setVerticalComponentAlignment(Alignment.CENTER, centered);
        layout.setHorizontalComponentAlignment(Alignment.CENTER, centered);

        add(layout);
    }

    private Div createItem(String text) {
        Div item = new Div(text);
        item.getStyle().set("border", "1px solid gray").set("padding", "8px");
        return item;
    }
}
