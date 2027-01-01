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

import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.dom.Element;

/**
 * Util methods for handling child elements inside slots.
 * <p>
 * The slot name {@code null} stands for the default slot, which holds the
 * children that have no {@code slot} attribute.
 * <p>
 * {@link #addToSlotAtIndex}, {@link #removeFromSlot} and {@link #replaceInSlot}
 * follow the rules of the matching
 * {@link com.vaadin.flow.component.HasComponents} methods, applied to the
 * children of one slot.
 *
 * @author Vaadin Ltd
 * @since 23.1
 */
public class SlotUtils {

    /**
     * Gets all the child elements of the parent that are in the specified slot.
     *
     * @param parent
     *            the component to get children from, not {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @return the child elements of the parent that are inside the slot
     */
    public static Stream<Element> getElementsInSlot(HasElement parent,
            String slot) {
        return parent.getElement().getChildren().filter(
                child -> Objects.equals(slot, child.getAttribute("slot")));
    }

    /**
     * Gets all the child components of the parent that are in the specified
     * slot.
     *
     * @param parent
     *            the component to get children from, not {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @return the child components of the parent that are inside the slot
     * @since 25.5
     */
    public static Stream<Component> getComponentsInSlot(HasElement parent,
            String slot) {
        return getElementsInSlot(parent, slot).map(Element::getComponent)
                .flatMap(Optional::stream);
    }

    /**
     * Removes every child element of the parent that are in the specified slot.
     *
     * @param parent
     *            the component whose slot to clear
     * @param slot
     *            the name of the slot to clear, or {@code null} for the default
     *            slot
     */
    public static void clearSlot(HasElement parent, String slot) {
        getElementsInSlot(parent, slot).toList()
                .forEach(element -> removeElementFromSlot(parent, element));
    }

    /**
     * Gets the first child component of the parent that is in the specified
     * slot.
     *
     * @param parent
     *            the component to get child from, not {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @return a child component of the parent in the specified slot, or
     *         {@code null} if none is found
     */
    public static Component getChildInSlot(HasElement parent, String slot) {
        Optional<Element> element = getElementsInSlot(parent, slot).findFirst();
        return element.flatMap(Element::getComponent).orElse(null);
    }

    /**
     * Adds components to the specified slot in the parent component.
     *
     * @param parent
     *            the parent component to add the components to, not
     *            {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @param components
     *            components to add to the specified slot.
     * @throws IllegalArgumentException
     *             if any of the components is a {@link Text} component and the
     *             slot is not the default slot.
     * @throws NullPointerException
     *             if the components array is null.
     * @since 24.0
     */
    public static void addToSlot(HasElement parent, String slot,
            Component... components) {
        Objects.requireNonNull(parent, "Parent cannot be null");

        for (Component component : components) {
            if (component != null) {
                requireNoTextInNamedSlot(slot, component);
                addElementToSlot(parent, component.getElement(), slot);
            }
        }
    }

    /**
     * Adds elements to the specified slot in the parent component.
     *
     * @param parent
     *            the parent component to add the elements to, not {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @param elements
     *            elements to add to the specified slot.
     * @throws NullPointerException
     *             if the elements array is null.
     * @since 24.0
     */
    public static void addToSlot(HasElement parent, String slot,
            Element... elements) {
        Objects.requireNonNull(parent, "Parent cannot be null");

        for (Element element : elements) {
            if (element != null) {
                addElementToSlot(parent, element, slot);
            }
        }
    }

    /**
     * Adds a component to the specified slot in the parent component, at the
     * given index among the children that are in that slot. Children in other
     * slots are not counted.
     *
     * @param parent
     *            the parent component to add the component to, not {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @param index
     *            the index among the children in the slot, from {@code 0} to
     *            the number of children in the slot
     * @param component
     *            the component to add, not {@code null}
     * @throws IllegalArgumentException
     *             if the index is out of bounds, or if the component is a
     *             {@link Text} component and the slot is not the default slot.
     * @throws NullPointerException
     *             if the component is {@code null}.
     * @since 25.5
     */
    public static void addToSlotAtIndex(HasElement parent, String slot,
            int index, Component component) {
        Objects.requireNonNull(parent, "Parent cannot be null");
        Objects.requireNonNull(component, "Component should not be null");
        requireNoTextInNamedSlot(slot, component);

        if (index < 0) {
            throw new IllegalArgumentException(
                    "Cannot add a component with a negative index");
        }
        var elements = getElementsInSlot(parent, slot).toList();
        if (index > elements.size()) {
            throw new IllegalArgumentException(
                    "The index " + index + " is out of bounds for a slot with "
                            + elements.size() + " children");
        }

        // The children of different slots are interleaved in the element
        // tree, so translate the slot index to the element index.
        var elementIndex = index == elements.size()
                ? parent.getElement().getChildCount()
                : parent.getElement().indexOfChild(elements.get(index));
        setSlotAttribute(component.getElement(), slot);
        parent.getElement().insertChild(elementIndex, component.getElement());
    }

