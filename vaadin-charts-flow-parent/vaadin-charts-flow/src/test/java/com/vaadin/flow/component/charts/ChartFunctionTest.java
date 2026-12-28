/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.charts;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.charts.events.DrilldownEvent;
import com.vaadin.flow.component.charts.model.ChartFunction;
import com.vaadin.flow.component.charts.model.Configuration;
import com.vaadin.flow.component.charts.model.DataLabels;
import com.vaadin.flow.component.charts.model.DataProviderSeries;
import com.vaadin.flow.component.charts.model.DataSeries;
import com.vaadin.flow.component.charts.model.DataSeriesItem;
import com.vaadin.flow.component.charts.model.ListSeries;
import com.vaadin.flow.component.charts.model.OhlcItem;
import com.vaadin.flow.component.charts.model.Pane;
import com.vaadin.flow.component.charts.model.PlotOptionsLine;
import com.vaadin.flow.component.charts.model.Tooltip;
import com.vaadin.flow.component.charts.model.YAxis;
import com.vaadin.flow.component.charts.model.style.Theme;
import com.vaadin.flow.component.charts.util.ChartSerialization;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.internal.JacksonCodec;
import com.vaadin.flow.js.JsCall;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.server.ContentSecurityPolicyMode;
import com.vaadin.tests.MockUIExtension;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.POJONode;

class ChartFunctionTest {

    @JsDefinition
    public interface Formatters extends JsSnippets {
        @JsExpression("return this.y / $0 + $1;")
        ChartFunction scaled(int divisor, String suffix);
    }

    private static final Formatters FORMATTERS = JsSnippets
            .of(Formatters.class);

    @RegisterExtension
    MockUIExtension ui = new MockUIExtension();

    private Chart chart;

    @BeforeEach
    void setup() {
        ui.setContentSecurityPolicyMode(ContentSecurityPolicyMode.STRICT);
        chart = new Chart();
    }

    @Test
    void tooltip_setFormatter_functionAndStringClearEachOther() {
        Tooltip tooltip = new Tooltip();
        ChartFunction function = FORMATTERS.scaled(1000, "k");

        tooltip.setFormatter("function() { return 1; }");
        tooltip.setFormatterFunction(function);
        Assertions.assertSame(function, tooltip.getFormatterFunction());
        Assertions.assertNull(tooltip.getFormatter());

        tooltip.setFormatter("function() { return 1; }");
        Assertions.assertNull(tooltip.getFormatterFunction());
        Assertions.assertEquals("function() { return 1; }",
                tooltip.getFormatter());
    }

    @Test
    void dataLabels_setFormatter_functionAndStringClearEachOther() {
        DataLabels dataLabels = new DataLabels(true);
        ChartFunction function = FORMATTERS.scaled(1000, "k");

        dataLabels.setFormatter("function() { return 1; }");
        dataLabels.setFormatterFunction(function);
        Assertions.assertSame(function, dataLabels.getFormatterFunction());
        Assertions.assertNull(dataLabels.getFormatter());

        dataLabels.setFormatter("function() { return 1; }");
        Assertions.assertNull(dataLabels.getFormatterFunction());
    }

    @Test
    void toJsonWithFunctions_functionsInTreeAsPojos() {
        ChartFunction tooltipFormatter = FORMATTERS.scaled(1, "%");
        ChartFunction labelFormatter = FORMATTERS.scaled(1000, "k");
        chart.getConfiguration().getTooltip()
                .setFormatterFunction(tooltipFormatter);
        chart.getConfiguration()
                .setSeries(withFormatter(new ListSeries(1, 2), labelFormatter));

        JsonNode json = ChartSerialization
                .toJsonWithFunctions(chart.getConfiguration());

        Assertions.assertSame(tooltipFormatter,
                pojo(json.get("tooltip").get("formatter")));
        Assertions.assertSame(labelFormatter, pojo(
                json.get("series").get(0).get("dataLabels").get("formatter")));
    }

    @Test
    void toJsonWithFunctions_functionInAxis_inAxisList() {
        ChartFunction function = FORMATTERS.scaled(1000, "k");
        Configuration configuration = chart.getConfiguration();
        configuration.getxAxis().getLabels().setFormatterFunction(function);
        configuration.addyAxis(new YAxis());
        YAxis second = new YAxis();
        second.getLabels().setFormatterFunction(function);
        configuration.addyAxis(second);

        JsonNode json = ChartSerialization.toJsonWithFunctions(configuration);

        Assertions.assertSame(function,
                pojo(json.get("xAxis").get("labels").get("formatter")));
        Assertions.assertFalse(
                json.get("yAxis").get(0).path("labels").has("formatter"));
        Assertions.assertSame(function,
                pojo(json.get("yAxis").get(1).get("labels").get("formatter")));
    }

