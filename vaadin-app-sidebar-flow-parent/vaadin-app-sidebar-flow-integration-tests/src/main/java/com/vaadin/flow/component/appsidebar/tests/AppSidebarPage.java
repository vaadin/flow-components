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

import com.vaadin.flow.component.appsidebar.AppSidebar;
import com.vaadin.flow.component.appsidebar.AppSidebarRailMode;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.dom.Style;
import com.vaadin.flow.router.Route;

@Route("vaadin-app-sidebar")
public class AppSidebarPage extends Div {

    public AppSidebarPage() {
        var search = new Input();
        search.setPlaceholder("Search");

        var mainNav = new SideNav();
        mainNav.addItem(new SideNavItem("Home", "vaadin-app-sidebar",
                VaadinIcon.HOME.create()));
        mainNav.addItem(
                new SideNavItem("People", "people", VaadinIcon.USERS.create()));
        mainNav.addItem(new SideNavItem("Calendar", "calendar",
                VaadinIcon.CALENDAR.create()));

        var footerNav = new SideNav();
        footerNav.addItem(new SideNavItem("Support", "support",
                VaadinIcon.LIFEBUOY.create()));

        var sidebar = new AppSidebar();
        sidebar.setHeight("100vh");
        sidebar.setHeaderTitle("My App");
        sidebar.setLogo(VaadinIcon.VAADIN_H.create());
        sidebar.getHeader().add(search);
        sidebar.getContent().add(mainNav);
        sidebar.getFooter().add(footerNav);

        var toggleRail = new NativeButton("Toggle rail",
                event -> sidebar.setRail(!sidebar.isRail()));
        toggleRail.setId("toggle-rail");

        var toggleRailMode = new NativeButton("Toggle rail mode",
                event -> sidebar.setRailMode(
                        sidebar.getRailMode() == AppSidebarRailMode.ICON_ONLY
                                ? AppSidebarRailMode.ICON_ON_TOP
                                : AppSidebarRailMode.ICON_ONLY));
        toggleRailMode.setId("toggle-rail-mode");

        getStyle().setDisplay(Style.Display.FLEX);
        add(sidebar, new Div(toggleRail, toggleRailMode));
    }
}
