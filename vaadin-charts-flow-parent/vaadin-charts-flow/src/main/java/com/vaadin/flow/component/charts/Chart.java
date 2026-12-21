/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.charts;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Stream;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.HasTheme;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.charts.events.ChartAddSeriesEvent;
import com.vaadin.flow.component.charts.events.ChartAfterPrintEvent;
import com.vaadin.flow.component.charts.events.ChartBeforePrintEvent;
import com.vaadin.flow.component.charts.events.ChartClickEvent;
import com.vaadin.flow.component.charts.events.ChartDrillupAllEvent;
import com.vaadin.flow.component.charts.events.ChartDrillupEvent;
import com.vaadin.flow.component.charts.events.ChartLoadEvent;
import com.vaadin.flow.component.charts.events.ChartRedrawEvent;
import com.vaadin.flow.component.charts.events.ChartSelectionEvent;
import com.vaadin.flow.component.charts.events.DrilldownEvent;
import com.vaadin.flow.component.charts.events.PointClickEvent;
import com.vaadin.flow.component.charts.events.PointDragEvent;
import com.vaadin.flow.component.charts.events.PointDragStartEvent;
import com.vaadin.flow.component.charts.events.PointDropEvent;
import com.vaadin.flow.component.charts.events.PointLegendItemClickEvent;
import com.vaadin.flow.component.charts.events.PointMouseOutEvent;
import com.vaadin.flow.component.charts.events.PointMouseOverEvent;
import com.vaadin.flow.component.charts.events.PointRemoveEvent;
import com.vaadin.flow.component.charts.events.PointSelectEvent;
import com.vaadin.flow.component.charts.events.PointUnselectEvent;
import com.vaadin.flow.component.charts.events.PointUpdateEvent;
import com.vaadin.flow.component.charts.events.SeriesAfterAnimateEvent;
import com.vaadin.flow.component.charts.events.SeriesCheckboxClickEvent;
import com.vaadin.flow.component.charts.events.SeriesClickEvent;
import com.vaadin.flow.component.charts.events.SeriesHideEvent;
import com.vaadin.flow.component.charts.events.SeriesLegendItemClickEvent;
import com.vaadin.flow.component.charts.events.SeriesMouseOutEvent;
import com.vaadin.flow.component.charts.events.SeriesMouseOverEvent;
import com.vaadin.flow.component.charts.events.SeriesShowEvent;
import com.vaadin.flow.component.charts.events.XAxesExtremesSetEvent;
import com.vaadin.flow.component.charts.events.YAxesExtremesSetEvent;
import com.vaadin.flow.component.charts.events.internal.ConfigurationChangeListener;
import com.vaadin.flow.component.charts.model.AbstractConfigurationObject;
import com.vaadin.flow.component.charts.model.ChartType;
import com.vaadin.flow.component.charts.model.Configuration;
import com.vaadin.flow.component.charts.model.DataSeries;
import com.vaadin.flow.component.charts.model.DataSeriesItem;
import com.vaadin.flow.component.charts.model.DrilldownCallback;
import com.vaadin.flow.component.charts.model.DrilldownCallback.DrilldownDetails;
import com.vaadin.flow.component.charts.model.PlotOptionsTimeline;
import com.vaadin.flow.component.charts.model.Series;
import com.vaadin.flow.component.charts.util.ChartSerialization;
import com.vaadin.flow.component.charts.util.ChartSerialization.JsonWithFunctions;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.shared.internal.BeforeClientResponseAction;
import com.vaadin.flow.component.shared.internal.BundledIn;
import com.vaadin.flow.component.shared.internal.ReactBundle;
import com.vaadin.flow.internal.UsageStatistics;
import com.vaadin.flow.shared.Registration;

import tools.jackson.databind.node.ObjectNode;