    /**
     * Removes the given components from the specified slot in the parent
     * component. Components that have no parent are ignored.
     *
     * @param parent
     *            the parent component to remove the components from, not
     *            {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @param components
     *            the components to remove from the specified slot.
     * @throws IllegalArgumentException
     *             if any of the components has a parent but is not in the
     *             specified slot of the parent component.
     * @throws NullPointerException
     *             if the components array or any of the components is
     *             {@code null}.
     * @since 25.5
     */
    public static void removeFromSlot(HasElement parent, String slot,
            Component... components) {
        Objects.requireNonNull(parent, "Parent cannot be null");
        Objects.requireNonNull(components, "Components should not be null");

        var toRemove = new ArrayList<Element>();
        for (var component : components) {
            Objects.requireNonNull(component,
                    "Component to remove cannot be null");
            var element = component.getElement();
            if (element.getParent() == null) {
                continue;
            }
            if (!isInSlot(parent, slot, element)) {
                throw new IllegalArgumentException(
                        "The given component (" + component + ") is not in the "
                                + (slot != null ? slot : "default") + " slot");
            }
            toRemove.add(element);
        }
        toRemove.forEach(element -> removeElementFromSlot(parent, element));
    }

    /**
     * Replaces a component in the specified slot in the parent component with
     * another component, which takes the position of the replaced one.
     * <p>
     * If the old component is {@code null} or not in the slot, the new
     * component is added to the end of the slot, also when both are the same
     * component. If the new component is {@code null}, the old component is
     * removed from the slot as by {@link #removeFromSlot}. If both components
     * are in the slot, they swap positions. If both are the same component in
     * the slot or both are {@code null}, nothing changes.
     *
     * @param parent
     *            the parent component that has the slot, not {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @param oldComponent
     *            the component to replace, can be {@code null}
     * @param newComponent
     *            the component to put in its place, can be {@code null}
     * @throws IllegalArgumentException
     *             if the new component is a {@link Text} component and the slot
     *             is not the default slot, or if the new component is
     *             {@code null} and the old component has a parent but is not in
     *             the specified slot of the parent component.
     * @throws NullPointerException
     *             if the parent is {@code null}.
     * @since 25.5
     */
    public static void replaceInSlot(HasElement parent, String slot,
            Component oldComponent, Component newComponent) {
        Objects.requireNonNull(parent, "Parent cannot be null");

        if (newComponent == null) {
            if (oldComponent != null) {
                removeFromSlot(parent, slot, oldComponent);
            }
            return;
        }
        // Validate before the old component is removed
        requireNoTextInNamedSlot(slot, newComponent);
        if (oldComponent == null
                || !isInSlot(parent, slot, oldComponent.getElement())) {
            addToSlot(parent, slot, newComponent);
            return;
        }

        // The indexes count elements, as addToSlotAtIndex does, so that an
        // element without a component in the slot does not shift them.
        var elements = getElementsInSlot(parent, slot).toList();
        var oldIndex = elements.indexOf(oldComponent.getElement());
        var newIndex = elements.indexOf(newComponent.getElement());
        if (newIndex < 0) {
            removeFromSlot(parent, slot, oldComponent);
            addToSlotAtIndex(parent, slot, oldIndex, newComponent);
        } else if (oldIndex != newIndex) {
            // Swap: move the latter component to the position of the former,
            // then the former to the position after where the latter was.
            var former = oldIndex < newIndex ? oldComponent : newComponent;
            var latter = oldIndex < newIndex ? newComponent : oldComponent;
            addToSlotAtIndex(parent, slot, Math.min(oldIndex, newIndex),
                    latter);
            addToSlotAtIndex(parent, slot, Math.max(oldIndex, newIndex) + 1,
                    former);
        }
    }

    /**
     * Clears the specific slot in the parent component and adds components to
     * it.
     *
     * @param parent
     *            the parent component to add the components to, not
     *            {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @param components
     *            components to add to the specified slot.
     * @throws NullPointerException
     *             if the components array is null.
     * @since 24.0
     */
    public static void setSlot(HasElement parent, String slot,
            Component... components) {
        Objects.requireNonNull(parent, "Parent cannot be null");

        clearSlot(parent, slot);
        addToSlot(parent, slot, components);
    }

    /**
     * Clears the specific slot in the parent component and adds elements to it.
     *
     * @param parent
     *            the parent component to add the elements to, not {@code null}
     * @param slot
     *            the name of the slot inside the parent, or {@code null} for
     *            the default slot
     * @param elements
     *            elements to add to the specified slot.
     * @throws NullPointerException
     *             if the elements array is null.
     * @since 24.0
     */
    public static void setSlot(HasElement parent, String slot,
            Element... elements) {
        Objects.requireNonNull(parent, "Parent cannot be null");

        clearSlot(parent, slot);
        addToSlot(parent, slot, elements);
    }

    private static boolean isInSlot(HasElement parent, String slot,
            Element element) {
        return parent.getElement().equals(element.getParent())
                && Objects.equals(slot, element.getAttribute("slot"));
    }

    private static void requireNoTextInNamedSlot(String slot,
            Component component) {
        if (slot != null && component instanceof Text) {
            throw new IllegalArgumentException(
                    "Text as a " + slot + " slot content is not supported. "
                            + "Consider wrapping the Text inside a Div.");
        }
    }

    private static void addElementToSlot(HasElement parent, Element element,
            String slot) {
        setSlotAttribute(element, slot);
        parent.getElement().appendChild(element);
    }

    private static void removeElementFromSlot(HasElement parent,
            Element element) {
        setSlotAttribute(element, null);
        parent.getElement().removeChild(element);
    }

    private static void setSlotAttribute(Element element, String slot) {
        if (slot != null) {
            element.setAttribute("slot", slot);
        } else if (!element.isTextNode()) {
            // A text node has no attributes and is always in the default slot
            element.removeAttribute("slot");
        }
    }
}
