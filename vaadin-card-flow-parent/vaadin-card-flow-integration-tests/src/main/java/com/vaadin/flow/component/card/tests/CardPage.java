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
package com.vaadin.flow.component.card.tests;

import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;

@Route("vaadin-card")
public class CardPage extends Div {
    public static final String IMAGE_URL = "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7";

    public CardPage() {
        Card card = new Card();

        card.setTitle(new Span("Title"));
        card.setSubtitle("Subtitle");
        card.setMedia(new Image(IMAGE_URL, ""));
        card.setHeaderPrefix(new Span("Header prefix"));
        card.setHeaderSuffix(new Span("Header suffix"));
        card.add(new Span("Content text"),
                new NativeButton("Interactive Content"));
        card.addToFooter(new Div("Footer text"),
                new NativeButton("Interactive Footer Content"));

        card.getStyle().set("background-color", "lightblue");
        card.setMaxWidth("300px");
        card.setMaxHeight("500px");
        add(card);

        var setStringTitle = new NativeButton("Set string title",
                event -> card.setTitle("String title"));
        setStringTitle.setId("set-string-title");
        add(setStringTitle);

        var setTitleComponent = new NativeButton("Set title component",
                event -> card.setTitle(new Div("Title component")));
        setTitleComponent.setId("set-title-component");
        add(setTitleComponent);
    }
}