/**
 * Vaadin Charts is a feature-rich interactive charting library for Vaadin. It
 * provides multiple different chart types for visualizing one- or
 * two-dimensional tabular data, or scatter data with free X and Y values. You
 * can configure all the chart elements with a powerful API as well as the
 * visual style using CSS. The built-in functionalities allow the user to
 * interact with the chart elements in various ways, and you can define custom
 * interaction with events.
 * <p>
 * The Chart is a regular Vaadin component, which you can add to any Vaadin
 * layout.
 *
 * @author Vaadin Ltd
 * @since 6.0.1
 */
@Tag("vaadin-chart")
@NpmPackage(value = "@vaadin/charts", version = "25.5.0-alpha1")
@BundledIn(ReactBundle.PRO)
@JsModule("@vaadin/charts/src/vaadin-chart.js")
public class Chart extends Component implements HasStyle, HasSize, HasTheme {

    private Configuration configuration;

    private final BeforeClientResponseAction configurationUpdateAction = new BeforeClientResponseAction(
            this, this::executeConfigurationUpdate);

    private boolean pendingConfigurationReset;

    private final ConfigurationChangeListener changeListener = new ProxyChangeForwarder(
            this);

    private final static List<ChartType> TIMELINE_NOT_SUPPORTED = Arrays.asList(
            ChartType.PIE, ChartType.GAUGE, ChartType.SOLIDGAUGE,
            ChartType.PYRAMID, ChartType.FUNNEL, ChartType.ORGANIZATION,
            ChartType.GANTT);

    private DrillCallbackHandler drillCallbackHandler;

    private DrilldownCallback drilldownCallback;

    /**
     * Creates a new chart with default configuration
     */
    public Chart() {
        configuration = new Configuration();
    }

    /**
     * Creates a new chart with the given type
     *
     * @param type
     * @see #Chart()
     */
    public Chart(ChartType type) {
        this();
        getConfiguration().getChart().setType(type);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);

