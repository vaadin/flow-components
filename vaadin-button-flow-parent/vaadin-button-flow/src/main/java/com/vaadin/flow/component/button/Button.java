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
package com.vaadin.flow.component.button;

import java.io.IOException;
import java.util.Objects;

import com.vaadin.experimental.Feature;
import com.vaadin.experimental.FeatureFlags;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.ClickNotifier;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.Focusable;
import com.vaadin.flow.component.HasAriaLabel;
import com.vaadin.flow.component.HasEnabled;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.HasText;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.ShortcutRegistration;
import com.vaadin.flow.component.SignalPropertySupport;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.download.Download;
import com.vaadin.flow.component.download.DownloadTarget;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.shared.DisableOnClickMode;
import com.vaadin.flow.component.shared.HasPrefix;
import com.vaadin.flow.component.shared.HasSuffix;
import com.vaadin.flow.component.shared.HasThemeVariant;
import com.vaadin.flow.component.shared.HasTooltip;
import com.vaadin.flow.component.shared.internal.DisableOnClickController;
import com.vaadin.flow.dom.DisabledUpdateMode;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.SignalBinding;
import com.vaadin.flow.internal.nodefeature.SignalBindingFeature;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.streams.DownloadEvent;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.signals.Signal;

/**
 * The Button component allows users to perform actions. It comes in several
 * different style variants, and supports icons in addition to text labels.
 *
 * @author Vaadin Ltd
 * @since 1.0
 */
