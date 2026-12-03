/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.charts.model;

import java.util.Map;

import com.vaadin.flow.internal.UrlUtil;
import com.vaadin.flow.server.InitParameters;

/**
 * Options for the exporting module. For an overview on the matter, see
 * <a href="http://www.highcharts.com/docs/export-module/export-module-overview"
 * >the docs</a>.
 * 
 * @since 6.0.1
 */
public class Exporting extends AbstractConfigurationObject {

    private Boolean allowHTML;
    private Buttons buttons;
    private Boolean enabled;
    private String _fn_error;
    private ChartFunction error;
    private Boolean fallbackToExportServer;
    private String filename;
    private String libURL;
    private Map<String, ExportingMenuItemDefinition> menuItemDefinitions;
    private Number printMaxWidth;
    private Number scale;
    private Number sourceHeight;
    private Number sourceWidth;
    private ExportFileType type;
    private String url;
    private Number width;

    public Exporting() {
    }

    /**
     * @see #setAllowHTML(Boolean)
     */
    public Boolean getAllowHTML() {
        return allowHTML;
    }

    /**
     * <p>
     * Experimental setting to allow HTML inside the chart (added through the
     * <code>useHTML</code> options), directly in the exported image. This
     * allows you to preserve complicated HTML structures like tables or
     * bi-directional text in exported charts.
     * </p>
     *
     * <p>
     * Disclaimer: The HTML is rendered in a <code>foreignObject</code> tag in
     * the generated SVG. The official export server is based on PhantomJS,
     * which supports this, but other SVG clients, like Batik, does not support
     * it. This also applies to downloaded SVG that you want to open in a
     * desktop client.
     * </p>
     * <p>
     * Defaults to: false
     */
    public void setAllowHTML(Boolean allowHTML) {
        this.allowHTML = allowHTML;
    }

    /**
     * @see #setButtons(Buttons)
     */
    public Buttons getButtons() {
        if (buttons == null) {
            buttons = new Buttons();
        }
        return buttons;
    }

    /**
     * Options for the export related buttons, print and export. In addition to
     * the default buttons listed here, custom buttons can be added. See
     * <a href="#navigation.buttonOptions">navigation.buttonOptions</a> for
     * general options.
     */
    public void setButtons(Buttons buttons) {
        this.buttons = buttons;
    }

