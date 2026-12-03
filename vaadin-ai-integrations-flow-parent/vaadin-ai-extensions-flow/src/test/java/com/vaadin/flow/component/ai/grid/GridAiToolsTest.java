/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.ai.grid;

import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.ai.provider.LlmProvider;
import com.vaadin.flow.internal.JacksonUtils;
import com.vaadin.flow.internal.UsageStatistics;

import tools.jackson.databind.JsonNode;

class GridAiToolsTest {

    private static JsonNode json(String json) {
        return JacksonUtils.readTree(json);
    }

    // --- Stub callbacks ---

    private static GridAiTools.Callbacks singleGridCallbacks(
            String currentQuery, AtomicReference<String> updated) {
        return new GridAiTools.Callbacks() {
            @Override
            public String getState(String gridId) {
                if (currentQuery == null) {
                    return "{\"gridId\":\"" + gridId
                            + "\",\"status\":\"empty\"}";
                }
                return "{\"gridId\":\"" + gridId + "\",\"query\":\""
                        + currentQuery.replace("\"", "\\\"") + "\"}";
            }

            @Override
            public void updateData(String gridId, String query) {
                if (updated != null) {
                    updated.set(query);
                }
            }

            @Override
            public Set<String> getGridIds() {
                return Set.of("grid");
            }
        };
    }

    private static GridAiTools.Callbacks multiGridCallbacks() {
        return new GridAiTools.Callbacks() {
            @Override
            public String getState(String gridId) {
                return "{\"gridId\":\"" + gridId + "\",\"status\":\"empty\"}";
            }

            @Override
            public void updateData(String gridId, String query) {
            }

            @Override
            public Set<String> getGridIds() {
                return Set.of("grid1", "grid2");
            }
        };
    }

    private static GridAiTools.Callbacks noGridCallbacks() {
        return new GridAiTools.Callbacks() {
            @Override
            public String getState(String gridId) {
                return "{\"gridId\":\"" + gridId + "\",\"status\":\"empty\"}";
            }

            @Override
            public void updateData(String gridId, String query) {
            }

            @Override
            public Set<String> getGridIds() {
                return Set.of();
            }
        };
    }

    // --- getGridState ---

    @Test
    void getGridState_noQuery_returnsEmpty() {
        var tool = GridAiTools.getGridState(singleGridCallbacks(null, null));
        var result = tool.execute(json("{}"));
        Assertions.assertTrue(result.contains("empty"));
    }

    @Test
    void getGridState_withQuery_returnsQuery() {
        var tool = GridAiTools
                .getGridState(singleGridCallbacks("SELECT * FROM t", null));
        var result = tool.execute(json("{}"));
        Assertions.assertTrue(result.contains("SELECT * FROM t"));
    }

    @Test
    void getGridState_name() {
        var tool = GridAiTools.getGridState(singleGridCallbacks(null, null));
        Assertions.assertEquals("get_grid_state", tool.getName());
    }

    @Test
    void getGridState_hasGridIdParameter() {
        var tool = GridAiTools.getGridState(singleGridCallbacks(null, null));
        Assertions.assertNotNull(tool.getParametersSchema());
        Assertions.assertTrue(tool.getParametersSchema().contains("gridId"));
    }

    @Test
    void getGridState_singleGrid_autoResolvesId() {
        var tool = GridAiTools.getGridState(singleGridCallbacks(null, null));
        // No gridId in arguments — auto-resolves to the single grid
        var result = tool.execute(json("{}"));
        Assertions.assertTrue(result.contains("grid"));
    }

    @Test
    void getGridState_multipleGrids_requiresId() {
        var tool = GridAiTools.getGridState(multiGridCallbacks());
        var result = tool.execute(json("{}"));
        Assertions.assertTrue(result.contains("Error"));
        Assertions.assertTrue(result.contains("gridId is required"));
    }

    @Test
    void getGridState_noGrids_returnsError() {
        var tool = GridAiTools.getGridState(noGridCallbacks());
        var result = tool.execute(json("{}"));
        Assertions.assertTrue(result.contains("Error"));
        Assertions.assertTrue(result.contains("No grids available"));
    }

    @Test
    void getGridState_multipleGrids_withId_works() {
        var tool = GridAiTools.getGridState(multiGridCallbacks());
        var result = tool.execute(json("{\"gridId\": \"grid1\"}"));
        Assertions.assertTrue(result.contains("grid1"));
    }

