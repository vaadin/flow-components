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

import static com.vaadin.flow.component.button.tests.CspViolationPage.BLOCKED_IMAGE_URL;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import com.vaadin.flow.testutil.TestPath;
import com.vaadin.testbench.TestBenchElement;
import com.vaadin.tests.AbstractComponentIT;
import com.vaadin.tests.CspViolationCollector;

/**
 * Checks that the browser reports the Content Security Policy violations of a
 * page to {@link #checkCspViolations()}, so that the check after each test does
 * not pass only because nothing was recorded.
 * <p>
 * The browser enforces the policy only in production mode, as in the merged
 * integration tests on CI. In development mode, the tests are skipped.
 */
@TestPath("vaadin-button/csp-violation")
public class CspViolationIT extends AbstractComponentIT {

    private final List<CspViolation> checkedViolations = new ArrayList<>();
    private boolean acceptViolations = true;

    @Before
    public void init() {
        open();
        waitForAddBlockedImageButton();
        Assume.assumeTrue(
                "The browser enforces the Content Security Policy only in production mode",
                isProductionMode());
    }

    @Override
    protected boolean isExpectedCspViolation(CspViolation violation) {
        checkedViolations.add(violation);
        return acceptViolations;
    }

    @Test
    public void addBlockedImage_violationChecked() {
        addBlockedImageAndWaitForViolation();

        checkCspViolations();

        assertBlockedImageViolationChecked();
    }

    @Test
    public void addBlockedImage_reload_violationChecked() {
        addBlockedImageAndWaitForViolation();

        getDriver().navigate().refresh();
        waitForAddBlockedImageButton();
        checkCspViolations();

        assertBlockedImageViolationChecked();
    }

    @Test
    public void addBlockedImage_violationNotExpected_checkFails() {
        acceptViolations = false;
        addBlockedImageAndWaitForViolation();

        AssertionError error = Assert.assertThrows(AssertionError.class,
                this::checkCspViolations);

        Assert.assertTrue(error.getMessage(),
                error.getMessage().contains(BLOCKED_IMAGE_URL));
    }

    private void addBlockedImageAndWaitForViolation() {
        $(TestBenchElement.class).id("add-blocked-image").click();
        waitUntil(driver -> (Boolean) executeScript(
                "return !!sessionStorage.getItem(arguments[0])",
                CspViolationCollector.STORAGE_KEY));
    }

    private void assertBlockedImageViolationChecked() {
        Assert.assertEquals(checkedViolations.toString(), 1,
                checkedViolations.size());
        CspViolation violation = checkedViolations.get(0);
        Assert.assertEquals("img-src", violation.directive());
        Assert.assertEquals(BLOCKED_IMAGE_URL, violation.blockedUri());
    }

    private void waitForAddBlockedImageButton() {
        $(TestBenchElement.class).attribute("id", "add-blocked-image")
                .waitForFirst();
    }

    private boolean isProductionMode() {
        return (Boolean) executeScript(
                """
                        const clients = window.Vaadin.Flow.clients;
                        return Object.values(clients).some(client => client.productionMode);
                        """);
    }
}
