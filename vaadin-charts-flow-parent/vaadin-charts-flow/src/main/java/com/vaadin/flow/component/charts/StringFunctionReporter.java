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
import java.util.Map;

import com.vaadin.flow.internal.ContentSecurityPolicyViolationReporter;
import com.vaadin.flow.shared.util.SharedUtil;

import tools.jackson.databind.JsonNode;

/**
 * Reports chart configuration that is sent to the browser with a JavaScript
 * function as a string, such as the one of
 * {@link com.vaadin.flow.component.charts.model.Tooltip#setFormatter(String)}.
 * The browser compiles such a function, which a Content Security Policy without
 * <code>unsafe-eval</code> blocks. The report follows the CSP mode: nothing
 * when it is off, a warning in the warn mode and a
 * {@link com.vaadin.flow.server.ContentSecurityPolicyViolationException} in the
 * strict mode.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
final class StringFunctionReporter implements Serializable {

    /**
     * The prefix of the JSON keys whose string value the browser compiles into
     * a function.
     */
    private static final String STRING_FUNCTION_PREFIX = "_fn_";

    private static final String FIX = """
            Declare it as a ChartFunction in a @JsDefinition interface that \
            extends JsSnippets, with only the body of the function in \
            @JsExpression and its parameter names, if any, in \
            @JsFunctionParameterNames, and set it with \
            set%sFunction(ChartFunction)""";

    private StringFunctionReporter() {
        // Only static helpers
    }

    /**
     * Reports each JavaScript function given as a string in the given
     * serialized configuration, at any depth, and returns the configuration.
     * The report tells the path of the option and the function, since it is
     * often made when the chart is drawn, where the stack does not reach the
     * code that set the option.
     * <p>
     * Does not walk the configuration when the CSP mode is off.
     *
     * @param json
     *            the configuration that is about to be sent to the browser
     * @return the given configuration
     */
    static JsonNode report(JsonNode json) {
        if (ContentSecurityPolicyViolationReporter.isEnabled()) {
            report(json, "");
        }
        return json;
    }

    private static void report(JsonNode node, String path) {
        if (node.isObject()) {
            for (Map.Entry<String, JsonNode> property : node.properties()) {
                String key = property.getKey();
                JsonNode value = property.getValue();
                if (key.startsWith(STRING_FUNCTION_PREFIX)
                        && value.isString()) {
                    String option = key
                            .substring(STRING_FUNCTION_PREFIX.length());
                    ContentSecurityPolicyViolationReporter
                            .reportStringJavaScript(
                                    "the chart option %s with the function \"%s\""
                                            .formatted(join(path, option),
                                                    value.asString()),
                                    FIX.formatted(
                                            SharedUtil.capitalize(option)));
                } else {
                    report(value, join(path, key));
                }
            }
        } else if (node.isArray()) {
            for (int index = 0; index < node.size(); index++) {
                report(node.get(index), path + "[" + index + "]");
            }
        }
    }

    private static String join(String path, String key) {
        return path.isEmpty() ? key : (path + "." + key);
    }
}