        pendingConfigurationReset = false;
        configurationUpdateAction.schedule();
    }

    private void executeConfigurationUpdate() {
        boolean resetConfiguration = pendingConfigurationReset;
        pendingConfigurationReset = false;
        drawChart(resetConfiguration);
        reportUsage();

        if (configuration != null) {
            // Start listening to data series events once the chart
            // has been drawn.
            configuration.addChangeListener(changeListener);
        }
    }

    private void reportUsage() {
        final ChartType type = getConfiguration().getChart().getType();
        if (type == ChartType.GANTT) {
            UsageStatistics.markAsUsed("flow-components/chart/gantt", null);
        }
    }

    /**
     * Draws a chart using the current configuration.
     *
     * @see #drawChart(boolean)
     */
    public void drawChart() {
        drawChart(false);
    }

    /**
     * Draws a chart using the current configuration.
     *
     * <p>
     * The chart takes the current configuration from
     * {@link #getConfiguration()}.
     * </p>
     *
     * <p>
     * Note that if you modify the underlying {@link Series} directly, the chart
     * will automatically be updated.
     * </p>
     *
     * <p>
     * Note that you don't need to call this method if {@link Configuration} is
     * ready before element is attached.
     * </p>
     *
     * @param resetConfiguration
     *            defines whether the chart should be redrawn or not
     * @see #getConfiguration()
     */
    public void drawChart(boolean resetConfiguration) {
        validateTimelineAndConfiguration();

        JsonWithFunctions json = StringFunctionReporter
                .report(ChartSerialization.toJsonWithFunctions(configuration));
        ObjectNode configurationNode = (ObjectNode) json.json();

        if (json.hasFunctions()) {
            getElement().executeJs(ChartJs.class).updateConfiguration(
                    configurationNode, resetConfiguration, json.functionPaths(),
                    json.functionArray());
        } else {
            getElement().callJsFunction("updateConfiguration",
                    configurationNode, resetConfiguration);
        }
    }

    /**
     * Determines if the chart is in timeline mode or in normal mode. The
     * following chart types do not support timeline mode:
     * <ul>
     * <li>ChartType.PIE</li>
     * <li>ChartType.GAUGE</li>
     * <li>ChartType.SOLIDGAUGE</li>
     * <li>ChartType.PYRAMID</li>
     * <li>ChartType.FUNNEL</li>
     * <li>ChartType.ORGANIZATION</li>
     * <li>ChartType.GANTT</li>
     * </ul>
     * Enabling timeline mode in these unsupported chart types results in an
     * <code>IllegalArgumentException</code>
     * <p>
     * Note: for Timeline chart type see {@link ChartType#TIMELINE} and
     * {@link PlotOptionsTimeline}.
     *
     * @param timeline
     *            true for timeline chart
     */
    public void setTimeline(Boolean timeline) {
        getElement().setProperty("timeline", timeline);
    }

    private void validateTimelineAndConfiguration() {
        if (getElement().getProperty("timeline", false)) {
            final ChartType type = getConfiguration().getChart().getType();
            if (TIMELINE_NOT_SUPPORTED.contains(type)) {
                throw new IllegalArgumentException(
                        "Timeline is not supported for chart type '" + type
                                + "'");
            }
        }
    }

    /**
     * The series or point visibility is toggled by default if user clicks the
     * legend item that corresponds to the series or point. Calling
     * setVisibilityTogglingDisabled( <code>true</code>) will disable this
     * behavior.
     *
     * @param disabled
     */
    public void setVisibilityTogglingDisabled(boolean disabled) {
        getElement().setProperty("_visibilityTogglingDisabled", disabled);
    }

    /**
     * @return the chart configuration that is used for this chart
     */
    public Configuration getConfiguration() {
        return configuration;
    }

    /**
     * @param configuration
     *            new configuration for this chart.
     * @since 18.0
     */
    public void setConfiguration(Configuration configuration) {
        if (this.configuration != null) {
            // unbound old configuration
            this.configuration.removeChangeListener(changeListener);
        }
        this.configuration = configuration;
        if (getElement().getNode().isAttached()) {
            pendingConfigurationReset = true;
            configurationUpdateAction.schedule();
        }
    }

    public DrilldownCallback getDrilldownCallback() {
        return drilldownCallback;
    }

    public void setDrilldownCallback(DrilldownCallback drilldownCallback) {
        this.drilldownCallback = drilldownCallback;
        updateDrillHandler();
    }

    private void updateDrillHandler() {
        final boolean hasCallback = this.getDrilldownCallback() != null;
        if (hasCallback && this.drillCallbackHandler == null) {
            this.drillCallbackHandler = new DrillCallbackHandler();
            this.drillCallbackHandler.register();
        } else if (!hasCallback && this.drillCallbackHandler != null
                && this.drillCallbackHandler.canBeUnregistered()) {
            this.drillCallbackHandler.unregister();
            this.drillCallbackHandler = null;
        }
    }

    /**
     * Adds a chart add series listener, which will be notified after a new
     * series is added to the chart
     *
     * @param listener
     */
    public Registration addChartAddSeriesListener(
            ComponentEventListener<ChartAddSeriesEvent> listener) {
        return addListener(ChartAddSeriesEvent.class, listener);
    }

    /**
     * Adds a chart after print listener, which will be notified after the chart
     * is printed using the print menu
     *
     * @param listener
     */
    public Registration addChartAfterPrintListener(
            ComponentEventListener<ChartAfterPrintEvent> listener) {
        return addListener(ChartAfterPrintEvent.class, listener);
    }

    /**
     * Adds a chart before print listener, which will be notified before the
     * chart is printed using the print menu
     *
     * @param listener
     */
    public Registration addChartBeforePrintListener(
            ComponentEventListener<ChartBeforePrintEvent> listener) {
        return addListener(ChartBeforePrintEvent.class, listener);
    }

    /**
     * Adds chart click listener, which will be notified of clicks on the chart
     * area
     *
     * @param listener
     */
    public Registration addChartClickListener(
            ComponentEventListener<ChartClickEvent> listener) {
        return addListener(ChartClickEvent.class, listener);
    }

    /**
     * Adds chart drillup listener, which will be notified of clicks on the
     * 'Back to previous series' button.
     *
     * @param listener
     */
    public Registration addChartDrillupListener(
            ComponentEventListener<ChartDrillupEvent> listener) {
        return addListener(ChartDrillupEvent.class, listener);
    }

    /**
     * Adds chart drillupall listener, which will be notified after all the
     * series have been drilled up in a chart with multiple drilldown series.
     *
     * @param listener
     */
    public Registration addChartDrillupAllListener(
            ComponentEventListener<ChartDrillupAllEvent> listener) {
        return addListener(ChartDrillupAllEvent.class, listener);
    }

    /**
     * Adds a chart load listener, which will be notified after a chart is
     * loaded
     *
     * @param listener
     */
    public Registration addChartLoadListener(
            ComponentEventListener<ChartLoadEvent> listener) {
        return addListener(ChartLoadEvent.class, listener);
    }

    /**
     * Adds a chart redraw listener, which will be notified after a chart is
     * redrawn
     *
     * @param listener
     */
    public Registration addChartRedrawListener(
            ComponentEventListener<ChartRedrawEvent> listener) {
        return addListener(ChartRedrawEvent.class, listener);
    }

    /**
     * Adds checkbox click listener, which will be notified when user has
     * clicked a checkbox in the legend
     *
     * @param listener
     */
    public Registration addCheckBoxClickListener(
            ComponentEventListener<SeriesCheckboxClickEvent> listener) {
        return addListener(SeriesCheckboxClickEvent.class, listener);
    }

    /**
     * Sets the Chart drilldown handler that's responsible for returning the
     * drilldown series for each drilldown callback when doing async drilldown
     *
     * @param listener
     * @see DataSeries#addItemWithDrilldown(DataSeriesItem) addItemWithDrilldown
     *      to find out how to enable async drilldown
     */
    public Registration addDrilldownListener(
            ComponentEventListener<DrilldownEvent> listener) {
        return addListener(DrilldownEvent.class, listener);
    }

    /**
     * Adds a chart selection listener
     *
     * <p>
     * Note that if a chart selection listener is set, default action for
     * selection is prevented. Most commonly this means that client side zoom
     * doesn't work and you are responsible for setting the zoom, etc in the
     * listener implementation.
     *
     * @param listener
     */
    public Registration addChartSelectionListener(
            ComponentEventListener<ChartSelectionEvent> listener) {
        return addListener(ChartSelectionEvent.class, listener);
    }

    /**
     * Adds a series legend item click listener, which will be notified of
     * clicks on the legend's items corresponding to a Series
     * <p>
     * Note that by default, clicking on a legend item toggles the visibility of
     * its associated series. To disable this behavior call
     * setVisibilityTogglingDisabled(<code>true</code>)
     *
     * @param listener
     * @see #setVisibilityTogglingDisabled(boolean)
     */
    public Registration addSeriesLegendItemClickListener(
            ComponentEventListener<SeriesLegendItemClickEvent> listener) {
        return addListener(SeriesLegendItemClickEvent.class, listener);
    }

    /**
     * Adds a point legend item click listener, which will be notified of clicks
     * on the legend's items corresponding to a Point
     * <p>
     * Note that by default, clicking on a legend item toggles the visibility of
     * its associated point. To disable this behavior call
     * setVisibilityTogglingDisabled(<code>true</code>)
     *
     * @param listener
     * @see #setVisibilityTogglingDisabled(boolean)
     */
    public Registration addPointLegendItemClickListener(
            ComponentEventListener<PointLegendItemClickEvent> listener) {
        return addListener(PointLegendItemClickEvent.class, listener);
    }

    /**
     * Adds a series after animate listener, which will be notified after a
     * series is animated
     *
     * @param listener
     */
    public Registration addSeriesAfterAnimateListener(
            ComponentEventListener<SeriesAfterAnimateEvent> listener) {
        return addListener(SeriesAfterAnimateEvent.class, listener);
    }

    /**
     * Adds a series click listener, which will be notified of clicks on the
     * series in the chart
     *
     * @param listener
     */
    public Registration addSeriesClickListener(
            ComponentEventListener<SeriesClickEvent> listener) {
        return addListener(SeriesClickEvent.class, listener);
    }

    /**
     * Adds a series hide listener, which will be notified when a series is
     * hidden
     *
     * @param listener
     */
    public Registration addSeriesHideListener(
            ComponentEventListener<SeriesHideEvent> listener) {
        return addListener(SeriesHideEvent.class, listener);
    }

    /**
     * Adds a point mouse out listener, which will be notified when the mouse
     * exits the neighborhood of a series
     *
     * @param listener
     */
    public Registration addSeriesMouseOutListener(
            ComponentEventListener<SeriesMouseOutEvent> listener) {
        return addListener(SeriesMouseOutEvent.class, listener);
    }

    /**
     * Adds a point mouse out listener, which will be notified when the mouse
     * enters the neighborhood of a series
     *
     * @param listener
     */
    public Registration addSeriesMouseOverListener(
            ComponentEventListener<SeriesMouseOverEvent> listener) {
        return addListener(SeriesMouseOverEvent.class, listener);
    }

    /**
     * Adds a series show listener, which will be notified when a series is
     * shown
     *
     * @param listener
     */
    public Registration addSeriesShowListener(
            ComponentEventListener<SeriesShowEvent> listener) {
        return addListener(SeriesShowEvent.class, listener);
    }

    /**
     * Adds a point click listener, which will be notified of clicks on the
     * points, bars or columns in the chart
     *
     * @param listener
     */
    public Registration addPointClickListener(
            ComponentEventListener<PointClickEvent> listener) {
        return addListener(PointClickEvent.class, listener);
    }

    /**
     * Adds a point mouse out listener, which will be notified when the mouse
     * exits the neighborhood of a data point
     *
     * @param listener
     */
    public Registration addPointMouseOutListener(
            ComponentEventListener<PointMouseOutEvent> listener) {
        return addListener(PointMouseOutEvent.class, listener);
    }

    /**
     * Adds a point mouse over listener, which will be notified when the mouse
     * enters the neighborhood of a data point
     *
     * @param listener
     */
    public Registration addPointMouseOverListener(
            ComponentEventListener<PointMouseOverEvent> listener) {
        return addListener(PointMouseOverEvent.class, listener);
    }

    /**
     * Adds a point remove listener, which will be notified when a data point is
     * removed.
     *
     * @param listener
     */
    public Registration addPointRemoveListener(
            ComponentEventListener<PointRemoveEvent> listener) {
        return addListener(PointRemoveEvent.class, listener);
    }

    /**
     * Adds a point select listener, which will be notified when a data point is
     * selected.
     *
     * @param listener
     */
    public Registration addPointSelectListener(
            ComponentEventListener<PointSelectEvent> listener) {
        return addListener(PointSelectEvent.class, listener);
    }

    /**
     * Adds a point unselect listener, which will be notified when a data point
     * is unselected.
     *
     * @param listener
     */
    public Registration addPointUnselectListener(
            ComponentEventListener<PointUnselectEvent> listener) {
        return addListener(PointUnselectEvent.class, listener);
    }

    /**
     * Adds a point update listener, which will be notified when a data point is
     * updated.
     *
     * @param listener
     */
    public Registration addPointUpdateListener(
            ComponentEventListener<PointUpdateEvent> listener) {
        return addListener(PointUpdateEvent.class, listener);
    }

    /**
     * Adds a point drag start listener, which will be notified when starting to
     * drag a point.
     *
     * @param listener
     * @since 24.7
     */
    public Registration addPointDragStartListener(
            ComponentEventListener<PointDragStartEvent> listener) {
        return addListener(PointDragStartEvent.class, listener);
    }

    /**
     * Adds a point drop listener, which will be notified point is dropped.
     *
     * @param listener
     * @since 24.7
     */
    public Registration addPointDropListener(
            ComponentEventListener<PointDropEvent> listener) {
        return addListener(PointDropEvent.class, listener);
    }

    /**
     * Adds a point drag listener, which will be notified while point is
     * dragged.
     *
     * @param listener
     * @since 24.7
     */
    public Registration addPointDragListener(
            ComponentEventListener<PointDragEvent> listener) {
        return addListener(PointDragEvent.class, listener);
    }

    /**
     * Adds a x axes extremes set listener, which will be notified when an x
     * axis extremes are set
     *
     * @param listener
     */
    public Registration addXAxesExtremesSetListener(
            ComponentEventListener<XAxesExtremesSetEvent> listener) {
        return addListener(XAxesExtremesSetEvent.class, listener);
    }

    /**
     * Adds a y axes extremes set listener, which will be notified when an y
     * axis extremes are set
     *
     * @param listener
     */
    public Registration addYAxesExtremesSetListener(
            ComponentEventListener<YAxesExtremesSetEvent> listener) {
        return addListener(YAxesExtremesSetEvent.class, listener);
    }

    /**
     * Adds theme variants to the component.
     *
     * @apiNote To use theme variants CSS styling mode needs to be enabled
     *          ({@link #getConfiguration().getChart().setStyleMode(true)})
     *
     * @param variants
     *            theme variants to add
     * @since 23.1
     */
    public void addThemeVariants(ChartVariant... variants) {
        getThemeNames().addAll(
                Stream.of(variants).map(ChartVariant::getVariantName).toList());
    }

    /**
     * Removes theme variants from the component.
     *
     * @param variants
     *            theme variants to remove
     * @since 23.1
     */
    public void removeThemeVariants(ChartVariant... variants) {
        getThemeNames().removeAll(
                Stream.of(variants).map(ChartVariant::getVariantName).toList());
    }

    /*
     * Handles Drilldown and Drillup events when using a callback.
     */
    private class DrillCallbackHandler implements Serializable {
        private final Deque<Series> stack = new LinkedList<>();
        private Registration drilldownRegistration;
        private Registration drillupRegistration;

        private void register() {
            drilldownRegistration = addDrilldownListener(this::onDrilldown);
            drillupRegistration = addChartDrillupListener(this::onDrillup);
        }

        private void unregister() {
            stack.clear();
            drilldownRegistration.remove();
            drillupRegistration.remove();

            drilldownRegistration = null;
            drillupRegistration = null;
        }

        private void onDrilldown(DrilldownEvent details) {
            if (getDrilldownCallback() == null) {
                return;
            }
            final int seriesIndex = details.getSeriesItemIndex();
            final int pointIndex = details.getItemIndex();
            final Series series = resolveSeriesFor(seriesIndex);
            DataSeriesItem item = null;
            if (series instanceof DataSeries) {
                DataSeries dataSeries = (DataSeries) series;
                item = dataSeries.get(pointIndex);
            }
            final DrilldownDetails chartDrilldownEvent = new DrilldownDetails(
                    series, item, pointIndex);

            final Series drilldownSeries = getDrilldownCallback()
                    .handleDrilldown(chartDrilldownEvent);
            if (drilldownSeries != null) {
                stack.push(drilldownSeries);
                callClientSideAddSeriesAsDrilldown(seriesIndex, pointIndex,
                        drilldownSeries);
            }
        }

        private void onDrillup(ChartDrillupEvent e) {
            stack.pop();
            updateDrillHandler();
        }

        private boolean canBeUnregistered() {
            return stack.isEmpty();
        }

        private void callClientSideAddSeriesAsDrilldown(int seriesIndex,
                int pointIndex, Series drilldownSeries) {
            JsonWithFunctions json = StringFunctionReporter
                    .report(ChartSerialization.toJsonWithFunctions(
                            (AbstractConfigurationObject) drilldownSeries));
            getElement().executeJs(ChartJs.class).addSeriesAsDrilldown(
                    seriesIndex, pointIndex, (ObjectNode) json.json(),
                    json.functionPaths(), json.functionArray());
        }

        private Series resolveSeriesFor(int seriesIndex) {
            if (stack.isEmpty()) {
                return getConfiguration().getSeries().get(seriesIndex);
            } else {
                return stack.peek();
            }
        }
    }

}
