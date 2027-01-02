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
package com.vaadin.flow.component.customfield;

import java.util.Objects;
import java.util.stream.Stream;

import org.slf4j.LoggerFactory;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Focusable;
import com.vaadin.flow.component.HasTheme;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.shared.HasValidationProperties;
import com.vaadin.flow.component.shared.InputField;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.SignalBinding;
import com.vaadin.flow.signals.Signal;

/**
 * A {@link HasValue} whose UI content can be constructed by the user, enabling
 * the creation of e.g. form fields by composing Vaadin components.
 * Customization of both the visual presentation and the logic of the field is
 * possible.
 * <p>
 * Subclasses must implement {@link #generateModelValue()} and
 * AbstractField{@link #setPresentationValue(Object)}.
 *
 * @param <T>
 *            field value type
 * @since 1.0
 */
@Tag("vaadin-custom-field")
@NpmPackage(value = "@vaadin/custom-field", version = "25.5.0-alpha1")
@JsModule("@vaadin/custom-field/src/vaadin-custom-field.js")
public abstract class CustomField<T> extends AbstractField<CustomField<T>, T>
        implements Focusable<CustomField<T>>,
        InputField<AbstractField.ComponentValueChangeEvent<CustomField<T>, T>, T>,
        HasTheme, HasValidationProperties {

    /**
     * Default constructor.
     */
    public CustomField() {
        this(null);
    }

    /**
     * Constructs a new custom field.
     *
     * @param defaultValue
     *            The initial value for the field. Will also be used by
     *            {@link #getEmptyValue()}.
     * @see AbstractField#AbstractField(Object)
     */
    public CustomField(T defaultValue) {
        this(defaultValue, false);
    }

    /**
     * Constructs a new custom field.
     *
     * @param defaultValue
     *            The initial value for the field. Will also be used by
     *            {@link #getEmptyValue()}.
     * @param manualValueUpdate
     *            when {@code true} the component does not automatically update
     *            its value when one of the contained fields changes. This
     *            allows controlling manually when the value is updated, which
     *            can be done by calling {@link #updateValue()}. {@code false}
     *            by default.
     *
     * @see AbstractField#AbstractField(Object)
     * @since 24.9
     */
    public CustomField(T defaultValue, boolean manualValueUpdate) {
        super(defaultValue);
        if (!manualValueUpdate) {
            // Automatically update the value when a contained field changes
            getElement().addEventListener("change", e -> this.updateValue());
        }
        getElement().setProperty("manualValidation", true);
    }

    /**
     * This method should return the value of the field, based on value of the
     * internal fields.
     *
     * @return new value of the field.
     */
    protected abstract T generateModelValue();

    /**
     * This method should be implemented to set the value of the fields
     * contained in this custom field according to the value of the parameter.
     * It can also be use to show the value to the user in some way, like
     * placing it in an element contained on the field.
     * <p>
     * {@inheritDoc}
     *
     * @param newPresentationValue
     *            The new presentation value.
     */
    @Override
    protected abstract void setPresentationValue(T newPresentationValue);

    /**
     * Regenerates the value by calling {@link #generateModelValue()} and
     * updates the model. If the value is different than the current one, a
     * {@link ValueChangeEvent} will be generated with
     * {@link ValueChangeEvent#isFromClient()} set to <code>true</code>
     *
     * <p>
     * This method is called when the webcomponent generates a <b>changed</b>
     * event, typically in response to a change made by the user in one of the
     * contained fields.
     *
     * <p>
     * Custom implementations of this method <b>must</b> call
     * {@link #setModelValue(Object, boolean)} with the updated model value.
     * Subclasses can call this method when the model value needs to be
     * regenerated and updated.
     */
    protected void updateValue() {
        // The second parameter is true since this method is called in response
        // to a change event from the client.
        setModelValue(generateModelValue(), true);
    }

    /**
     * Adds the given components as children of this component.
     *
     * @param components
     *            the components to add
     * @since 2.0
     */
    protected void add(Component... components) {
        Objects.requireNonNull(components, "Components should not be null");
        for (Component component : components) {
            Objects.requireNonNull(component,
                    "Component to add cannot be null");
            getElement().appendChild(component.getElement());
        }
    }

    /**
     * Removes the given child components from this component.
     *
     * @param components
     *            the components to remove
     * @throws IllegalArgumentException
     *             if any of the components is not a child of this component
     * @since 2.0
     */
    protected void remove(Component... components) {
        Objects.requireNonNull(components, "Components should not be null");
        for (Component component : components) {
            Objects.requireNonNull(component,
                    "Component to remove cannot be null");
            Element parent = component.getElement().getParent();
            if (parent == null) {
                LoggerFactory.getLogger(CustomField.class).debug(
                        "Remove of a component with no parent does nothing.");
                return;
            }
            if (getElement().equals(parent)) {
                getElement().removeChild(component.getElement());
            } else {
                throw new IllegalArgumentException("The given component ("
                        + component + ") is not a child of this component");
            }
        }
    }

    /**
     * Gets the label for the field.
     *
     * @return the {@code label} property from the webcomponent
     */
    @Override
    public String getLabel() {
        return getElement().getProperty("label", null);
    }

    /**
     * Sets the label for the field.
     *
     * @param label
     *            value for the {@code label} property in the webcomponent
     */
    @Override
    public void setLabel(String label) {
        getElement().setProperty("label", label);
    }

    /**
     * Sets the read-only state of this custom field.
     * <p>
     * This sets or removes the {@code readonly} attribute on the custom field
     * element for styling purposes. It does not change the read-only state of
     * the individual field components inside the custom field; set those
     * components read-only separately.
     *
     * @param readOnly
     *            whether the custom field is read-only
     */
    @Override
    public void setReadOnly(boolean readOnly) {
        getElement().setAttribute("readonly", readOnly);
    }

    /**
     * Gets the read-only state of this custom field.
     *
     * @return {@code true} if the {@code readonly} attribute is present,
     *         {@code false} otherwise
     */
    @Override
    public boolean isReadOnly() {
        return getElement().hasAttribute("readonly");
    }

    /**
     * Binds a signal to the {@code readonly} attribute of this custom field.
     * <p>
     * As with {@link #setReadOnly(boolean)}, this does not change the read-only
     * state of the individual field components inside the custom field.
     *
     * @param readOnlySignal
     *            the signal to bind, not {@code null}
     * @return the binding
     */
    @Override
    public SignalBinding<Boolean> bindReadOnly(Signal<Boolean> readOnlySignal) {
        return getElement().bindAttributeBoolean("readonly", readOnlySignal);
    }

    /**
     * Adds theme variants to the component.
     *
     * @param variants
     *            theme variants to add
     * @since 23.1
     */
    public void addThemeVariants(CustomFieldVariant... variants) {
        getThemeNames().addAll(Stream.of(variants)
                .map(CustomFieldVariant::getVariantName).toList());
    }

    /**
     * Removes theme variants from the component.
     *
     * @param variants
     *            theme variants to remove
     * @since 23.1
     */
    public void removeThemeVariants(CustomFieldVariant... variants) {
        getThemeNames().removeAll(Stream.of(variants)
                .map(CustomFieldVariant::getVariantName).toList());
    }
}
