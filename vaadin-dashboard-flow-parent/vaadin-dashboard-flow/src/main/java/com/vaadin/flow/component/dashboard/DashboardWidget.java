/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.dashboard;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.shared.SlotUtils;
import com.vaadin.flow.component.shared.internal.BundledIn;
import com.vaadin.flow.component.shared.internal.ReactBundle;
import com.vaadin.flow.dom.SignalBinding;
import com.vaadin.flow.signals.Signal;

/**
 * DashboardWidget represents a customizable widget that can be placed within a
 * {@link Dashboard}. It supports layout options such as colspan and rowspan,
 * and allows setting content and header content.
 *
 * @see Dashboard
 *
 * @author Vaadin Ltd
 * @since 24.6
 */
@Tag("vaadin-dashboard-widget")
@JsModule("@vaadin/dashboard/src/vaadin-dashboard-widget.js")
@NpmPackage(value = "@vaadin/dashboard", version = "25.5.0-alpha1")
@BundledIn(ReactBundle.PRO)
public class DashboardWidget extends Component {

    private int colspan = 1;

    private int rowspan = 1;

    /**
     * Creates an empty widget.
     */
    public DashboardWidget() {
        this(null, null);
    }

    /**
     * Creates a widget with the specified title.
     *
     * @param title
     *            the title to set
     */
    public DashboardWidget(String title) {
        this(title, null);
    }

    /**
     * Creates a widget with the specified content.
     *
     * @param content
     *            the content to set
     */
    public DashboardWidget(Component content) {
        this(null, content);
    }

    /**
     * Creates a widget with the specified title and content.
     *
     * @param title
     *            the title to set
     * @param content
     *            the content to set
     */
    public DashboardWidget(String title, Component content) {
        super();
        if (title != null) {
            setTitle(title);
        }
        if (content != null) {
            setContent(content);
        }
    }

    /**
     * Returns the title of the widget.
     *
     * @return the {@code widgetTitle} property from the web component
     */
    public String getTitle() {
        return getElement().getProperty("widgetTitle");
    }

    /**
     * Sets the title of the widget.
     *
     * @param title
     *            the title to set
     */
    public void setTitle(String title) {
        getElement().setProperty("widgetTitle", title == null ? "" : title);
    }

    /**
     * Returns the colspan of the widget. The default is 1.
     *
     * @return the colspan of the widget
     */
    public int getColspan() {
        return colspan;
    }

    /**
     * Sets the colspan of the widget. Cannot be lower than 1.
     *
     * @param colspan
     *            the colspan to set
     */
    public void setColspan(int colspan) {
        if (colspan < 1) {
            throw new IllegalArgumentException(
                    "Cannot set a colspan lower than 1.");
        }
        if (this.colspan == colspan) {
            return;
        }
        this.colspan = colspan;
        notifyParentDashboardOrSection();
    }

    /**
     * Returns the rowspan of the widget. The default is 1.
     *
     * @return the rowspan of the widget
     */
    public int getRowspan() {
        return rowspan;
    }

    /**
     * Sets the rowspan of the widget. Cannot be lower than 1.
     *
     * @param rowspan
     *            the rowspan to set
     */
    public void setRowspan(int rowspan) {
        if (rowspan < 1) {
            throw new IllegalArgumentException(
                    "Cannot set a rowspan lower than 1.");
        }
        if (this.rowspan == rowspan) {
            return;
        }
        this.rowspan = rowspan;
        notifyParentDashboardOrSection();
    }

    /**
     * Returns the content of the widget. Returns {@code null} if the widget has
     * no content.
     *
     * @return the content of the widget
     */
    public Component getContent() {
        return getChildren().filter(
                component -> !component.getElement().hasAttribute("slot"))
                .findAny().orElse(null);
    }

    /**
     * Sets the content to the widget. Set {@code null} to remove the current
     * content.
     *
     * @param content
     *            the content to set
     */
    public void setContent(Component content) {
        Component initialContent = getContent();
        if (initialContent == content) {
            return;
        }
        if (initialContent != null) {
            getElement().removeChild(initialContent.getElement());
        }
        if (content != null) {
            getElement().appendChild(content.getElement());
        }
    }

    /**
     * Gets the content in the header content slot of this widget.
     *
     * @return the header content of this widget, or {@code null} if no header
     *         content has been set
     */
    public Component getHeaderContent() {
        return SlotUtils.getChildInSlot(this, "header-content");
    }

    /**
     * Sets the content in the header content slot of this widget, replacing any
     * existing header content.
     *
     * @param header
     *            the content to set, can be {@code null} to remove existing
     *            header content
     */
    public void setHeaderContent(Component header) {
        SlotUtils.setSlot(this, "header-content", header);
    }

    /**
     * DashboardWidget does not support setting visibility.
     * <p>
     * This method is inherited from {@link Component} and is marked as
     * deprecated to indicate that it is not supported. This method will throw
     * an {@link UnsupportedOperationException} when called.
     *
     * @param visible
     *            the visibility value
     * @deprecated This method is not supported and will throw an exception when
     *             called.
     */
    @Deprecated
    @Override
    public void setVisible(boolean visible) {
        throw new UnsupportedOperationException(
                "Dashboard widget does not support setting visibility");
    }

    /**
     * DashboardWidget does not support binding the visible state to a signal.
     * <p>
     * This method is inherited from {@link Component} and is marked as
     * deprecated to indicate that it is not supported. This method will throw
     * an {@link UnsupportedOperationException} when called.
     *
     * @param visibleSignal
     *            the signal to bind, not <code>null</code>
     * @return a {@link SignalBinding} that can be used to register
     *         {@link SignalBinding#onChange(com.vaadin.flow.function.SerializableConsumer)
     *         onChange} callbacks
     * @deprecated This method is not supported and will throw an exception when
     *             called.
     * @since 25.1
     */
    @Deprecated
    @Override
    public SignalBinding<Boolean> bindVisible(Signal<Boolean> visibleSignal) {
        throw new UnsupportedOperationException(
                "Dashboard widget does not support setting visibility");
    }

    @Override
    public boolean isVisible() {
        return true;
    }

    private void notifyParentDashboardOrSection() {
        getParent().ifPresent(parent -> {
            if (parent instanceof Dashboard dashboard) {
                dashboard.updateClient();
            } else if (parent instanceof DashboardSection section) {
                section.updateClient();
            }
        });
    }
}
