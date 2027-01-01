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
import java.util.stream.Stream;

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
import com.vaadin.flow.component.shared.SlotUtils;
import com.vaadin.flow.dom.Element;

/**
 * App Sidebar is a sidebar for application navigation, with a header, a
 * scrollable content area and a footer.
 *
 * <pre>
 * SideNav mainNav = new SideNav();
 * mainNav.addItem(new SideNavItem("Home", "/"));
 *
 * SideNav footerNav = new SideNav();
 * footerNav.addItem(new SideNavItem("Support", "/support"));
 *
 * AppSidebar sidebar = new AppSidebar();
 * sidebar.getContent().add(mainNav);
 * sidebar.getFooter().add(footerNav);
 * </pre>
 * <p>
 * Use {@link #setHeaderTitle(String)} and {@link #setLogo(Component)} to show
 * the name and the logo of the application in the header, and
 * {@link #setRail(boolean)} to show the sidebar as a rail.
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

    private final AppSidebarHeader header = new AppSidebarHeader(this);
    private final AppSidebarContent content = new AppSidebarContent(this);
    private final AppSidebarFooter footer = new AppSidebarFooter(this);

    /**
     * Gets the title shown in the header of the sidebar.
     *
     * @return the title, or {@code null} if no title is set
     * @see #setHeaderTitle(String)
     */
    public String getHeaderTitle() {
        return getElement().getProperty("headerTitle");
    }

    /**
     * Sets the title shown in the header of the sidebar, next to the logo, such
     * as the name of the application. By default, no title is set.
     *
     * @param headerTitle
     *            the title, or {@code null} to remove it
     */
    public void setHeaderTitle(String headerTitle) {
        if (headerTitle == null) {
            getElement().removeProperty("headerTitle");
        } else {
            getElement().setProperty("headerTitle", headerTitle);
        }
    }

    /**
     * Gets the logo shown in the header of the sidebar.
     *
     * @return the logo component, or {@code null} if no logo is set
     * @see #setLogo(Component)
     */
    public Component getLogo() {
        return SlotUtils.getChildInSlot(this, "logo");
    }

    /**
     * Sets the logo shown in the header of the sidebar, such as an image or an
     * icon. By default, no logo is set.
     *
     * @param logo
     *            the logo component, or {@code null} to remove it
     */
    public void setLogo(Component logo) {
        SlotUtils.setSlot(this, "logo", logo);
    }

    /**
     * Gets the header of the sidebar.
     *
     * @return the header container
     */
    public AppSidebarHeader getHeader() {
        return header;
    }

    /**
     * Gets the content area of the sidebar. It scrolls when the content does
     * not fit.
     *
     * @return the content container
     */
    public AppSidebarContent getContent() {
        return content;
    }

    /**
     * Gets the footer of the sidebar.
     *
     * @return the footer container
     */
    public AppSidebarFooter getFooter() {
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
            super(sidebar, "header-content");
        }
    }

    /**
     * Container for the components in the content area of an
     * {@link AppSidebar}.
     *
     * @see AppSidebar#getContent()
     */
    public static final class AppSidebarContent extends AppSidebarSection {
        private AppSidebarContent(AppSidebar sidebar) {
            super(sidebar, null);
        }
    }

    /**
     * Container for the components in the footer of an {@link AppSidebar}.
     *
     * @see AppSidebar#getFooter()
     */
    public static final class AppSidebarFooter extends AppSidebarSection {
        private AppSidebarFooter(AppSidebar sidebar) {
            super(sidebar, "footer");
        }
    }

    /**
     * Defines the common behavior for adding and removing components in the
     * header, content and footer of an {@link AppSidebar}. The components are
     * direct children of the sidebar element and are placed in the slot of the
     * section with their {@code slot} attribute.
     */
    abstract static class AppSidebarSection implements HasComponents {
        private final AppSidebar sidebar;
        private final String slot;

        AppSidebarSection(AppSidebar sidebar, String slot) {
            this.sidebar = sidebar;
            this.slot = slot;
        }

        /**
         * Gets the element of the sidebar, which is the parent of the
         * components in all sections.
         *
         * @return the element of the sidebar
         */
        @Override
        public Element getElement() {
            return sidebar.getElement();
        }

        @Override
        public Stream<Component> getChildren() {
            return SlotUtils.getComponentsInSlot(sidebar, slot);
        }

        @Override
        public void add(Collection<Component> components) {
            SlotUtils.addToSlot(sidebar, slot,
                    components.toArray(Component[]::new));
        }

        @Override
        public void remove(Collection<Component> components) {
            SlotUtils.removeFromSlot(sidebar, slot,
                    components.toArray(Component[]::new));
        }

        @Override
        public void removeAll() {
            SlotUtils.clearSlot(sidebar, slot);
        }

        @Override
        public void addComponentAtIndex(int index, Component component) {
            SlotUtils.addToSlotAtIndex(sidebar, slot, index, component);
        }

        @Override
        public void replace(Component oldComponent, Component newComponent) {
            SlotUtils.replaceInSlot(sidebar, slot, oldComponent, newComponent);
        }
    }
}
