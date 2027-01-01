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
package com.vaadin.flow.component.shared;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.dom.Element;

/**
 * Tests for the {@link SlotUtils}.
 */
class SlotUtilsTest {

    @Tag("div")
    private static class TestComponent extends Component
            implements HasComponents {
    }

    private static final String TEST_SLOT = "testSlot";
    private static final String OTHER_SLOT = "otherSlot";

    private TestComponent parent;

    @BeforeEach
    void setup() {
        parent = new TestComponent();
    }

    @Test
    void addToSlot_componentIsAdded() {
        SlotUtils.addToSlot(parent, TEST_SLOT, new TestComponent());

        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());
    }

    @Test
    void addToSlot_elementIsAdded() {
        SlotUtils.addToSlot(parent, TEST_SLOT, new Element("div"));

        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());
    }

    @Test
    void setSlot_componentIsAdded() {
        SlotUtils.setSlot(parent, TEST_SLOT, new TestComponent());

        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());
    }

    @Test
    void setSlot_elementIsAdded() {
        SlotUtils.setSlot(parent, TEST_SLOT, new Element("div"));

        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());
    }

    @Test
    void addToSlot_oldComponentIsNotRemoved() {
        SlotUtils.addToSlot(parent, TEST_SLOT, new TestComponent());

        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());

        SlotUtils.addToSlot(parent, TEST_SLOT, new TestComponent());

        Assertions.assertEquals(2,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());
    }

    @Test
    void setSlot_oldComponentIsRemoved() {
        SlotUtils.setSlot(parent, TEST_SLOT, new TestComponent());

        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());

        SlotUtils.setSlot(parent, TEST_SLOT, new TestComponent());

        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());
    }

    @Test
    void clearSlot_onlyMatchingSlotChildIsRemoved() {
        SlotUtils.addToSlot(parent, TEST_SLOT, new TestComponent());
        SlotUtils.addToSlot(parent, OTHER_SLOT, new TestComponent());

        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());
        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, OTHER_SLOT).count());

        SlotUtils.clearSlot(parent, TEST_SLOT);

        Assertions.assertEquals(0,
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).count());
        Assertions.assertEquals(1,
                SlotUtils.getElementsInSlot(parent, OTHER_SLOT).count());
    }

    @Test
    void addToSlot_textNodeAsComponent_throws() {
        Text textNode = new Text("Text");
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> SlotUtils.addToSlot(parent, TEST_SLOT, textNode));
    }

    @Test
    void setSlot_textNodeAsComponent_throws() {
        Text textNode = new Text("Text");
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> SlotUtils.setSlot(parent, TEST_SLOT, textNode));
    }

    @Test
    void addToSlot_nullAsComponent_doesNotThrow() {
        SlotUtils.addToSlot(parent, TEST_SLOT, new TestComponent(), null);
    }

    @Test
    void setSlot_nullAsComponent_doesNotThrow() {
        SlotUtils.setSlot(parent, TEST_SLOT, new TestComponent(), null);
    }

    @Test
    void addToSlot_nullAsElement_doesNotThrow() {
        SlotUtils.addToSlot(parent, TEST_SLOT, new Element("div"), null);
    }

    @Test
    void setSlot_nullAsElement_doesNotThrow() {
        SlotUtils.setSlot(parent, TEST_SLOT, new Element("div"), null);
    }

    @Test
    void addToSlot_slotAttributeAddedInChild() {
        var slotComponent = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, slotComponent);
        Assertions.assertEquals(TEST_SLOT,
                slotComponent.getElement().getAttribute("slot"));
    }

    @Test
    void clearSlot_slotAttributeRemovedFromChild() {
        var slotComponent = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, slotComponent);
        SlotUtils.clearSlot(parent, TEST_SLOT);
        Assertions.assertNull(slotComponent.getElement().getAttribute("slot"));
    }

    @Test
    void addToDefaultSlot_slotAttributeRemovedFromChild() {
        var child = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, child);

        SlotUtils.addToSlot(parent, null, child);

        Assertions.assertFalse(child.getElement().hasAttribute("slot"));
        Assertions.assertEquals(List.of(child),
                SlotUtils.getComponentsInSlot(parent, null).toList());
    }

    @Test
    void addToDefaultSlot_textNodeAsComponent_added() {
        var text = new Text("text");

        SlotUtils.addToSlot(parent, null, text);

        Assertions.assertEquals(List.of(text),
                SlotUtils.getComponentsInSlot(parent, null).toList());
    }

    @Test
    void clearDefaultSlot_onlyDefaultSlotChildrenRemoved() {
        var slotted = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, slotted);
        SlotUtils.addToSlot(parent, null, new TestComponent(),
                new Text("text"));

        SlotUtils.clearSlot(parent, null);

        Assertions.assertEquals(List.of(slotted),
                parent.getChildren().toList());
    }

    @Test
    void getChildInDefaultSlot_defaultSlotChildReturned() {
        var child = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, new TestComponent());
        SlotUtils.addToSlot(parent, null, child);

        Assertions.assertEquals(child, SlotUtils.getChildInSlot(parent, null));
    }

    @Test
    void getComponentsInSlot_onlyMatchingSlotChildrenReturned() {
        var first = new TestComponent();
        var second = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, first);
        SlotUtils.addToSlot(parent, OTHER_SLOT, new TestComponent());
        SlotUtils.addToSlot(parent, null, new TestComponent());
        SlotUtils.addToSlot(parent, TEST_SLOT, new Element("div"));
        SlotUtils.addToSlot(parent, TEST_SLOT, second);

        Assertions.assertEquals(List.of(first, second),
                SlotUtils.getComponentsInSlot(parent, TEST_SLOT).toList());
    }

    @Test
    void addToSlotAtIndex_componentAddedAtSlotIndex() {
        var first = new TestComponent();
        var second = new TestComponent();
        var third = new TestComponent();
        SlotUtils.addToSlot(parent, OTHER_SLOT, new TestComponent());
        SlotUtils.addToSlot(parent, TEST_SLOT, first, third);

        SlotUtils.addToSlotAtIndex(parent, TEST_SLOT, 1, second);

        Assertions.assertEquals(TEST_SLOT,
                second.getElement().getAttribute("slot"));
        Assertions.assertEquals(List.of(first, second, third),
                SlotUtils.getComponentsInSlot(parent, TEST_SLOT).toList());
    }

    @Test
    void addToSlotAtIndex_endIndex_componentAddedAsLast() {
        var first = new TestComponent();
        var second = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, new TestComponent());
        SlotUtils.addToSlot(parent, null, first);

        SlotUtils.addToSlotAtIndex(parent, null, 1, second);

        Assertions.assertFalse(second.getElement().hasAttribute("slot"));
        Assertions.assertEquals(List.of(first, second),
                SlotUtils.getComponentsInSlot(parent, null).toList());
    }

    @Test
    void addToSlotAtIndex_indexOutOfBounds_throws() {
        SlotUtils.addToSlot(parent, OTHER_SLOT, new TestComponent());

        Assertions.assertThrows(IllegalArgumentException.class, () -> SlotUtils
                .addToSlotAtIndex(parent, TEST_SLOT, 1, new TestComponent()));
        Assertions.assertThrows(IllegalArgumentException.class, () -> SlotUtils
                .addToSlotAtIndex(parent, TEST_SLOT, -1, new TestComponent()));
    }

    @Test
    void addToSlotAtIndex_textNodeAsComponent_throws() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> SlotUtils
                .addToSlotAtIndex(parent, TEST_SLOT, 0, new Text("text")));
    }

    @Test
    void addToSlotAtIndex_nullAsComponent_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> SlotUtils.addToSlotAtIndex(parent, TEST_SLOT, 0, null));
    }

    @Test
    void removeFromSlot_componentRemovedAndSlotAttributeRemoved() {
        var first = new TestComponent();
        var second = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, first, second);

        SlotUtils.removeFromSlot(parent, TEST_SLOT, first);

        Assertions.assertNull(first.getElement().getParent());
        Assertions.assertFalse(first.getElement().hasAttribute("slot"));
        Assertions.assertEquals(List.of(second),
                SlotUtils.getComponentsInSlot(parent, TEST_SLOT).toList());
    }

    @Test
    void removeFromSlot_componentInOtherSlot_throws() {
        var child = new TestComponent();
        var other = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, child);
        SlotUtils.addToSlot(parent, OTHER_SLOT, other);

        Assertions.assertThrows(IllegalArgumentException.class, () -> SlotUtils
                .removeFromSlot(parent, TEST_SLOT, child, other));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> SlotUtils.removeFromSlot(parent, null, other));
        Assertions.assertEquals(List.of(child, other),
                parent.getChildren().toList());
    }

    @Test
    void removeFromSlot_componentInOtherParent_throws() {
        var otherParent = new TestComponent();
        var child = new TestComponent();
        SlotUtils.addToSlot(otherParent, TEST_SLOT, child);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> SlotUtils.removeFromSlot(parent, TEST_SLOT, child));
        Assertions.assertEquals(List.of(child),
                otherParent.getChildren().toList());
    }

    @Test
    void removeFromSlot_componentWithoutParent_doesNotThrow() {
        SlotUtils.removeFromSlot(parent, TEST_SLOT, new TestComponent());
    }

    @Test
    void removeFromSlot_nullAsComponent_throwsAndNothingRemoved() {
        var child = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, child);

        Assertions.assertThrows(NullPointerException.class,
                () -> SlotUtils.removeFromSlot(parent, TEST_SLOT, child, null));
        Assertions.assertThrows(NullPointerException.class, () -> SlotUtils
                .removeFromSlot(parent, TEST_SLOT, (Component[]) null));
        Assertions.assertEquals(List.of(child), parent.getChildren().toList());
    }

    @Test
    void replaceInSlot_newComponentTakesPositionAndSlot() {
        var first = new TestComponent();
        var second = new TestComponent();
        var replacement = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, first, second);

        SlotUtils.replaceInSlot(parent, TEST_SLOT, first, replacement);

        Assertions.assertEquals(List.of(replacement, second),
                SlotUtils.getComponentsInSlot(parent, TEST_SLOT).toList());
        Assertions.assertNull(first.getElement().getParent());
        Assertions.assertFalse(first.getElement().hasAttribute("slot"));
    }

    @Test
    void replaceInSlot_bothInSlot_positionsSwapped() {
        var first = new TestComponent();
        var second = new TestComponent();
        var third = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, first, second, third);

        SlotUtils.replaceInSlot(parent, TEST_SLOT, first, third);
        Assertions.assertEquals(List.of(third, second, first),
                SlotUtils.getComponentsInSlot(parent, TEST_SLOT).toList());

        SlotUtils.replaceInSlot(parent, TEST_SLOT, first, second);
        Assertions.assertEquals(List.of(third, first, second),
                SlotUtils.getComponentsInSlot(parent, TEST_SLOT).toList());
    }

    @Test
    void replaceInSlot_elementWithoutComponentInSlot_positionsKept() {
        var element = new Element("div");
        var first = new TestComponent();
        var second = new TestComponent();
        var replacement = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, element);
        SlotUtils.addToSlot(parent, TEST_SLOT, first, second);

        SlotUtils.replaceInSlot(parent, TEST_SLOT, first, replacement);
        Assertions.assertEquals(
                List.of(element, replacement.getElement(), second.getElement()),
                SlotUtils.getElementsInSlot(parent, TEST_SLOT).toList());
    }

    @Test
    void replaceInSlot_sameComponent_notMoved() {
        var child = new TestComponent();
        var other = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, child);
        SlotUtils.addToSlot(parent, OTHER_SLOT, other);

        SlotUtils.replaceInSlot(parent, TEST_SLOT, child, child);

        Assertions.assertEquals(List.of(child, other),
                parent.getChildren().toList());
    }

    @Test
    void replaceInSlot_oldComponentNotInSlot_newComponentAdded() {
        var other = new TestComponent();
        var first = new TestComponent();
        var second = new TestComponent();
        SlotUtils.addToSlot(parent, OTHER_SLOT, other);

        SlotUtils.replaceInSlot(parent, TEST_SLOT, other, first);
        SlotUtils.replaceInSlot(parent, TEST_SLOT, null, second);

        Assertions.assertEquals(List.of(other),
                SlotUtils.getComponentsInSlot(parent, OTHER_SLOT).toList());
        Assertions.assertEquals(List.of(first, second),
                SlotUtils.getComponentsInSlot(parent, TEST_SLOT).toList());
    }

    @Test
    void replaceInSlot_bothComponentsNull_doesNotThrow() {
        SlotUtils.replaceInSlot(parent, TEST_SLOT, null, null);
    }

    @Test
    void replaceInSlot_newComponentNull_oldComponentNotInSlot_throws() {
        var other = new TestComponent();
        SlotUtils.addToSlot(parent, OTHER_SLOT, other);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> SlotUtils.replaceInSlot(parent, TEST_SLOT, other, null));
        Assertions.assertEquals(List.of(other), parent.getChildren().toList());
    }

    @Test
    void replaceInSlot_newComponentNull_oldComponentRemoved() {
        var child = new TestComponent();
        SlotUtils.addToSlot(parent, TEST_SLOT, child);

        SlotUtils.replaceInSlot(parent, TEST_SLOT, child, null);

        Assertions.assertNull(child.getElement().getParent());
    }
}
