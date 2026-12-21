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
package com.vaadin.flow.component.card;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasAriaLabel;
import com.vaadin.flow.component.HasAriaRole;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.shared.HasThemeVariant;
import com.vaadin.flow.component.shared.SlotUtils;
import com.vaadin.flow.component.shared.internal.BundledIn;
import com.vaadin.flow.component.shared.internal.ReactBundle;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.internal.nodefeature.SignalBindingFeature;
import com.vaadin.flow.signals.BindingActiveException;

/**
 * Card is a visual content container for creating a card-based layout.
 *
 * @author Vaadin Ltd
 * @since 24.7
 */
@Tag("vaadin-card")
@NpmPackage(value = "@vaadin/card", version = "25.5.0-alpha1")
@BundledIn(ReactBundle.CORE)
@JsModule("@vaadin/card/src/vaadin-card.js")
public class Card extends Component implements HasSize, HasAriaLabel,
        HasAriaRole, HasComponents, HasThemeVariant<CardVariant> {

    private static final String MEDIA_SLOT_NAME = "media";
    private static final String TITLE_SLOT_NAME = "title";
    private static final String SUBTITLE_SLOT_NAME = "subtitle";
    private static final String HEADER_SLOT_NAME = "header";
    private static final String HEADER_PREFIX_SLOT_NAME = "header-prefix";
    private static final String HEADER_SUFFIX_SLOT_NAME = "header-suffix";
    private static final String FOOTER_SLOT_NAME = "footer";

    private static final String CARD_TITLE_PROPERTY = "cardTitle";
    private static final String HEADING_LEVEL_PROPERTY = "headingLevel";

    /**
     * Sets the component used as the card's media. The media slot is typically
     * used to display an image, icon, or other visual element.
     * <p>
     * Passing {@code null} removes the current media component from the card.
     *
     * @param media
     *            the media component, or {@code null} to remove
     * @since 24.7.2
     */
    public void setMedia(Component media) {
        SlotUtils.setSlot(this, MEDIA_SLOT_NAME, media);
    }

    /**
     * Gets the current media component.
     *
     * @return the media component, or {@code null} if none is set
     * @since 24.7.2
     */
    public Component getMedia() {
        return SlotUtils.getChildInSlot(this, MEDIA_SLOT_NAME);
    }

    /**
     * Sets the {@code cardTitle} property. If a {@link #setHeader(Component)
     * header component} is set, the title will not be displayed. Setting a
     * title this way removes any title component set using
     * {@link #setTitle(Component)}. Setting {@code null} or empty string
     * removes any previously set {@code String} titles.
     *
     * @param title
     *            the title property
     * @see #setTitle(String, Integer)
     * @see #setHeadingLevel(Integer)
     * @see #getTitleAsText()
     * @since 24.7.2
     */
    public void setTitle(String title) {
        doSetTitle((Component) null);
        doSetTitle(title);
    }

    /**
     * Sets the title and the heading level for the title. If a
     * {@link #setHeader(Component) header component} is set, the title will not
     * be displayed. Setting a title this way removes any title component set
     * using {@link #setTitle(Component)}. Setting {@code null} or empty title
     * removes any previously set {@code String} titles.
     *
     * @param title
     *            the title property
     * @param titleHeadingLevel
     *            the title heading level property,
     * @see #setTitle(String)
     * @see #setHeadingLevel(Integer)
     * @see #getTitleAsText()
     * @since 24.7.2
     */
    public void setTitle(String title, Integer titleHeadingLevel) {
        setHeadingLevel(titleHeadingLevel);
        setTitle(title);
    }

    /**
     * Sets the title heading level property for the titles set using
     * {@link #setTitle(String)}. The default is 2. Setting {@code null} resets
     * it to default. Does not affect the title components set using
     * {@link #setTitle(Component)}.
     *
     * @param titleHeadingLevel
     *            the title heading level property, {@code null} to remove
     * @since 24.7.2
     * @deprecated since 25.4, for removal in 26.0. Use
     *             {@link #setHeadingLevel(Integer)} instead.
     */
    @Deprecated(since = "25.4", forRemoval = true)
    public void setTitleHeadingLevel(Integer titleHeadingLevel) {
        setHeadingLevel(titleHeadingLevel);
    }

    /**
     * Gets the heading level of the titles set using {@link #setTitle(String)}.
     *
     * @return the heading level, or {@code null} if none is set
     * @since 25.4
     */
    public Integer getHeadingLevel() {
        if (getElement().getPropertyRaw(HEADING_LEVEL_PROPERTY) == null) {
            return null;
        }
        return (int) getElement().getProperty(HEADING_LEVEL_PROPERTY, 0.0);
    }

    /**
     * Sets the heading level for the titles set using
     * {@link #setTitle(String)}. This sets the {@code aria-level} attribute on
     * the title. The default is 2. Setting {@code null} restores the default.
     * Does not affect the title components set using
     * {@link #setTitle(Component)}.
     *
     * @param headingLevel
     *            the heading level, or {@code null} to remove it
     * @since 25.4
     */
    public void setHeadingLevel(Integer headingLevel) {
        if (headingLevel == null) {
            getElement().removeProperty(HEADING_LEVEL_PROPERTY);
        } else {
            getElement().setProperty(HEADING_LEVEL_PROPERTY, headingLevel);
        }
    }

    /**
     * Sets the component used as the card's title. If a
     * {@link #setHeader(Component) header component} is set, the title will not
     * be displayed. This also removes any previously set {@code String} titles.
     * <p>
     * Passing {@code null} removes the current title from the card.
     *
     * @param title
     *            the title component, or {@code null} to remove
     * @since 24.7.2
     */
    public void setTitle(Component title) {
        doSetTitle((String) null);
        doSetTitle(title);
    }

    /**
     * Gets the value of the {@code cardTitle} property. Returns empty if no
     * title is set.
     *
     * @return the value of the title property
     * @since 24.7.2
     */
    public String getTitleAsText() {
        return getElement().getProperty(CARD_TITLE_PROPERTY, "");
    }

    /**
     * Gets the current title component set using {@link #setTitle(Component)}.
     *
     * @return the title component, or {@code null} if none is set
     * @since 24.7.2
     */
    public Component getTitle() {
        return SlotUtils.getChildInSlot(this, TITLE_SLOT_NAME);
    }

    /**
     * Sets the component used as the card's subtitle. If a
     * {@link #setHeader(Component) header component} is set, the subtitle will
     * not be displayed.
     * <p>
     * Passing {@code null} removes the current subtitle from the card.
     *
     * @param subtitle
     *            the subtitle component, or {@code null} to remove
     * @since 24.7.2
     */
    public void setSubtitle(Component subtitle) {
        SlotUtils.setSlot(this, SUBTITLE_SLOT_NAME, subtitle);
    }

    /**
     * Sets the card's subtitle. If a {@link #setHeader(Component) header
     * component} is set, the subtitle will not be displayed.
     * <p>
     * Passing {@code null} removes the current subtitle from the card.
     *
     * @param subtitle
     *            the subtitle, or {@code null} to remove
     * @since 25.0
     */
    public void setSubtitle(String subtitle) {
        if (subtitle == null) {
            setSubtitle((Component) null);
        } else {
            setSubtitle(new Span(subtitle));
        }
    }

    /**
     * Gets the current subtitle component.
     *
     * @return the subtitle component, or {@code null} if none is set
     * @since 24.7.2
     */
    public Component getSubtitle() {
        return SlotUtils.getChildInSlot(this, SUBTITLE_SLOT_NAME);
    }

    /**
     * Sets the component used as the card's header. The header is prioritized
     * over the {@link #setTitle(Component) title} and
     * {@link #setSubtitle(Component) subtitle} components, and will be
     * displayed instead.
     * <p>
     * Passing {@code null} removes the current header component from the card.
     *
     * @param header
     *            the header component, or {@code null} to remove
     * @since 24.7.2
     */
    public void setHeader(Component header) {
        SlotUtils.setSlot(this, HEADER_SLOT_NAME, header);
    }

    /**
     * Gets the current header component.
     *
     * @return the header component, or {@code null} if none is set
     * @since 24.7.2
     */
    public Component getHeader() {
        return SlotUtils.getChildInSlot(this, HEADER_SLOT_NAME);
    }

    /**
     * Sets a component to the header prefix slot, displayed before the header
     * content.
     * <p>
     * Passing {@code null} removes any existing prefix from the header.
     *
     * @param headerPrefix
     *            the header prefix component, or {@code null} to remove
     * @since 24.7.2
     */
    public void setHeaderPrefix(Component headerPrefix) {
        SlotUtils.setSlot(this, HEADER_PREFIX_SLOT_NAME, headerPrefix);
    }

    /**
     * Gets the current header prefix component.
     *
     * @return the header prefix component, or {@code null} if none is set
     * @since 24.7.2
     */
    public Component getHeaderPrefix() {
        return SlotUtils.getChildInSlot(this, HEADER_PREFIX_SLOT_NAME);
    }

    /**
     * Sets a component to the header suffix slot, displayed after the header
     * content. Commonly used for decorative icons or custom suffixes.
     * <p>
     * Passing {@code null} removes any existing suffix from the header.
     *
     * @param headerSuffix
     *            the header suffix component, or {@code null} to remove
     * @since 24.7.2
     */
    public void setHeaderSuffix(Component headerSuffix) {
        SlotUtils.setSlot(this, HEADER_SUFFIX_SLOT_NAME, headerSuffix);
    }

    /**
     * Gets the current header suffix component.
     *
     * @return the header suffix component, or {@code null} if none is set
     * @since 24.7.2
     */
    public Component getHeaderSuffix() {
        return SlotUtils.getChildInSlot(this, HEADER_SUFFIX_SLOT_NAME);
    }

    /**
     * Adds components to the card's footer slot.
     *
     * @param footerComponent
     *            the components to add into the footer
     * @since 24.7.2
     */
    public void addToFooter(Component... footerComponent) {
        Objects.requireNonNull(footerComponent,
                "Components should not be null");
        var componentsToAdd = Arrays.stream(footerComponent)
                .map(component -> Objects.requireNonNull(component,
                        "Component to add cannot be null"))
                .toList();
        componentsToAdd.forEach(component -> SlotUtils.addToSlot(this,
                FOOTER_SLOT_NAME, component));
    }

    /**
     * Gets all components added to the card's footer.
     *
     * @return an array of footer components
     * @since 24.7.2
     */
    public Component[] getFooterComponents() {
        return SlotUtils.getElementsInSlot(this, FOOTER_SLOT_NAME)
                .map(Element::getComponent).map(Optional::orElseThrow)
                .toArray(Component[]::new);
    }

    @Override
    public Stream<Component> getChildren() {
        return super.getChildren()
                .filter(child -> !child.getElement().hasAttribute("slot"));
    }

    @Override
    public void removeAll() {
        // Removing the children one by one only rejects an active binding
        // while the bound list is non-empty.
        if (hasChildrenBinding()) {
            throw new BindingActiveException(
                    "removeAll is not allowed while a binding for children exists.");
        }
        getChildren().toList().forEach(this::remove);
    }

    /**
     * Checks whether a children binding set up with {@code bindChildren} is
     * active on this component's element. Mirrors the check that Flow performs
     * internally, reading the binding state from the element node.
     *
     * @return {@code true} if a children binding is active
     */
    private boolean hasChildrenBinding() {
        return getElement().getNode()
                .getFeatureIfInitialized(SignalBindingFeature.class)
                .map(feature -> feature
                        .hasBinding(SignalBindingFeature.CHILDREN))
                .orElse(false);
    }

    @Override
    public void addComponentAtIndex(int index, Component component) {
        if (index < 0) {
            throw new IllegalArgumentException(
                    "Cannot add a component with a negative index");
        }

        var children = getChildren().toList();

        if (index > children.size()) {
            throw new IllegalArgumentException(
                    "The 'index' argument is out of bounds. The specified index ("
                            + index
                            + ") is greater than the current number of child components in the default slot ("
                            + children.size() + ").");
        }

        // The default-slot index is relative to getChildren(), which excludes
        // the slotted children (header, footer, ...) that are interleaved in
        // the element tree. Translate it to the element index and delegate to
        // the default implementation so its signal-binding checks still run.
        var elementIndex = index == children.size()
                ? getElement().getChildCount()
                : getElement().indexOfChild(children.get(index).getElement());
        HasComponents.super.addComponentAtIndex(elementIndex, component);
    }

    private void doSetTitle(String title) {
        if (title == null) {
            getElement().removeProperty(CARD_TITLE_PROPERTY);
        } else {
            getElement().setProperty(CARD_TITLE_PROPERTY, title);
        }
    }

    private void doSetTitle(Component title) {
        SlotUtils.setSlot(this, TITLE_SLOT_NAME, title);
    }
}
