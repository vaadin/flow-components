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

import java.util.Arrays;

/**
 * Defines how the components in an {@link AppSidebar} look when the sidebar is
 * shown as a rail.
 *
 * @see AppSidebar#setRailMode(AppSidebarRailMode)
 * @since 25.5
 */
public enum AppSidebarRailMode {
    /**
     * Only the icons are shown. The labels are shown as tooltips on hover and
     * keyboard focus. The header title is visually hidden.
     */
    ICON_ONLY("icon-only"),
    /**
     * The labels are shown under the icons, in a smaller font. The header title
     * is shown under the logo.
     */
    ICON_ON_TOP("icon-on-top");

    private final String value;

    AppSidebarRailMode(String value) {
        this.value = value;
    }

    String getValue() {
        return value;
    }

    static AppSidebarRailMode fromValue(String value) {
        return Arrays.stream(values()).filter(mode -> mode.value.equals(value))
                .findFirst().orElse(ICON_ONLY);
    }
}
