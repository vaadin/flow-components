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
package com.vaadin.flow.component.appsidebar.tests;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.appsidebar.AppSidebar;
import com.vaadin.flow.component.appsidebar.AppSidebarRailMode;
import com.vaadin.flow.component.html.Span;

class AppSidebarTest {

    private final AppSidebar sidebar = new AppSidebar();

    @Test
    void implementsHasSize() {
        Assertions.assertTrue(HasSize.class.isAssignableFrom(AppSidebar.class));
    }

    @Test
    void implementsHasStyle() {
        Assertions
                .assertTrue(HasStyle.class.isAssignableFrom(AppSidebar.class));
    }

    @Test
    void getSections_sameInstancesReturned() {
        Assertions.assertSame(sidebar.getHeader(), sidebar.getHeader());
        Assertions.assertSame(sidebar.getContent(), sidebar.getContent());
        Assertions.assertSame(sidebar.getFooter(), sidebar.getFooter());
    }

    @Test
    void getSections_noComponentsAdded_noChildElements() {
        sidebar.getHeader();
        sidebar.getContent();
        sidebar.getFooter();

        Assertions.assertEquals(0, sidebar.getElement().getChildCount());
    }

    @Test
    void addToHeader_containerAddedToHeaderContentSlot() {
        assertContainerAddedToSlot(sidebar.getHeader(), "header-content");
    }

    @Test
    void addToContent_containerAddedToDefaultSlot() {
        assertContainerAddedToSlot(sidebar.getContent(), null);
    }

    @Test
    void addToFooter_containerAddedToFooterSlot() {
        assertContainerAddedToSlot(sidebar.getFooter(), "footer");
    }

    @Test
    void removeLastComponent_containerRemoved() {
        var first = new Span();
        var second = new Span();
        var footer = sidebar.getFooter();
        footer.add(first, second);

        footer.remove(first);
        Assertions.assertEquals(sidebar.getElement(),
                footer.getElement().getParent());

        footer.remove(second);
        Assertions.assertNull(footer.getElement().getParent());
    }

    @Test
    void removeAll_containerRemoved() {
        var footer = sidebar.getFooter();
        footer.add(new Span(), new Span());

        footer.removeAll();

        Assertions.assertNull(footer.getElement().getParent());
    }

    @Test
    void addComponentAtIndex_containerAdded() {
        var footer = sidebar.getFooter();

        footer.addComponentAtIndex(0, new Span());

        Assertions.assertEquals(sidebar.getElement(),
                footer.getElement().getParent());
    }

    @Test
    void addComponentAsFirst_containerAdded() {
        var footer = sidebar.getFooter();

        footer.addComponentAsFirst(new Span());

        Assertions.assertEquals(sidebar.getElement(),
                footer.getElement().getParent());
    }

    @Test
    void addText_containerAdded() {
        var footer = sidebar.getFooter();

        footer.add("Text");

        Assertions.assertEquals(sidebar.getElement(),
                footer.getElement().getParent());
    }

    @Test
    void setRail_isRail() {
        Assertions.assertFalse(sidebar.isRail());
        Assertions.assertFalse(sidebar.getElement().getProperty("rail", false));

        sidebar.setRail(true);
        Assertions.assertTrue(sidebar.isRail());
        Assertions.assertTrue(sidebar.getElement().getProperty("rail", false));

        sidebar.setRail(false);
        Assertions.assertFalse(sidebar.isRail());
        Assertions.assertFalse(sidebar.getElement().getProperty("rail", false));
    }

    @Test
    void setRailMode_getRailMode() {
        Assertions.assertEquals(AppSidebarRailMode.ICON_ONLY,
                sidebar.getRailMode());
        Assertions.assertFalse(sidebar.getElement().hasProperty("railMode"));

        sidebar.setRailMode(AppSidebarRailMode.ICON_ON_TOP);
        Assertions.assertEquals(AppSidebarRailMode.ICON_ON_TOP,
                sidebar.getRailMode());
        Assertions.assertEquals("icon-on-top",
                sidebar.getElement().getProperty("railMode"));

        sidebar.setRailMode(AppSidebarRailMode.ICON_ONLY);
        Assertions.assertEquals(AppSidebarRailMode.ICON_ONLY,
                sidebar.getRailMode());
        Assertions.assertEquals("icon-only",
                sidebar.getElement().getProperty("railMode"));
    }

    @Test
    void setRailModeToNull_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> sidebar.setRailMode(null));
    }

    private void assertContainerAddedToSlot(HasComponents container,
            String slot) {
        var component = new Span();
        container.add(component);

        var root = container.getElement();
        Assertions.assertEquals(root, component.getElement().getParent());
        Assertions.assertEquals(sidebar.getElement(), root.getParent());
        Assertions.assertEquals(slot, root.getAttribute("slot"));
        Assertions.assertEquals("contents", root.getStyle().get("display"));
    }
}