    @Test
    void toJsonWithFunctions_sameJsonAsToJson() {
        Configuration configuration = chart.getConfiguration();
        configuration.getxAxis().setCategories("a", "b");
        configuration.addyAxis(new YAxis());
        configuration.addPane(new Pane(0, 90));
        configuration.addPane(new Pane(90, 180));
        DataSeries items = new DataSeries();
        items.add(new DataSeriesItem("a", 1));
        items.add(new DataSeriesItem("b", 2.5));
        DataSeriesItem withX = new DataSeriesItem();
        withX.setX(10);
        withX.setY(5);
        items.add(withX);
        DataSeriesItem range = new DataSeriesItem();
        range.setLow(1);
        range.setHigh(2);
        items.add(range);
        items.add(new OhlcItem(1, 2, 3, 0.5, 2.5));
        configuration.addSeries(items);
        configuration.addSeries(new ListSeries(1, 2L, 3.5, null));
        configuration.addSeries(new DataProviderSeries<>(
                new ListDataProvider<>(List.of(1, 2)), Integer::doubleValue));

        JsonNode tree = ChartSerialization.toJsonWithFunctions(configuration);

        // Compared as text: numbers can get other node types in a tree
        Assertions.assertEquals(ChartSerialization.toJSON(configuration),
                tree.toString());
        Assertions.assertFalse(containsPojo(tree), tree.toString());
    }

    private static boolean containsPojo(JsonNode node) {
        return node.isPojo()
                || node.valueStream().anyMatch(ChartFunctionTest::containsPojo);
    }

    @Test
    void toJson_functionLeftOut() {
        chart.getConfiguration().getTooltip()
                .setFormatterFunction(FORMATTERS.scaled(1, "%"));

        String json = ChartSerialization.toJSON(chart.getConfiguration());

        Assertions.assertFalse(json.contains("formatter"), json);
    }

    @Test
    void attached_drawChartWithFunction_sendsFunctionInConfiguration() {
        ChartFunction function = FORMATTERS.scaled(1000, "k");
        chart.getConfiguration().getTooltip().setFormatterFunction(function);
        ui.add(chart);
        ui.dumpPendingJavaScriptInvocations();

        chart.drawChart();

        List<Object> arguments = singleCall("updateConfiguration")
                .flattenArguments();
        Assertions.assertEquals(3, arguments.size());
        Assertions.assertEquals(encode(function),
                encode(arguments.get(1)).get("tooltip").get("formatter"));
        Assertions.assertEquals(false, arguments.get(2));
    }

    @Test
    void attached_drawChartWithoutFunction_callsUpdateConfiguration() {
        ui.add(chart);
        ui.dumpPendingJavaScriptInvocations();

        chart.drawChart();

        Assertions.assertEquals(1, ui
                .dumpJsCalls(chart.getElement(), "updateConfiguration").size());
    }

    @Test
    void attached_addSeriesWithFunction_sendsFunctionInSeries() {
        ui.add(chart);
        ui.dumpPendingJavaScriptInvocations();
        ChartFunction function = FORMATTERS.scaled(1000, "k");

        chart.getConfiguration()
                .addSeries(withFormatter(new ListSeries(1, 2), function));

        List<Object> arguments = singleCall("__callChartFunction")
                .flattenArguments();
        Assertions.assertEquals("addSeries", arguments.get(1));
        JsonNode series = encode(arguments.get(2));
        Assertions.assertEquals("[1,2]", series.get("data").toString());
        Assertions.assertEquals(encode(function),
                series.get("dataLabels").get("formatter"));
    }

    @Test
    void attached_addPointWithFunction_sendsFunctionInPoint() {
        DataSeries series = new DataSeries();
        series.add(new DataSeriesItem("a", 1));
        chart.getConfiguration().addSeries(series);
        ui.add(chart);
        ui.dumpPendingJavaScriptInvocations();
        ChartFunction function = FORMATTERS.scaled(1000, "k");

        series.add(withFormatter(new DataSeriesItem("b", 2), function), true,
                false);

        List<Object> arguments = singleCall("__callSeriesFunction")
                .flattenArguments();
        Assertions.assertEquals(List.of("addPoint", 0),
                arguments.subList(1, 3));
        Assertions.assertEquals(encode(function),
                encode(arguments.get(3)).get("dataLabels").get("formatter"));
        Assertions.assertEquals(List.of(true, false), arguments.subList(4, 6));
    }

