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
package com.vaadin.flow.component.orderedlayout.tests;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.signals.BindingActiveException;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.tests.AbstractSignalsTest;

class HorizontalLayoutSignalTest extends AbstractSignalsTest {

    private HorizontalLayout layoutWithBoundChildren() {
        var layout = new HorizontalLayout();
        var item = new ValueSignal<>("Item 1");
        layout.bindChildren(new ValueSignal<>(List.of(item)), Span::new);
        ui.add(layout);
        return layout;
    }

    @Test
    void childrenBindingActive_addThrows() {
        var layout = layoutWithBoundChildren();
        var component = new Span("Added");

        Assertions.assertThrows(BindingActiveException.class,
                () -> layout.add(component));

        Assertions.assertEquals(1, layout.getChildren().count());
        Assertions.assertFalse(component.isAttached());
    }

    @Test
    void childrenBindingActive_addToStartThrows() {
        var layout = layoutWithBoundChildren();
        var component = new Span("Added");

        Assertions.assertThrows(BindingActiveException.class,
                () -> layout.addToStart(component));

        Assertions.assertEquals(1, layout.getChildren().count());
        Assertions.assertFalse(component.isAttached());
    }

    @Test
    void childrenBindingActive_addToMiddleThrows() {
        var layout = layoutWithBoundChildren();
        var component = new Span("Added");

        Assertions.assertThrows(BindingActiveException.class,
                () -> layout.addToMiddle(component));

        Assertions.assertEquals(1, layout.getChildren().count());
        Assertions.assertFalse(component.isAttached());
    }

    @Test
    void childrenBindingActive_addToEndThrows() {
        var layout = layoutWithBoundChildren();
        var component = new Span("Added");

        Assertions.assertThrows(BindingActiveException.class,
                () -> layout.addToEnd(component));

        Assertions.assertEquals(1, layout.getChildren().count());
        Assertions.assertFalse(component.isAttached());
    }
}
