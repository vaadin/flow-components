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
package com.vaadin.flow.component.icon;

import java.util.Locale;

import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.shared.internal.BundledIn;
import com.vaadin.flow.component.shared.internal.ReactBundle;
import com.vaadin.flow.dom.ElementConstants;
import com.vaadin.flow.dom.SignalBinding;
import com.vaadin.flow.signals.Signal;

/**
 * Component for displaying an icon from the
 * <a href="https://vaadin.com/icons">Vaadin Icons</a> collection.
 *
 * @author Vaadin Ltd
 * @see VaadinIcon
 * @since 1.0
 */
@NpmPackage(value = "@vaadin/icons", version = "25.5.0-alpha1")
@BundledIn(ReactBundle.CORE)
@JsModule("@vaadin/icons/vaadin-iconset.js")
public class Icon extends AbstractIcon<Icon> {

    private static final String ICON_ATTRIBUTE_NAME = "icon";
    private static final String VAADIN_ICON_COLLECTION_NAME = "vaadin";
    private static final String STYLE_FILL = "fill";

    /**
     * Creates an empty Icon.
     */
    public Icon() {
    }

    /**
     * Creates an Icon component that displays the given icon from
     * {@link VaadinIcon}.
     *
     * @param icon
     *            the icon to display
     */
    public Icon(VaadinIcon icon) {
        setIcon(icon);
    }

    /**
     * Creates an Icon component that displays the icon from the given signal.
     * <p>
     * The icon is kept synchronized with the signal value while the component
     * is attached. When the component is detached, signal value changes have no
     * effect.
     *
     * @param iconSignal
     *            the signal providing the icon to display
     * @see #bindIcon(Signal)
     * @since 25.1
     */
    public Icon(Signal<VaadinIcon> iconSignal) {
        bindIcon(iconSignal);
    }

    /**
     * Creates an Icon component that displays the given icon from vaadin-icons
     * collection.
     *
     * @param icon
     *            the icon name
     * @since 2.1
     */
    public Icon(String icon) {
        setIcon(icon);
    }

    /**
     * Creates an Icon component that displays the given {@code icon} from the
     * given {@code collection}.
     *
     * If you want to use a custom {@code <vaadin-iconset>} -based icon set, you
     * also need to add a dependency and an import for it, example:
     *
     * <pre>
     * <code>
     * &#64;NpmPackage(value = "custom-icons", version = "1.0.0")
     * &#64;JsModule("custom-icons/iconset.js")
     * public class MyView extends Div {
     * </code>
     * </pre>
     *
     * @param collection
     *            the icon collection
     * @param icon
     *            the icon name
     */
    public Icon(String collection, String icon) {
        setIcon(collection, icon);
    }

    /**
     * Sets the icon to the given icon.
     * <p>
     * If the icon name contains a ":", the first part is used as the collection
     * and the second part as the icon name. If the icon name does not contain a
     * ":", the current collection is used (vaadin by default).
     *
     * @param icon
     *            the icon name
     * @since 24.4
     */
    public void setIcon(String icon) {
        if (icon.contains(":")) {
            String[] parts = icon.split(":", 2);
            setIcon(parts[0], parts[1]);
        } else {
            String collection = getCollection();
            if (collection == null) {
                collection = VAADIN_ICON_COLLECTION_NAME;
            }
            setIcon(collection, icon);
        }
    }

    /**
     * Sets the icon to the given Vaadin icon.
     *
     * @param icon
     *            the icon name
     * @since 24.4
     */
    public void setIcon(VaadinIcon icon) {
        setIcon(VAADIN_ICON_COLLECTION_NAME, normalizeIcon(icon));
    }

    /**
     * Binds the given signal to the icon of the component.
     * <p>
     * The icon is set immediately with the current signal value when the
     * binding is created, and is kept synchronized with any subsequent signal
     * value changes while the component is in attached state. When the
     * component is in detached state, signal value changes have no effect.
     * <p>
     * While a signal is bound, any attempt to set the icon manually through
     * {@link #setIcon(VaadinIcon)} throws a
     * {@link com.vaadin.flow.signals.BindingActiveException}.
     *
     * @param signal
     *            the signal to bind the icon to, not {@code null}
     * @return a {@link SignalBinding} that can be used to register
     *         {@link SignalBinding#onChange(com.vaadin.flow.function.SerializableConsumer)
     *         onChange} callbacks
     * @see #setIcon(VaadinIcon)
     * @see com.vaadin.flow.dom.Element#bindAttribute(String, Signal)
     * @since 25.1
     */
    public SignalBinding<String> bindIcon(Signal<VaadinIcon> signal) {
        return getElement().bindAttribute(ICON_ATTRIBUTE_NAME,
                signal == null ? null
                        : signal.map(icon -> VAADIN_ICON_COLLECTION_NAME + ":"
                                + normalizeIcon(icon)));
    }

    /**
     * Gets the full icon name, including the collection.
     *
     * @return the icon name or {@code null} if no icon is set
     * @since 24.4
     */
    public String getIcon() {
        return getElement().getAttribute(ICON_ATTRIBUTE_NAME);
    }

    /**
     * Sets the icon to the given {@code icon} from the given
     * {@code collection}.
     *
     * If you want to use a custom {@code <vaadin-iconset>} -based icon set, you
     * also need to add a dependency and an import for it, example:
     *
     * <pre>
     * <code>
     * &#64;NpmPackage(value = "custom-icons", version = "1.0.0")
     * &#64;JsModule("custom-icons/iconset.js")
     * public class MyView extends Div {
     * </code>
     * </pre>
     *
     * @param collection
     *            the icon collection
     * @param icon
     *            the icon name
     * @since 24.4
     */
    public void setIcon(String collection, String icon) {
        getElement().setAttribute(ICON_ATTRIBUTE_NAME, collection + ':' + icon);
    }

    /**
     * Gets the collection of the icon (the part before {@literal :}).
     *
     * @return the collection of the icon or {@code null} if no collection is
     *         set
     * @since 24.4
     */
    public String getCollection() {
        String icon = getIcon();
        if (icon != null && icon.contains(":")) {
            return icon.substring(0, icon.indexOf(':'));
        }
        return null;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Sets both the {@code fill} and {@code color} CSS properties so that the
     * color applies to icons that use filled paths as well as icons that use
     * stroked paths (which rely on {@code currentColor}).
     */
    @Override
    public void setColor(String color) {
        if (color == null) {
            getStyle().remove(STYLE_FILL);
            getStyle().remove(ElementConstants.STYLE_COLOR);
        } else {
            getStyle().set(STYLE_FILL, color);
            getStyle().set(ElementConstants.STYLE_COLOR, color);
        }
    }

    @Override
    public String getColor() {
        return getStyle().get(STYLE_FILL);
    }

    private static String normalizeIcon(VaadinIcon icon) {
        return icon.name().toLowerCase(Locale.ENGLISH).replace('_', '-');
    }
}
