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
package com.vaadin.flow.component.textfield;

import java.util.Optional;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.AbstractSinglePropertyField;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.CompositionNotifier;
import com.vaadin.flow.component.Focusable;
import com.vaadin.flow.component.HasAriaDescription;
import com.vaadin.flow.component.HasAriaLabel;
import com.vaadin.flow.component.HasPlaceholder;
import com.vaadin.flow.component.InputNotifier;
import com.vaadin.flow.component.KeyNotifier;
import com.vaadin.flow.component.shared.HasClearButton;
import com.vaadin.flow.component.shared.HasPrefix;
import com.vaadin.flow.component.shared.HasSuffix;
import com.vaadin.flow.component.shared.HasValidationProperties;
import com.vaadin.flow.component.shared.InputField;
import com.vaadin.flow.component.shared.SlotUtils;
import com.vaadin.flow.data.binder.HasValidator;
import com.vaadin.flow.data.value.HasValueChangeMode;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.dom.DomListenerRegistration;
import com.vaadin.flow.function.SerializableBiFunction;
import com.vaadin.flow.function.SerializableFunction;

/**
 * Internal class that provides base functionality for input field components,
 * such as {@link TextField}. Not intended to be used publicly.
 *
 * @param <TComponent>
 *            Type of the component that extends from this class
 * @param <TValue>
 *            Type of the value of the extending component
 * @since 24.0
 */
