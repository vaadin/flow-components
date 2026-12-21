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

import java.lang.reflect.Array;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import com.vaadin.flow.component.HasTheme;
import com.vaadin.flow.component.shared.internal.SignalBindingUtil;
import com.vaadin.flow.dom.SignalBinding;
import com.vaadin.flow.signals.Signal;

/**
 * Mixin interface that allows adding and removing typed theme variants to /
 * from a component
 *
 * @param <TVariantEnum>
 *            The specific theme variant enum type
 * @since 23.2
 */
public interface HasThemeVariant<TVariantEnum extends ThemeVariant>
        extends HasTheme {
    /**
     * Adds theme variants to the component.
     *
     * @param variants
     *            theme variants to add
     */
    @SuppressWarnings("unchecked")
    default void addThemeVariants(TVariantEnum... variants) {
        getThemeNames().addAll(
                Stream.of(variants).map(TVariantEnum::getVariantName).toList());
    }

    /**
     * Removes theme variants from the component.
     *
     * @param variants
     *            theme variants to remove
     */
    @SuppressWarnings("unchecked")
    default void removeThemeVariants(TVariantEnum... variants) {
        getThemeNames().removeAll(
                Stream.of(variants).map(TVariantEnum::getVariantName).toList());
    }

    /**
     * Adds or removes the given theme variant for this component.
     *
     * @param variant
     *            the theme variant to add or remove, not <code>null</code>
     * @param set
     *            <code>true</code> to add the theme variant, <code>false</code>
     *            to remove it
     * @since 25.0
     */
    default void setThemeVariant(TVariantEnum variant, boolean set) {
        Objects.requireNonNull(variant, "Theme variant must not be null");
        // A plain varargs call would pass a ThemeVariant[], which the bridge
        // method of an addThemeVariants or removeThemeVariants override fails
        // to cast to the concrete variant array type
        @SuppressWarnings("unchecked")
        TVariantEnum[] variants = (TVariantEnum[]) Array
                .newInstance(variant.getClass(), 1);
        variants[0] = variant;
        if (set) {
            addThemeVariants(variants);
        } else {
            removeThemeVariants(variants);
        }
    }

    /**
     * Sets the theme variants of this component. This method overwrites any
     * previous set theme variants.
     *
     * @param variants
     *            the theme variants to set
     * @since 25.0
     */
    @SuppressWarnings("unchecked")
    default void setThemeVariants(TVariantEnum... variants) {
        getThemeNames().clear();
        addThemeVariants(variants);
    }

    /**
     * Adds or removes the given theme variants for this component.
     *
     * @param set
     *            <code>true</code> to add the theme variants,
     *            <code>false</code> to remove them
     * @param variants
     *            the theme variants to add or remove
     * @since 25.0
     */
    @SuppressWarnings("unchecked")
    default void setThemeVariants(boolean set, TVariantEnum... variants) {
        if (set) {
            addThemeVariants(variants);
        } else {
            removeThemeVariants(variants);
        }
    }

    /**
     * Binds the presence of the given theme variant to a {@link Signal}. This
     * is a shortcut for calling {@link HasTheme#bindThemeName(String, Signal)}
     * with the variant name.
     *
     * @param variant
     *            the theme variant to bind, not {@code null} or blank
     * @param signal
     *            the boolean signal to bind to, not {@code null}
     * @return a {@link SignalBinding} that can be used to register
     *         {@link SignalBinding#onChange(com.vaadin.flow.function.SerializableConsumer)
     *         onChange} callbacks
     * @see HasTheme#bindThemeName(String, Signal)
     * @since 25.1
     */
    default SignalBinding<Boolean> bindThemeVariant(TVariantEnum variant,
            Signal<Boolean> signal) {
        return bindThemeName(variant.getVariantName(), signal);
    }

    /**
     * Binds the theme variants of this component to a {@link Signal} so that
     * the theme list is dynamically updated to match the signal's value. Only
     * one group binding is allowed per component.
     * <p>
     * This is a typed variant of {@link HasTheme#bindThemeNames(Signal)} that
     * works with theme variant enums instead of raw theme name strings.
     *
     * @param variants
     *            the signal providing the list of theme variants, not
     *            {@code null}
     * @return a {@link SignalBinding} that can be used to register
     *         {@link SignalBinding#onChange(com.vaadin.flow.function.SerializableConsumer)
     *         onChange} callbacks
     * @see HasTheme#bindThemeNames(Signal)
     * @since 25.2
     */
    default SignalBinding<List<TVariantEnum>> bindThemeVariants(
            Signal<List<TVariantEnum>> variants) {
        return SignalBindingUtil.mapBinding(
                variants, list -> list.stream()
                        .map(TVariantEnum::getVariantName).toList(),
                this::bindThemeNames);
    }
}
