/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.gridpro;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.HasValueAndElement;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.gridpro.GridPro.EditColumn;
import com.vaadin.flow.js.JsCall;
import com.vaadin.flow.shared.Registration;
import com.vaadin.tests.MockUIExtension;

class GridProEditColumnConfiguratorTest {
    @RegisterExtension
    MockUIExtension ui = new MockUIExtension();

    GridPro<Person> grid;
    EditColumnConfigurator<Person> configurator;
    ItemUpdater testItemUpdater;
    List<String> listOptions;
    EditColumn<Person> column;

    @BeforeEach
    void setup() {
        grid = new GridPro<>();
        configurator = grid.addEditColumn(value -> value);
        column = (EditColumn<Person>) configurator.getColumn();

        testItemUpdater = (item, newValue) -> {
        };
        listOptions = new ArrayList<>();
        listOptions.add("foo");
        listOptions.add("bar");
        listOptions.add("baz");
    }

    @Test
    void shouldConfigureTextEditColumnPreset() {
        configurator.text(testItemUpdater);

        Assertions.assertEquals(column.getEditorType(),
                EditorType.TEXT.getTypeName());
        Assertions.assertEquals(column.getItemUpdater(), testItemUpdater);
    }

    @Test
    void shouldConfigureCheckboxEditColumnPreset() {
        Person initialItem = new Person(null, 0);
        String initialValue = "true";

        testItemUpdater = (item, newValue) -> {
            Assertions.assertEquals(initialItem, item);
            Assertions.assertTrue(Boolean.parseBoolean(initialValue));
        };

        configurator.checkbox(testItemUpdater);
        Assertions.assertEquals(column.getEditorType(),
                EditorType.CHECKBOX.getTypeName());
        column.getItemUpdater().accept(initialItem, initialValue);
    }

    @Test
    void shouldConfigureSelectEditColumnPreset() {
        configurator.select(testItemUpdater, listOptions);

        Assertions.assertEquals(column.getEditorType(),
                EditorType.SELECT.getTypeName());
        Assertions.assertEquals(column.getItemUpdater(), testItemUpdater);
        Assertions.assertEquals(column.getOptions(), listOptions);
    }

    @Test
    void shouldConfigureSelectEditColumnEnumPreset() {
        configurator.select(testItemUpdater, "foo", "bar", "baz");

        Assertions.assertEquals(column.getEditorType(),
                EditorType.SELECT.getTypeName());
        Assertions.assertEquals(column.getItemUpdater(), testItemUpdater);
        Assertions.assertEquals(column.getOptions(), listOptions);
    }

    @Test
    void shouldConfigureSelectEditColumnEnumToStringPreset() {
        Person initialItem = new Person(null, 0);
        String initialValue = "bar";

        testItemUpdater = (item, newValue) -> {
            Assertions.assertEquals(initialItem, item);
            Assertions.assertEquals(initialValue,
                    ((TestEnum) newValue).getStringRepresentation());
        };
        configurator.select(testItemUpdater, TestEnum.class,
                TestEnum::getStringRepresentation);

        Assertions.assertEquals(column.getEditorType(),
                EditorType.SELECT.getTypeName());
        Assertions.assertEquals(column.getOptions(), listOptions);
        column.getItemUpdater().accept(initialItem, initialValue);
    }

    @Test
    void shouldConfigureSelectEditColumnEnumDefaultPreset() {
        Person initialItem = new Person(null, 0);
        String initialValue = "bar";

        testItemUpdater = (item, newValue) -> {
            Assertions.assertEquals(initialItem, item);
            Assertions.assertEquals(initialValue,
                    ((TestEnum) newValue).getStringRepresentation());
        };
        configurator.select(testItemUpdater, TestEnum.class);

        Assertions.assertEquals(column.getEditorType(),
                EditorType.SELECT.getTypeName());
        Assertions.assertEquals(column.getOptions(), listOptions);
        column.getItemUpdater().accept(initialItem, initialValue);
    }

    @Test
    void customEditor_attach_setsEditModeRendererOnce() {
        TestEditor editor = new TestEditor();
        configurator.custom(editor, (item, value) -> {
        });
        ui.add(grid);

        List<List<Object>> invocations = getSetEditModeRendererParameters();
        Assertions.assertEquals(1, invocations.size());
        Assertions.assertEquals(
                List.of(column.getElement(), editor.getElement()),
                invocations.get(0));
    }

    @Test
    void customEditor_changeEditorInLaterRoundTrip_setsNewEditModeRenderer() {
        ui.add(grid);
        configurator.custom(new TestEditor(), (item, value) -> {
        });
        ui.dumpPendingJavaScriptInvocations();

        TestEditor newEditor = new TestEditor();
        configurator.custom(newEditor, (item, value) -> {
        });

        List<List<Object>> invocations = getSetEditModeRendererParameters();
        Assertions.assertEquals(1, invocations.size());
        Assertions.assertEquals(
                List.of(column.getElement(), newEditor.getElement()),
                invocations.get(0));
    }

    @Test
    void customEditor_hiddenEditor_setsEditModeRenderer() {
        TestEditor editor = new TestEditor();
        editor.setVisible(false);
        configurator.custom(editor, (item, value) -> {
        });
        ui.add(grid);

        Assertions.assertEquals(
                List.of(List.of(column.getElement(), editor.getElement())),
                getSetEditModeRendererParameters());
    }

    @Test
    void customEditor_hiddenColumn_setsEditModeRendererWhenShown() {
        column.setVisible(false);
        TestEditor editor = new TestEditor();
        configurator.custom(editor, (item, value) -> {
        });
        ui.add(grid);
        Assertions.assertEquals(List.of(), getSetEditModeRendererParameters());

        column.setVisible(true);
        Assertions.assertEquals(
                List.of(List.of(column.getElement(), editor.getElement())),
                getSetEditModeRendererParameters());
    }

    private List<List<Object>> getSetEditModeRendererParameters() {
        return ui.dumpJsCalls(column.getElement(), GridProJs.class).stream()
                .filter(call -> "setEditModeRenderer".equals(call.methodName()))
                .map(JsCall::arguments).toList();
    }

    @Tag("test-editor")
    private static class TestEditor extends Component implements
            HasValueAndElement<HasValue.ValueChangeEvent<String>, String> {
        private String value;

        @Override
        public void setValue(String value) {
            this.value = value;
        }

        @Override
        public String getValue() {
            return value;
        }

        @Override
        public Registration addValueChangeListener(
                HasValue.ValueChangeListener<? super HasValue.ValueChangeEvent<String>> listener) {
            return null;
        }
    }

    private enum TestEnum {
        FOO("foo"), BAR("bar"), BAZ("baz");

        private String stringRepresentation;

        TestEnum(String stringRepresentation) {
            this.stringRepresentation = stringRepresentation;
        }

        public String getStringRepresentation() {
            return stringRepresentation;
        }

        @Override
        public String toString() {
            return getStringRepresentation();
        }
    }

}
