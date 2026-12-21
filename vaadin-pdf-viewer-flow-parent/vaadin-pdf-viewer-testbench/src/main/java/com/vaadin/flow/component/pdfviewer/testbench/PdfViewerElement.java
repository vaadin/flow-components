/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.pdfviewer.testbench;

import com.vaadin.testbench.TestBenchElement;
import com.vaadin.testbench.elementsbase.Element;

/**
 * A TestBench element representing a <code>&lt;vaadin-pdf-viewer&gt;</code>
 * element.
 */
@Element("vaadin-pdf-viewer")
public class PdfViewerElement extends TestBenchElement {

    /**
     * Gets the URL of the document.
     *
     * @return the URL of the document, or {@code null} if no document is set
     */
    public String getSrc() {
        return getPropertyString("src");
    }

    /**
     * Gets the title shown in the header of the viewer.
     *
     * @return the title shown in the header
     */
    public String getHeaderTitle() {
        return $("span").withAttribute("part", "title").single().getText();
    }

    /**
     * Checks whether the toolbar is visible.
     *
     * @return {@code true} if the toolbar is visible, {@code false} otherwise
     */
    public boolean isToolbarVisible() {
        return !getPropertyBoolean("toolbarHidden");
    }

    /**
     * Checks whether the user can hide and show the toolbar by clicking the
     * header.
     *
     * @return {@code true} if the toolbar is collapsible, {@code false}
     *         otherwise
     */
    public boolean isToolbarCollapsible() {
        return getPropertyBoolean("toolbarCollapsible");
    }

    /**
     * Hides the toolbar if it is visible, or shows it if it is hidden, by
     * clicking the header of the viewer. The toolbar must be collapsible.
     */
    public void toggleToolbar() {
        $("button").withAttribute("part", "header").single().click();
    }

    /**
     * Checks whether the sidebar with the page thumbnails is shown.
     *
     * @return {@code true} if the sidebar is shown, {@code false} otherwise
     */
    public boolean isSidebarOpened() {
        return getPropertyBoolean("sidebarOpened");
    }

    /**
     * Shows the sidebar by clicking the sidebar button of the toolbar. Does
     * nothing if the sidebar is already shown.
     */
    public void showSidebar() {
        if (!isSidebarOpened()) {
            getToolbarButton("toolbar-sidebar").click();
        }
    }

    /**
     * Hides the sidebar by clicking the sidebar button of the toolbar. Does
     * nothing if the sidebar is already hidden.
     */
    public void hideSidebar() {
        if (isSidebarOpened()) {
            getToolbarButton("toolbar-sidebar").click();
        }
    }

    /**
     * Gets the current page, which is the page that takes up most of the
     * visible area.
     *
     * @return the current page, starting from {@code 1}
     */
    public int getPage() {
        return getPropertyInteger("page");
    }

    /**
     * Gets the number of pages in the loaded document.
     *
     * @return the number of pages, or {@code 0} if no document is loaded
     */
    public int getPageCount() {
        return getPropertyInteger("pageCount");
    }

    /**
     * Gets the zoom level of the pages.
     *
     * @return {@code page-width}, {@code page-fit}, or the factor of the actual
     *         size of the pages
     */
    public String getZoom() {
        return String.valueOf(getProperty("zoom"));
    }

    /**
     * Sets the zoom to a mode that fits the pages to the viewer.
     *
     * @param mode
     *            the zoom mode
     */
    public void setZoom(ZoomMode mode) {
        setProperty("zoom", mode.value);
    }

    /**
     * Sets the zoom to a factor of the actual size of the pages, for example
     * {@code 1} for 100% and {@code 1.5} for 150%.
     *
     * @param factor
     *            the factor of the actual size of the pages, greater than
     *            {@code 0}
     */
    public void setZoom(double factor) {
        setProperty("zoom", factor);
    }

    /**
     * Zooms in to the next zoom level with the zoom in button of the toolbar.
     */
    public void zoomIn() {
        getToolbarButton("toolbar-zoom-in").click();
    }

    /**
     * Zooms out to the previous zoom level with the zoom out button of the
     * toolbar.
     */
    public void zoomOut() {
        getToolbarButton("toolbar-zoom-out").click();
    }

    private TestBenchElement getToolbarButton(String slot) {
        return $("vaadin-button").withAttribute("slot", slot).single();
    }

    /**
     * Checks whether a document is being loaded.
     *
     * @return {@code true} if a document is being loaded, {@code false}
     *         otherwise
     */
    public boolean isLoading() {
        return hasAttribute("loading");
    }

    /**
     * Checks whether the document could not be loaded.
     *
     * @return {@code true} if the document could not be loaded, {@code false}
     *         otherwise
     */
    public boolean hasError() {
        return hasAttribute("has-error");
    }

    /**
     * The zoom modes that fit the pages to the viewer, see
     * {@link #setZoom(ZoomMode)}.
     */
    public enum ZoomMode {
        /**
         * Fits the width of the current page to the viewer. The default zoom.
         */
        PAGE_WIDTH("page-width"),

        /**
         * Fits the whole current page into the viewer.
         */
        PAGE_FIT("page-fit");

        private final String value;

        ZoomMode(String value) {
            this.value = value;
        }
    }
}
