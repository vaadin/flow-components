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

import com.vaadin.experimental.FeatureFlags;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;

/**
 * App Sidebar is a sidebar for application navigation, with a header, a
 * scrollable content area and a footer.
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
}
