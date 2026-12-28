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

import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.stream.Collectors;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.vaadin.flow.testutil.TestPath;
import com.vaadin.flow.testutil.net.PortProber;
import com.vaadin.testbench.Parameters;
import com.vaadin.testbench.ScreenshotOnFailureRule;
import com.vaadin.testbench.TestBench;
import com.vaadin.testbench.TestBenchTestCase;

/**
 * Base class for Flow component integration tests.
 * <p>
 * Extends {@link TestBenchTestCase} directly and manages a headless Chrome
 * driver that is reused across all test methods in the same test class. By
 * default the driver is started locally; setting {@code -Dtest.use.hub=true}
 * routes driver creation to a Selenium Grid endpoint configured via
 * {@code -Dtest.hub.url} (default {@code http://localhost:4444/wd/hub}).
 * <p>
 * This test setup does not support running tests in parallel. The only way to
 * parallelize tests is forking separate JVMs that run one suite at a time, for
 * example using {@code failsafe.forkCount}.
 * <p>
 * Test classes must be annotated with {@link TestPath} to specify the URL path
 * of the test view.
 */
public abstract class AbstractComponentIT extends TestBenchTestCase {

    private static final Logger logger = LoggerFactory
            .getLogger(AbstractComponentIT.class);

    private static final boolean REUSE_DRIVER = Boolean
            .getBoolean("test.reuseDriver");

    private static final boolean USE_HUB = Boolean.getBoolean("test.use.hub");

    private static final String HUB_URL = System.getProperty("test.hub.url",
            "http://" + Parameters.getHubHostname() + ":4444/wd/hub");

    private static final ThreadLocal<WebDriver> sharedDriver = new ThreadLocal<>();

    @Rule
    public ScreenshotOnFailureRule screenshotOnFailure = new ScreenshotOnFailureRule(
            this, false);