    public Exporting(Boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * @see #setEnabled(Boolean)
     */
    public Boolean getEnabled() {
        return enabled;
    }

    /**
     * Whether to enable the exporting module. Disabling the module will hide
     * the context button, but API methods will still be available.
     * <p>
     * Defaults to: true
     */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * @deprecated Returns the source code of a function set with
     *             {@link #setError(String)}, which is deprecated. Use
     *             {@link #getErrorFunction()} for a function set with
     *             {@link #setErrorFunction(ChartFunction)}.
     */
    @Deprecated(since = "25.4")
    public String getError() {
        return _fn_error;
    }

    /**
     * Sets the JavaScript function of the <code>error</code> option, as the
     * source code of the function.
     * <p>
     * The browser compiles the function from this string, which a Content
     * Security Policy without <code>unsafe-eval</code> blocks: in the strict
     * CSP mode, sending a chart configuration that has a function throws a
     * {@link com.vaadin.flow.server.ContentSecurityPolicyViolationException}.
     * <p>
     * Setting a function this way clears a function set with
     * {@link #setErrorFunction(ChartFunction)}, which works without compiling
     * JavaScript in the browser.
     *
     * @param _fn_error
     *            the source code of the JavaScript function
     * @deprecated JavaScript that is sent as a string is compiled by the
     *             browser. Declare the function in a
     *             {@link com.vaadin.flow.js.JsDefinition JsDefinition}
     *             interface and set it with
     *             {@link #setErrorFunction(ChartFunction)}.
     */
    @Deprecated(since = "25.4")
    public void setError(String _fn_error) {
        this._fn_error = _fn_error;
        this.error = null;
    }

    /**
     * @see #setErrorFunction(ChartFunction)
     */
    public ChartFunction getErrorFunction() {
        return error;
    }

    /**
     * Sets the function of the <code>error</code> option, declared in a
     * {@link com.vaadin.flow.js.JsDefinition JsDefinition} interface. The
     * browser runs the function from the frontend bundle, so it works under a
     * Content Security Policy without <code>unsafe-eval</code>.
     * <p>
     * Setting a function this way clears a function set with
     * {@link #setError(String)}.
     * <p>
     * A chart exported to SVG with <code>SVGGenerator</code> does not have the
     * function. Neither does a chart state saved or restored with
     * <code>ChartAiController</code>.
     *
     * @param error
     *            the function, or <code>null</code> to remove it
     * @since 25.4
     */
    public void setErrorFunction(ChartFunction error) {
        this.error = error;
        this._fn_error = null;
    }

    /**
     * @see #setFallbackToExportServer(Boolean)
     */
    public Boolean getFallbackToExportServer() {
        return fallbackToExportServer;
    }

    /**
     * Whether or not to fall back to the export server if the offline-exporting
     * module is unable to export the chart on the client side.
     * <p>
     * Defaults to: true
     */
    public void setFallbackToExportServer(Boolean fallbackToExportServer) {
        this.fallbackToExportServer = fallbackToExportServer;
    }

    /**
     * @see #setFilename(String)
     */
    public String getFilename() {
        return filename;
    }

    /**
     * The filename, without extension, to use for the exported chart.
     * <p>
     * Defaults to: chart
     */
    public void setFilename(String filename) {
        this.filename = filename;
    }

    /**
     * @see #setLibURL(String)
     */
    public String getLibURL() {
        return libURL;
    }

    /**
     * Path where Highcharts will look for export module dependencies to load on
     * demand if they don't already exist on <code>window</code>.
     *
     * Should currently point to location of
     * <a href="https://github.com/canvg/canvg">CanVG</a> library,
     * <a href="https://github.com/canvg/canvg">RGBColor.js</a>,
     * <a href="https://github.com/yWorks/jsPDF">jsPDF</a> and
     * <a href="https://github.com/yWorks/svg2pdf.js">svg2pdf.js</a>, required
     * for client side export in certain browsers.
     * <p>
     * Defaults to: https://code.highcharts.com/{version}/lib
     *
     * @throws IllegalArgumentException
     *             if {@code libURL} uses a scheme that is not considered safe;
     *             see {@link #setUnsafeLibURL(String)} and the
     *             {@value InitParameters#URL_SAFE_SCHEMES} configuration
     *             property
     * @see #setUnsafeLibURL(String)
     */
    public void setLibURL(String libURL) {
        if (libURL != null && !UrlUtil.isSafeUrl(libURL)) {
            throw new IllegalArgumentException(UrlUtil.getUnsafeUrlMessage(
                    "libURL", libURL, "setUnsafeLibURL(String)"));
        }
        this.libURL = libURL;
    }

    /**
     * Sets the path for the export module dependencies without validating its
     * scheme.
     * <p>
     * Unlike {@link #setLibURL(String)}, this method does not reject URLs based
     * on the {@value InitParameters#URL_SAFE_SCHEMES} configuration. Use it
     * only for URLs that are fully under your control and known to be safe.
     * Passing untrusted input here can expose the application to cross-site
     * scripting (XSS) attacks.
     *
     * @see #setLibURL(String)
     *
     * @param libURL
     *            the path where Highcharts will look for export module
     *            dependencies
     * @since 25.1.10
     */
    public void setUnsafeLibURL(String libURL) {
        this.libURL = libURL;
    }

    /**
     * @see #setMenuItemDefinitions(Map)
     */
    public Map<String, ExportingMenuItemDefinition> getMenuItemDefinitions() {
        return menuItemDefinitions;
    }

    /**
     * <p>
     * An object consisting of definitions for the menu items in the context
     * menu. Each key value pair has a <code>key</code> that is referenced in
     * the <a href="#exporting.buttons.contextButton.menuItems">menuItems</a>
     * setting, and a <code>value</code>, which is an object with the following
     * properties:
     * </p>
     * <dl>
     * <dt>onclick</dt>
     * <dd>The click handler for the menu item</dd>
     * <dt>text</dt>
     * <dd>The text for the menu item</dt>
     * <dt>textKey</dt>
     * <dd>If internationalization is required, the key to a language
     * string</dd>
     * <dl>
     */
    public void setMenuItemDefinitions(
            Map<String, ExportingMenuItemDefinition> menuItemDefinitions) {
        this.menuItemDefinitions = menuItemDefinitions;
    }

    /**
     * @see #setPrintMaxWidth(Number)
     */
    public Number getPrintMaxWidth() {
        return printMaxWidth;
    }

    /**
     * When printing the chart from the menu item in the burger menu, if the
     * on-screen chart exceeds this width, it is resized. After printing or
     * cancelled, it is restored. The default width makes the chart fit into
     * typical paper format. Note that this does not affect the chart when
     * printing the web page as a whole.
     * <p>
     * Defaults to: 780
     */
    public void setPrintMaxWidth(Number printMaxWidth) {
        this.printMaxWidth = printMaxWidth;
    }

    /**
     * @see #setScale(Number)
     */
    public Number getScale() {
        return scale;
    }

    /**
     * Defines the scale or zoom factor for the exported image compared to the
     * on-screen display. While for instance a 600px wide chart may look good on
     * a website, it will look bad in print. The default scale of 2 makes this
     * chart export to a 1200px PNG or JPG.
     * <p>
     * Defaults to: 2
     */
    public void setScale(Number scale) {
        this.scale = scale;
    }

    /**
     * @see #setSourceHeight(Number)
     */
    public Number getSourceHeight() {
        return sourceHeight;
    }

    /**
     * Analogous to <a href="#exporting.sourceWidth">sourceWidth</a>
     */
    public void setSourceHeight(Number sourceHeight) {
        this.sourceHeight = sourceHeight;
    }

    /**
     * @see #setSourceWidth(Number)
     */
    public Number getSourceWidth() {
        return sourceWidth;
    }

    /**
     * The width of the original chart when exported, unless an explicit
     * <a href="#chart.width">chart.width</a> is set. The width exported raster
     * image is then multiplied by <a href="#exporting.scale">scale</a>.
     */
    public void setSourceWidth(Number sourceWidth) {
        this.sourceWidth = sourceWidth;
    }

    /**
     * @see #setType(ExportFileType)
     */
    public ExportFileType getType() {
        return type;
    }

    /**
     * Default MIME type for exporting if <code>chart.exportChart()</code> is
     * called without specifying a <code>type</code> option. Possible values are
     * <code>image/png</code>, <code>image/jpeg</code>,
     * <code>application/pdf</code> and <code>image/svg+xml</code>.
     * <p>
     * Defaults to: image/png
     */
    public void setType(ExportFileType type) {
        this.type = type;
    }

    /**
     * @see #setUrl(String)
     */
    public String getUrl() {
        return url;
    }

    /**
     * The URL for the server module converting the SVG string to an image
     * format. By default this points to Highchart's free web service.
     * <p>
     * Defaults to: https://export.highcharts.com
     *
     * @throws IllegalArgumentException
     *             if {@code url} uses a scheme that is not considered safe; see
     *             {@link #setUnsafeUrl(String)} and the
     *             {@value InitParameters#URL_SAFE_SCHEMES} configuration
     *             property
     * @see #setUnsafeUrl(String)
     */
    public void setUrl(String url) {
        if (url != null && !UrlUtil.isSafeUrl(url)) {
            throw new IllegalArgumentException(UrlUtil
                    .getUnsafeUrlMessage("url", url, "setUnsafeUrl(String)"));
        }
        this.url = url;
    }

    /**
     * Sets the URL for the export server without validating its scheme.
     * <p>
     * Unlike {@link #setUrl(String)}, this method does not reject URLs based on
     * the {@value InitParameters#URL_SAFE_SCHEMES} configuration. Use it only
     * for URLs that are fully under your control and known to be safe. Passing
     * untrusted input here can expose the application to cross-site scripting
     * (XSS) attacks.
     *
     * @see #setUrl(String)
     *
     * @param url
     *            the URL for the server module converting the SVG string to an
     *            image format
     * @since 25.1.10
     */
    public void setUnsafeUrl(String url) {
        this.url = url;
    }

    /**
     * @see #setWidth(Number)
     */
    public Number getWidth() {
        return width;
    }

    /**
     * The pixel width of charts exported to PNG or JPG. As of Highcharts 3.0,
     * the default pixel width is a function of the
     * <a href="#chart.width">chart.width</a> or
     * <a href="#exporting.sourceWidth">exporting.sourceWidth</a> and the
     * <a href="#exporting.scale">exporting.scale</a>.
     * <p>
     * Defaults to: undefined
     */
    public void setWidth(Number width) {
        this.width = width;
    }
}
