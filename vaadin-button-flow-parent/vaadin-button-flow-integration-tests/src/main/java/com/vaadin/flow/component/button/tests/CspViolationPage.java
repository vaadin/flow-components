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
package com.vaadin.flow.component.button.tests;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.router.Route;

/**
 * View for testing that the integration tests detect Content Security Policy
 * violations: the strict policy of the test application blocks images from
 * other origins.
 */
@Route("vaadin-button/csp-violation")
public class CspViolationPage extends Div {

    public static final String BLOCKED_IMAGE_URL = "https://example.com/csp-violation.png";

    public CspViolationPage() {
        NativeButton addBlockedImage = new NativeButton("Add blocked image",
                event -> add(new Image(BLOCKED_IMAGE_URL, "")));
        addBlockedImage.setId("add-blocked-image");
        add(addBlockedImage);
    }
}
