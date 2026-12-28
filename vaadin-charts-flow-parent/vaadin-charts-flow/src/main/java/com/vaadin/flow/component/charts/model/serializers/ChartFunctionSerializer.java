/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.charts.model.serializers;

import com.vaadin.flow.component.charts.model.ChartFunction;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * Serializer for {@link ChartFunction} values.
 * <p>
 * When the serialization has the {@link #WITH_FUNCTIONS} attribute, which is
 * set when the chart JSON is built as a tree to send to the browser, the
 * function is written into the tree as a POJO. Flow sends such a POJO as a
 * function when the tree is an argument of a JavaScript call. Otherwise, such
 * as when the JSON is written as text, the option is left out: the function
 * counts as empty, and
 * {@link com.vaadin.flow.component.charts.util.ChartSerialization} includes
 * properties of type {@link ChartFunction} only when they are not empty.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 *
 * @since 25.4
 */
public class ChartFunctionSerializer extends ValueSerializer<ChartFunction> {

    /**
     * The serialization attribute that makes a function be written into the
     * JSON tree instead of being left out.
     */
    public static final Object WITH_FUNCTIONS = ChartFunctionSerializer.class;

    public static JacksonModule getModule() {
        SimpleModule module = new SimpleModule();
        module.addSerializer(ChartFunction.class,
                new ChartFunctionSerializer());
        return module;
    }

    @Override
    public void serialize(ChartFunction value, JsonGenerator gen,
            SerializationContext context) {
        if (isWithFunctions(context)) {
            gen.writeEmbeddedObject(value);
        } else {
            gen.writeNull();
        }
    }

    @Override
    public boolean isEmpty(SerializationContext context, ChartFunction value) {
        return value == null || !isWithFunctions(context);
    }

    private static boolean isWithFunctions(SerializationContext context) {
        return Boolean.TRUE.equals(context.getAttribute(WITH_FUNCTIONS));
    }
}