    @Test
    void attached_updatePointWithFunction_sendsFunctionInPoint() {
        DataSeries series = new DataSeries();
        series.add(new DataSeriesItem("a", 1));
        DataSeriesItem item = new DataSeriesItem("b", 2);
        series.add(item);
        chart.getConfiguration().addSeries(series);
        ui.add(chart);
        ui.dumpPendingJavaScriptInvocations();
        ChartFunction function = FORMATTERS.scaled(1000, "k");

        withFormatter(item, function);
        series.update(item);

        List<Object> arguments = singleCall("__callPointFunction")
                .flattenArguments();
        Assertions.assertEquals(List.of("update", 0, 1),
                arguments.subList(1, 4));
        Assertions.assertEquals(encode(function),
                encode(arguments.get(4)).get("dataLabels").get("formatter"));
    }

    @Test
    void drilldownWithFunction_sendsFunctionInSeries() {
        chart.getConfiguration().addSeries(new DataSeries());
        DataSeries series = new DataSeries();
        series.setData(1, 2, 3);
        chart.getConfiguration().addSeries(series);
        ChartFunction function = FORMATTERS.scaled(1000, "k");
        chart.setDrilldownCallback(
                event -> withFormatter(new DataSeries("Drilldown"), function));
        ui.add(chart);
        ui.dumpPendingJavaScriptInvocations();

        ComponentUtil.fireEvent(chart, new DrilldownEvent(chart, true, null,
                null, null, null, 2, null, 1));

        List<JsCall> calls = ui.dumpJsCalls(chart.getElement(), ChartJs.class);
        Assertions.assertEquals(1, calls.size());
        Assertions.assertEquals("addSeriesAsDrilldown",
                calls.get(0).methodName());
        List<Object> arguments = calls.get(0).flattenArguments();
        Assertions.assertEquals(3, arguments.size());
        Assertions.assertEquals(encode(function),
                encode(arguments.get(2)).get("dataLabels").get("formatter"));
    }

    @Test
    void setThemeWithFunction_sendsFunctionInOptions() {
        ChartFunction function = FORMATTERS.scaled(1000, "k");
        Theme theme = new Theme();
        DataLabels dataLabels = new DataLabels(true);
        dataLabels.setFormatterFunction(function);
        theme.getPlotOptions().getLine().setDataLabels(dataLabels);

        ChartOptions.get(ui.getUI()).setTheme(theme);

        List<JsCall> calls = ui.dumpJsCalls(ui.getUI().getElement(),
                ChartJs.class);
        Assertions.assertEquals(1, calls.size());
        List<Object> arguments = calls.get(0).flattenArguments();
        Assertions.assertEquals(1, arguments.size());
        Assertions.assertEquals(encode(function),
                encode(arguments.get(0)).get("plotOptions").get("line")
                        .get("dataLabels").get("formatter"));
    }

    @Test
    void detached_drawChartWithFunction_functionSentAfterSessionSerialization()
            throws Exception {
        ChartFunction function = FORMATTERS.scaled(1000, "k");
        chart.getConfiguration().getTooltip().setFormatterFunction(function);
        // A call of a detached chart waits in the session until the chart is
        // attached
        chart.drawChart();

        Chart copy = serializeAndDeserialize(chart);
        ui.add(copy);

        List<JsCall> calls = ui.dumpJsCalls(copy.getElement(),
                "updateConfiguration");
        // The waiting call, and the one of the attach
        Assertions.assertEquals(2, calls.size());
        for (JsCall call : calls) {
            Assertions.assertEquals(encode(function),
                    encode(call.flattenArguments().get(1)).get("tooltip")
                            .get("formatter"));
        }
    }

    private static <T> T serializeAndDeserialize(T object) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(object);
        }
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) {
            @SuppressWarnings("unchecked")
            T copy = (T) in.readObject();
            return copy;
        }
    }

    /**
     * Encodes a value the way Flow sends it to the browser as an argument of a
     * JavaScript call.
     */
    private static JsonNode encode(Object value) {
        return JacksonCodec.encodeWithTypeInfo(value);
    }

    private JsCall singleCall(String functionName) {
        List<JsCall> calls = ui.dumpJsCalls(chart.getElement(), functionName);
        Assertions.assertEquals(1, calls.size());
        return calls.get(0);
    }

    private static Object pojo(JsonNode node) {
        return ((POJONode) node).getPojo();
    }

    private static DataSeriesItem withFormatter(DataSeriesItem item,
            ChartFunction formatter) {
        DataLabels dataLabels = new DataLabels(true);
        dataLabels.setFormatterFunction(formatter);
        item.setDataLabels(dataLabels);
        return item;
    }

    private static <T extends com.vaadin.flow.component.charts.model.AbstractSeries> T withFormatter(
            T series, ChartFunction formatter) {
        DataLabels dataLabels = new DataLabels(true);
        dataLabels.setFormatterFunction(formatter);
        PlotOptionsLine plotOptions = new PlotOptionsLine();
        plotOptions.setDataLabels(dataLabels);
        series.setPlotOptions(plotOptions);
        return series;
    }
}
