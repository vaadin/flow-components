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
package com.vaadin.flow.component.appsidebar;

import java.util.Collection;
import java.util.Objects;

import com.vaadin.experimental.FeatureFlags;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.dom.Element;

/**
 * App Sidebar is a sidebar for application navigation, with a header, a
 * scrollable content area and a footer. Add components to these areas with
 * {@link #getHeader()}, {@link #getContent()} and {@link #getFooter()}:
 *
 * <pre>
 * AppSidebar sidebar = new AppSidebar();
 * sidebar.getContent().add(mainNavigation);
 * sidebar.getFooter().add(secondaryNavigation);
 * </pre>
 * <p>
 * Use {@link #setRail(boolean)} to show the sidebar as a rail.
 * <p>
 * This component is experimental and needs to be enabled with the
 * {@code com.vaadin.experimental.appSidebarComponent} feature flag, either in
 * the experimental features tab of Copilot or in
 * {@code src/main/resources/vaadin-featureflags.properties}:
 *
 * <pre>
 * com.vaadin.experimental.appSidebarComponent = true
 * </pre>
 *
 * @author Vaadin Ltd
 * @since 25.5
 */
@Tag("vaadin-app-sidebar")
@NpmPackage(value = "@vaadin/app-sidebar", version = "25.5.0-alpha1")
@JsModule("@vaadin/app-sidebar/src/vaadin-app-sidebar.js")
public class AppSidebar extends Component implements HasSize, HasStyle {

    private AppSidebarHeader header;
    private AppSidebarContent content;
    private AppSidebarFooter footer;

    /**
     * Gets the container for the header of the sidebar, shown above the main
     * content. Use it for components such as a search field. Empty by default.
     *
     * @return the header container
     */
    public AppSidebarHeader getHeader() {
        if (header == null) {
            header = new AppSidebarHeader(this);
        }
        return header;
    }

    /**
     * Gets the container for the main content of the sidebar, such as a
     * navigation menu. The content scrolls when it does not fit. Empty by
     * default.
     *
     * @return the content container
     */
    public AppSidebarContent getContent() {
        if (content == null) {
            content = new AppSidebarContent(this);
        }
        return content;
    }

    /**
     * Gets the container for the footer of the sidebar, shown below the main
     * content. Use it for components such as a navigation menu with secondary
     * links. Empty by default.
     *
     * @return the footer container
     */
    public AppSidebarFooter getFooter() {
        if (footer == null) {
            footer = new AppSidebarFooter(this);
        }
        return footer;
    }

    /**
     * Gets whether the sidebar is shown as a rail.
     *
     * @return {@code true} if the sidebar is shown as a rail, {@code false}
     *         otherwise. The default is {@code false}.
     * @see #setRail(boolean)
     */
    public boolean isRail() {
        return getElement().getProperty("rail", false);
    }

    /**
     * Sets whether the sidebar is shown as a rail. In a rail, the components
     * that support it look as defined by
     * {@link #setRailMode(AppSidebarRailMode)}, for example only showing their
     * icons.
     * <p>
     * The default is {@code false}.
     *
     * @param rail
     *            {@code true} to show the sidebar as a rail, {@code false} to
     *            show it in full
     */
    public void setRail(boolean rail) {
        getElement().setProperty("rail", rail);
    }

    /**
     * Gets how the components in the sidebar look when the sidebar is shown as
     * a rail.
     *
     * @return the rail mode, {@link AppSidebarRailMode#ICON_ONLY} by default
     * @see #setRailMode(AppSidebarRailMode)
     */
    public AppSidebarRailMode getRailMode() {
        return AppSidebarRailMode
                .fromValue(getElement().getProperty("railMode"));
    }

    /**
     * Sets how the components in the sidebar look when the sidebar is shown as
     * a rail. The mode has no effect until you enable the rail with
     * {@link #setRail(boolean)}.
     * <p>
     * The default is {@link AppSidebarRailMode#ICON_ONLY}.
     *
     * @param railMode
     *            the rail mode to set, not {@code null}
     */
    public void setRailMode(AppSidebarRailMode railMode) {
        Objects.requireNonNull(railMode, "The rail mode should not be null");
        getElement().setProperty("railMode", railMode.getValue());
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        checkFeatureFlag(attachEvent.getUI());
    }

    private void checkFeatureFlag(UI ui) {
        FeatureFlags featureFlags = FeatureFlags
                .get(ui.getSession().getService().getContext());
        if (!featureFlags.isEnabled(
                AppSidebarFeatureFlagProvider.APP_SIDEBAR_COMPONENT)) {
            throw new AppSidebarExperimentalFeatureException();
        }
    }

    /**
     * Container for the components in the header of an {@link AppSidebar}.
     *
     * @see AppSidebar#getHeader()
     */
    public static final class AppSidebarHeader extends AppSidebarSection {
        private AppSidebarHeader(AppSidebar sidebar) {
            super("header-content", sidebar);
        }
    }

    /**
     * Container for the components in the main content area of an
     * {@link AppSidebar}.
     *
     * @see AppSidebar#getContent()
     */
    public static final class AppSidebarContent extends AppSidebarSection {
        private AppSidebarContent(AppSidebar sidebar) {
            super(null, sidebar);
        }
    }

    /**
     * Container for the components in the footer of an {@link AppSidebar}.
     *
     * @see AppSidebar#getFooter()
     */
    public static final class AppSidebarFooter extends AppSidebarSection {
        private AppSidebarFooter(AppSidebar sidebar) {
            super("footer", sidebar);
        }
    }

    /**
     * Defines the common behavior for adding and removing components in the
     * header, content and footer of an {@link AppSidebar}. Components are added
     * to a root wrapper element that is placed in the corresponding slot of the
     * sidebar.
     */
    abstract static class AppSidebarSection implements HasComponents {
        private final Element root;
        private final AppSidebar sidebar;

        AppSidebarSection(String slotName, AppSidebar sidebar) {
            this.sidebar = sidebar;
            root = new Element("div");
            if (slotName != null) {
                root.setAttribute("slot", slotName);
            }
            root.getStyle().set("display", "contents");
        }

        @Override
        public void add(Component... components) {
            HasComponents.super.add(components);
            updateSlotState();
        }

        @Override
        public void add(Collection<Component> components) {
            HasComponents.super.add(components);
            updateSlotState();
        }

        @Override
        public void add(String text) {
            HasComponents.super.add(text);
            updateSlotState();
        }

        @Override
        public void remove(Component... components) {
            HasComponents.super.remove(components);
            updateSlotState();
        }

        @Override
        public void remove(Collection<Component> components) {
            HasComponents.super.remove(components);
            updateSlotState();
        }

        @Override
        public void removeAll() {
            HasComponents.super.removeAll();
            updateSlotState();
        }

        @Override
        public void addComponentAtIndex(int index, Component component) {
            HasComponents.super.addComponentAtIndex(index, component);
            updateSlotState();
        }

        @Override
        public void addComponentAsFirst(Component component) {
            HasComponents.super.addComponentAsFirst(component);
            updateSlotState();
        }

        /**
         * Attaches the root wrapper to the sidebar when it has children, and
         * detaches it when it is empty. The web component shows the header and
         * the footer whenever their slot has an assigned element, so an empty
         * wrapper must not stay in the slot.
         */
        private void updateSlotState() {
            if (root.getChildCount() == 0) {
                root.removeFromParent();
            } else if (root.getParent() == null) {
                sidebar.getElement().appendChild(root);
            }
        }

        @Override
        public Element getElement() {
            return root;
        }
    }
}
