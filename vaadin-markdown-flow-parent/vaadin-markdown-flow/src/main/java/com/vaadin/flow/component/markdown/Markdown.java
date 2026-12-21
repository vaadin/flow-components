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
package com.vaadin.flow.component.markdown;

import java.util.Objects;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.SignalPropertySupport;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.shared.internal.BundledIn;
import com.vaadin.flow.component.shared.internal.ReactBundle;
import com.vaadin.flow.dom.SignalBinding;
import com.vaadin.flow.signals.Signal;

/**
 * Markdown is a component for rendering Markdown content. It takes Markdown
 * source as input and renders the corresponding HTML.
 *
 * @author Vaadin Ltd
 * @since 24.8
 */
@Tag("vaadin-markdown")
@NpmPackage(value = "@vaadin/markdown", version = "25.5.0-alpha1")
@BundledIn(ReactBundle.CORE)
@JsModule("@vaadin/markdown/src/vaadin-markdown.js")
public class Markdown extends Component implements HasSize {

    private final SignalPropertySupport<String> contentSupport = SignalPropertySupport
            .create(this, this::handleContentChange);

    private String clientContent;

    /**
     * Default constructor. Creates an empty Markdown.
     */
    public Markdown() {
    }

    /**
     * Creates a Markdown with content.
     *
     * @param content
     *            the markdown content
     * @see #setContent(String)
     */
    public Markdown(String content) {
        setContent(content);
    }

    /**
     * Creates a Markdown with content bound to a signal.
     *
     * @param contentSignal
     *            the signal providing the markdown content
     * @see #bindContent(Signal)
     * @since 25.3
     */
    public Markdown(Signal<String> contentSignal) {
        bindContent(contentSignal);
    }

    /**
     * Sets the markdown content.
     *
     * @param content
     *            the markdown content
     */
    public void setContent(String content) {
        contentSupport.set(content);
    }

    /**
     * Appends the markdown content.
     *
     * @param content
     *            the markdown content to append
     */
    public void appendContent(String content) {
        var current = contentSupport.get();
        setContent((current == null ? "" : current) + content);
    }

    /**
     * Gets the markdown content.
     *
     * @return the markdown content
     */
    public String getContent() {
        return contentSupport.get();
    }

    /**
     * Binds the markdown content to the given signal. While the binding is
     * active, calling {@link #setContent(String)} or
     * {@link #appendContent(String)} will throw a
     * {@code BindingActiveException}.
     *
     * @param contentSignal
     *            the signal providing the markdown content
     * @return a {@link SignalBinding} that can be used to register
     *         {@link SignalBinding#onChange(com.vaadin.flow.function.SerializableConsumer)
     *         onChange} callbacks
     * @since 25.3
     */
    public SignalBinding<String> bindContent(Signal<String> contentSignal) {
        return contentSupport.bind(contentSignal);
    }

    /**
     * Sets whether single line breaks ("soft breaks") within a paragraph are
     * rendered as line breaks, the same way chat and message-style Markdown
     * behaves.
     * <p>
     * By default, this is {@code false}, following the original Markdown
     * specification where single line breaks are ignored and a blank line is
     * required to start a new paragraph.
     *
     * @param lineBreaks
     *            {@code true} to render single line breaks as line breaks,
     *            {@code false} otherwise
     * @since 25.3
     */
    public void setLineBreaks(boolean lineBreaks) {
        getElement().setProperty("lineBreaks", lineBreaks);
    }

    /**
     * Gets whether single line breaks ("soft breaks") within a paragraph are
     * rendered as line breaks.
     *
     * @return {@code true} if single line breaks are rendered as line breaks,
     *         {@code false} otherwise
     * @since 25.3
     */
    public boolean isLineBreaks() {
        return getElement().getProperty("lineBreaks", false);
    }

    /**
     * Binds the line breaks state to the given signal. While the binding is
     * active, calling {@link #setLineBreaks(boolean)} will throw a
     * {@code BindingActiveException}. A {@code null} signal value is treated as
     * {@code false}.
     *
     * @param lineBreaksSignal
     *            the signal providing the line breaks state, not {@code null}
     * @return a {@link SignalBinding} that can be used to register
     *         {@link SignalBinding#onChange(com.vaadin.flow.function.SerializableConsumer)
     *         onChange} callbacks
     * @since 25.3
     */
    public SignalBinding<Boolean> bindLineBreaks(
            Signal<Boolean> lineBreaksSignal) {
        Objects.requireNonNull(lineBreaksSignal, "Signal cannot be null");
        return getElement().bindProperty("lineBreaks", lineBreaksSignal
                .map(value -> value == null ? Boolean.FALSE : value), null);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (contentSupport.get() != null) {
            clientContent = null;
            scheduleContentUpdate();
        }
    }

    private void handleContentChange(String content) {
        scheduleContentUpdate();
    }

    private void scheduleContentUpdate() {
        getElement().getNode()
                .runWhenAttached(ui -> ui.beforeClientResponse(this, ctx -> {
                    var serverContent = contentSupport.get();
                    if (Objects.equals(clientContent, serverContent)) {
                        return;
                    }

                    if (serverContent != null && clientContent != null
                            && serverContent.startsWith(clientContent)) {
                        // This is a simple optimization to a common case where
                        // new content is streamed at the end of the existing
                        // content.
                        // If the updated serverContent starts with the
                        // clientContent, we can just send the difference to
                        // the client.
                        getElement().executeJs(MarkdownJs.class)
                                .appendContent(serverContent
                                        .substring(clientContent.length()));
                    } else {
                        // In all other cases, we need to send the whole updated
                        // content.
                        getElement().executeJs(MarkdownJs.class)
                                .setContent(serverContent);
                    }

                    clientContent = serverContent;
                }));
    }
}