    @BeforeClass
    public static void createDriver() {
        if (!REUSE_DRIVER) {
            return;
        }
        WebDriver driver = createWebDriver();
        driver.manage().window().setSize(new Dimension(1024, 800));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(10));
        sharedDriver.set(driver);
    }

    @Before
    public void resetDriver() throws Exception {
        if (!REUSE_DRIVER) {
            WebDriver driver = createWebDriver();
            driver.manage().window().setSize(new Dimension(1024, 800));
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(10));
            sharedDriver.set(driver);
        }
        setDriver(sharedDriver.get());
        getDriver().manage().deleteAllCookies();
        getDriver().navigate().to("about:blank");
    }

    @After
    public void quitDriverPerMethod() {
        try {
            checkCspViolations();
        } finally {
            if (!REUSE_DRIVER) {
                tryQuitDriver(sharedDriver.get());
                sharedDriver.remove();
            }
        }
    }

    @AfterClass
    public static void quitDriver() {
        if (!REUSE_DRIVER) {
            return;
        }
        tryQuitDriver(sharedDriver.get());
        sharedDriver.remove();
    }

    // ----- Test path and URL resolution -----

    protected String getTestPath() {
        TestPath annotation = getClass().getAnnotation(TestPath.class);
        if (annotation == null) {
            throw new IllegalStateException(
                    "The test class should be annotated with @TestPath");
        }
        String path = annotation.value();
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return path;
    }

    protected String getRootURL() {
        String host = "localhost";
        if (USE_HUB) {
            host = findHostAddress();
        }
        return "http://" + host + ":8080";
    }

    private String findHostAddress() {
        try {
            return NetworkInterface.networkInterfaces()
                    .filter((networkInterface) -> {
                        try {
                            return networkInterface.isUp()
                                    && !networkInterface.isLoopback()
                                    && !networkInterface.isVirtual();
                        } catch (SocketException e) {
                            return false;
                        }
                    }).flatMap(NetworkInterface::inetAddresses)
                    .filter(InetAddress::isSiteLocalAddress)
                    .map(InetAddress::getHostAddress).findFirst()
                    .orElseThrow(() -> {
                        return new RuntimeException(
                                "No compatible (10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16) ip address found.");
                    });
        } catch (SocketException e) {
            throw new RuntimeException("Could not find the host name", e);
        }
    }

    protected String getTestURL(String... parameters) {
        return getTestURL(getRootURL(), getTestPath(), parameters);
    }

    public static String getTestURL(String rootUrl, String testPath,
            String... parameters) {
        while (rootUrl.endsWith("/")) {
            rootUrl = rootUrl.substring(0, rootUrl.length() - 1);
        }
        rootUrl = rootUrl + testPath;

        if (parameters != null && parameters.length != 0) {
            if (!rootUrl.contains("?")) {
                rootUrl += "?";
            } else {
                rootUrl += "&";
            }
            rootUrl += Arrays.stream(parameters)
                    .collect(Collectors.joining("&"));
        }

        return rootUrl;
    }

    protected void open() {
        open((String[]) null);
    }

    protected void open(String... parameters) {
        String url = getTestURL(parameters);
        TimeoutException lastTimeout = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                getDriver().get(url);
                waitForDevServer();
                return;
            } catch (TimeoutException e) {
                lastTimeout = e;
                logger.warn(
                        "Page load timed out for {} (attempt {}/3), retrying",
                        url, attempt);
            }
        }
        throw lastTimeout;
    }

    // ----- Driver management -----

    private static void tryQuitDriver(WebDriver driver) {
        try {
            driver.quit();
        } catch (Exception e) {
            // Ignore - driver may already be dead
        }
    }

    private static boolean isJavaInDebugMode() {
        return ManagementFactory.getRuntimeMXBean().getInputArguments()
                .toString().contains("jdwp");
    }

    private static WebDriver createWebDriver() {
        for (int i = 0; i < 3; i++) {
            try {
                if (USE_HUB) {
                    return tryCreateRemoteDriver();
                }

                return tryCreateChromeDriver();
            } catch (Exception e) {
                logger.warn("Unable to create driver on attempt " + i, e);
            }
        }
        throw new RuntimeException(
                "Gave up trying to create a driver instance");
    }

    private static ChromeOptions buildChromeOptions() {
        ChromeOptions options = new ChromeOptions();
        if (!isJavaInDebugMode()) {
            options.addArguments("--headless=new", "--disable-gpu",
                    "--disable-backgrounding-occluded-windows");
        }

        String extraArgs = System.getenv("TESTBENCH_CHROME_EXTRA_ARGS");
        if (extraArgs != null && !extraArgs.isBlank()) {
            options.addArguments(extraArgs.split("\\s+"));
        }

        String chromeBinary = System.getenv("TESTBENCH_CHROME_BINARY");
        if (chromeBinary != null && !chromeBinary.isBlank()) {
            options.setBinary(chromeBinary);
        }
        return options;
    }

    private static WebDriver tryCreateChromeDriver() {
        ChromeOptions options = buildChromeOptions();
        int port = PortProber.findFreePort();
        ChromeDriverService service = new ChromeDriverService.Builder()
                .usingPort(port).withSilent(true).build();
        ChromeDriver chromeDriver = new ChromeDriver(service, options);
        return TestBench.createDriver(chromeDriver);
    }

    private static WebDriver tryCreateRemoteDriver()
            throws MalformedURLException {
        ChromeOptions options = buildChromeOptions();
        RemoteWebDriver remoteDriver = new RemoteWebDriver(
                URI.create(HUB_URL).toURL(), options);
        return TestBench.createDriver(remoteDriver);
    }

    // ----- Test helper methods -----

    /**
     * Waits up to 10s for the given condition to become false.
     */
    protected <T> void waitUntilNot(ExpectedCondition<T> condition) {
        waitUntilNot(condition, 10);
    }

    /**
     * Waits the given number of seconds for the given condition to become
     * false.
     */
    protected <T> void waitUntilNot(ExpectedCondition<T> condition,
            long timeoutInSeconds) {
        waitUntil(ExpectedConditions.not(condition), timeoutInSeconds);
    }

    /**
     * Returns true if an element can be found from the driver with given
     * selector.
     */
    public boolean isElementPresent(By by) {
        try {
            WebElement element = getDriver().findElement(by);
            return element != null;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Clicks on the element, using JS. This method is more convenient than
     * Selenium {@code findElement(By.id(urlId)).click()}, because Selenium
     * method changes scroll position, which is not always needed.
     */
    protected void clickElementWithJs(String elementId) {
        executeScript(String.format("document.getElementById('%s').click();",
                elementId));
    }

    /**
     * Clicks on the element, using JS.
     */
    protected void clickElementWithJs(WebElement element) {
        executeScript("arguments[0].click();", element);
    }

    protected void waitForElementPresent(final By by) {
        waitUntil(ExpectedConditions.presenceOfElementLocated(by));
    }

    protected void waitForElementNotPresent(final By by) {
        waitUntil(input -> input.findElements(by).isEmpty());
    }

    protected void waitForElementVisible(final By by) {
        waitUntil(ExpectedConditions.visibilityOfElementLocated(by));
    }

    /**
     * Scrolls the page to the element given using javascript.
     */
    protected void scrollToElement(WebElement element) {
        Objects.requireNonNull(element,
                "The element to scroll to should not be null");
        getCommandExecutor().executeScript("arguments[0].scrollIntoView(true);",
                element);
    }

    /**
     * Scrolls the page to the element specified and clicks it.
     */
    protected void scrollIntoViewAndClick(WebElement element) {
        scrollToElement(element);
        element.click();
    }

    /**
     * Gets the log entries from the browser that have the given logging level
     * or higher.
     */
    protected List<LogEntry> getLogEntries(Level level) {
        getCommandExecutor().waitForVaadin();

        return getDriver().manage().logs().get(LogType.BROWSER).getAll()
                .stream()
                .filter(logEntry -> logEntry.getLevel().intValue() >= level
                        .intValue())
                .filter(logEntry -> !logEntry.getMessage()
                        .contains("favicon.ico"))
                .toList();
    }

    private static final String WEB_SOCKET_CONNECTION_ERROR_PREFIX = "WebSocket connection to ";

    /**
     * Checks browser's log entries, throws an error for any client-side error
     * and logs any client-side warnings.
     */
    protected void checkLogsForErrors(
            Predicate<String> acceptableMessagePredicate) {
        getLogEntries(Level.WARNING).forEach(logEntry -> {
            if (logEntry.getMessage().contains(
                    "Lit is in dev mode. Not recommended for production")) {
                return;
            }
            if ((Objects.equals(logEntry.getLevel(), Level.SEVERE)
                    || logEntry.getMessage().contains(" 404 "))
                    && !logEntry.getMessage()
                            .contains(WEB_SOCKET_CONNECTION_ERROR_PREFIX)
                    && !acceptableMessagePredicate
                            .test(logEntry.getMessage())) {
                throw new AssertionError(String
                        .format("Error message in browser log: %s", logEntry));
            } else {
                LoggerFactory.getLogger(AbstractComponentIT.class.getName())
                        .warn("This message in browser log console may be a potential error: '{}'",
                                logEntry);
            }
        });
    }

    /**
     * Checks browser's log entries, throws an error for any client-side error
     * and logs any client-side warnings.
     */
    protected void checkLogsForErrors() {
        checkLogsForErrors(msg -> false);
    }

    /**
     * A Content Security Policy violation that the browser enforced.
     *
     * @param directive
     *            the directive that was violated, such as {@code script-src}
     * @param blockedUri
     *            the URI of the blocked resource, or {@code inline} or
     *            {@code eval} for blocked inline code
     * @param source
     *            the file and line of the code that caused the violation
     * @param sample
     *            the start of the blocked code, if the policy asks for it
     * @param page
     *            the URL of the page where the violation happened
     */
    public record CspViolation(String directive, String blockedUri,
            String source, String sample, String page) {
    }

    /**
     * Checks whether a Content Security Policy violation that the browser
     * enforced is expected by the test, so that it does not fail the test. By
     * default, no violation is expected.
     *
     * @param violation
     *            the violation the browser enforced
     * @return {@code true} if the violation does not fail the test
     */
    protected boolean isExpectedCspViolation(CspViolation violation) {
        return false;
    }

    /**
     * Fails if the browser enforced a Content Security Policy violation during
     * the test that {@link #isExpectedCspViolation(CspViolation)} does not
     * accept. Runs after every test.
     * <p>
     * The violations are recorded by {@link CspViolationCollector} in the
     * session storage of the browser tab, so the check covers every page of the
     * application that the test opened in that tab, also before a reload or a
     * navigation. Reading them also clears them, so that the next test starts
     * with none.
     * <p>
     * The browser enforces the policy only in production mode; in development
     * mode Vaadin sends it as report-only, and nothing is recorded. When the
     * Vaadin client of the page runs in production mode, as in the merged
     * integration tests on CI, the page must have the collector, and the test
     * fails if it does not. In development mode, such as in the integration
     * tests of a single module, whose application does not include the
     * collector, a page without it is not checked.
     */
    protected void checkCspViolations() {
        if (getDriver() == null) {
            return;
        }
        Object result;
        try {
            result = executeScript(
                    """
                            if (location.origin !== new URL(arguments[1]).origin) {
                              return null;
                            }
                            const flow = window.Vaadin && window.Vaadin.Flow;
                            const stored = sessionStorage.getItem(arguments[0]);
                            sessionStorage.removeItem(arguments[0]);
                            return {
                              productionMode: !!(flow && flow.clients) &&
                                Object.values(flow.clients).some(client => client.productionMode),
                              installed: !!(flow && flow.cspViolationCollector),
                              violations: stored ? JSON.parse(stored) : []
                            };
                            """,
                    CspViolationCollector.STORAGE_KEY, getRootURL());
        } catch (JavascriptException e) {
            // A bug in the script above must not skip the check silently
            throw e;
        } catch (WebDriverException e) {
            // No page to check, for example when the driver is closed or an
            // alert is open
            logger.debug("Skipped the Content Security Policy violation check",
                    e);
            return;
        }
        if (!(result instanceof Map<?, ?> page)) {
            return;
        }
        if (Boolean.TRUE.equals(page.get("productionMode"))
                && !Boolean.TRUE.equals(page.get("installed"))) {
            throw new AssertionError(
                    "The page runs in production mode, where the browser enforces the Content Security Policy, but "
                            + CspViolationCollector.class.getSimpleName()
                            + " did not install its script on the page, so violations cannot be checked");
        }
        List<CspViolation> unexpected = ((List<?>) page.get("violations"))
                .stream().map(item -> (Map<?, ?>) item)
                .map(item -> new CspViolation(
                        Objects.toString(item.get("directive"), null),
                        Objects.toString(item.get("blockedUri"), null),
                        Objects.toString(item.get("source"), null),
                        Objects.toString(item.get("sample"), null),
                        Objects.toString(item.get("page"), null)))
                .filter(violation -> !isExpectedCspViolation(violation))
                .toList();
        if (!unexpected.isEmpty()) {
            throw new AssertionError(
                    "The browser enforced Content Security Policy violations:\n"
                            + unexpected.stream().map(CspViolation::toString)
                                    .collect(Collectors.joining("\n")));
        }
    }

    /**
     * If dev server start in progress wait until it's started. Otherwise return
     * immediately.
     */
    protected void waitForDevServer() {
        Object result;
        do {
            getCommandExecutor().waitForVaadin();
            result = getCommandExecutor().executeScript(
                    "return window.Vaadin && window.Vaadin.Flow && window.Vaadin.Flow.devServerIsNotLoaded;");
        } while (Boolean.TRUE.equals(result));
    }

    /**
     * Gets a property value from a web element using JavaScript.
     */
    public String getProperty(WebElement element, String propertyName) {
        Object result = executeScript(
                "return arguments[0]." + propertyName + ";", element);
        return result == null ? null : String.valueOf(result);
    }

}