@Tag("vaadin-button")
@NpmPackage(value = "@vaadin/button", version = "25.5.0-alpha1")
@JsModule("@vaadin/button/src/vaadin-button.js")
public class Button extends Component
        implements ClickNotifier<Button>, Focusable<Button>, HasAriaLabel,
        HasEnabled, HasPrefix, HasSize, HasStyle, HasSuffix, HasText,
        HasThemeVariant<ButtonVariant>, HasTooltip {

    private final Text textNode = new Text("");
    private Component iconComponent;
    private boolean iconAfterText;
    private final DisableOnClickController<Button> disableOnClickController = new DisableOnClickController<>(
            this);
    private boolean disableOnClickLoadingSpinnerVisible;
    private DownloadHandler downloadHandler;
    private DownloadTarget downloadTarget = DownloadTarget.SAVE_AS_FILE;
    private Registration downloadRegistration;

    private final SignalPropertySupport<String> textSupport = SignalPropertySupport
            .create(this, this::textChangeHandler);

    /**
     * Default constructor. Creates an empty button.
     */
    public Button() {
    }

    /**
     * Creates a button with a text inside.
     *
     * @param text
     *            the text inside the button
     * @see #setText(String)
     */
    public Button(String text) {
        this();
        setText(text);
    }

    /**
     * Creates a button with a text bound to a signal.
     *
     * @param textSignal
     *            the signal of text value
     * @since 25.1
     */
    public Button(Signal<String> textSignal) {
        this();
        bindText(textSignal);
    }

    /**
     * Creates a button with an icon inside.
     *
     * @param icon
     *            the icon inside the button
     * @see #setIcon(Component)
     */
    public Button(Component icon) {
        this();
        setIcon(icon);
    }

    /**
     * Creates a button with a text and an icon inside.
     * <p>
     * Use {@link #setIconAfterText(boolean)} to change the order of the text
     * and the icon.
     *
     * @param text
     *            the text inside the button
     * @param icon
     *            the icon inside the button
     * @see #setText(String)
     * @see #setIcon(Component)
     */
    public Button(String text, Component icon) {
        this();
        setIcon(icon);
        setText(text);
    }

    /**
     * Creates a button with an icon and a text bound to a signal.
     *
     * @param textSignal
     *            the signal of text value
     * @param icon
     *            the icon inside the button
     * @since 25.1
     */
    public Button(Signal<String> textSignal, Component icon) {
        this();
        setIcon(icon);
        bindText(textSignal);
    }

    /**
     * Creates a button with a text and a listener for click events.
     *
     * @param text
     *            the text inside the button
     * @param clickListener
     *            the event listener for click events
     * @see #setText(String)
     * @see #addClickListener(ComponentEventListener)
     */
    public Button(String text,
            ComponentEventListener<ClickEvent<Button>> clickListener) {
        this();
        setText(text);
        addClickListener(clickListener);
    }

    /**
     * Creates a button with a text bound to a signal and a listener for click
     * events.
     *
     * @param textSignal
     *            the signal of text value
     * @param clickListener
     *            the event listener for click events
     * @since 25.1
     */
    public Button(Signal<String> textSignal,
            ComponentEventListener<ClickEvent<Button>> clickListener) {
        this();
        bindText(textSignal);
        addClickListener(clickListener);
    }

    /**
     * Creates a button with a text and a handler that produces content to
     * deliver to the given target when the button is clicked.
     *
     * @param text
     *            the text inside the button
     * @param downloadHandler
     *            the handler that produces the content, not {@code null}
     * @param downloadTarget
     *            where the browser puts the content, not {@code null}
     * @see #setText(String)
     * @see #setDownloadHandler(DownloadHandler)
     * @see #setDownloadTarget(DownloadTarget)
     * @since 25.4
     */
    public Button(String text, DownloadHandler downloadHandler,
            DownloadTarget downloadTarget) {
        this();
        setText(text);
        setDownloadTarget(downloadTarget);
        setDownloadHandler(Objects.requireNonNull(downloadHandler,
                "downloadHandler must not be null"));
    }

    /**
     * Creates a button with an icon and a listener for click events.
     *
     * @param icon
     *            the icon inside the button
     * @param clickListener
     *            the event listener for click events
     * @see #setIcon(Component)
     * @see #addClickListener(ComponentEventListener)
     */
    public Button(Component icon,
            ComponentEventListener<ClickEvent<Button>> clickListener) {
        this();
        setIcon(icon);
        addClickListener(clickListener);
    }

    /**
     * Create a button with a text, an icon and a listener for click events.
     *
     * @param text
     *            the text inside the button
     * @param icon
     *            the icon inside the button
     * @param clickListener
     *            the event listener for click events
     * @see #setText(String)
     * @see #setIcon(Component)
     * @see #addClickListener(ComponentEventListener)
     */
    public Button(String text, Component icon,
            ComponentEventListener<ClickEvent<Button>> clickListener) {
        this();
        setIcon(icon);
        setText(text);
        addClickListener(clickListener);
    }

    /**
     * Creates a button with an icon, a text bound to a signal, and a listener
     * for click events.
     *
     * @param textSignal
     *            the signal of text value
     * @param icon
     *            the icon inside the button
     * @param clickListener
     *            the event listener for click events
     * @since 25.1
     */
    public Button(Signal<String> textSignal, Component icon,
            ComponentEventListener<ClickEvent<Button>> clickListener) {
        this();
        setIcon(icon);
        bindText(textSignal);
        addClickListener(clickListener);
    }

    /**
     * Sets the given string as the text content of this component.
     * <p>
     * This method removes any existing text-content and replaces it with the
     * given text.
     * <p>
     * This method also sets or removes this button's <code>theme=icon</code>
     * attribute based on whether this button contains only an icon after this
     * operation or not.
     *
     * @param text
     *            the text content to set, may be <code>null</code> to only
     *            remove existing text
     */
    @Override
    public void setText(String text) {
        textSupport.set(text);
    }

    @Override
    public String getText() {
        return textNode.getText();
    }

    @Override
    public SignalBinding<String> bindText(Signal<String> textSignal) {
        return textSupport.bind(textSignal);
    }

    /**
     * Sets the given component as the icon of this button.
     * <p>
     * Even though you can use almost any component as an icon, some good
     * options are {@code Icon} and {@link Image}.
     * <p>
     * Use {@link #setIconAfterText(boolean)} to change the icon's position
     * relative to the button's text content.
     * <p>
     * This method also sets or removes this button's <code>theme=icon</code>
     * attribute based on whether this button contains only an icon after this
     * operation or not.
     *
     * @param icon
     *            component to be used as an icon, may be <code>null</code> to
     *            only remove the current icon, can't be a text-node
     */
    public void setIcon(Component icon) {
        if (icon != null && icon.getElement().isTextNode()) {
            throw new IllegalArgumentException(
                    "Text node can't be used as an icon.");
        }
        if (iconComponent != null) {
            remove(iconComponent);
        }
        iconComponent = icon;
        if (icon != null) {
            add(icon);
            updateIconSlot();
        }
        updateThemeAttribute();
    }

    /**
     * Gets the component that is defined as the icon of this button.
     *
     * @return the icon of this button, or <code>null</code> if the icon is not
     *         set
     */
    public Component getIcon() {
        return iconComponent;
    }

    /**
     * Sets whether this button's icon should be positioned after it's text
     * content or the other way around.
     * <p>
     * At the element-level, this method determines whether to set
     * {@code slot="prefix"} or {@code slot="suffix"} attribute to the icon.
     * <p>
     * When there is no text content in the button, the icon will not have any
     * slot attribute regardless of this setting.
     *
     * @param iconAfterText
     *            whether the icon should be positioned after the text content
     *            or not
     */
    public void setIconAfterText(boolean iconAfterText) {
        this.iconAfterText = iconAfterText;
        updateIconSlot();
    }

    /**
     * Gets whether this button's icon is positioned after it's text content or
     * the other way around.
     *
     * @return <code>true</code> if this button positions it's icon after it's
     *         text content, <code>false</code> otherwise
     */
    public boolean isIconAfterText() {
        return iconAfterText;
    }

    /**
     * Simulates a click on this button on the server side if it is enabled.
     * Calling this method executes all registered click listeners on the server
     * side, but does not execute possible client side registered listeners.
     *
     * @see #clickInClient()
     */
    public void click() {
        if (isEnabled()) {
            fireEvent(new ClickEvent<>(this, false, 0, 0, 0, 0, 0, 0, false,
                    false, false, false));
        }
    }

    /**
     * Executes a click on this button at the client-side. Calling this method
     * behaves the same as if the user would have clicked on the button.
     *
     * @since 1.3
     */
    public void clickInClient() {
        getElement().callJsFunction("click");
    }

    /**
     * Gets the handler that produces the content delivered when the button is
     * clicked.
     *
     * @return the download handler, or {@code null} if clicking the button does
     *         not deliver any content
     * @see #setDownloadHandler(DownloadHandler)
     * @since 25.4
     */
    public DownloadHandler getDownloadHandler() {
        return downloadHandler;
    }

    /**
     * Sets a handler that produces content to deliver when the button is
     * clicked. By default the content is saved as a file; use
     * {@link #setDownloadTarget(DownloadTarget)} to show it in a new browser
     * tab instead. The download starts in the browser as part of the click, and
     * click listeners still run as usual. Setting a new handler replaces the
     * previous one, and {@code null} stops the button from delivering content.
     * <p>
     * The handler runs only when the browser requests the content, once per
     * click, so you can create the content, file name and response headers at
     * that point. If the handler fails, the browser reports an error instead of
     * saving or showing empty content. Use the transfer callbacks of the
     * handler, for example
     * {@link com.vaadin.flow.server.streams.TransferProgressAwareHandler#whenComplete(com.vaadin.flow.function.SerializableConsumer)
     * whenComplete}, to react on the server when the transfer has finished or
     * failed.
     * <p>
     * The content is only served while the button is attached, visible and
     * enabled, so hiding or removing the button in a click listener makes the
     * download fail. For {@link DownloadTarget#NEW_TAB}, this also means that
     * reloading the tab later fails once the button is gone, for example after
     * the view with the button is closed. The exception is a button with
     * {@link #setDisableOnClick(boolean) disable on click}: it disables itself
     * before the browser requests the content, so the content is also served
     * while the button is disabled by the click. Once the enabled state is set
     * explicitly, for example with {@code setEnabled(false)}, or a parent is
     * disabled, the content is no longer served while the button is disabled.
     * To serve the content regardless of the enabled state, pass
     * {@link DownloadHandler#allowDisabled() handler.allowDisabled()}.
     *
     * <pre>{@code
     * Button export = new Button("Export");
     * export.setDisableOnClick(DisableOnClickMode.UNTIL_RESPONSE);
     * export.setDownloadHandler(
     *         DownloadHandler.fromInputStream(event -> createReport()));
     * }</pre>
     *
     * @param downloadHandler
     *            the handler that produces the content, or {@code null} to not
     *            deliver any content on click
     * @see #setDownloadTarget(DownloadTarget)
     * @since 25.4
     */
    public void setDownloadHandler(DownloadHandler downloadHandler) {
        this.downloadHandler = downloadHandler;
        updateDownloadRegistration();
    }

    /**
     * Gets where the browser puts the content of the
     * {@link #setDownloadHandler(DownloadHandler) download handler} when the
     * button is clicked.
     *
     * @return the download target, not {@code null}; defaults to
     *         {@link DownloadTarget#SAVE_AS_FILE}
     * @see #setDownloadTarget(DownloadTarget)
     * @since 25.4
     */
    public DownloadTarget getDownloadTarget() {
        return downloadTarget;
    }

    /**
     * Sets where the browser puts the content of the
     * {@link #setDownloadHandler(DownloadHandler) download handler} when the
     * button is clicked: saved as a file, which is the default, or shown in a
     * new browser tab. The target is kept when the handler is replaced or
     * cleared.
     * <p>
     * With {@link DownloadTarget#NEW_TAB}, the browser shows the content when
     * it can, for example a PDF or an image, and saves it as a file otherwise.
     * <p>
     * Built-in handlers, such as {@link DownloadHandler#forFile(java.io.File)},
     * always follow the target. A custom handler follows it when it sets the
     * file name with {@link DownloadEvent#fileName(String)}. It does not follow
     * it when it calls {@link DownloadEvent#inline(String)} or
     * {@link DownloadEvent#attachment(String)}, or sets the
     * {@code Content-Disposition} header on the response itself.
     *
     * <pre>{@code
     * Button view = new Button("View invoice");
     * view.setDownloadHandler(DownloadHandler.forFile(invoicePdf));
     * view.setDownloadTarget(DownloadTarget.NEW_TAB);
     * }</pre>
     *
     * @param downloadTarget
     *            where the browser puts the content, not {@code null}
     * @see DownloadTarget
     * @since 25.4
     */
    public void setDownloadTarget(DownloadTarget downloadTarget) {
        this.downloadTarget = Objects.requireNonNull(downloadTarget,
                "downloadTarget must not be null");
        updateDownloadRegistration();
    }

    private void updateDownloadRegistration() {
        if (downloadRegistration != null) {
            downloadRegistration.remove();
            downloadRegistration = null;
        }
        if (downloadHandler == null) {
            return;
        }
        downloadRegistration = Download.onClick(this,
                allowDisabledByClick(downloadHandler), downloadTarget);
    }

    /**
     * Wraps the handler so that it is also served while the button is disabled
     * by disable on click, which happens before the browser requests the file.
     * A button disabled explicitly, or inside a disabled parent, still refuses
     * the request unless the handler itself allows it.
     */
    private DownloadHandler allowDisabledByClick(DownloadHandler delegate) {
        return new DownloadHandler() {
            @Override
            public void handleRequest(VaadinRequest request,
                    VaadinResponse response, VaadinSession session,
                    Element owner) throws IOException {
                delegate.handleRequest(request, response, session, owner);
            }

            @Override
            public void handleDownloadRequest(DownloadEvent event)
                    throws IOException {
                delegate.handleDownloadRequest(event);
            }

            @Override
            public String getUrlPostfix() {
                return delegate.getUrlPostfix();
            }

            @Override
            public boolean isAllowInert() {
                return delegate.isAllowInert();
            }

            @Override
            public DisabledUpdateMode getDisabledUpdateMode() {
                Element parent = Button.this.getElement().getParent();
                if (disableOnClickController.isDisabledByClick()
                        && (parent == null || parent.isEnabled())) {
                    return DisabledUpdateMode.ALWAYS;
                }
                return delegate.getDisabledUpdateMode();
            }
        };
    }

    /**
     * Adds the given components as children of this component.
     * <p>
     * Note that using this method together with convenience methods, such as
     * {@link #setText(String)} and {@link #setIcon(Component)}, may have
     * unexpected results, e.g. in the order of child elements and the result of
     * {@link #getText()}.
     *
     * @param components
     *            the components to add
     */
    private void add(Component... components) {
        assert components != null;
        for (Component component : components) {
            assert component != null;
            getElement().appendChild(component.getElement());
        }
    }

    /**
     * Set the button to be input focused when the page loads.
     *
     * @param autofocus
     *            the boolean value to set
     */
    public void setAutofocus(boolean autofocus) {
        getElement().setProperty("autofocus", autofocus);
    }

    /**
     * Get the state for the auto-focus property of the button.
     * <p>
     * This property is not synchronized automatically from the client side, so
     * the returned value may not be the same as in client side.
     *
     * @return the {@code autofocus} property from the button
     */
    public boolean isAutofocus() {
        return getElement().getProperty("autofocus", false);
    }

    /**
     * Sets whether the button should be disabled when clicked.
     * <p>
     * When set to {@code true}, the button will be immediately disabled on the
     * client-side when clicked, preventing further clicks. How long the button
     * stays disabled depends on the current {@link #getDisableOnClickMode()
     * disable on click mode}. By default, the button stays disabled until it is
     * enabled again by the application. Use
     * {@link #setDisableOnClick(DisableOnClickMode)} to change the mode, for
     * example to enable the button again automatically with the next response
     * after the click.
     * <p>
     * The mode and the loading state set with
     * {@link #setDisableOnClick(DisableOnClickMode, String, boolean)} or its
     * overloads are kept when you turn disable on click off and on again.
     * <p>
     * When the enabled state is bound to a signal, the disable on click feature
     * can not be used. Disable on click requires the component to automatically
     * manage the enabled state, however changes to the state can not be
     * synchronized back to the signal due to {@link #bindEnabled(Signal)} only
     * supporting one-way bindings.
     *
     * @param disableOnClick
     *            whether the button should be disabled when clicked
     * @throws IllegalStateException
     *             if the enabled state is already bound to a signal
     * @since 1.2
     */
    public void setDisableOnClick(boolean disableOnClick) {
        if (disableOnClick) {
            checkNoEnabledBinding();
        }
        disableOnClickController.setDisableOnClick(disableOnClick);
    }

    /**
     * Sets the button to be disabled when clicked, using the given mode to
     * determine how long the button stays disabled:
     * <ul>
     * <li>{@link DisableOnClickMode#UNTIL_ENABLED}: The button stays disabled
     * until it is enabled again by the application. This is the default mode.
     * <li>{@link DisableOnClickMode#UNTIL_RESPONSE}: The button is enabled
     * again automatically with the next response the server sends after the
     * click, normally the response to the request that delivered the click. If
     * you explicitly set the enabled state of the button while the click is
     * handled, the automatic enabling is skipped for that click. See the
     * constant's documentation for how manual push affects this.
     * </ul>
     * <p>
     * Calling this method is equivalent to calling
     * {@link #setDisableOnClick(boolean) setDisableOnClick(true)} after setting
     * the mode. It also turns off any loading state set with
     * {@link #setDisableOnClick(DisableOnClickMode, String, boolean)} or its
     * overloads. The mode is kept when disable on click is later turned off and
     * on again with {@link #setDisableOnClick(boolean)}.
     *
     * @param mode
     *            the disable on click mode, not {@code null}
     * @throws IllegalStateException
     *             if the enabled state is already bound to a signal
     * @see #setDisableOnClick(boolean)
     * @since 25.4
     */
    public void setDisableOnClick(DisableOnClickMode mode) {
        setDisableOnClick(mode, null, false);
    }

    /**
     * Sets the button to be disabled when clicked, using the given mode to
     * determine how long the button stays disabled. Optionally shows a loading
     * spinner while the button is disabled on click. The spinner replaces the
     * content of the button visually. The button keeps its size and its
     * accessible name.
     * <p>
     * See {@link #setDisableOnClick(DisableOnClickMode)} for the available
     * modes.
     *
     * @param mode
     *            the disable on click mode, not {@code null}
     * @param loadingSpinnerVisible
     *            whether to show a loading spinner while the button is disabled
     *            on click
     * @throws IllegalStateException
     *             if the enabled state is already bound to a signal
     * @see #setDisableOnClick(DisableOnClickMode, String, boolean)
     */
    public void setDisableOnClick(DisableOnClickMode mode,
            boolean loadingSpinnerVisible) {
        setDisableOnClick(mode, null, loadingSpinnerVisible);
    }

    /**
     * Sets the button to be disabled when clicked, using the given mode to
     * determine how long the button stays disabled. Shows a loading spinner and
     * a loading text while the button is disabled on click. The spinner and the
     * loading text replace the content of the button, and the button resizes to
     * fit them. The loading text also becomes the accessible name of the
     * button, unless the button has an {@link #setAriaLabel(String) ARIA
     * label}.
     * <p>
     * See {@link #setDisableOnClick(DisableOnClickMode)} for the available
     * modes.
     *
     * @param mode
     *            the disable on click mode, not {@code null}
     * @param loadingText
     *            the text to show while the button is disabled on click, or
     *            {@code null} to show only the spinner
     * @throws IllegalStateException
     *             if the enabled state is already bound to a signal
     * @see #setDisableOnClick(DisableOnClickMode, String, boolean)
     */
    public void setDisableOnClick(DisableOnClickMode mode, String loadingText) {
        setDisableOnClick(mode, loadingText, true);
    }

    /**
     * Sets the button to be disabled when clicked, using the given mode to
     * determine how long the button stays disabled. Also configures the loading
     * state that the button shows while it is disabled on click:
     * <ul>
     * <li>With a loading text, the loading text replaces the content of the
     * button, and the button resizes to fit it. The loading text also becomes
     * the accessible name of the button, unless the button has an
     * {@link #setAriaLabel(String) ARIA label}. The loading spinner is shown
     * next to the text if {@code loadingSpinnerVisible} is {@code true}.
     * <li>Without a loading text, and with {@code loadingSpinnerVisible} set to
     * {@code true}, a loading spinner replaces the content of the button
     * visually, while the button keeps its size and its accessible name.
     * <li>Without a loading text, and with {@code loadingSpinnerVisible} set to
     * {@code false}, the button shows no loading state.
     * </ul>
     * The button leaves the loading state when it is enabled again. It shows
     * the loading state again if it is detached and attached while it is still
     * disabled by the click. To translate the loading text, call this method
     * again with the text for the new locale.
     * <p>
     * This method, as well as the other overloads that take a mode, replaces
     * both the mode and the loading state configuration. Both are kept when
     * disable on click is later turned off and on again with
     * {@link #setDisableOnClick(boolean)}. See
     * {@link #setDisableOnClick(DisableOnClickMode)} for the available modes.
     *
     * @param mode
     *            the disable on click mode, not {@code null}
     * @param loadingText
     *            the text to show while the button is disabled on click, or
     *            {@code null} to show no loading text
     * @param loadingSpinnerVisible
     *            whether to show a loading spinner while the button is disabled
     *            on click
     * @throws IllegalStateException
     *             if the enabled state is already bound to a signal
     */
    public void setDisableOnClick(DisableOnClickMode mode, String loadingText,
            boolean loadingSpinnerVisible) {
        Objects.requireNonNull(mode, "DisableOnClickMode must not be null");
        checkNoEnabledBinding();
        String text = loadingText == null || loadingText.isEmpty() ? null
                : loadingText;
        if (text != null) {
            disableOnClickController.setLoadingIndicator(text);
        } else {
            disableOnClickController
                    .setLoadingIndicator(loadingSpinnerVisible ? "" : null);
        }
        this.disableOnClickLoadingSpinnerVisible = loadingSpinnerVisible;
        if (text != null && !loadingSpinnerVisible) {
            getElement().setProperty("loadingSpinnerHidden", true);
        } else {
            getElement().removeProperty("loadingSpinnerHidden");
        }
        disableOnClickController.setDisableOnClick(mode);
    }

    private void checkNoEnabledBinding() {
        boolean hasEnabledBinding = getElement().getNode()
                .getFeatureIfInitialized(SignalBindingFeature.class)
                .map(feature -> feature
                        .hasBinding(SignalBindingFeature.ENABLED))
                .orElse(false);
        if (hasEnabledBinding) {
            throw new IllegalStateException(
                    "Disable on click is not supported when the enabled state is bound to a signal. ");
        }
    }

    /**
     * Gets whether the button is set to be disabled when clicked.
     *
     * @return whether button is set to be disabled on click
     * @since 1.2
     */
    public boolean isDisableOnClick() {
        return disableOnClickController.isDisableOnClick();
    }

    /**
     * Gets the mode that determines how long the button stays disabled after it
     * has been disabled on click. {@link DisableOnClickMode#UNTIL_ENABLED} by
     * default.
     *
     * @return the disable on click mode, not {@code null}
     * @since 25.4
     */
    public DisableOnClickMode getDisableOnClickMode() {
        return disableOnClickController.getDisableOnClickMode();
    }

    /**
     * Gets the text that the button shows while it is disabled on click.
     * {@code null} by default.
     *
     * @return the loading text, or {@code null} if no loading text is shown
     * @see #setDisableOnClick(DisableOnClickMode, String, boolean)
     */
    public String getDisableOnClickLoadingText() {
        String loadingIndicator = disableOnClickController
                .getLoadingIndicator();
        return loadingIndicator == null || loadingIndicator.isEmpty() ? null
                : loadingIndicator;
    }

    /**
     * Gets whether the button shows a loading spinner while it is disabled on
     * click. {@code false} by default.
     *
     * @return whether a loading spinner is shown
     * @see #setDisableOnClick(DisableOnClickMode, String, boolean)
     */
    public boolean isDisableOnClickLoadingSpinnerVisible() {
        return disableOnClickLoadingSpinnerVisible;
    }

    /**
     * Sets the button explicitly disabled or enabled. When disabled, the button
     * is rendered as "dimmed".
     * <p>
     * By default, disabled buttons are not focusable and don't react to hover.
     * As a result, they are hidden from assistive technologies, and it's not
     * possible to show a tooltip to explain why they are disabled. This can be
     * addressed by enabling the feature flag {@code accessibleDisabledButtons},
     * which makes disabled buttons focusable and hoverable, while still
     * preventing them from being activated. To enable this feature flag, add
     * the following line to
     * {@code src/main/resources/vaadin-featureflags.properties}:
     *
     * <pre>
     * com.vaadin.experimental.accessibleDisabledButtons = true
     * </pre>
     *
     * This feature flag will also enable focus events and focus shortcuts for
     * disabled buttons.
     *
     * @since 24.3.8
     */
    @Override
    public void setEnabled(boolean enabled) {
        Focusable.super.setEnabled(enabled);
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
        return Focusable.super.bindEnabled(enabledSignal);
    }

    /**
     * {@inheritDoc}
     * <p>
     * By default, focus shortcuts are only active when the button is enabled.
     * To make disabled buttons also focusable, enable the following feature
     * flag in {@code src/main/resources/vaadin-featureflags.properties}:
     *
     * <pre>
     * com.vaadin.experimental.accessibleDisabledButtons = true
     * </pre>
     *
     * This feature flag will enable focus events and focus shortcuts for
     * disabled buttons.
     *
     * @since 24.7
     */
    @Override
    public ShortcutRegistration addFocusShortcut(Key key,
            KeyModifier... keyModifiers) {
        ShortcutRegistration registration = Focusable.super.addFocusShortcut(
                key, keyModifiers);
        if (isFeatureFlagEnabled(FeatureFlags.ACCESSIBLE_DISABLED_BUTTONS)) {
            registration.setDisabledUpdateMode(DisabledUpdateMode.ALWAYS);
        }
        return registration;
    }

    /**
     * {@inheritDoc}
     * <p>
     * By default, buttons are only focusable in the enabled state. To make
     * disabled buttons also focusable, enable the following feature flag in
     * {@code src/main/resources/vaadin-featureflags.properties}:
     *
     * <pre>
     * com.vaadin.experimental.accessibleDisabledButtons = true
     * </pre>
     *
     * This feature flag will enable focus events and focus shortcuts for
     * disabled buttons.
     *
     * @since 24.7
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public Registration addFocusListener(
            ComponentEventListener<FocusEvent<Button>> listener) {
        return getEventBus().addListener(FocusEvent.class,
                (ComponentEventListener) listener, registration -> {
                    if (isFeatureFlagEnabled(
                            FeatureFlags.ACCESSIBLE_DISABLED_BUTTONS)) {
                        registration.setDisabledUpdateMode(
                                DisabledUpdateMode.ALWAYS);
                    }
                });
    }

    /**
     * {@inheritDoc}
     * <p>
     * By default, buttons are only focusable in the enabled state. To make
     * disabled buttons also focusable, enable the following feature flag in
     * {@code src/main/resources/vaadin-featureflags.properties}:
     *
     * <pre>
     * com.vaadin.experimental.accessibleDisabledButtons = true
     * </pre>
     *
     * @since 24.7
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public Registration addBlurListener(
            ComponentEventListener<BlurEvent<Button>> listener) {
        return getEventBus().addListener(BlurEvent.class,
                (ComponentEventListener) listener, registration -> {
                    if (isFeatureFlagEnabled(
                            FeatureFlags.ACCESSIBLE_DISABLED_BUTTONS)) {
                        registration.setDisabledUpdateMode(
                                DisabledUpdateMode.ALWAYS);
                    }
                });
    }

    private void updateIconSlot() {
        if (iconComponent == null) {
            return;
        }
        if (hasIconOnly()) {
            iconComponent.getElement().removeAttribute("slot");
        } else {
            iconComponent.getElement().setAttribute("slot",
                    iconAfterText ? "suffix" : "prefix");
        }
    }

    /**
     * Removes the given child components from this component.
     *
     * @param components
     *            The components to remove.
     * @throws IllegalArgumentException
     *             if any of the components is not a child of this component.
     * @since 24.0
     */
    protected void remove(Component... components) {
        for (Component component : components) {
            if (getElement().equals(component.getElement().getParent())) {
                component.getElement().removeAttribute("slot");
                getElement().removeChild(component.getElement());
            } else {
                throw new IllegalArgumentException("The given component ("
                        + component + ") is not a child of this component");
            }
        }
    }

    private void updateThemeAttribute() {
        if (hasIconOnly()) {
            getThemeNames().add("icon");
        } else {
            getThemeNames().remove("icon");
        }
    }

    /**
     * Checks whether the given feature flag is active.
     *
     * @param feature
     *            the feature flag to check
     * @return {@code true} if the feature flag is active, {@code false}
     *         otherwise
     */
    private boolean isFeatureFlagEnabled(Feature feature) {
        UI ui = UI.getCurrent();
        if (ui == null) {
            return false;
        }

        return FeatureFlags
                .get(ui.getSessionOrThrow().getService().getContext())
                .isEnabled(feature);
    }

    /**
     * Checks whether the component is icon-only, which is needed for automatic
     * assignment of icon slot name and theme attribute.
     *
     * @return true when there is an icon and neither text content nor other
     *         visible non-icon elements.
     */
    private boolean hasIconOnly() {
        long childCount = getElement().getChildren()
                .filter(el -> el.isTextNode() ? !el.getText().isEmpty()
                        : !"vaadin-tooltip".equals(el.getTag()))
                .count();

        return childCount == 1 && iconComponent != null;
    }

    /**
     * Clears arbitrary content potentially added on the client-side or from
     * template. This is expected to happen whenever a new text is assigned by
     * invoking {@code setText(text)} or from a signal update bound with
     * {@code bindText(textSignal)}
     */
    private void updateChildren() {
        Element[] elements = getElement().getChildren().toArray(Element[]::new);

        // Remove all children. This results in the client-side content being
        // cleared, which is needed to also remove content added through a
        // template.
        getElement().removeAllChildren();

        getElement().appendChild(elements);
    }

    /**
     * Makes DOM updates related and coinciding with changing text, including
     * icon slot, theme attribute, and handling template content.
     *
     * @param text
     *            the text inside the button
     */
    private void textChangeHandler(String text) {
        textNode.setText(text);

        var hasText = text != null && !text.isEmpty();
        var textNodeAttached = textNode.getParent().isPresent();
        if (hasText && !textNodeAttached) {
            add(textNode);
        } else if (!hasText && textNodeAttached) {
            remove(textNode);
        }

        updateChildren();
        updateIconSlot();
        updateThemeAttribute();
    }
}
