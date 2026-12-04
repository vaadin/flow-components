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
package com.vaadin.tests;

import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Element;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;

/**
 * Records every Content Security Policy violation that the browser reports on a
 * page of the integration test application, so that {@link AbstractComponentIT}
 * can read them back after each test from {@value #VIOLATIONS}.
 * <p>
 * The listener is an inline script added first to the head of the bootstrap
 * page. It has to be inline and first: a module loaded with the bundle would
 * miss the violations reported while the page is still parsed. Vaadin puts the
 * nonce of the response on it, as on every other script of the page.
 * <p>
 * Registered through {@code META-INF/services}, so it is active wherever this
 * module is on the class path of the application: in the merged integration
 * tests WAR, which CI runs in production mode with the strict policy.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
public class CspViolationCollector implements VaadinServiceInitListener {

    /**
     * The global array that holds the recorded violations.
     */
    public static final String VIOLATIONS = "window.Vaadin.Flow.cspViolations";

    static final String SCRIPT = """
            window.Vaadin = window.Vaadin || {};
            window.Vaadin.Flow = window.Vaadin.Flow || {};
            window.Vaadin.Flow.cspViolations = [];
            document.addEventListener('securitypolicyviolation', function (event) {
              window.Vaadin.Flow.cspViolations.push({
                directive: event.effectiveDirective,
                blockedUri: event.blockedURI,
                source: event.sourceFile + ':' + event.lineNumber,
                sample: event.sample
              });
            });
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            Element script = response.getDocument().head()
                    .prependElement("script");
            script.appendChild(new DataNode(SCRIPT));
        });
    }
}
