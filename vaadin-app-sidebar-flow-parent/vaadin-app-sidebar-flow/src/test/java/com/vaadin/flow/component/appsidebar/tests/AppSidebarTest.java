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

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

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
    void addToSections_componentsAddedToSectionSlots() {
        var header = new Span();
        var content = new Span();
        var footer = new Span();
        sidebar.getFooter().add(footer);
        sidebar.getContent().add(content);
        sidebar.getHeader().add(header);

        Assertions.assertEquals(List.of(footer, content, header),
                sidebar.getChildren().toList());
        Assertions.assertEquals("header-content",
                header.getElement().getAttribute("slot"));
        Assertions.assertFalse(content.getElement().hasAttribute("slot"));
        Assertions.assertEquals("footer",
                footer.getElement().getAttribute("slot"));

        Assertions.assertEquals(List.of(header),
                sidebar.getHeader().getChildren().toList());
        Assertions.assertEquals(List.of(content),
                sidebar.getContent().getChildren().toList());
        Assertions.assertEquals(List.of(footer),
                sidebar.getFooter().getChildren().toList());
    }

    @Test
    void remove_componentRemovedAndSlotAttributeRemoved() {
        var component = new Span();
        sidebar.getFooter().add(component);

        sidebar.getFooter().remove(component);

        Assertions.assertNull(component.getElement().getParent());
        Assertions.assertFalse(component.getElement().hasAttribute("slot"));
    }

    @Test
    void removeAll_onlySectionComponentsRemoved() {
        var header = new Span();
        var content = new Span();
        sidebar.getHeader().add(header);
        sidebar.getContent().add(content);
        sidebar.getFooter().add(new Span(), new Span());

        sidebar.getFooter().removeAll();

        Assertions.assertEquals(List.of(header, content),
                sidebar.getChildren().toList());
    }

    @Test
    void addComponentAtIndex_componentAddedAtSectionIndex() {
        var first = new Span();
        var second = new Span();
        var third = new Span();
        sidebar.getFooter().add(first);
        sidebar.getContent().add(new Span());
        sidebar.getFooter().add(third);

        sidebar.getFooter().addComponentAtIndex(1, second);

        Assertions.assertEquals("footer",
                second.getElement().getAttribute("slot"));
        Assertions.assertEquals(List.of(first, second, third),
                sidebar.getFooter().getChildren().toList());
    }

    @Test
    void replace_newComponentTakesPositionAndSlot() {
        var first = new Span();
        var second = new Span();
        var replacement = new Span();
        sidebar.getFooter().add(first, second);

        sidebar.getFooter().replace(first, replacement);

        Assertions.assertEquals(List.of(replacement, second),
                sidebar.getFooter().getChildren().toList());
        Assertions.assertEquals("footer",
                replacement.getElement().getAttribute("slot"));
        Assertions.assertNull(first.getElement().getParent());
        Assertions.assertFalse(first.getElement().hasAttribute("slot"));
    }

    @Test
    void setHeaderTitle_getHeaderTitle() {
        Assertions.assertNull(sidebar.getHeaderTitle());
        Assertions.assertFalse(sidebar.getElement().hasProperty("headerTitle"));

        sidebar.setHeaderTitle("My App");
        Assertions.assertEquals("My App", sidebar.getHeaderTitle());
        Assertions.assertEquals("My App",
                sidebar.getElement().getProperty("headerTitle"));

        sidebar.setHeaderTitle(null);
        Assertions.assertNull(sidebar.getHeaderTitle());
        Assertions.assertFalse(sidebar.getElement().hasProperty("headerTitle"));
    }

    @Test
    void setLogo_getLogo() {
        Assertions.assertNull(sidebar.getLogo());

        var logo = new Span();
        sidebar.setLogo(logo);
        Assertions.assertEquals(logo, sidebar.getLogo());
        Assertions.assertEquals(sidebar.getElement(),
                logo.getElement().getParent());
        Assertions.assertEquals("logo", logo.getElement().getAttribute("slot"));

        sidebar.setLogo(null);
        Assertions.assertNull(sidebar.getLogo());
        Assertions.assertNull(logo.getElement().getParent());
        Assertions.assertFalse(logo.getElement().hasAttribute("slot"));
    }

    @Test
    void setLogo_logoNotInSections() {
        sidebar.setLogo(new Span());

        Assertions.assertEquals(0, sidebar.getHeader().getComponentCount());
        Assertions.assertEquals(0, sidebar.getContent().getComponentCount());
        Assertions.assertEquals(0, sidebar.getFooter().getComponentCount());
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
}
