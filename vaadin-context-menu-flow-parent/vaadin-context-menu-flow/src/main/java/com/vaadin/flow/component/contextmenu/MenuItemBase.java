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
package com.vaadin.flow.component.contextmenu;

import java.io.Serializable;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasAriaLabel;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasEnabled;
import com.vaadin.flow.component.HasText;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.shared.Tooltip.TooltipPosition;
import com.vaadin.flow.component.shared.internal.DisableOnClickController;
import com.vaadin.flow.component.shared.internal.SuppressForbidden;
import com.vaadin.flow.dom.SignalBinding;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.internal.ContentSecurityPolicyViolationReporter;
import com.vaadin.flow.internal.nodefeature.SignalBindingFeature;
import com.vaadin.flow.server.ContentSecurityPolicyViolationException;
import com.vaadin.flow.signals.Signal;

/**
 * Base class for item component used inside {@link ContextMenu}s.
 *
 * @param <C>
 *            the context menu type
 * @param <I>
 *            the menu item type
 * @param <S>
 *            the sub menu type
 * @author Vaadin Ltd.
 * @see MenuItem
 * @since 2.0
 */
@SuppressWarnings("serial")
@Tag("vaadin-context-menu-item")
public abstract class MenuItemBase<C extends ContextMenuBase<C, I, S>, I extends MenuItemBase<C, I, S>, S extends SubMenuBase<C, I, S>>
        extends Component
        implements HasAriaLabel, HasComponents, HasEnabled, HasText {

    private static final String PRIVATE_THEME_ATTRIBUTE = "__theme";

    private final C contextMenu;
    private S subMenu;

    private boolean checkable = false;

    private Set<String> themeNames = new LinkedHashSet<>();

    private final DisableOnClickController<MenuItemBase<C, I, S>> disableOnClickController = new DisableOnClickController<>(
            this);

    /**
     * Default constructor
     *
     * @param contextMenu
     *            the context menu to which this item belongs to
     */
    public MenuItemBase(C contextMenu) {
        this.contextMenu = contextMenu;
        getElement().addEventListener("click", e -> {
            if (checkable) {
                setChecked(!isChecked());
            }
        });
    }

    /**
     * Creates a menu item belonging to the given menu.
     *
     * @param contextMenu
     *            the context menu to which this item belongs to
     * @param contentReset
     *            callback to reset the menu content
     * @since 25.2
     */
    public MenuItemBase(C contextMenu, SerializableRunnable contentReset) {
        this(contextMenu);
    }

    /**
     * Gets the context menu component that this item belongs to.
     *
     * @return the context-menu component
     */
    public C getContextMenu() {
        return contextMenu;
    }

    /**
     * Gets the sub menu API for this menu item. Adding content to the returned
     * sub menu makes this component a parent item which opens the sub menu
     * overlay. When the sub menu has no content, it won't be rendered.
     *
     * @return the sub menu that can be opened via this item
     */
    public S getSubMenu() {
        if (subMenu == null) {
            subMenu = createSubMenu();
        }
        return subMenu;
    }

    /**
     * Gets whether this item has a sub menu attached to it or not.
     *
     * @return {@code true} if this component has a sub menu with content inside
     *         it, {@code false} otherwise
     * @see #getSubMenu()
     */
    public boolean isParentItem() {
        return getSubMenu().getChildren().findAny().isPresent();
    }

    /**
     * Sets the checkable state of this menu item. A checkable item toggles a
     * checkmark icon when clicked. Changes in the checked state can be handled
     * in the item's click handler with {@link #isChecked()}.
     * <p>
     * Setting a checked item un-checkable also makes it un-checked.
     *
     * @param checkable
     *            {@code true} to enable toggling the checked-state of this menu
     *            item by clicking, {@code false} to disable it.
     * @throws IllegalStateException
     *             if setting a parent item checkable
     */
    public void setCheckable(boolean checkable) {
        if (checkable && isParentItem()) {
            throw new IllegalStateException(
                    "A checkable item cannot have a sub menu");
        }
        this.checkable = checkable;
        if (!checkable) {
            setChecked(false);
        }
    }

    /**
     * Gets whether this item toggles a checkmark icon when clicked.
     *
     * @return the checkable state of the item
     * @see #setCheckable(boolean)
     */
    public boolean isCheckable() {
        return checkable;
    }

    /**
     * Sets the checked state of this item. A checked item displays a checkmark
     * icon next to it. The checked state is also toggled by clicking the item.
     * <p>
     * Note that the item needs to be explicitly set as checkable via
     * {@link #setCheckable(boolean)} in order to check it.
     *
     * @param checked
     *            {@code true} to check this item, {@code false} to un-check it
     * @throws IllegalStateException
     *             if trying to check the item when it's checkable
     */
    public void setChecked(boolean checked) {
        if (isChecked() == checked) {
            return;
        }

        if (!checkable && checked) {
            throw new IllegalStateException(
                    "Trying to set a non-checkable menu item checked. "
                            + "Use setCheckable() to make the item checkable first.");
        }

        getElement().setProperty("_checked", checked);

        // A menu that stays open after a click (keepOpen) does not re-render
        // its items, so the connector toggles the checkmark attribute directly.
        runBeforeClientResponseWhenAttached(() -> getUI().orElseThrow()
                .getPage().executeModuleJs(ContextMenuConnectorJs.class)
                .setChecked(getElement(), checked));
    }

    /**
     * Gets the checked state of this item. The item can be checked and
     * un-checked with {@link #setChecked(boolean)} or by clicking it when it is
     * checkable. A checked item displays a checkmark icon inside it.
     *
     * @return {@code true} if the item is checked, {@code false} otherwise
     * @see #setCheckable(boolean)
     * @see #setChecked(boolean)
     */
    public boolean isChecked() {
        return getElement().getProperty("_checked", false);
    }

    /**
     * Sets the keep open state of this menu item. An item that marked as keep
     * open prevents menu from closing when clicked.
     *
     * @param keepOpen
     *            {@code true} to enable keeping the menu open when toggle this
     *            item selection, {@code false} to disable it.
     * @since 24.2
     */
    public void setKeepOpen(boolean keepOpen) {
        if (keepOpen && isParentItem()) {
            throw new IllegalStateException(
                    "A keepOpen item cannot have a sub menu");
        }

        getElement().setProperty("_keepOpen", keepOpen);
    }

    /**
     * Gets whether clicking this item keeps the menu open.
     *
     * @return the keep open state of the item
     * @see #setKeepOpen(boolean)
     * @since 24.2
     */
    public boolean isKeepOpen() {
        return getElement().getProperty("_keepOpen", false);
    }

    /**
     * Sets whether the item should be disabled when clicked.
     * <p>
     * When set to {@code true}, the item will be immediately disabled on the
     * client-side when clicked, preventing further clicks until re-enabled from
     * the server-side.
     * <p>
     * When the enabled state is bound to a signal, the disable on click feature
     * can not be used. Disable on click requires the component to automatically
     * manage the enabled state, however changes to the state can not be
     * synchronized back to the signal due to {@link #bindEnabled(Signal)} only
     * supporting one-way bindings.
     *
     * @param disableOnClick
     *            whether the item should be disabled when clicked
     * @throws IllegalStateException
     *             if the enabled state is already bound to a signal
     * @since 24.6
     */
    public void setDisableOnClick(boolean disableOnClick) {
        boolean hasEnabledBinding = getElement().getNode()
                .getFeatureIfInitialized(SignalBindingFeature.class)
                .map(feature -> feature
                        .hasBinding(SignalBindingFeature.ENABLED))
                .orElse(false);
        if (disableOnClick && hasEnabledBinding) {
            throw new IllegalStateException(
                    "Disable on click is not supported when the enabled state is bound to a signal. ");
        }
        disableOnClickController.setDisableOnClick(disableOnClick);
    }

    /**
     * Gets whether the item is set to be disabled when clicked.
     *
     * @return whether the item is set to be disabled on click
     * @since 24.6
     */
    public boolean isDisableOnClick() {
        return disableOnClickController.isDisableOnClick();
    }

    boolean isDisabledByClick() {
        return disableOnClickController.isDisabledByClick();
    }

    @Override
    public void setEnabled(boolean enabled) {
        HasComponents.super.setEnabled(enabled);
        disableOnClickController.onSetEnabled();
    }

    /**
     * {@inheritDoc}
     * <p>
     * When the disable on click feature is active, the enabled state can not be
     * bound to a signal. Disable on click requires the component to
     * automatically manage the enabled state, however changes to the state can
     * not be synchronized back to the signal due to
     * {@link #bindEnabled(Signal)} only supporting one-way bindings.
     *
     * @return a {@link SignalBinding} that can be used to register
     *         {@link SignalBinding#onChange(com.vaadin.flow.function.SerializableConsumer)
     *         onChange} callbacks
     * @throws IllegalStateException
     *             if disable-on-click is active
     * @since 25.1
     */
    @Override
    public SignalBinding<Boolean> bindEnabled(Signal<Boolean> enabledSignal) {
        if (isDisableOnClick()) {
            throw new IllegalStateException(
                    "Binding the enabled state to a signal is not supported when disable on click is active. ");
        }
        return HasComponents.super.bindEnabled(enabledSignal);
    }

    /**
     * Adds one or more theme names to this item. Multiple theme names can be
     * specified by using multiple parameters.
     *
     * @param themeNames
     *            the theme name or theme names to be added to the item
     * @since 22.0
     */
    public void addThemeNames(String... themeNames) {
        this.themeNames.addAll(Arrays.asList(themeNames));
        setThemeName();
    }

    /**
     * Removes one or more theme names from this item. Multiple theme names can
     * be specified by using multiple parameters.
     *
     * @param themeNames
     *            the theme name or theme names to be removed from the item
     * @since 22.0
     */
    public void removeThemeNames(String... themeNames) {
        this.themeNames.removeAll(Arrays.asList(themeNames));
        setThemeName();
    }

    /**
     * Checks if the item has the given theme name.
     *
     * @param themeName
     *            the theme name to check for
     * @return <code>true</code> if the item has the given theme name,
     *         <code>false</code> otherwise
     * @since 22.0
     */
    public boolean hasThemeName(String themeName) {
        return themeNames.contains(themeName);
    }

    private void setThemeName() {
        String themeName = themeNames.stream().collect(Collectors.joining(" "));
        if (themeName != null) {
            getElement().setProperty(PRIVATE_THEME_ATTRIBUTE, themeName);
        } else {
            getElement().removeProperty(PRIVATE_THEME_ATTRIBUTE);
        }
    }

    /**
     * Sets the tooltip text for this menu item. Setting {@code null} or an
     * empty text removes the tooltip from the item.
     *
     * @param tooltipText
     *            the tooltip text to set for the item, or {@code null} to clear
     *            it
     * @see #setTooltipPosition(TooltipPosition)
     * @since 25.2
     */
    public void setTooltipText(String tooltipText) {
        ensureTooltipElement();
        getElement().setProperty("tooltip", tooltipText);
    }

    /**
     * Sets the tooltip position for this menu item, overriding the default.
     * Items with a sub-menu default to {@code start} so the tooltip doesn't
     * overlap the opening sub-menu; all other items, including disabled ones,
     * default to {@code end}.
     *
     * @param position
     *            the tooltip position, or {@code null} to clear it and use the
     *            default
     * @see #setTooltipText(String)
     * @since 25.2
     */
    public void setTooltipPosition(TooltipPosition position) {
        getElement().setProperty("tooltipPosition",
                position != null ? position.getPosition() : null);
    }

    protected void ensureTooltipElement() {
        contextMenu.ensureTooltipElement();
    }

    protected abstract S createSubMenu();

    /**
     * Runs the given JavaScript on the element of this menu item before the
     * next response, once the item is attached.
     * <p>
     * The JavaScript is sent to the browser as a string, which the browser
     * compiles and a Content Security Policy without <code>unsafe-eval</code>
     * blocks. The call is reported as soon as this method is called: in the
     * strict CSP mode it throws a
     * {@link ContentSecurityPolicyViolationException}.
     *
     * @param expression
     *            the JavaScript expression to run
     * @param parameters
     *            the parameters of the expression
     * @deprecated Declare the JavaScript in a
     *             {@link com.vaadin.flow.js.JsInvokers} interface and call it
     *             with {@link com.vaadin.flow.dom.Element#executeJs(Class)}
     *             instead. This method will be removed in a future release.
     * @since 22.0
     */
    @Deprecated(since = "25.4", forRemoval = true)
    protected void executeJsWhenAttached(String expression,
            Serializable... parameters) {
        ContentSecurityPolicyViolationReporter.reportStringJavaScript();
        runBeforeClientResponseWhenAttached(
                () -> executeStringJavaScript(expression, parameters));
    }

    @SuppressForbidden
    private void executeStringJavaScript(String expression,
            Serializable... parameters) {
        getElement().executeJs(expression, parameters);
    }

    private void runBeforeClientResponseWhenAttached(
            SerializableRunnable command) {
        getElement().getNode().runWhenAttached(
                ui -> ui.beforeClientResponse(this, context -> command.run()));
    }
}