    @Test
    void getGridState_nullCallbacks_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> GridAiTools.getGridState(null));
    }

    @Test
    void getGridState_handlerThrows_doesNotLeakExceptionMessage() {
        // Exception messages can carry sensitive internal detail (SQL
        // fragments, schema names, file paths, credentials). The tool
        // result is fed to the LLM, which a user can prompt to repeat
        // it verbatim — so raw exception messages must not be included.
        var tool = GridAiTools.getGridState(new GridAiTools.Callbacks() {
            @Override
            public String getState(String gridId) {
                throw new RuntimeException("SENSITIVE_INTERNAL_DETAIL_XYZ");
            }

            @Override
            public void updateData(String gridId, String query) {
                throw new UnsupportedOperationException(
                        "updateData not expected in getState leak test");
            }

            @Override
            public Set<String> getGridIds() {
                return Set.of("grid");
            }
        });
        var result = tool.execute(json("{}"));
        Assertions.assertFalse(result.contains("SENSITIVE_INTERNAL_DETAIL_XYZ"),
                "Tool result leaks exception message to LLM: " + result);
    }

    // --- updateGridData ---

    @Test
    void updateGridData_validQuery_handled() {
        var updated = new AtomicReference<String>();
        var tool = GridAiTools
                .updateGridData(singleGridCallbacks(null, updated));
        var result = tool.execute(json("{\"query\": \"SELECT 1\"}"));
        Assertions.assertTrue(result.contains("queued successfully"));
        Assertions.assertEquals("SELECT 1", updated.get());
    }

    @Test
    void updateGridData_trailingSemicolon_leftOut() {
        var updated = new AtomicReference<String>();
        var tool = GridAiTools
                .updateGridData(singleGridCallbacks(null, updated));
        tool.execute(json("{\"query\": \"SELECT 1 ;\\n\"}"));
        Assertions.assertEquals("SELECT 1", updated.get());
    }

    @Test
    void updateGridData_handlerThrows_returnsError() {
        var tool = GridAiTools.updateGridData(new GridAiTools.Callbacks() {
            @Override
            public String getState(String gridId) {
                return "{}";
            }

            @Override
            public void updateData(String gridId, String query) {
                throw new RuntimeException("bad query");
            }

            @Override
            public Set<String> getGridIds() {
                return Set.of("grid");
            }
        });
        var result = tool.execute(json("{\"query\": \"BAD\"}"));
        Assertions.assertTrue(result.contains("Error"));
    }

    @Test
    void updateGridData_handlerThrows_doesNotLeakExceptionMessage() {
        var tool = GridAiTools.updateGridData(new GridAiTools.Callbacks() {
            @Override
            public String getState(String gridId) {
                return "{}";
            }

            @Override
            public void updateData(String gridId, String query) {
                throw new RuntimeException("SENSITIVE_INTERNAL_DETAIL_XYZ");
            }

            @Override
            public Set<String> getGridIds() {
                return Set.of("grid");
            }
        });
        var result = tool.execute(json("{\"query\": \"BAD\"}"));
        Assertions.assertFalse(result.contains("SENSITIVE_INTERNAL_DETAIL_XYZ"),
                "Tool result leaks exception message to LLM: " + result);
    }

    @Test
    void updateGridData_missingQuery_returnsError() {
        var tool = GridAiTools.updateGridData(singleGridCallbacks(null, null));
        var result = tool.execute(json("{}"));
        Assertions.assertTrue(result.contains("Error"));
    }

    @Test
    void updateGridData_name() {
        var tool = GridAiTools.updateGridData(singleGridCallbacks(null, null));
        Assertions.assertEquals("update_grid_data", tool.getName());
    }

    @Test
    void updateGridData_hasParameterSchema() {
        var tool = GridAiTools.updateGridData(singleGridCallbacks(null, null));
        Assertions.assertNotNull(tool.getParametersSchema());
        Assertions.assertTrue(tool.getParametersSchema().contains("query"));
        Assertions.assertTrue(tool.getParametersSchema().contains("gridId"));
    }

    @Test
    void updateGridData_multipleGrids_withId_works() {
        var updated = new AtomicReference<String>();
        var tool = GridAiTools.updateGridData(new GridAiTools.Callbacks() {
            @Override
            public String getState(String gridId) {
                return "{}";
            }

            @Override
            public void updateData(String gridId, String query) {
                updated.set(gridId + ":" + query);
            }

            @Override
            public Set<String> getGridIds() {
                return Set.of("g1", "g2");
            }
        });
        var result = tool
                .execute(json("{\"gridId\": \"g1\", \"query\": \"SELECT 1\"}"));
        Assertions.assertTrue(result.contains("queued successfully"));
        Assertions.assertEquals("g1:SELECT 1", updated.get());
    }

    @Test
    void updateGridData_nullCallbacks_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> GridAiTools.updateGridData(null));
    }

    // --- createAll ---

    @Test
    void createAll_returnsCorrectTools() {
        var tools = GridAiTools.createAll(singleGridCallbacks(null, null));
        Assertions.assertEquals(2, tools.size());
        var names = tools.stream().map(LlmProvider.ToolSpec::getName).toList();
        Assertions.assertTrue(names.contains("get_grid_state"));
        Assertions.assertTrue(names.contains("update_grid_data"));
    }

    @Test
    void createAll_nullCallbacks_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> GridAiTools.createAll(null));
    }

    @Test
    void createAll_reportsUsage() {
        UsageStatistics.removeEntry("flow-components/GridAiTools");

        GridAiTools.createAll(singleGridCallbacks(null, null));

        Assertions
                .assertTrue(UsageStatistics.getEntries().anyMatch(entry -> entry
                        .getName().equals("flow-components/GridAiTools")));
    }
}
