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
package com.vaadin.flow.component.shared.internal;

import java.io.Serializable;
import java.util.Objects;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.HasEnabled;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.shared.DisableOnClickMode;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * An internal controller for handling disabling a component when it is clicked.
 * Not intended to be used publicly.
 * <p>
 * When {@link #setDisableOnClick(boolean)} is enabled, the component will be
 * immediately disabled upon clicking, both on the client-side and server-side,
 * to prevent multiple clicks or submissions while the server processes the
 * event.
 * <p>
 * This controller requires that the component implements {@link HasEnabled}.
 *
 * @param <C>
 *            Type of the component that uses this controller.
 * @since 24.6
 */
@JsModule("./disableOnClickFunctions.js")
public class DisableOnClickController<C extends Component & HasEnabled>
        implements Serializable {

    private static final String LOADING_INDICATOR_ATTRIBUTE = "disable-on-click-loading-indicator";

    private final C component;
    private boolean disableOnClick = false;
    private DisableOnClickMode disableOnClickMode = DisableOnClickMode.UNTIL_ENABLED;
    private final BeforeClientResponseAction clientUpdate;
    private final BeforeClientResponseAction enable;
    private boolean updatingEnabled = false;
    private boolean disabledByClick = false;
    private boolean clientMayDisableItself = false;
    private String loadingIndicator;

    /**
     * Creates a new controller for the given component.
     *
     * @param component
     *            the component to control, not {@code null}
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public DisableOnClickController(C component) {
        this.component = Objects.requireNonNull(component);
        clientUpdate = new BeforeClientResponseAction(component,
                () -> component.getElement().executeJs(DisableOnClickJs.class)
                        .setDisabled(!component.isEnabled()));
        enable = new BeforeClientResponseAction(component,
                () -> setEnabledInternal(true));

        // The client side shows the loading indicator when clicked. Show it
        // again when the client side element is recreated while the
        // component is still disabled by the click.
        component.addAttachListener(event -> {
            if (disabledByClick && loadingIndicator != null) {
                component.getElement()
                        .executeJs(DisableOnClickLoadingIndicatorJs.class)
                        .showLoadingIndicator();
            }
        });

        ComponentUtil.addListener(component, ClickEvent.class,
                (ComponentEventListener) (event -> {
                    if (isDisableOnClick()) {
                        // Schedule enabling before disabling so that the
                        // component is enabled again before the client-side
                        // disabled property is updated, which results in a
                        // single update with the final state.
                        if (disableOnClickMode == DisableOnClickMode.UNTIL_RESPONSE) {
                            enable.schedule();
                        }
                        setEnabledInternal(false);
                    }
                }));
    }

    /**
     * Sets whether the component should be disabled when clicked.
     * <p>
     * When set to {@code true}, the component will be immediately disabled on
     * the client-side when clicked, preventing further clicks. How long the
     * component stays disabled depends on the current
     * {@link #getDisableOnClickMode() disable on click mode}.
     *
     * @param disableOnClick
     *            whether the component should be disabled when clicked
     */
    public void setDisableOnClick(boolean disableOnClick) {
        this.disableOnClick = disableOnClick;
        if (disableOnClick) {
            // Never reset, the client may still be disabled from a click
            clientMayDisableItself = true;
            component.getElement().setAttribute("disableonclick", "true");
        } else {
            component.getElement().removeAttribute("disableonclick");
        }
    }

    /**
     * Gets whether the component is set to be disabled when clicked.
     *
     * @return whether the component is set to be disabled on click
     */
    public boolean isDisableOnClick() {
        return disableOnClick;
    }

    /**
     * Enables disabling the component when clicked, using the given mode to
     * determine how long the component stays disabled.
     *
     * @param mode
     *            the disable on click mode, not {@code null}
     * @see #setDisableOnClick(boolean)
     * @since 25.4
     */
    public void setDisableOnClick(DisableOnClickMode mode) {
        this.disableOnClickMode = Objects.requireNonNull(mode,
                "DisableOnClickMode must not be null");
        setDisableOnClick(true);
    }

    /**
     * Gets the mode that determines how long the component stays disabled after
     * it has been disabled on click.
     *
     * @return the disable on click mode, not {@code null}
     * @since 25.4
     */
    public DisableOnClickMode getDisableOnClickMode() {
        return disableOnClickMode;
    }

    /**
     * Gets the loading indicator that the component shows while it is disabled
     * on click.
     *
     * @return the loading indicator, or {@code null} if none is shown
     */
    public String getLoadingIndicator() {
        return loadingIndicator;
    }

    /**
     * Sets the loading indicator that the component shows while it is disabled
     * on click. When the component is clicked, the client side sets the value
     * to the {@code loadingIndicator} property of the web component, together
     * with disabling it. The property is cleared when the component is enabled
     * again on the client side. It is set again when the component is attached
     * while it is still disabled by a click. The component's web component must
     * support the {@code loadingIndicator} property.
     *
     * @param loadingIndicator
     *            the loading indicator to show, an empty string to show only a
     *            spinner, or {@code null} to not show a loading indicator
     */
    public void setLoadingIndicator(String loadingIndicator) {
        this.loadingIndicator = loadingIndicator;
        if (loadingIndicator == null) {
            component.getElement().removeAttribute(LOADING_INDICATOR_ATTRIBUTE);
        } else {
            component.getElement().setAttribute(LOADING_INDICATOR_ATTRIBUTE,
                    loadingIndicator);
        }
    }

    /**
     * Gets whether the component is currently disabled because it was clicked
     * while disable on click was turned on. This is no longer the case once the
     * enabled state is set by application code, or the component is enabled
     * again automatically.
     *
     * @return whether the component was disabled by disable on click and has
     *         not been enabled or disabled explicitly since
     * @since 25.4
     */
    public boolean isDisabledByClick() {
        return disabledByClick;
    }

    /**
     * Forces the client-side component's {@code disabled} property to be
     * updated before the response is sent to the client, so that it matches the
     * component's effective enabled state, including whether any parent is
     * disabled. Does nothing if disable on click has never been turned on for
     * the component.
     * <p>
     * This method should be called from the component's
     * {@link HasEnabled#setEnabled} method, after the enabled state has been
     * updated.
     * 
     * @since 25.2.7
     */
    public void onSetEnabled() {
        if (!updatingEnabled) {
            // The enabled state was set explicitly by application code, so
            // don't override it after the round trip.
            enable.cancel();
            disabledByClick = false;
        }
        if (!clientMayDisableItself) {
            return;
        }
        // If the component is disabled and re-enabled during the same round
        // trip, Flow will not detect any changes and the client side component
        // would not be enabled again. The property is updated before the
        // response so that the effective state at that point is used, for
        // example when a parent is disabled or enabled in the same round trip.
        clientUpdate.schedule();
    }

    private void setEnabledInternal(boolean enabled) {
        updatingEnabled = true;
        try {
            component.setEnabled(enabled);
            disabledByClick = !enabled;
        } finally {
            updatingEnabled = false;
        }
    }

    /**
     * The JavaScript that the controller runs in the browser, for
     * {@link com.vaadin.flow.dom.Element#executeJs(Class)}.
     */
    @JsDefinition
    interface DisableOnClickJs extends JsInvokers {

        /**
         * Sets the disabled property of the element.
         *
         * @param disabled
         *            whether the element is disabled
         */
        @JsExpression("this.disabled = $0")
        void setDisabled(boolean disabled);
    }

    /**
     * The JavaScript that the controller runs in the browser to show the
     * loading indicator, for
     * {@link com.vaadin.flow.dom.Element#executeJs(Class)}.
     */
    @JsDefinition
    interface DisableOnClickLoadingIndicatorJs extends JsInvokers {

        /**
         * Shows the loading indicator of the element, if it is configured and
         * the element is disabled, until the element is enabled again.
         */
        @JsExpression("window.Vaadin.Flow.disableOnClick.showLoadingIndicator(this)")
        void showLoadingIndicator();
    }
}