public abstract class TextFieldBase<TComponent extends TextFieldBase<TComponent, TValue>, TValue>
        extends AbstractSinglePropertyField<TComponent, TValue>
        implements CompositionNotifier, Focusable<TComponent>,
        HasAriaDescription, HasAriaLabel, HasAutocapitalize, HasAutocomplete,
        HasAutocorrect, HasClearButton, HasValidationProperties,
        HasValidator<TValue>, HasValueChangeMode, HasPlaceholder, HasPrefix,
        HasSuffix, InputNotifier, KeyNotifier,
        InputField<AbstractField.ComponentValueChangeEvent<TComponent, TValue>, TValue> {

    private static final String VALUE_PROPERTY = "value";

    private ValueChangeMode currentMode;

    private int valueChangeTimeout = DEFAULT_CHANGE_TIMEOUT;

    private DomListenerRegistration shortcutSyncRegistration;

    /**
     * {@inheritDoc}
     * <p>
     * The default value is {@link ValueChangeMode#ON_CHANGE}.
     */
    @Override
    public ValueChangeMode getValueChangeMode() {
        return currentMode;
    }

    @Override
    public void setValueChangeMode(ValueChangeMode valueChangeMode) {
        currentMode = valueChangeMode;
        setSynchronizedEvent(
                ValueChangeMode.eventForMode(valueChangeMode, "input"));
        applyChangeTimeout();
        updateShortcutSync();
    }

    /*
     * A keyboard shortcut listener should see what the user has typed. In
     * ON_CHANGE and ON_BLUR mode the value would otherwise be sent only when
     * the field loses focus or the user commits it. Flow fires vaadin-sync on
     * the focused element right before it sends a shortcut. The listener does
     * not depend on the mode, so it is kept in every mode instead of being
     * replaced whenever the mode changes.
     */
    private void updateShortcutSync() {
        if (currentMode == null && shortcutSyncRegistration != null) {
            shortcutSyncRegistration.remove();
            shortcutSyncRegistration = null;
        } else if (currentMode != null && shortcutSyncRegistration == null) {
            shortcutSyncRegistration = getElement()
                    .addEventListener("vaadin-sync", event -> {
                    }).synchronizeProperty(VALUE_PROPERTY);
        }
    }

    /**
     * Gets the registration that synchronizes the value right before a keyboard
     * shortcut is sent to the server.
     *
     * @return the registration, or {@code null} if value synchronization is
     *         disabled
     */
    DomListenerRegistration getShortcutSyncRegistration() {
        return shortcutSyncRegistration;
    }

    @Override
    public void setValueChangeTimeout(int valueChangeTimeout) {
        this.valueChangeTimeout = valueChangeTimeout;
        applyChangeTimeout();
    }

    @Override
    public int getValueChangeTimeout() {
        return valueChangeTimeout;
    }

    void applyChangeTimeout() {
        ValueChangeMode.applyChangeTimeout(getValueChangeMode(),
                getValueChangeTimeout(), getSynchronizationRegistration());
    }

    /**
     * Sets the whether the component should automatically receive focus when
     * the page loads. Defaults to {@code false}.
     *
     * @param autofocus
     *            {@code true} component should automatically receive focus
     */
    public void setAutofocus(boolean autofocus) {
        getElement().setProperty("autofocus", autofocus);
    }

    /**
     * Specify that this control should have input focus when the page loads.
     *
     * @return the {@code autofocus} property from the webcomponent
     */
    public boolean isAutofocus() {
        return getElement().getProperty("autofocus", false);
    }

    /**
     * The text usually displayed in a tooltip popup when the mouse is over the
     * field.
     *
     * @return the {@code title} property from the webcomponent
     */
    public String getTitle() {
        return getElement().getProperty("title");
    }

    /**
     * The text usually displayed in a tooltip popup when the mouse is over the
     * field.
     *
     * @param title
     *            the String value to set
     */
    public void setTitle(String title) {
        getElement().setProperty("title", title == null ? "" : title);
    }

    /**
     * Specifies if the field value gets automatically selected when the field
     * gains focus.
     *
     * @return <code>true</code> if autoselect is active, <code>false</code>
     *         otherwise
     */
    public boolean isAutoselect() {
        return getElement().getProperty("autoselect", false);
    }

    /**
     * Set to <code>true</code> to always have the field value automatically
     * selected when the field gains focus, <code>false</code> otherwise.
     *
     * @param autoselect
     *            <code>true</code> to set auto select on, <code>false</code>
     *            otherwise
     */
    public void setAutoselect(boolean autoselect) {
        getElement().setProperty("autoselect", autoselect);
    }

    /**
     * Sets whether the user is required to provide a value. When required, an
     * indicator appears next to the label and the field invalidates if the
     * value is cleared.
     * <p>
     * NOTE: The required indicator is only visible when the field has a label,
     * see {@link #setLabel(String)}.
     *
     * @param required
     *            {@code true} to make the field required, {@code false}
     *            otherwise
     * @since 24.5
     */
    @Override
    public void setRequiredIndicatorVisible(boolean required) {
        super.setRequiredIndicatorVisible(required);
    }

    /**
     * Gets whether the user is required to provide a value.
     *
     * @return {@code true} if the field is required, {@code false} otherwise
     * @see #setRequiredIndicatorVisible(boolean)
     * @since 24.5
     */
    @Override
    public boolean isRequiredIndicatorVisible() {
        return super.isRequiredIndicatorVisible();
    }

    /**
     * Alias for {@link #setRequiredIndicatorVisible(boolean)}.
     *
     * @param required
     *            {@code true} to make the field required, {@code false}
     *            otherwise
     */
    public void setRequired(boolean required) {
        setRequiredIndicatorVisible(required);
    }

    /**
     * Alias for {@link #isRequiredIndicatorVisible()}
     *
     * @return {@code true} if the field is required, {@code false} otherwise
     */
    public boolean isRequired() {
        return isRequiredIndicatorVisible();
    }

    @Override
    public void setLabel(String label) {
        InputField.super.setLabel(label);
    }

    @Override
    public void setAriaLabel(String ariaLabel) {
        getElement().setProperty("accessibleName", ariaLabel);
    }

    @Override
    public Optional<String> getAriaLabel() {
        return Optional.ofNullable(getElement().getProperty("accessibleName"));
    }

    @Override
    public void setAriaLabelledBy(String labelledBy) {
        getElement().setProperty("accessibleNameRef", labelledBy);
    }

    @Override
    public Optional<String> getAriaLabelledBy() {
        return Optional
                .ofNullable(getElement().getProperty("accessibleNameRef"));
    }

    /**
     * {@inheritDoc}
     * <p>
     * The referenced elements are announced in addition to the helper text and
     * the error message.
     * 
     * @since 25.3
     */
    @Override
    public void setAriaDescribedBy(String ariaDescribedBy) {
        getElement().setProperty("accessibleDescriptionRef", ariaDescribedBy);
    }

    @Override
    public Optional<String> getAriaDescribedBy() {
        return Optional.ofNullable(
                getElement().getProperty("accessibleDescriptionRef"));
    }

    /**
     * Adds the given components as children of this component at the slot
     * 'prefix'.
     *
     * @param components
     *            The components to add.
     * @see <a href=
     *      "https://developer.mozilla.org/en-US/docs/Web/HTML/Element/slot">MDN
     *      page about slots</a>
     * @see <a href=
     *      "https://html.spec.whatwg.org/multipage/scripting.html#the-slot-element">Spec
     *      website about slots</a>
     */
    protected void addToPrefix(Component... components) {
        SlotUtils.addToSlot(this, "prefix", components);
    }

    /**
     * Adds the given components as children of this component at the slot
     * 'input'.
     *
     * @param components
     *            The components to add.
     * @see <a href=
     *      "https://developer.mozilla.org/en-US/docs/Web/HTML/Element/slot">MDN
     *      page about slots</a>
     * @see <a href=
     *      "https://html.spec.whatwg.org/multipage/scripting.html#the-slot-element">Spec
     *      website about slots</a>
     */
    protected void addToInput(Component... components) {
        SlotUtils.addToSlot(this, "input", components);
    }

    /**
     * Adds the given components as children of this component at the slot
     * 'suffix'.
     *
     * @param components
     *            The components to add.
     * @see <a href=
     *      "https://developer.mozilla.org/en-US/docs/Web/HTML/Element/slot">MDN
     *      page about slots</a>
     * @see <a href=
     *      "https://html.spec.whatwg.org/multipage/scripting.html#the-slot-element">Spec
     *      website about slots</a>
     */
    protected void addToSuffix(Component... components) {
        SlotUtils.addToSlot(this, "suffix", components);
    }

    /**
     * Constructs a new component with the given arguments.
     * <p>
     * If {@code isInitialValueOptional} is {@code true} then the initial value
     * is used only if element has no {@code "value"} property value, otherwise
     * element {@code "value"} property is ignored and the initial value is set.
     *
     * @param initialValue
     *            the initial value to set to the value
     * @param defaultValue
     *            the default value to use if the value isn't defined
     * @param elementPropertyType
     *            the type of the element property
     * @param presentationToModel
     *            a function that converts a string value to a model value
     * @param modelToPresentation
     *            a function that converts a model value to a string value
     *
     * @param isInitialValueOptional
     *            if {@code isInitialValueOptional} is {@code true} then the
     *            initial value is used only if element has no {@code "value"}
     *            property value, otherwise element {@code "value"} property is
     *            ignored and the initial value is set
     * @param <P>
     *            the property type
     */
    <P> TextFieldBase(TValue initialValue, TValue defaultValue,
            Class<P> elementPropertyType,
            SerializableFunction<P, TValue> presentationToModel,
            SerializableFunction<TValue, P> modelToPresentation,
            boolean isInitialValueOptional) {
        super(VALUE_PROPERTY, defaultValue, elementPropertyType,
                presentationToModel, modelToPresentation);
        if ((getElement().getProperty(VALUE_PROPERTY) == null
                || !isInitialValueOptional)) {
            setPresentationValue(initialValue);
        }
    }

    /**
     * Constructs a new component with the given arguments.
     * <p>
     * If {@code isInitialValueOptional} is {@code true} then the initial value
     * is used only if element has no {@code "value"} property value, otherwise
     * element {@code "value"} property is ignored and the initial value is set.
     *
     * @param initialValue
     *            the initial value to set to the value
     * @param defaultValue
     *            the default value to use if the value isn't defined
     * @param elementPropertyType
     *            the type of the element property
     * @param presentationToModel
     *            a function that accepts this component and a property value
     *            and returns a model value
     * @param modelToPresentation
     *            a function that accepts this component and a model value and
     *            returns a property value
     * @param isInitialValueOptional
     *            if {@code isInitialValueOptional} is {@code true} then the
     *            initial value is used only if element has no {@code "value"}
     *            property value, otherwise element {@code "value"} property is
     *            ignored and the initial value is set
     * @param <P>
     *            the property type
     */
    <P> TextFieldBase(TValue initialValue, TValue defaultValue,
            Class<P> elementPropertyType,
            SerializableBiFunction<TComponent, P, TValue> presentationToModel,
            SerializableBiFunction<TComponent, TValue, P> modelToPresentation,
            boolean isInitialValueOptional) {
        super(VALUE_PROPERTY, defaultValue, elementPropertyType,
                presentationToModel, modelToPresentation);
        if ((getElement().getProperty(VALUE_PROPERTY) == null
                || !isInitialValueOptional)) {
            setPresentationValue(initialValue);
        }
    }

    /**
     * Constructs a new component with the given arguments.
     * <p>
     * If {@code isInitialValueOptional} is {@code true} then the initial value
     * is used only if element has no {@code "value"} property value, otherwise
     * element {@code "value"} property is ignored and the initial value is set.
     *
     * @param initialValue
     *            the initial value to set to the value
     * @param defaultValue
     *            the default value to use if the value isn't defined
     * @param acceptNullValues
     *            whether <code>null</code> is accepted as a model value
     * @param isInitialValueOptional
     *            if {@code isInitialValueOptional} is {@code true} then the
     *            initial value is used only if element has no {@code "value"}
     *            property value, otherwise element {@code "value"} property is
     *            ignored and the initial value is set
     */
    TextFieldBase(TValue initialValue, TValue defaultValue,
            boolean acceptNullValues, boolean isInitialValueOptional) {
        super(VALUE_PROPERTY, defaultValue, acceptNullValues);
        if ((getElement().getProperty(VALUE_PROPERTY) == null
                || !isInitialValueOptional)) {
            setPresentationValue(initialValue);
        }
    }
}
