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
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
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
     * Gets the container for the header of the sidebar, shown above the main
     * content. Use it for components such as a search field. Empty by default.
     *
     * @return the header container
     */
    public AppSidebarHeader getHeader() {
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
        return footer;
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
     * Container for the components in the main content area of an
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
            return sidebar.getChildren().filter(this::isInSection);
        }

        @Override
        public void add(Collection<Component> components) {
            components.forEach(this::assignSlot);
            HasComponents.super.add(components);
        }

        @Override
        public void remove(Collection<Component> components) {
            for (Component component : components) {
                if (component.getElement().getParent() != null
                        && !isInSection(component)) {
                    throw new IllegalArgumentException("The given component ("
                            + component + ") is not a child of this section");
                }
            }
            var removed = components.stream().filter(this::isInSection)
                    .toList();
            HasComponents.super.remove(components);
            if (slot != null) {
                removed.forEach(component -> component.getElement()
                        .removeAttribute("slot"));
            }
        }

        @Override
        public void removeAll() {
            remove(getChildren().toList());
        }

        @Override
        public void addComponentAtIndex(int index, Component component) {
            var children = getChildren().toList();
            if (index < 0 || index > children.size()) {
                throw new IllegalArgumentException("The index " + index
                        + " is out of bounds for a section with "
                        + children.size() + " components");
            }
            // The components of the sections are interleaved in the element
            // tree, so translate the section index to the element index.
            var elementIndex = index == children.size()
                    ? getElement().getChildCount()
                    : getElement()
                            .indexOfChild(children.get(index).getElement());
            assignSlot(component);
            HasComponents.super.addComponentAtIndex(elementIndex, component);
        }

        @Override
        public void replace(Component oldComponent, Component newComponent) {
            if (oldComponent == null || newComponent == null
                    || isInSection(oldComponent) && isInSection(newComponent)) {
                HasComponents.super.replace(oldComponent, newComponent);
            } else if (isInSection(oldComponent)) {
                var index = indexOf(oldComponent);
                remove(oldComponent);
                addComponentAtIndex(index, newComponent);
            } else {
                add(newComponent);
            }
        }

        private boolean isInSection(Component component) {
            var element = component.getElement();
            return getElement().equals(element.getParent())
                    && Objects.equals(slot, element.getAttribute("slot"));
        }

        private void assignSlot(Component component) {
            if (slot != null) {
                component.getElement().setAttribute("slot", slot);
            } else if (!(component instanceof Text)) {
                component.getElement().removeAttribute("slot");
            }
        }
    }
}
