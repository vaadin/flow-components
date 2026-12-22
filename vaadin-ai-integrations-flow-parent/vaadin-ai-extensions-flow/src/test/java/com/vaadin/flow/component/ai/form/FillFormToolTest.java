/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.ai.form;

import static com.vaadin.flow.component.ai.form.FormTestSupport.executeQueryFieldOptions;
import static com.vaadin.flow.component.ai.form.FormTestSupport.findTool;
import static com.vaadin.flow.component.ai.form.FormTestSupport.idOf;
import static com.vaadin.flow.component.ai.form.FormTestSupport.requestEvent;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.Mockito;
import org.slf4j.event.Level;

import com.github.valfirst.slf4jtest.TestLoggerFactory;
import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.ai.AiTurnEvents;
import com.vaadin.flow.component.ai.form.FormTestFields.BigDecField;
import com.vaadin.flow.component.ai.form.FormTestFields.BigIntField;
import com.vaadin.flow.component.ai.form.FormTestFields.BoolField;
import com.vaadin.flow.component.ai.form.FormTestFields.ByteField;
import com.vaadin.flow.component.ai.form.FormTestFields.CollectionWithoutMultiSelectField;
import com.vaadin.flow.component.ai.form.FormTestFields.DateField;
import com.vaadin.flow.component.ai.form.FormTestFields.DateTimeField;
import com.vaadin.flow.component.ai.form.FormTestFields.DoubleField;
import com.vaadin.flow.component.ai.form.FormTestFields.FloatField;
import com.vaadin.flow.component.ai.form.FormTestFields.IntField;
import com.vaadin.flow.component.ai.form.FormTestFields.LabeledStringField;
import com.vaadin.flow.component.ai.form.FormTestFields.LongField;
import com.vaadin.flow.component.ai.form.FormTestFields.MultiSelectField;
import com.vaadin.flow.component.ai.form.FormTestFields.ShortField;
import com.vaadin.flow.component.ai.form.FormTestFields.SingleSelectField;
import com.vaadin.flow.component.ai.form.FormTestFields.TestField;
import com.vaadin.flow.component.ai.form.FormTestFields.ThrowingField;
import com.vaadin.flow.component.ai.form.FormTestFields.TimeField;
import com.vaadin.flow.component.ai.form.FormTestFields.UuidField;
import com.vaadin.flow.component.ai.form.FormTestFields.ValidatedField;
import com.vaadin.flow.component.ai.provider.ToolException;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.ValidationResult;
import com.vaadin.flow.internal.JacksonUtils;
import com.vaadin.flow.server.Command;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.tests.MockUIExtension;

import tools.jackson.databind.JsonNode;

/**
 * Tests for {@link FormAiController}'s {@code fill_form} tool. Per the RFC the
 * tool returns the same shape as {@code get_form_state} — a {@code fields}
 * block listing every visible field's current state — plus a {@code rejected}
 * block carrying {@code {"id", "value", "reason"}} entries for any value that
 * failed to parse, resolve, or validate. Each test drives the tool the way the
 * LLM would and asserts on the parsed response (rejection state, fields block
 * contents) plus the field state. Tests that pin error strings outside the JSON
 * happy path (e.g. malformed {@code arguments}) assert against the raw response
 * string directly.
 */
class FillFormToolTest {

    @RegisterExtension
    MockUIExtension ui = new MockUIExtension();

    @Test
    void fillWritesIntoFieldInsideComposite() {
        var inner = new TestField();
        var controller = newController(new FieldGroup(inner));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(inner, "\"filled\""));

        Assertions.assertTrue(success(result), "Result: " + result);
        Assertions.assertEquals("filled", inner.getValue());
    }

    @Test
    void fillForm_responseFieldsBlockMirrorsGetFormStateForAllVisibleFields() {
        // Per RFC: fill_form returns the same shape as get_form_state. The
        // LLM sees every visible field's current state in the response, not
        // just the ids it wrote — so structural or cascading changes from
        // value-change listeners surface without an extra get_form_state
        // round-trip.
        var name = new LabeledStringField();
        name.setLabel("Name");
        var notes = new LabeledStringField();
        notes.setLabel("Notes");
        notes.setValue("untouched");
        var controller = controllerFor(name, notes);

        var result = fillFormResult(controller, payload(name, "\"Acme\""));

        var ids = new ArrayList<String>();
        result.path("fields").forEach(f -> ids.add(f.path("id").asString()));
        Assertions.assertTrue(ids.contains(idOf(name)),
                "fields block must include the written field; got: " + result);
        Assertions.assertTrue(ids.contains(idOf(notes)),
                "fields block must include every visible field, even ones "
                        + "the LLM didn't write; got: " + result);
    }

    @Test
    void fillForm_responseSurfacesPostWriteValueInFieldsBlock() {
        var field = new LabeledStringField();
        field.setLabel("Name");
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"Acme\""));

        var entry = fieldEntry(result, idOf(field));
        Assertions.assertNotNull(entry,
                "Field must appear in fields block, got: " + result);
        Assertions.assertEquals("Acme", entry.path("value").asString(),
                "fields entry must carry the post-write value; got: " + result);
    }

    @Test
    void fillForm_responseSurfacesValueChangeListenerCascadeInFieldsBlock() {
        // The killer case for full-state responses: a value-change listener
        // on the written field updates a SECOND field. The LLM sees that
        // cascade in the same response and can react in the same turn.
        var name = new LabeledStringField();
        name.setLabel("Name");
        var email = new LabeledStringField();
        email.setLabel("Email");
        name.addValueChangeListener(
                e -> email.setValue(e.getValue() + "@example.com"));
        var controller = controllerFor(name, email);

        var result = fillFormResult(controller, payload(name, "\"acme\""));

        Assertions.assertEquals("acme@example.com",
                fieldEntry(result, idOf(email)).path("value").asString(),
                "Cascaded value from listener must surface in fields block, "
                        + "got: " + result);
    }

    @Test
    void fillForm_responseOmitsIgnoredFields() {
        var visible = new LabeledStringField();
        visible.setLabel("Visible");
        var secret = new LabeledStringField();
        secret.setLabel("Secret");
        secret.setValue("classified");
        var controller = controllerFor(visible, secret);
        controller.ignoreField(secret);

        var raw = fillFormPayload(controller, payload(visible, "\"Acme\""));

        Assertions.assertFalse(raw.contains(idOf(secret)),
                "Ignored field's id must not appear, got: " + raw);
        Assertions.assertFalse(raw.contains("Secret"),
                "Ignored field's label must not appear, got: " + raw);
        Assertions.assertFalse(raw.contains("classified"),
                "Ignored field's value must not appear, got: " + raw);
    }

    @Test
    void fillForm_writesFieldsButMasksValuesWhenValuesHidden() {
        // setFieldValuesHidden keeps every field writable: the AI can fill
        // them.
        // The writes must land, but the response must still mask the values
        // (null + valueHidden) rather than echoing what was written.
        var name = new LabeledStringField();
        name.setLabel("Name");
        var controller = controllerFor(name);
        controller.setFieldValuesHidden(true);

        var result = fillFormResult(controller, payload(name, "\"Acme Corp\""));

        Assertions.assertEquals("Acme Corp", name.getValue(),
                "Field must still accept the write while values are hidden");
        Assertions.assertTrue(success(result),
                "Write must not be rejected, got: " + result);
        var node = fieldEntry(result, idOf(name));
        Assertions.assertTrue(node.path("value").isNull(),
                "Response must mask the value, got: " + node);
        Assertions.assertTrue(node.path("valueHidden").asBoolean(false),
                "Response must flag the masked value, got: " + node);
        Assertions.assertFalse(
                fillFormPayload(controller, payload(name, "\"Acme Corp\""))
                        .contains("Acme Corp"),
                "The written value must never appear in the response");
    }

    @Test
    void fillForm_rejectedEntryIncludesAttemptedValue() {
        var amount = new DoubleField();
        var controller = controllerFor(amount);

        var result = fillFormResult(controller,
                payload(amount, "\"not a number\""));

        Assertions.assertEquals("\"not a number\"",
                rejectionValue(result, idOf(amount)),
                "Rejected entry must echo the LLM's input value, got: "
                        + result);
    }

    @Test
    void fillForm_writesStringValueToTextField() {
        var field = new LabeledStringField();
        field.setLabel("Name");
        var result = fillFormResult(controllerFor(field),
                payload(field, "\"Acme Corp\""));

        Assertions.assertEquals("Acme Corp", field.getValue());
        Assertions.assertTrue(success(result), "Result: " + result);
        Assertions.assertTrue(rejectedIds(result).isEmpty(),
                "No rejections expected, got: " + result);
    }

    @Test
    void fillForm_writesNumberToDoubleField() {
        var field = new DoubleField();
        fillFormPayload(controllerFor(field), payload(field, "58.4"));

        Assertions.assertEquals(58.4, field.getValue());
    }

    @Test
    void fillForm_writesIntegerToIntField() {
        var field = new IntField();
        fillFormPayload(controllerFor(field), payload(field, "3"));

        Assertions.assertEquals(3, field.getValue());
    }

    @Test
    void fillForm_writesLongToLongField() {
        var field = new LongField();
        fillFormPayload(controllerFor(field), payload(field, "3"));

        Assertions.assertEquals(3L, field.getValue());
    }

    @Test
    void fillForm_writesLargeLongToLongField() {
        var field = new LongField();
        fillFormPayload(controllerFor(field),
                payload(field, "9007199254740993"));

        Assertions.assertEquals(9007199254740993L, field.getValue());
    }

    @Test
    void fillForm_writesShortToShortField() {
        var field = new ShortField();
        fillFormPayload(controllerFor(field), payload(field, "3.0"));

        Assertions.assertEquals((short) 3, field.getValue());
    }

    @Test
    void fillForm_rejectsOutOfRangeValueForShortField() {
        var field = new ShortField();
        field.setValue((short) 42);
        var result = fillFormResult(controllerFor(field),
                payload(field, "40000"));

        Assertions.assertEquals((short) 42, field.getValue());
        Assertions.assertTrue(rejectedIds(result).contains(idOf(field)),
                "Result: " + result);
    }

    @Test
    void fillForm_writesByteToByteField() {
        var field = new ByteField();
        fillFormPayload(controllerFor(field), payload(field, "3"));

        Assertions.assertEquals((byte) 3, field.getValue());
    }

    @Test
    void fillForm_rejectsOutOfRangeValueForByteField() {
        var field = new ByteField();
        field.setValue((byte) 7);
        var result = fillFormResult(controllerFor(field),
                payload(field, "200"));

        Assertions.assertEquals((byte) 7, field.getValue());
        Assertions.assertTrue(rejectedIds(result).contains(idOf(field)),
                "Result: " + result);
    }

    @Test
    void fillForm_writesBigIntegerToBigIntField() {
        var field = new BigIntField();
        fillFormPayload(controllerFor(field),
                payload(field, "123456789012345678901234567890"));

        Assertions.assertEquals(
                new BigInteger("123456789012345678901234567890"),
                field.getValue());
    }

    @Test
    void fillForm_writesFloatToFloatField() {
        var field = new FloatField();
        fillFormPayload(controllerFor(field), payload(field, "58.4"));

        Assertions.assertEquals(58.4f, field.getValue());
    }

    @Test
    void fillForm_rejectsOutOfRangeValueForFloatField() {
        var field = new FloatField();
        field.setValue(1.5f);
        var result = fillFormResult(controllerFor(field),
                payload(field, "1e300"));

        Assertions.assertEquals(1.5f, field.getValue());
        Assertions.assertTrue(rejectedIds(result).contains(idOf(field)),
                "Result: " + result);
    }

    @Test
    void fillForm_rejectsValueOfOtherTypeThanFieldValueType() {
        // A UUID field has no type mapping and is listed as a string field.
        // The string the LLM sends must not be written into it.
        var field = new UuidField();
        var uuid = UUID.randomUUID();
        field.setValue(uuid);
        var result = fillFormResult(controllerFor(field),
                payload(field, "\"abc\""));

        Assertions.assertEquals(uuid, field.getValue());
        Assertions.assertEquals(
                "Field cannot be filled: its value type is not supported.",
                rejectionReason(result, idOf(field)), "Result: " + result);
    }

    @Test
    void fillForm_valueOfOtherTypeThanFieldValueType_logsTypes() {
        // The rejection reason sent to the LLM has no class names, so the
        // debug log is where the developer finds the mismatching types.
        var logger = TestLoggerFactory.getTestLogger(FormValueConverter.class);
        logger.clearAll();
        var field = new UuidField();
        fillFormResult(controllerFor(field), payload(field, "\"abc\""));

        var messages = logger.getLoggingEvents().stream()
                .filter(e -> e.getLevel() == Level.DEBUG)
                .map(e -> e.getFormattedMessage()).toList();
        Assertions.assertTrue(
                messages.stream()
                        .anyMatch(m -> m.contains(String.class.getName())
                                && m.contains(UUID.class.getName())
                                && m.contains(idOf(field))),
                "Debug log: " + messages);
    }

    @Test
    void fillForm_rejectsStringForListValuedField() {
        // The value type List<String> is checked by its raw class.
        var field = new CollectionWithoutMultiSelectField();
        var result = fillFormResult(controllerFor(field),
                payload(field, "\"abc\""));

        Assertions.assertEquals(List.of(), field.getValue());
        Assertions.assertTrue(rejectedIds(result).contains(idOf(field)),
                "Result: " + result);
    }

    @Test
    void fillForm_typedSingleSelect_writesNullItem() {
        // The value type check lets null through: an item list may contain
        // null, which renders as an empty label.
        var field = new SingleSelectField<String>() {
        };
        field.setItems("EUR", null);
        field.setValue("EUR");
        var result = fillFormResult(controllerFor(field),
                payload(field, "\"\""));

        Assertions.assertNull(field.getValue());
        Assertions.assertTrue(success(result), "Result: " + result);
    }

    @Test
    void fillForm_acceptsWholeNumberFloatForIntegerField() {
        // LLMs sometimes emit "3.0" for integer fields; the converter
        // recognises whole-number floats and casts them down. Fractional
        // values are rejected (see fillForm_rejectsFractionalValueForInteger).
        var field = new IntField();
        fillFormPayload(controllerFor(field), payload(field, "3.0"));

        Assertions.assertEquals(3, field.getValue());
    }

    @Test
    void fillForm_rejectsFractionalValueForInteger() {
        var field = new IntField();
        field.setValue(42);
        fillFormPayload(controllerFor(field), payload(field, "3.5"));

        Assertions.assertEquals(42, field.getValue(),
                "Fractional JSON for an integer field must be rejected; "
                        + "the field's prior value must remain unchanged");
    }

    @Test
    void fillForm_rejectsTooLargeFloatForIntegerField() {
        var field = new IntField();
        field.setValue(42);
        var result = fillFormResult(controllerFor(field),
                payload(field, "1e400"));

        Assertions.assertEquals(42, field.getValue());
        Assertions.assertTrue(
                rejectionReason(result, idOf(field)).contains("integer"),
                "Result: " + result);
    }

    @Test
    void fillForm_writesBigDecimalFromStringToBigDecField() {
        // Schema declares BigDecimal as type=string with the BIG_DECIMAL
        // pattern; the LLM emits the value as a JSON string and the
        // converter parses it.
        var field = new BigDecField();
        fillFormPayload(controllerFor(field), payload(field, "\"1234.50\""));

        Assertions.assertEquals(new BigDecimal("1234.50"), field.getValue());
    }

    @Test
    void fillForm_writesBooleanToBoolField() {
        var field = new BoolField();
        fillFormPayload(controllerFor(field), payload(field, "true"));

        Assertions.assertTrue(field.getValue());
    }

    @Test
    void fillForm_writesIsoDateToDateField() {
        var field = new DateField();
        fillFormPayload(controllerFor(field), payload(field, "\"2026-05-19\""));

        Assertions.assertEquals(LocalDate.of(2026, 5, 19), field.getValue());
    }

    @Test
    void fillForm_acceptsZonedDateTimeForDateTimeField() {
        // DateTimePicker is zone-naive; the converter accepts a zoned/offset
        // form via OffsetDateTime.parse and drops the offset. "Z" is only
        // parseable by OffsetDateTime, so this case pins the offset branch
        // end-to-end through the tool.
        var field = new DateTimeField();
        fillFormPayload(controllerFor(field),
                payload(field, "\"2026-05-19T10:30:00Z\""));

        Assertions.assertEquals(LocalDateTime.of(2026, 5, 19, 10, 30, 0),
                field.getValue(),
                "Zoned ISO date-time must round-trip into a naive local "
                        + "date-time");
    }

    @Test
    void fillForm_acceptsNaiveDateTimeForDateTimeField() {
        // Naive ISO date-time without offset trips OffsetDateTime.parse,
        // is caught, and falls through to LocalDateTime.parse. This pins
        // the LocalDateTime fallback branch end-to-end through the tool,
        // complementing the zoned test above.
        var field = new DateTimeField();
        fillFormPayload(controllerFor(field),
                payload(field, "\"2026-05-19T10:30:00\""));

        Assertions.assertEquals(LocalDateTime.of(2026, 5, 19, 10, 30, 0),
                field.getValue(),
                "Naive ISO date-time must parse via the LocalDateTime "
                        + "fallback branch");
    }

    @Test
    void fillForm_writesIsoTimeToTimeField() {
        var field = new TimeField();
        fillFormPayload(controllerFor(field), payload(field, "\"09:15:00\""));

        Assertions.assertEquals(LocalTime.of(9, 15), field.getValue());
    }

    @Test
    void fillForm_jsonNullClearsStringFieldToEmptyValue() {
        // null clears a field. For a TestField the empty value is "", not
        // null — the converter routes through getEmptyValue().
        var field = new TestField();
        field.setValue("previous");
        fillFormPayload(controllerFor(field), payload(field, "null"));

        Assertions.assertEquals("", field.getValue());
    }

    @Test
    void fillForm_typeMismatchLeavesFieldOnPreviousValue() {
        // Payload sends a JSON string to a NUMBER field. The converter
        // throws RejectedValueException; the controller catches it, logs at
        // DEBUG, and leaves the field on its prior value rather than
        // aborting the fill.
        var field = new DoubleField();
        field.setValue(42.0);
        fillFormPayload(controllerFor(field),
                payload(field, "\"not a number\""));

        Assertions.assertEquals(42.0, field.getValue(),
                "Type-mismatched payload must leave the field unchanged");
    }

    @Test
    void fillForm_unknownFieldIdInPayloadProducesRejectedEntry() {
        // The LLM may send a field id that doesn't match any visible field
        // (stale from a prior get_form_state, mistyped, ignored field
        // forgery). The tool must reject that entry with a curated reason
        // pointing back at get_form_state — silently dropping the entry
        // would leave the LLM thinking the write succeeded.
        var field = new TestField();
        field.setValue("untouched");
        var controller = controllerFor(field);
        var args = JacksonUtils.createObjectNode();
        args.put("not-a-real-id", "garbage");

        var result = fillFormResult(controller, args);

        Assertions.assertEquals("untouched", field.getValue(),
                "Unknown id must not move any field");
        Assertions.assertFalse(success(result),
                "Unknown id must mark the turn unsuccessful, got: " + result);
        Assertions.assertEquals(List.of("not-a-real-id"), rejectedIds(result));
        var reason = rejectionReason(result, "not-a-real-id");
        Assertions.assertTrue(reason.contains("not-a-real-id"),
                "Reason must name the unknown id; got: " + reason);
        Assertions.assertTrue(reason.contains("get_form_state"),
                "Reason must direct the LLM to refresh via "
                        + "get_form_state; got: " + reason);
    }

    @Test
    void fillForm_rejectsWriteToDisabledFieldWithoutChangingIt() {
        // A disabled field is shown to the LLM as context (with a "disabled"
        // flag) but is not writable. A write to it must be rejected with a
        // reason that points at enabling it, and the field must keep its value.
        var disabled = new TestField();
        disabled.setValue("orig");
        disabled.setEnabled(false);
        var controller = controllerFor(new TestField(), disabled);

        var result = fillFormResult(controller, payload(disabled, "\"new\""));

        Assertions.assertEquals("orig", disabled.getValue(),
                "Disabled field must keep its value");
        Assertions.assertEquals(List.of(idOf(disabled)), rejectedIds(result));
        var reason = rejectionReason(result, idOf(disabled));
        Assertions.assertTrue(reason.contains("disabled"),
                "Reason must say the field is disabled; got: " + reason);
    }

    @Test
    void fillForm_rejectsWriteToReadOnlyFieldWithoutChangingIt() {
        // An application-read-only field is context only. A write to it must be
        // rejected without changing it. The controller's own turn lock does not
        // count as read-only here — that path is exercised by every happy-path
        // fill test, which writes through the lock after onRequest().
        var readOnly = new TestField();
        readOnly.setValue("orig");
        readOnly.setReadOnly(true);
        var controller = controllerFor(new TestField(), readOnly);

        var result = fillFormResult(controller, payload(readOnly, "\"new\""));

        Assertions.assertEquals("orig", readOnly.getValue(),
                "Read-only field must keep its value");
        Assertions.assertEquals(List.of(idOf(readOnly)), rejectedIds(result));
        var reason = rejectionReason(result, idOf(readOnly));
        Assertions.assertTrue(reason.contains("read-only"),
                "Reason must say the field is read-only; got: " + reason);
    }

    @Test
    void fillForm_refusedWriteToReadOnlyFieldIsNotValidatedAsWritten() {
        // A refused write is not a write. Validating the read-only field as
        // if this turn had written it would report the field twice: once for
        // refusing the write, once for the value it already held.
        var readOnly = new LabeledStringField();
        var binder = new Binder<>(TestBean.class);
        binder.forField(readOnly)
                .withValidator(v -> v != null && v.length() >= 3,
                        "Name must be at least 3 characters")
                .bind("name");
        readOnly.setValue("X");
        readOnly.setReadOnly(true);
        var controller = controllerForBound(binder, readOnly);

        var result = fillFormResult(controller, payload(readOnly, "\"Acme\""));

        Assertions.assertEquals(List.of(idOf(readOnly)), rejectedIds(result),
                "The refused write must be reported once, and the field's "
                        + "own invalid value must not be reported as this "
                        + "turn's rejection, got: " + result);
        Assertions.assertTrue(
                rejectionReason(result, idOf(readOnly)).contains("read-only"),
                "The one reason must be the refused write");
    }

    @Test
    void fillForm_rejectsWriteToFieldDisabledByEarlierWriteInSamePayload() {
        // A field's availability can change mid-fill: writing a controlling
        // field earlier in the same payload can disable a field that appears
        // later. The not-writable check must re-evaluate each field's LIVE
        // state at write time, not a snapshot taken before any writes —
        // otherwise the write lands on a field the user can no longer edit.
        var trigger = new TestField();
        var dependent = new TestField();
        dependent.setValue("orig");
        // Writing the trigger disables the dependent field.
        trigger.addValueChangeListener(e -> dependent.setEnabled(false));
        var controller = controllerFor(trigger, dependent);

        // Order matters: the trigger is written first so the dependent is
        // already disabled by the time its entry is processed.
        var args = JacksonUtils.createObjectNode();
        args.put(idOf(trigger), "go");
        args.put(idOf(dependent), "new");
        var result = fillFormResult(controller, args);

        Assertions.assertEquals("orig", dependent.getValue(),
                "A field disabled by an earlier write in the same payload "
                        + "must not be written");
        Assertions.assertEquals(List.of(idOf(dependent)), rejectedIds(result),
                "The write to the now-disabled field must be rejected; got: "
                        + result);
        var reason = rejectionReason(result, idOf(dependent));
        Assertions.assertTrue(reason.contains("disabled"),
                "Reason must say the field is disabled; got: " + reason);
    }

    @Test
    void fillForm_rejectsWriteToNowHiddenFieldAsUnknownId() {
        // The LLM may hold an id from an earlier get_form_state for a field
        // that has since been hidden. A hidden field is off the surface, so
        // the write is rejected as an unknown id (which tells the LLM to
        // refresh via get_form_state), and the field keeps its value.
        var field = new TestField();
        field.setValue("orig");
        var controller = controllerFor(field); // id stamped while visible
        field.setVisible(false); // hidden after the LLM saw it

        var result = fillFormResult(controller, payload(field, "\"new\""));

        Assertions.assertEquals("orig", field.getValue(),
                "Hidden field must keep its value");
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        var reason = rejectionReason(result, idOf(field));
        Assertions.assertTrue(reason.contains("Unknown field id"),
                "A hidden field is off the surface, so the write must be "
                        + "rejected as an unknown id; got: " + reason);
    }

    @Test
    void fillForm_rejectsWriteToFieldUnderNowHiddenContainerAsUnknownId() {
        // Same as above, but the field is hidden because an ancestor container
        // is hidden rather than the field itself. Effective visibility keeps it
        // off the surface, so the write is rejected as an unknown id.
        var field = new TestField();
        field.setValue("orig");
        var container = new Div(field);
        var controller = controllerFor(container); // id stamped while visible
        container.setVisible(false); // ancestor hidden afterwards

        var result = fillFormResult(controller, payload(field, "\"new\""));

        Assertions.assertEquals("orig", field.getValue(),
                "Field under a hidden container must keep its value");
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        var reason = rejectionReason(result, idOf(field));
        Assertions.assertTrue(reason.contains("Unknown field id"),
                "A field hidden by an ancestor is off the surface, so the "
                        + "write must be rejected as an unknown id; got: "
                        + reason);
    }

    @Test
    void fillForm_postWriteSnapshotDoesNotFlagTurnLockedFieldAsReadOnly() {
        // The fill_form response re-snapshots the form AFTER the writes, while
        // the controller's turn lock is still on. A locked-but-writable field
        // must appear in that snapshot WITHOUT a readOnly flag — the lock is
        // the controller's, not the application's — and must carry the value
        // just written. Guards the formatResult() path the way
        // get_form_state's own carve-out test guards the read path.
        var field = new TestField();
        var controller = controllerFor(field); // onRequest() locks the field

        var result = fillFormResult(controller, payload(field, "\"filled\""));

        var entry = fieldEntry(result, idOf(field));
        Assertions.assertNotNull(entry,
                "Locked field must appear in the post-write fields block; got: "
                        + result);
        Assertions.assertFalse(entry.has("readOnly"),
                "Turn-locked field must not be flagged readOnly in the "
                        + "fill_form post-write snapshot; got: " + entry);
        Assertions.assertEquals("filled", field.getValue(),
                "Write to a turn-locked (but app-writable) field must land");
    }

    @Test
    void fillForm_locksFieldEnabledAndFilledInSamePayload() {
        // A field disabled at turn start is skipped by the turn-start lock.
        // When an earlier write in the payload enables it and the AI fills
        // it, the field must be locked like the others for the rest of the
        // turn, so the user cannot type into it while the AI works.
        var trigger = new TestField();
        var dependent = new TestField();
        dependent.setEnabled(false);
        trigger.addValueChangeListener(e -> dependent.setEnabled(true));
        var controller = controllerFor(trigger, dependent);

        var args = JacksonUtils.createObjectNode();
        args.put(idOf(trigger), "business");
        args.put(idOf(dependent), "CC-42");
        fillFormResult(controller, args);

        Assertions.assertEquals("CC-42", dependent.getValue());
        Assertions.assertTrue(isWorking(dependent),
                "A field enabled and filled during the turn must be locked");
    }

    @Test
    void fillForm_locksFieldEnabledByWriteBeforeItIsFilled() {
        // The AI may fill a field enabled by a write in a later fill_form
        // call of the same turn. The field must be locked as soon as it is
        // enabled, not left editable until then.
        var trigger = new TestField();
        var dependent = new TestField();
        dependent.setEnabled(false);
        trigger.addValueChangeListener(e -> dependent.setEnabled(true));
        var controller = controllerFor(trigger, dependent);

        fillFormResult(controller, payload(trigger, "\"business\""));

        Assertions.assertTrue(isWorking(dependent),
                "A field enabled by a write must be locked right away");
    }

    @Test
    void fillForm_locksFieldRevealedByWrite() {
        // Same as for a disabled field, for a field hidden at turn start that
        // a write reveals.
        var trigger = new TestField();
        var dependent = new TestField();
        dependent.setVisible(false);
        trigger.addValueChangeListener(e -> dependent.setVisible(true));
        var controller = controllerFor(trigger, dependent);

        fillFormResult(controller, payload(trigger, "\"business\""));

        Assertions.assertTrue(isWorking(dependent),
                "A field revealed by a write must be locked right away");
    }

    @Test
    void fillForm_doesNotLockFieldsTheAiStillCannotWrite() {
        // Only fields the AI can write join the lock. A disabled or read-only
        // field the writes left as it was must stay untouched.
        var trigger = new TestField();
        var disabled = new TestField();
        disabled.setEnabled(false);
        var readOnly = new TestField();
        readOnly.setReadOnly(true);
        var controller = controllerFor(trigger, disabled, readOnly);

        fillFormResult(controller, payload(trigger, "\"business\""));

        Assertions.assertFalse(isWorking(disabled));
        Assertions.assertFalse(isWorking(readOnly));
    }

    @Test
    void fillForm_fieldLockedMidTurnIsReleasedAtTurnEnd() {
        var trigger = new TestField();
        var dependent = new TestField();
        dependent.setEnabled(false);
        trigger.addValueChangeListener(e -> dependent.setEnabled(true));
        var controller = controllerFor(trigger, dependent);
        fillFormResult(controller, payload(trigger, "\"business\""));

        controller.onResponse(AiTurnEvents.success());

        Assertions.assertFalse(isWorking(dependent),
                "A field locked mid-turn must be released at turn end");
    }

    @Test
    void fillForm_afterTurnEndLocksNoField() {
        // Only the turn end releases the lock, so a fill that lands after it,
        // for example from a tool call still running when the stream timed
        // out, must not lock any field: it would stay locked until the next
        // turn.
        var trigger = new TestField();
        var dependent = new TestField();
        dependent.setEnabled(false);
        trigger.addValueChangeListener(e -> dependent.setEnabled(true));
        var controller = controllerFor(trigger, dependent);
        controller.onResponse(AiTurnEvents.success());

        fillFormResult(controller, payload(trigger, "\"business\""));

        Assertions.assertFalse(isWorking(trigger));
        Assertions.assertFalse(isWorking(dependent));
    }

    @Test
    void fillForm_partialSuccessLeavesBadFieldOnPriorValue() {
        // Mixed payload: name converts cleanly, amount fails. The valid
        // field must land; the failed field must stay on its prior value.
        // The JSON response shape is covered separately by
        // fillForm_partialSuccessHasWrittenAndRejectedSideBySide.
        var name = new TestField();
        var amount = new DoubleField();
        amount.setValue(99.0);
        var controller = controllerFor(name, amount);

        var args = JacksonUtils.createObjectNode();
        args.put(idOf(name), "Acme");
        args.put(idOf(amount), "not a number");
        fillFormPayload(controller, args);

        Assertions.assertEquals("Acme", name.getValue());
        Assertions.assertEquals(99.0, amount.getValue(),
                "Bad field must stay on its prior value while the good "
                        + "field still gets written");
    }

    @Test
    void fillForm_ignoredFieldIsNeverWrittenAndDoesNotLeakLabelOrValue() {
        // Ignored fields don't appear in get_form_state, so the LLM never
        // learns the id. If the LLM somehow forges the id (forged or
        // carried over from a state it should no longer trust), the
        // controller treats it the same as any unknown id: the rejected
        // entry uses the generic "Unknown field id" wording, never
        // anything that would acknowledge the field's existence (e.g.
        // "ignored" or the label).
        var visible = new LabeledStringField();
        visible.setLabel("Visible");
        var secret = new LabeledStringField();
        secret.setLabel("Secret");
        secret.setValue("original");
        var controller = controllerFor(visible, secret);
        controller.ignoreField(secret);

        var args = JacksonUtils.createObjectNode();
        args.put(idOf(visible), "set");
        args.put(idOf(secret), "leaked");
        var raw = fillFormPayload(controller, args);
        var result = parseResult(raw);

        Assertions.assertEquals("set", visible.getValue());
        Assertions.assertEquals("original", secret.getValue(),
                "Ignored field must never be written, even when its id "
                        + "appears in the payload");
        Assertions.assertEquals(List.of(idOf(secret)), rejectedIds(result),
                "Forged id must surface in rejected as if it were unknown");
        var reason = rejectionReason(result, idOf(secret));
        Assertions.assertTrue(reason.contains("Unknown field id"),
                "Reason must use the generic unknown-id wording, not a "
                        + "special 'ignored field' message that would leak "
                        + "the field's existence; got: " + reason);
        Assertions.assertFalse(raw.contains("Secret"),
                "Ignored field's label must not appear in the response, "
                        + "got: " + raw);
        Assertions.assertFalse(raw.contains("original"),
                "Ignored field's current value must not appear in the "
                        + "response, got: " + raw);
    }

    @Test
    void fillForm_passwordFieldIsNeverWrittenAndDoesNotLeakLabelOrValue() {
        // PasswordField classifies as UNSUPPORTED so visibleFields() never
        // includes it. Same protection as ignore(): forged ids surface as
        // generic "Unknown field id" rejections — the label, value, and
        // even the UNSUPPORTED classification stay out of the response.
        var password = new PasswordField("Password");
        password.setValue("untouched");
        var controller = controllerFor(password);

        // onRequest already stamped an id (attachIds walks every
        // discovered field, UNSUPPORTED included). Forge it into the
        // payload to verify the controller still skips it.
        var args = JacksonUtils.createObjectNode();
        args.put(idOf(password), "leaked");
        var raw = fillFormPayload(controller, args);
        var result = parseResult(raw);

        Assertions.assertEquals("untouched", password.getValue());
        Assertions.assertEquals(List.of(idOf(password)), rejectedIds(result));
        var reason = rejectionReason(result, idOf(password));
        Assertions.assertTrue(reason.contains("Unknown field id"),
                "Reason must use the generic unknown-id wording, not a "
                        + "special 'unsupported' message; got: " + reason);
        Assertions.assertFalse(raw.contains("Password"),
                "PasswordField's label must not appear in the response, "
                        + "got: " + raw);
        Assertions.assertFalse(raw.contains("untouched"),
                "PasswordField's current value must not appear in the "
                        + "response, got: " + raw);
    }

    @Test
    void fillForm_allWrittenIdsAppearInWrittenArray() {
        var name = new LabeledStringField();
        name.setLabel("Name");
        var amount = new DoubleField();
        var controller = controllerFor(name, amount);

        var args = JacksonUtils.createObjectNode();
        args.put(idOf(name), "Acme");
        args.put(idOf(amount), 58.4);
        var result = fillFormResult(controller, args);

        Assertions.assertTrue(success(result), "Result: " + result);
        Assertions.assertTrue(rejectedIds(result).isEmpty());
    }

    @Test
    void fillForm_emptyPayloadReturnsSuccessWithEmptyRejected() {
        // No payload means no writes attempted — success (no rejected
        // entries) holds. The LLM uses the JSON shape to confirm it
        // didn't accidentally fire a malformed turn.
        var name = new LabeledStringField();
        name.setLabel("Name");
        var controller = controllerFor(name);

        var result = fillFormResult(controller,
                JacksonUtils.createObjectNode());

        Assertions.assertTrue(success(result),
                "Empty payload is a no-op, not a failure; got: " + result);
        Assertions.assertTrue(rejectedIds(result).isEmpty());
    }

    @Test
    void fillForm_clearingFieldStillCountsAsWrite() {
        // JSON null clears a field — that's still a write the LLM made,
        // and the response must report it so the LLM can confirm the
        // clear landed. The field's value is now empty.
        var name = new LabeledStringField();
        name.setLabel("Name");
        name.setValue("previous");
        var controller = controllerFor(name);

        var result = fillFormResult(controller, payload(name, "null"));

        Assertions.assertEquals("", name.getValue());
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_conversionFailureSurfacesIdAndReason() {
        // A type-mismatch lands the field in 'rejected' with the
        // converter's reason text verbatim — the LLM can use the message
        // to fix its next attempt, and the entry is keyed by the field's
        // opaque id so the LLM can match it back to its own payload.
        var amount = new DoubleField();
        amount.setValue(42.0);
        var controller = controllerFor(amount);

        var result = fillFormResult(controller,
                payload(amount, "\"not a number\""));

        Assertions.assertEquals(42.0, amount.getValue(),
                "Rejected payload must leave the field unchanged");
        Assertions.assertFalse(success(result));
        Assertions.assertEquals(List.of(idOf(amount)), rejectedIds(result));
        Assertions.assertTrue(
                rejectionReason(result, idOf(amount))
                        .contains("Expected number"),
                "Reason must surface the converter's text; got: "
                        + rejectionReason(result, idOf(amount)));
    }

    @Test
    void fillForm_partialSuccessHasWrittenAndRejectedSideBySide() {
        // Mixed payload: one writes cleanly, another is rejected.
        // success=false because at least one entry was rejected; written
        // and rejected each carry their own ids.
        var name = new TestField();
        var amount = new DoubleField();
        var controller = controllerFor(name, amount);

        var args = JacksonUtils.createObjectNode();
        args.put(idOf(name), "Acme");
        args.put(idOf(amount), "not a number");
        var result = fillFormResult(controller, args);

        Assertions.assertFalse(success(result), "Result: " + result);
        Assertions.assertEquals(List.of(idOf(amount)), rejectedIds(result));
        Assertions.assertTrue(rejectionReason(result, idOf(amount))
                .contains("Expected number"));
    }

    @Test
    void fillForm_bindingValidatorRejectionSurfacesInRejected() {
        // RFC: validation runs at fill_form time and rejections come back in
        // the same response so the LLM can self-correct in the same turn
        // without an extra get_form_state round-trip.
        var field = new LabeledStringField();
        var binder = new Binder<>(TestBean.class);
        binder.forField(field).withValidator(v -> v != null && v.length() >= 3,
                "Name must be at least 3 characters").bind("name");
        var controller = controllerForBound(binder, field);

        var result = fillFormResult(controller, payload(field, "\"X\""));

        Assertions.assertFalse(success(result),
                "Validator rejection must produce success=false, got: "
                        + result);
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertEquals("Name must be at least 3 characters",
                rejectionReason(result, idOf(field)));
    }

    @Test
    void fillForm_bindingValidatorRejectionLeavesValueInField() {
        var field = new LabeledStringField();
        var binder = new Binder<>(TestBean.class);
        binder.forField(field).withValidator(v -> v != null && v.length() >= 3,
                "Name must be at least 3 characters").bind("name");
        var controller = controllerForBound(binder, field);

        fillFormResult(controller, payload(field, "\"X\""));

        Assertions.assertEquals("X", field.getValue(),
                "Invalid values must stay in the field; the binder shows "
                        + "the error and the LLM corrects on the next turn");
    }

    @Test
    void fillForm_bindingValidatorRejectionNotifiesStatusListenerOnce() {
        // The write runs the binder's validation; reading the error for the
        // response must not notify the application a second time
        var field = new LabeledStringField();
        var binder = new Binder<>(TestBean.class);
        binder.forField(field).withValidator(v -> v != null && v.length() >= 3,
                "Name must be at least 3 characters").bind("name");
        var controller = controllerForBound(binder, field);
        var statusChanges = new AtomicInteger();
        binder.addStatusChangeListener(
                event -> statusChanges.incrementAndGet());

        fillFormResult(controller, payload(field, "\"X\""));

        Assertions.assertEquals(1, statusChanges.get());
    }

    @Test
    void fillForm_bindingValidatorPassDoesNotEmitRejected() {
        var field = new LabeledStringField();
        var binder = new Binder<>(TestBean.class);
        binder.forField(field).withValidator(v -> v != null && v.length() >= 3,
                "Name must be at least 3 characters").bind("name");
        var controller = controllerForBound(binder, field);

        var result = fillFormResult(controller, payload(field, "\"Acme\""));

        Assertions.assertTrue(success(result),
                "Passing validator must yield success=true, got: " + result);
        Assertions.assertTrue(rejectedIds(result).isEmpty(),
                "No rejected expected, got: " + result);
    }

    @Test
    void fillForm_bindingConverterFailureSurfacesReasonInRejected() {
        // A withConverter chain (e.g. String -> Integer) is the typical way
        // applications adapt a TextField to a non-String bean property. Bad
        // input fails inside the binder's chain rather than in the form
        // controller's own FormValueConverter; the rejection block must
        // still carry the converter's error message so the LLM can correct
        // on the next turn.
        var field = new LabeledStringField();
        var binder = new Binder<>(IntegerBean.class);
        binder.forField(field).withConverter(Integer::parseInt,
                i -> i == null ? "" : i.toString(), "must be a whole number")
                .bind("count");
        var controller = controllerForBound(binder, field);

        var result = fillFormResult(controller, payload(field, "\"abc\""));

        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertEquals("must be a whole number",
                rejectionReason(result, idOf(field)),
                "Converter failure must surface its message in rejected, "
                        + "got: " + result);
    }

    @Test
    void fillForm_binderLevelCrossFieldValidatorSurfacesAsRejection() {
        // A bean-level cross-field validator registered via
        // Binder.withValidator((bean, ctx) -> ...) must surface its rejection
        // in the fill_form response when the LLM writes a combination of
        // values that violates the rule. Per-binding validators alone aren't
        // enough — some rules only make sense across multiple fields (e.g.
        // "if format=Lightning, length<=10"). The rejection is keyed on a
        // sentinel id since the rule isn't bound to one specific field.
        var formatField = new LabeledStringField();
        var lengthField = new IntField();
        var binder = new Binder<>(TwoFieldBean.class);
        binder.forField(formatField).bind("format");
        binder.forField(lengthField).bind("length");
        binder.withValidator((bean, ctx) -> {
            if ("Lightning".equals(bean.getFormat()) && bean.getLength() != null
                    && bean.getLength() > 10) {
                return ValidationResult
                        .error("Lightning talks must be 10 minutes or less");
            }
            return ValidationResult.ok();
        });
        binder.setBean(new TwoFieldBean());
        var controller = controllerForBound(binder, formatField, lengthField);

        var result = fillFormResult(controller,
                JacksonUtils.readTree(
                        "{\"" + idOf(formatField) + "\":\"Lightning\",\""
                                + idOf(lengthField) + "\":25}"));

        Assertions.assertFalse(success(result),
                "Cross-field validation failure must surface in rejected; "
                        + "got: " + result);
        var crossReason = rejectionReason(result, "__form__");
        Assertions.assertNotNull(crossReason,
                "Cross-field rejection must be keyed on the '__form__' "
                        + "sentinel id (not on either field id, since the "
                        + "rule isn't tied to one field); got rejected ids: "
                        + rejectedIds(result));
        Assertions.assertTrue(crossReason.contains("Lightning"),
                "Reason must surface the validator's message so the LLM "
                        + "can self-correct; got: " + crossReason);
    }

    @Test
    void fillForm_crossFieldValidationDoesNotMarkUntouchedFieldInvalid() {
        // Regression guard for the core fix: reading the post-write verdict —
        // including the bean-level cross-field rule — must not fire a
        // validation status event for a field this turn did not write.
        // Binder.validate() (fireEvent=true) re-validates every binding and
        // lights up each field's invalid indicator, so an untouched-but-invalid
        // field would wrongly show an error after an unrelated fill. The
        // controller must instead read the verdict without firing UI events
        // (binding.validate(false) per written field, plus a side-effect-free
        // bean-level read). A field's binding-level validation status handler
        // is exactly what the binder calls to light up that field, so a
        // handler that never fires proves the field was not marked.
        var formatField = new LabeledStringField();
        var lengthField = new IntField();
        var untouchedField = new LabeledStringField();
        var binder = new Binder<>(TwoFieldBean.class);
        binder.forField(formatField).bind("format");
        binder.forField(lengthField).bind("length");
        var untouchedStatusEvents = new int[] { 0 };
        binder.forField(untouchedField)
                // Always-invalid: Binder.validate() would mark it, so a clean
                // counter can only mean the field was never validated.
                .withValidator(value -> false, "untouched is always invalid")
                .withValidationStatusHandler(
                        status -> untouchedStatusEvents[0]++)
                .bind("notes");
        binder.withValidator((bean, ctx) -> {
            if ("Lightning".equals(bean.getFormat()) && bean.getLength() != null
                    && bean.getLength() > 10) {
                return ValidationResult
                        .error("Lightning talks must be 10 minutes or less");
            }
            return ValidationResult.ok();
        });
        binder.setBean(new TwoFieldBean());
        var controller = controllerForBound(binder, formatField, lengthField,
                untouchedField);
        // Ignore any status events fired while wiring up the binder/bean; only
        // the fill itself is under test.
        untouchedStatusEvents[0] = 0;

        // Write only the cross-field pair (which fails the rule); never touch
        // untouchedField.
        fillFormResult(controller,
                JacksonUtils.readTree(
                        "{\"" + idOf(formatField) + "\":\"Lightning\",\""
                                + idOf(lengthField) + "\":25}"));

        Assertions.assertEquals(0, untouchedStatusEvents[0],
                "Validating the post-write state must not fire a validation "
                        + "status event for a field this turn did not write; "
                        + "the untouched field's indicator must stay clean. "
                        + "Got events: " + untouchedStatusEvents[0]);
    }

    @Test
    void fillForm_binderLevelCrossFieldValidatorPassDoesNotEmitRejection() {
        // Symmetric guard: when the cross-field validator passes, no sentinel
        // rejection appears in the response.
        var formatField = new LabeledStringField();
        var lengthField = new IntField();
        var binder = new Binder<>(TwoFieldBean.class);
        binder.forField(formatField).bind("format");
        binder.forField(lengthField).bind("length");
        binder.withValidator((bean, ctx) -> {
            if ("Lightning".equals(bean.getFormat()) && bean.getLength() != null
                    && bean.getLength() > 10) {
                return ValidationResult
                        .error("Lightning talks must be 10 minutes or less");
            }
            return ValidationResult.ok();
        });
        binder.setBean(new TwoFieldBean());
        var controller = controllerForBound(binder, formatField, lengthField);

        var result = fillFormResult(controller,
                JacksonUtils.readTree("{\"" + idOf(formatField)
                        + "\":\"Standard\",\"" + idOf(lengthField) + "\":45}"));

        Assertions.assertTrue(success(result),
                "Passing cross-field validator must produce success=true; "
                        + "got: " + result);
    }

    @Test
    void fillForm_binderLevelCrossFieldValidatorSkippedWithoutBean() {
        // Binder.validate()'s bean-level validators only run when a bean is set
        // on the binder. When the application uses readBean/writeBean instead
        // of setBean the bean-level rule has no target — the controller must
        // not emit a sentinel rejection in that case, since there is nothing
        // to validate against.
        var formatField = new LabeledStringField();
        var lengthField = new IntField();
        var binder = new Binder<>(TwoFieldBean.class);
        binder.forField(formatField).bind("format");
        binder.forField(lengthField).bind("length");
        binder.withValidator((bean, ctx) -> ValidationResult
                .error("never-fires-without-bean"));
        // intentionally no setBean
        var controller = controllerForBound(binder, formatField, lengthField);

        var result = fillFormResult(controller,
                JacksonUtils.readTree(
                        "{\"" + idOf(formatField) + "\":\"Lightning\",\""
                                + idOf(lengthField) + "\":25}"));

        Assertions.assertTrue(success(result),
                "Without setBean the bean-level validator has no target and "
                        + "must not produce a sentinel rejection; got: "
                        + result);
    }

    @Test
    void fillForm_bindingValidatorBlankMessageIsStillSurfacedAsRejection() {
        var field = new LabeledStringField();
        var binder = new Binder<>(TestBean.class);
        binder.forField(field).withValidator(v -> false, "").bind("name");
        var controller = controllerForBound(binder, field);

        var result = fillFormResult(controller, payload(field, "\"X\""));

        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result),
                "Validator that fails with a blank message must still "
                        + "produce a rejected entry; otherwise the LLM "
                        + "thinks the write succeeded while the field is "
                        + "in an invalid state. Got: " + result);
    }

    @Test
    void fillForm_hasValidatorRejectionForUnboundFieldSurfacesInRejected() {
        // Unbound fields fall back to HasValidator's default validator. The
        // fill_form path must hit the same FormFieldValidation hook that
        // get_form_state uses, otherwise unbound rejections only show on
        // the next get_form_state call.
        var field = new ValidatedField();
        field.rejectAllWith("Value not accepted");
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"X\""));

        Assertions.assertFalse(success(result),
                "HasValidator rejection must surface in fill_form, got: "
                        + result);
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertEquals("Value not accepted",
                rejectionReason(result, idOf(field)));
    }

    @Test
    void fillForm_hasValidatorWarningLevelResultEmitsNoRejection() {
        // ValidationResult with ErrorLevel.WARNING isError()=false; the
        // early return in errorFromHasValidator's non-error branch is what
        // keeps the message from being surfaced as a rejection. The
        // outer-catch safety net hides the bug for ValidationResult.ok()
        // because getErrorMessage() throws there, but a non-error result
        // with a real message does not throw — the rejection leaks out.
        var field = new ValidatedField();
        field.setDefaultValidator((value,
                ctx) -> com.vaadin.flow.data.binder.ValidationResult.create(
                        "soft-warning",
                        com.vaadin.flow.data.binder.ErrorLevel.WARNING));
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"X\""));

        Assertions.assertTrue(rejectedIds(result).isEmpty(),
                "Non-error ValidationResult (INFO/WARNING) must not produce "
                        + "a rejection, got: " + result);
    }

    @Test
    void fillForm_blankValidatorMessageReplacedWithGenericReason() {
        // A validator that fails with a blank (whitespace-only) message must
        // not surface that blank text as the rejection reason — an empty
        // reason gives the LLM nothing to act on. The reason must fall back to
        // the generic message instead. Pins the blank-handling in
        // FormFieldValidation.message(); a non-blank message passes through
        // unchanged (covered by fillForm_hasValidatorRejection...).
        var field = new ValidatedField();
        field.setDefaultValidator(
                (value, ctx) -> ValidationResult.error("   "));
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"X\""));

        Assertions.assertEquals("Field rejected the value.",
                rejectionReason(result, idOf(field)),
                "A blank validator message must be replaced with the generic "
                        + "reason so the LLM gets actionable text, got: "
                        + result);
    }

    @Test
    void fillForm_hasValidatorReceivesComponentInValueContext() {
        // Pins that FormFieldValidation builds the ValueContext with the
        // field as the Component so locale-aware validators (and anything
        // else reading ctx.getComponent()) sees the source component, not
        // an empty Optional.
        var field = new ValidatedField();
        field.setDefaultValidator((value,
                ctx) -> com.vaadin.flow.data.binder.ValidationResult.error(
                        "component-was-" + ctx.getComponent().isPresent()));
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"X\""));

        Assertions.assertEquals("component-was-true",
                rejectionReason(result, idOf(field)),
                "Validator must receive a ValueContext carrying the field "
                        + "as its Component; got: " + result);
    }

    @Test
    void firstError_nullDefaultValidator_returnsEmptyWithoutWarning() {
        var logger = TestLoggerFactory.getTestLogger(FormFieldValidation.class);
        logger.clearAll();
        var field = new ValidatedField();
        field.setDefaultValidator(null);

        Assertions.assertTrue(
                FormFieldValidation.firstError(field, null).isEmpty());
        Assertions.assertTrue(
                logger.getLoggingEvents().stream()
                        .noneMatch(e -> e.getLevel() == Level.WARN),
                "Log: " + logger.getLoggingEvents());
    }

    @Test
    void firstError_throwingDefaultValidator_logsWarningWithCause() {
        var logger = TestLoggerFactory.getTestLogger(FormFieldValidation.class);
        logger.clearAll();
        var failure = new IllegalStateException("validator failed");
        var field = new ValidatedField();
        field.setDefaultValidator((value, ctx) -> {
            throw failure;
        });

        Assertions.assertTrue(
                FormFieldValidation.firstError(field, null).isEmpty());
        Assertions.assertTrue(
                logger.getLoggingEvents().stream()
                        .anyMatch(e -> e.getLevel() == Level.WARN
                                && e.getThrowable().orElse(null) == failure),
                "Log: " + logger.getLoggingEvents());
    }

    @Test
    void firstError_bindingValidateThrows_returnsEmptyNotNull() {
        // A per-field validator that throws (rather than returning an error
        // result) must not crash the post-write validation pass: firstError
        // must catch the throw and return Optional.empty(), not null — the
        // caller chains .ifPresent(...) on the result and null breaks the
        // chain. The fill_form pipeline intercepts validator throws at
        // setValue (the binder triggers validation through the value-change
        // listener), so the catch is only reachable when firstError is called
        // directly with a binding whose validate(false) still throws — pin the
        // contract here.
        var field = new LabeledStringField();
        var binder = new Binder<>(TestBean.class);
        binder.forField(field)
                .withValidator(
                        (com.vaadin.flow.data.binder.Validator<String>) (value,
                                ctx) -> {
                            throw new RuntimeException("validator-boom");
                        })
                .bind("name");
        var binding = BinderReflection.findBinding(binder, field);

        var result = FormFieldValidation.firstError(field, binding);

        Assertions.assertEquals(java.util.Optional.empty(), result,
                "errorFromBinding catch must return Optional.empty(), not "
                        + "null; null breaks the caller's .ifPresent() chain");
    }

    @Test
    void beanErrors_beanValidatorThrows_returnsEmptyNotNull() {
        // A bean-level cross-field validator that throws must not crash the
        // post-write pass: beanErrors must swallow the throw and return an
        // empty (never null) list so doFill can still format a response for
        // the rest of the turn.
        var field = new LabeledStringField();
        var binder = new Binder<>(TwoFieldBean.class);
        binder.forField(field).bind("format");
        binder.withValidator((bean, ctx) -> {
            throw new RuntimeException("bean-validator-boom");
        });
        binder.setBean(new TwoFieldBean());

        var result = FormFieldValidation.beanErrors(binder);

        Assertions.assertTrue(result.isEmpty(),
                "beanErrors must swallow a throwing bean-level validator and "
                        + "return an empty, non-null list; got: " + result);
    }

    @Test
    void fillForm_boundHasValidatorFieldNotDoubleValidated() {
        // ValidatedField implements HasValidator. The binder wraps the
        // field's default validator into the binding chain by default, so a
        // failing validator would otherwise be counted both via
        // Binding.validate(false) and via the direct HasValidator branch in
        // FormFieldValidation. The early return after the binding path
        // keeps the rejection from being recorded twice.
        var field = new ValidatedField();
        field.rejectAllWith("X");
        var binder = new Binder<>(TestBean.class);
        binder.forField(field).bind("name");
        var controller = controllerForBound(binder, field);

        var result = fillFormResult(controller, payload(field, "\"anything\""));

        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result),
                "Bound HasValidator field must record exactly one rejection, "
                        + "not two; got: " + result);
    }

    @Test
    void fillForm_conversionFailureDoesNotRunValidators() {
        // A converter rejection short-circuits applyValue before setValue
        // runs — the validator must not run either (running it on the
        // pre-fill value would produce a misleading reason that doesn't
        // describe the LLM's failed input).
        var field = new IntField();
        var binder = new Binder<>(TestBean.class);
        binder.forField(field)
                .withValidator(v -> false, "validator should not have run")
                .bind(b -> 0, (b, v) -> {
                });
        var controller = controllerForBound(binder, field);

        var result = fillFormResult(controller, payload(field, "\"not-int\""));

        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertNotEquals("validator should not have run",
                rejectionReason(result, idOf(field)),
                "Conversion failure must report the converter's reason, "
                        + "not the validator's; got: " + result);
    }

    @Test
    void fillForm_setValueThrowSurfacesRejectionWithoutLeakingMessage() {
        // A user-supplied HasValue can throw any RuntimeException from
        // setValue with arbitrary message text. The response must report
        // the rejection but the reason must NOT echo the third-party
        // exception text — that's where leaks would land.
        var throwing = new ThrowingSetValueField();
        var controller = controllerFor(throwing);

        var raw = fillFormPayload(controller,
                payload(throwing, "\"anything\""));
        var result = parseResult(raw);

        Assertions.assertEquals(List.of(idOf(throwing)), rejectedIds(result));
        var reason = rejectionReason(result, idOf(throwing));
        Assertions.assertNotNull(reason);
        Assertions.assertFalse(raw.contains("internal-detail-from-setvalue"),
                "Raw exception message must not leak anywhere in the "
                        + "response; got: " + raw);
    }

    @Test
    void fillForm_schemaIsStaticAndOpenKeyed() {
        // The schema does NOT enumerate per-field properties. It's open-
        // keyed so the tool definition stays byte-identical across the
        // session — LLM providers that cache prompt prefixes (system
        // prompt + tool defs) hit the cache on every subsequent prompt.
        // Per-field shape comes from get_form_state on each turn. The
        // field map lives under a single "values" property so future
        // top-level params (e.g. dryRun) can be added without breaking
        // the field-map shape.
        var name = new TestField();
        var controller = controllerFor(name);
        var tool = findTool(controller.getTools(), "fill_form");

        var before = tool.getParametersSchema();
        name.setValue("Acme");
        var after = tool.getParametersSchema();

        Assertions.assertEquals(before, after,
                "Schema must be byte-identical across calls so providers "
                        + "can cache the tool definition. Before: " + before
                        + " / after: " + after);
        Assertions.assertFalse(before.contains(idOf(name)),
                "Schema must not enumerate field ids — the LLM discovers "
                        + "them via get_form_state. Got: " + before);
        Assertions.assertFalse(before.contains("Acme"),
                "Schema must not embed current field values, which would "
                        + "force cache misses every turn. Got: " + before);
        Assertions.assertTrue(before.contains("\"values\""),
                "Schema must declare a top-level 'values' wrapper so "
                        + "future top-level params can be added without "
                        + "breaking the field-map shape. Got: " + before);
        // additionalProperties on the values object tells the LLM that any
        // keys it sends inside values are accepted; the orchestrator routes
        // them per id at execute() time.
        Assertions.assertTrue(before.contains("\"additionalProperties\""),
                "Schema must declare additionalProperties on the values "
                        + "wrapper so the LLM knows arbitrary field ids "
                        + "are accepted. Got: " + before);
    }

    @Test
    void fillForm_returnsErrorForNullArguments() {
        var controller = controllerFor(new TestField());
        var result = findTool(controller.getTools(), "fill_form").execute(null);

        Assertions.assertTrue(result.startsWith("Error"),
                "Null arguments must produce an error result, got: " + result);
    }

    @Test
    void fillForm_returnsErrorWhenValuesKeyMissing() {
        // The static schema wraps field-id → value pairs under a "values"
        // key. If the LLM emits a top-level object without that wrapper,
        // execute() must surface a clear error so the LLM can correct on
        // the next turn rather than silently no-oping.
        var controller = controllerFor(new TestField());
        var args = JacksonUtils.createObjectNode();
        args.put("not-values", "x");
        var result = findTool(controller.getTools(), "fill_form").execute(args);

        Assertions.assertTrue(result.startsWith("Error"),
                "Missing 'values' key must produce an error result, got: "
                        + result);
        Assertions.assertTrue(result.contains("values"),
                "Error must name the 'values' key so the LLM can correct, "
                        + "got: " + result);
    }

    @Test
    void fillForm_returnsErrorWhenValuesIsNotObject() {
        // Pins the second branch of the values-shape guard: 'values' is
        // present but not a JSON object (e.g. an array or scalar).
        var controller = controllerFor(new TestField());
        var args = JacksonUtils.createObjectNode();
        args.put("values", "not-an-object");
        var result = findTool(controller.getTools(), "fill_form").execute(args);

        Assertions.assertTrue(result.startsWith("Error"),
                "'values' that isn't an object must produce an error result, "
                        + "got: " + result);
    }

    @Test
    void fillForm_returnsErrorForNonObjectArguments() {
        var controller = controllerFor(new TestField());
        JsonNode notAnObject;
        try {
            notAnObject = JacksonUtils.getMapper()
                    .readTree("\"not an object\"");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        var result = findTool(controller.getTools(), "fill_form")
                .execute(notAnObject);

        Assertions.assertTrue(result.startsWith("Error"),
                "Non-object arguments must produce an error result, got: "
                        + result);
    }

    @Test
    void fillForm_callbackThrowingToolException_surfacesMessageVerbatim() {
        // ToolException is the curated, LLM-facing failure channel — its
        // message is allowed to leak into the response (callers must scrub
        // it themselves before throwing). Pins the ToolException catch in
        // FormAiTools.fillForm.execute().
        var tool = FormAiTools.fillForm(throwingCallbacks(
                new ToolException("field 'foo' is no longer addressable")));

        var result = tool.execute(wrappedValues());

        Assertions.assertEquals("Error: field 'foo' is no longer addressable",
                result);
    }

    @Test
    void fillForm_callbackThrowingRuntimeException_returnsGenericError() {
        // Anything that isn't a ToolException is an uncontrolled failure —
        // the catch must return a generic message so internal exception
        // text (potentially carrying PII or stack-trace detail) does not
        // leak to the LLM.
        var tool = FormAiTools.fillForm(throwingCallbacks(
                new RuntimeException("internal-detail-that-must-not-leak")));

        var result = tool.execute(wrappedValues());

        Assertions.assertEquals("Error: fill failed.", result);
        Assertions.assertFalse(
                result.contains("internal-detail-that-must-not-leak"),
                "Generic catch must not echo the raw exception message; "
                        + "got: " + result);
    }

    @Test
    void fillForm_singleSelect_stringValueWithCustomLabeler_writesOriginalItem() {
        // V=String with a custom ValueOptions.itemLabelGenerator: the LLM
        // is shown short codes; the field must receive the original full
        // string, not the code the LLM sent back.
        var field = new SingleSelectField<String>();
        var controller = newController(field);
        controller.fieldValueOptions(ValueOptions.forField(field)
                .options(List.of("Premium", "Basic"))
                .itemLabelGenerator(s -> s.substring(0, 1)));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "\"P\""));

        Assertions.assertEquals("Premium", field.getValue(),
                "Field must receive the original item, not the labeled "
                        + "short code");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_singleSelect_writesResolvedValueViaValueOptions() {
        // The field must receive the original domain item that the labeler
        // renders to the LLM-supplied label, not the raw label string.
        var apollo = new Project("P-1", "Apollo");
        var field = new SingleSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(
                ValueOptions.forField(field).options(List.of(apollo)));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertEquals(apollo, field.getValue(),
                "Field must receive the registered domain object");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_singleSelect_withoutValueOptionsIsRejectedWithHint() {
        // SINGLE_SELECT without a fieldValueOptions registration and no
        // eager setItems(...) has no option source at all. The fill must
        // fail loudly with a reason that points at the missing registration
        // so the developer can fix it.
        var field = new SingleSelectField<Project>();
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertNull(field.getValue());
        Assertions.assertFalse(success(result));
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertTrue(
                rejectionReason(result, idOf(field))
                        .contains("fieldValueOptions"),
                "Reason must point at the missing fieldValueOptions "
                        + "registration; got: "
                        + rejectionReason(result, idOf(field)));
    }

    @Test
    void fillForm_singleSelect_eagerItemsResolveLabelWithoutValueOptions() {
        // A `ComboBox<String>`/`Select<String>` with eager
        // `setItems(...)` has a non-empty ListDataProvider and the schema
        // already surfaces its items as `enum`. The converter must resolve
        // an LLM-supplied label against those items via
        // FormValueConverter.renderItem so the field is writable without
        // also requiring FormAiController.fieldValueOptions(...).
        var field = new SingleSelectField<String>();
        field.setItems("EUR", "USD", "GBP");
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"EUR\""));

        Assertions.assertEquals("EUR", field.getValue(),
                "Eager-items SINGLE_SELECT must accept a label that "
                        + "matches one of its items");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_singleSelect_eagerItemsRejectLabelNotInItems() {
        // Symmetric to the above: when eager items exist, a label that is
        // not in the rendered set must be rejected with a reason that
        // names the offending label so the LLM can self-correct.
        var field = new SingleSelectField<String>();
        field.setItems("EUR", "USD", "GBP");
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"YEN\""));

        Assertions.assertNull(field.getValue(),
                "Unknown label must not write a value");
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertTrue(
                rejectionReason(result, idOf(field)).contains("YEN"),
                "Reason must name the unmatched label; got: "
                        + rejectionReason(result, idOf(field)));
    }

    @Test
    void fillForm_singleSelect_eagerItemsResolveLabelViaItemLabelGenerator() {
        // The symmetry between schema (emits `enum`) and converter
        // (matches by label) rides on FormValueConverter.renderItem.
        // String items collapse to Object#toString, so an item type with
        // a custom ItemLabelGenerator is what actually exercises the
        // generator path on both halves of the protocol.
        var field = new SingleSelectField<Project>();
        var apollo = new Project("APL", "Apollo");
        var vega = new Project("VGA", "Vega");
        field.setItems(apollo, vega);
        field.setItemLabelGenerator(Project::name);
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertEquals(apollo, field.getValue(),
                "Eager-items SINGLE_SELECT must match via the custom "
                        + "ItemLabelGenerator, not via toString()");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_singleSelect_unknownLabelIsRejected() {
        // A label that matches no registered item must reject rather than
        // silently clear the field; the reason names the offending label so
        // the LLM can self-correct.
        var apollo = new Project("P-1", "Apollo");
        var field = new SingleSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(
                ValueOptions.forField(field).options(List.of(apollo)));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "\"Unknown\""));

        Assertions.assertNull(field.getValue(),
                "Unknown label must not silently clear the field");
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertTrue(
                rejectionReason(result, idOf(field)).contains("Unknown"),
                "Reason must name the unmatched label; got: "
                        + rejectionReason(result, idOf(field)));
    }

    @Test
    void fillForm_multiSelect_writesResolvedSetViaValueOptions() {
        // The converter resolves each LLM-supplied label against the
        // registered items and aggregates the matches into the field's
        // Set value type.
        var apollo = new Project("APL", "Apollo");
        var vega = new Project("VGA", "Vega");
        var field = new MultiSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(
                ValueOptions.forField(field).options(List.of(apollo, vega)));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller,
                payload(field, "[\"Apollo\", \"Vega\"]"));

        Assertions.assertEquals(Set.of(apollo, vega), field.getValue());
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_multiSelect_withoutValueOptionsIsRejectedWithHint() {
        var field = new MultiSelectField<Project>();
        var controller = controllerFor(field);

        var result = fillFormResult(controller, payload(field, "[\"Apollo\"]"));

        Assertions.assertEquals(Set.of(), field.getValue());
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertTrue(rejectionReason(result, idOf(field))
                .contains("fieldValueOptions"));
    }

    @Test
    void fillForm_multiSelect_eagerItemsResolveLabelsWithoutValueOptions() {
        // Symmetric to the SINGLE_SELECT regression guard: a
        // `MultiSelectComboBox<String>`/`CheckboxGroup<String>` with eager
        // `setItems(...)` has a non-empty ListDataProvider and the schema
        // surfaces the items as the `items.enum` of the array. The
        // converter must resolve each label against those items so the
        // field is writable without also requiring fieldValueOptions(...).
        var field = new MultiSelectField<String>();
        field.setItems("AI", "Cloud", "Security");
        var controller = controllerFor(field);

        var result = fillFormResult(controller,
                payload(field, "[\"AI\", \"Cloud\"]"));

        Assertions.assertEquals(Set.of("AI", "Cloud"), field.getValue(),
                "Eager-items MULTI_SELECT must accept labels that "
                        + "match its items");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_multiSelect_eagerItemsRejectAnyLabelNotInItems() {
        // Unknown labels in the multi-select array must surface in the
        // rejection so the LLM can drop or re-pick them; the field must
        // not be partially written either.
        var field = new MultiSelectField<String>();
        field.setItems("AI", "Cloud", "Security");
        var controller = controllerFor(field);

        var result = fillFormResult(controller,
                payload(field, "[\"AI\", \"Quantum\"]"));

        Assertions.assertEquals(Set.of(), field.getValue(),
                "A label miss must abort the multi-select write, not "
                        + "leave the field with the partial set");
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertTrue(
                rejectionReason(result, idOf(field)).contains("Quantum"),
                "Reason must name the unmatched label; got: "
                        + rejectionReason(result, idOf(field)));
    }

    @Test
    void fillForm_multiSelect_eagerItemsResolveLabelsViaItemLabelGenerator() {
        // Same lock as the SINGLE_SELECT variant: a typed item with a
        // custom ItemLabelGenerator exercises renderItem on both the
        // schema-emit side and the converter-resolve side, so the test
        // catches drift if either side stops honoring the generator.
        var field = new MultiSelectField<Project>();
        var apollo = new Project("APL", "Apollo");
        var vega = new Project("VGA", "Vega");
        field.setItems(apollo, vega);
        field.setItemLabelGenerator(Project::name);
        var controller = controllerFor(field);

        var result = fillFormResult(controller,
                payload(field, "[\"Apollo\", \"Vega\"]"));

        Assertions.assertEquals(Set.of(apollo, vega), field.getValue(),
                "Eager-items MULTI_SELECT must match via the custom "
                        + "ItemLabelGenerator, not via toString()");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_multiSelect_emptyArrayClearsField() {
        // Empty array is the LLM clearing the multi-select; the converter
        // short-circuits to the field's empty value without consulting the
        // items list.
        var field = new MultiSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var existing = new Project("X", "X");
        field.setValue(Set.of(existing));
        var controller = newController(field);
        controller.fieldValueOptions(ValueOptions.forField(field)
                .options((filter, limit) -> List.of(existing)));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "[]"));

        Assertions.assertEquals(Set.of(), field.getValue());
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_multiSelect_nonArrayPayloadIsRejected() {
        // The LLM sends a bare string for a multi-select field. The
        // converter enforces the array shape so a stray scalar payload
        // doesn't reach setValue.
        var apollo = new Project("APL", "Apollo");
        var field = new MultiSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var existing = new Project("X", "X");
        field.setValue(Set.of(existing));
        var controller = newController(field);
        controller.fieldValueOptions(ValueOptions.forField(field)
                .options((filter, limit) -> List.of(apollo)));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertEquals(Set.of(existing), field.getValue(),
                "Rejected fill must not mutate the prior selection");
        Assertions.assertEquals(List.of(idOf(field)), rejectedIds(result));
        Assertions.assertTrue(
                rejectionReason(result, idOf(field)).contains("array"),
                "Reason must name the missing array shape; got: "
                        + rejectionReason(result, idOf(field)));
    }

    @Test
    void fillForm_multiSelect_reregistrationOverwritesPriorOptions() {
        // fieldValueOptions called twice on the same MultiSelect field — the
        // second call wins, including switching from fixed to queryable.
        var first = new Project("v1", "First");
        var second = new Project("v2", "Second");
        var field = new MultiSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(
                ValueOptions.forField(field).options(List.of(first)));
        controller.fieldValueOptions(ValueOptions.forField(field)
                .options((filter, limit) -> List.of(second)));
        controller.onRequest(requestEvent());
        executeQueryFieldOptions(controller, field, "", 10);

        var result = fillFormResult(controller, payload(field, "[\"Second\"]"));

        Assertions.assertTrue(success(result));
        Assertions.assertEquals(Set.of(second), field.getValue(),
                "Re-registration must resolve against the second "
                        + "registration's items, not the first");
    }

    @Test
    void fillForm_singleSelect_duplicateLabelsResolveToFirstItem() {
        // When two items render to the same label, the converter resolves
        // to the first item in registration order — pins the contract the
        // duplicate-label warning advertises.
        var first = new Project("P-1", "Apollo");
        var dup = new Project("P-2", "Apollo");
        var field = new SingleSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(
                ValueOptions.forField(field).options(List.of(first, dup)));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertSame(first, field.getValue(),
                "First item per label must win on resolution");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_singleSelect_labelerChangeBetweenTurnsIsReflected() {
        // The controller captures the field's labeler at each onRequest, so
        // a swap between turns is reflected in both the labels the LLM is
        // offered and the inverse lookup at fill time.
        var apollo = new Project("APL", "Apollo");
        var field = new SingleSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(
                ValueOptions.forField(field).options(List.of(apollo)));
        controller.onRequest(requestEvent());
        fillFormResult(controller, payload(field, "\"Apollo\""));
        Assertions.assertEquals(apollo, field.getValue(),
                "Turn 1 must resolve via Project::name");

        field.setValue(null);
        field.setItemLabelGenerator(Project::code);
        controller.onRequest(requestEvent());
        var result = fillFormResult(controller, payload(field, "\"APL\""));

        Assertions.assertEquals(apollo, field.getValue(),
                "Turn 2 must resolve via the newly-installed Project::code");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_singleSelect_queryModeFillBeforeQueryIsRejected() {
        // A query-mode field that has not been queried yet has an empty
        // cache. The fill must reject with a reason that names
        // query_field_options so the LLM knows the missing step.
        var apollo = new Project("APL", "Apollo");
        var field = new SingleSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(ValueOptions.forField(field)
                .options((filter, limit) -> List.of(apollo)));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertNull(field.getValue());
        var reason = rejectionReason(result, idOf(field));
        Assertions.assertTrue(reason.contains("query_field_options"),
                "Empty-cache rejection must direct the LLM at "
                        + "query_field_options; got: " + reason);
    }

    @Test
    void fillForm_singleSelect_queryModeCachePersistsWithinTurn() {
        // Within one turn the cache accumulates across query batches so
        // the LLM can fill against a label seen in an earlier batch of the
        // same turn.
        var apollo = new Project("APL", "Apollo");
        var vega = new Project("VGA", "Vega");
        var catalog = List.of(apollo, vega);
        var field = new SingleSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(ValueOptions.forField(field)
                .options((filter, limit) -> catalog.stream()
                        .filter(p -> p.name().toLowerCase()
                                .contains(filter.toLowerCase()))
                        .limit(limit).toList()));
        controller.onRequest(requestEvent());
        executeQueryFieldOptions(controller, field, "Apo", 10);
        executeQueryFieldOptions(controller, field, "Veg", 10);

        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertEquals(apollo, field.getValue(),
                "Items from earlier queries in the same turn must remain "
                        + "resolvable");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_singleSelect_queryModeCacheResetsBetweenTurns() {
        // The cache is bound to the turn: a fresh onRequest clears it so a
        // second turn that skips query_field_options is rejected even if
        // the first turn populated the cache for the same label.
        var apollo = new Project("APL", "Apollo");
        var field = new SingleSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(ValueOptions.forField(field)
                .options((filter, limit) -> List.of(apollo)));
        controller.onRequest(requestEvent());
        executeQueryFieldOptions(controller, field, "", 10);
        fillFormResult(controller, payload(field, "\"Apollo\""));
        Assertions.assertEquals(apollo, field.getValue(),
                "Turn 1 must fill after the query populates the cache");

        field.setValue(null);
        controller.onRequest(requestEvent());
        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertNull(field.getValue(),
                "Turn 2 must reject because the cache reset at onRequest");
        var reason = rejectionReason(result, idOf(field));
        Assertions.assertTrue(reason.contains("query_field_options"),
                "Reason must direct the LLM at query_field_options; got: "
                        + reason);
    }

    @Test
    void fillForm_singleSelect_queryModeRepeatedOverlappingQueriesDoNotDuplicate() {
        // Repeated queries returning overlapping items must not corrupt
        // resolution. With first-per-label dedup in the cache, the LLM
        // resolves to the original item regardless of how many times the
        // application's BiFunction returned it.
        var first = new Project("APL", "Apollo");
        var second = new Project("APL-NEW", "Apollo");
        var versions = new java.util.concurrent.atomic.AtomicReference<>(first);
        var field = new SingleSelectField<Project>();
        field.setItemLabelGenerator(Project::name);
        var controller = newController(field);
        controller.fieldValueOptions(ValueOptions.forField(field)
                .options((filter, limit) -> List.of(versions.get())));
        controller.onRequest(requestEvent());
        executeQueryFieldOptions(controller, field, "", 10);
        versions.set(second);
        executeQueryFieldOptions(controller, field, "", 10);

        var result = fillFormResult(controller, payload(field, "\"Apollo\""));

        Assertions.assertSame(first, field.getValue(),
                "Overlapping queries within a turn keep the first item "
                        + "per label; the later instance must not replace it");
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_fieldValueOptionsOnPrimitiveTypeSkipsTypeDrivenParsing() {
        // Registering fieldValueOptions(...) on a non-SELECT field still makes
        // the LLM speak in labels (the schema advertises an enum/queryable
        // string). The converter must resolve via the items list and skip
        // type-driven parsing — otherwise the field would receive a raw
        // String and the typed setValue would reject it.
        var field = new IntField();
        var controller = newController(field);
        controller.fieldValueOptions(
                ValueOptions.forField(field).options(List.of(1, 10))
                        .itemLabelGenerator(v -> v == 1 ? "low" : "high"));
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "\"high\""));

        Assertions.assertEquals(10, field.getValue());
        Assertions.assertTrue(success(result));
    }

    @Test
    void fillForm_mixedKnownAndUnknownIds_producesCombinedJsonResult() {
        // Real-world scenario: the LLM sends one stale id plus one valid
        // id. The valid write lands; the stale entry is rejected with a
        // get_form_state hint. success=false because at least one entry
        // was rejected, even though the other one succeeded.
        var field = new TestField();
        var controller = controllerFor(field);

        var args = JacksonUtils.createObjectNode();
        args.put(idOf(field), "Acme");
        args.put("stale-id-from-prior-turn", "garbage");
        var result = fillFormResult(controller, args);

        Assertions.assertEquals("Acme", field.getValue());
        Assertions.assertFalse(success(result));
        Assertions.assertEquals(List.of("stale-id-from-prior-turn"),
                rejectedIds(result));
        Assertions
                .assertTrue(rejectionReason(result, "stale-id-from-prior-turn")
                        .contains("get_form_state"));
    }

    @Test
    void fillForm_toolIsExposedByCreateAll() {
        // The fill_form tool must be discoverable by name in the
        // controller's tool list — the rest of these tests rely on
        // findTool(...) finding it, but pin the contract directly here so
        // a regression that drops fillForm from createAll is reported as a
        // clear failure rather than a NoSuchElementException downstream.
        var controller = controllerFor(new TestField());

        Assertions.assertTrue(
                controller.getTools().stream()
                        .anyMatch(t -> "fill_form".equals(t.getName())),
                "fill_form must be exposed via FormAiController.getTools()");
    }

    @Test
    void fillForm_detachedFormSurfacesAsGenericError() {
        // executeFill demands an attached UI (its writes must land on the
        // UI thread). When the form isn't attached the controller throws
        // IllegalStateException; the fill_form tool's outer execute()
        // catch maps it to the generic "Error: fill failed." so the LLM
        // sees a curated error rather than the orchestrator's internal
        // state diagnostic. Pin the fail-fast contract here.
        var field = new TestField();
        var detachedForm = new Div(field);
        // No ui.add(detachedForm) — form is intentionally detached.
        var controller = new FormAiController(detachedForm);
        controller.onRequest(requestEvent());

        var raw = fillFormPayload(controller, payload(field, "\"Acme\""));

        Assertions.assertEquals("Error: fill failed.", raw,
                "Detached form must surface as the generic fill_form "
                        + "error; got: " + raw);
        Assertions.assertEquals("", field.getValue(),
                "Detached form must not be written to");
    }

    @Test
    @Timeout(20)
    void fillForm_calledOnTheThreadHoldingTheSessionLockFillsInline() {
        // A provider that answers synchronously calls the tool on the very
        // thread it was handed — the one still inside prompt(), holding the
        // session lock. Real ui.access() only queues the fill until that lock
        // is ultimately released, which cannot happen before the tool call
        // returns, so waiting for the queued command would wait for this call
        // itself. The tool has to notice it already holds the lock and fill
        // inline.
        var field = new TestField();
        var controller = controllerFor(field);
        var queued = queueAccessCommands();

        var result = fillFormResult(controller,
                payload(field, "\"Ana Torres\""));

        Assertions.assertTrue(success(result),
                "Fill on the lock-holding thread must succeed, got: " + result);
        Assertions.assertEquals("Ana Torres", field.getValue(),
                "Fill on the lock-holding thread must write the field");
        Assertions.assertTrue(queued.isEmpty(),
                "The fill must run inline rather than be queued for a lock "
                        + "release that cannot come before the tool returns");
    }

    @Test
    @Timeout(30)
    void fillForm_calledOffTheLockHoldingThreadWaitsForTheQueuedFill()
            throws Exception {
        // The streaming path: the provider calls the tool from its own
        // thread while the UI thread holds the lock. The fill must go through
        // ui.access() and the tool must not answer before the command runs,
        // so the LLM sees the post-write state.
        var field = new TestField();
        var controller = controllerFor(field);
        var queued = queueAccessCommands();

        var toolResult = CompletableFuture
                .supplyAsync(() -> fillFormPayload(controller,
                        payload(field, "\"Ana Torres\"")));

        var command = awaitQueuedCommand(queued);
        Assertions.assertEquals("", field.getValue(),
                "The fill must wait for the lock holder rather than write "
                        + "from the calling thread");
        // What VaadinSession.unlock() does for the queue on ultimate release,
        // on the thread that holds the lock — here, the test thread.
        command.execute();

        var result = parseResult(toolResult.get(20, TimeUnit.SECONDS));
        Assertions.assertTrue(success(result),
                "Queued fill must succeed, got: " + result);
        Assertions.assertEquals("Ana Torres", field.getValue(),
                "Queued fill must write the field");
    }

    @Test
    @Timeout(30)
    void fillForm_queuedFillThatThrowsAnswersWithGenericErrorAndLogsCause()
            throws Exception {
        // The tool call waits for the queued fill, so a fill that throws
        // must still answer it. The cause goes to the log, not to the LLM.
        var logger = TestLoggerFactory.getTestLogger(FormAiController.class);
        logger.clearAll();
        var field = new FailingField();
        var controller = controllerFor(field);
        var queued = queueAccessCommands();
        var arguments = payload(field, "\"Ana Torres\"");
        field.failing = true;

        var toolResult = CompletableFuture
                .supplyAsync(() -> fillFormPayload(controller, arguments));
        awaitQueuedCommand(queued).execute();

        Assertions.assertEquals("Error: fill failed.",
                toolResult.get(5, TimeUnit.SECONDS));
        // Logged on the calling thread
        var events = logger.getAllLoggingEvents();
        Assertions.assertTrue(
                events.stream().anyMatch(e -> e.getLevel() == Level.WARN
                        && e.getThrowable().orElse(null) == field.failure),
                "The cause must be logged; got: " + events);
    }

    @Test
    @Timeout(30)
    void fillForm_interruptedWhileWaitingForTheQueuedFillKeepsTheInterrupt()
            throws Exception {
        // The calling thread gets its interrupt status back, so that its
        // own code still sees the interrupt.
        var field = new TestField();
        var controller = controllerFor(field);
        queueAccessCommands();
        var arguments = payload(field, "\"Ana Torres\"");
        var result = new AtomicReference<String>();
        var keptInterrupt = new AtomicBoolean();

        var caller = new Thread(() -> {
            Thread.currentThread().interrupt();
            result.set(fillFormPayload(controller, arguments));
            keptInterrupt.set(Thread.currentThread().isInterrupted());
        });
        caller.start();
        caller.join(TimeUnit.SECONDS.toMillis(10));

        Assertions.assertNotNull(result.get(), "The tool call must answer");
        Assertions.assertEquals("", field.getValue(),
                "An interrupted fill must not write the field");
        Assertions.assertTrue(keptInterrupt.get(),
                "The caller must keep its interrupt status");
    }

    @Test
    void fillForm_responseKeepsFieldWhoseStateFailsToBuild() {
        var field = new TestField();
        var bad = new ThrowingField();
        var controller = newController(field, bad);
        // The pre-turn snapshot would read the failing value
        controller.setFieldMarkerEnabled(false);
        controller.onRequest(requestEvent());

        var result = fillFormResult(controller, payload(field, "\"Acme\""));

        var entry = fieldEntry(result, idOf(bad));
        Assertions.assertNotNull(entry,
                "The field must still be listed, got: " + result);
        Assertions.assertFalse(entry.path("error").isMissingNode(),
                "The entry must carry an error marker, got: " + entry);
    }

    @Test
    @Timeout(30)
    void fillForm_onALockHoldingThreadBindsTheThreadLocalsForTheWrite()
            throws Exception {
        // Holding the session lock does not imply the Vaadin thread locals
        // are bound: a provider can take the lock on its own thread — with
        // session.lock() or an outer accessSynchronously — and call the tool
        // from there. Writing the fields straight from that thread would run
        // every value-change listener the fill triggers with
        // UI.getCurrent() == null, which is what the ui.access() hop existed
        // to prevent in the first place. accessSynchronously keeps that
        // guarantee for the inline path.
        var field = new CurrentInstanceCapturingField();
        var controller = controllerFor(field);
        var session = ui.getSession();

        // Hand the lock over the way a request that has finished would, so
        // the provider's thread can take it.
        session.unlock();
        try {
            var raw = CompletableFuture.supplyAsync(() -> {
                session.lock();
                try {
                    return fillFormPayload(controller,
                            payload(field, "\"Ana Torres\""));
                } finally {
                    session.unlock();
                }
            }).get(20, TimeUnit.SECONDS);

            Assertions.assertTrue(success(parseResult(raw)),
                    "Fill from a lock-holding provider thread must succeed, "
                            + "got: " + raw);
            Assertions.assertSame(ui.getUI(), field.uiDuringWrite,
                    "The write must see the UI bound as the current one");
            Assertions.assertSame(session, field.sessionDuringWrite,
                    "The write must see the session bound as the current one");
        } finally {
            session.lock();
        }
    }

    @Test
    void fillForm_unexpectedConverterThrowKeepsStructuredResponse() {
        // FormValueConverter.convert delegates to field.getEmptyValue() for
        // JSON null. A field whose getEmptyValue() throws produces an
        // exception that is NOT a RejectedValueException; the controller's
        // applyValue only catches RejectedValueException, so the throw
        // propagates all the way out of doFill. The response must still be
        // a structured JSON document so the LLM can attribute the failure
        // to the offending field and retry the rest — collapsing the entire
        // turn into a generic "Error: fill failed." erases every other
        // field's write and rejection record.
        var bad = new EmptyValueThrowingField();
        var ok = new TestField();
        var controller = controllerFor(bad, ok);

        var args = JacksonUtils.createObjectNode();
        args.putNull(idOf(bad));
        args.put(idOf(ok), "landed");
        var raw = fillFormPayload(controller, args);

        Assertions.assertFalse(raw.startsWith("Error"),
                "Unexpected converter throw must not collapse the entire "
                        + "turn into a raw error string, got: " + raw);
        var result = parseResult(raw);
        Assertions.assertTrue(rejectedIds(result).contains(idOf(bad)),
                "Bad field must surface in rejected, got: " + result);
        Assertions.assertNotNull(fieldEntry(result, idOf(ok)),
                "Other fields must still appear in the fields block, got: "
                        + result);
    }

    @Test
    void fillForm_setValueThrowingLeavesOtherFieldsIntact() {
        // ThrowingField's setValue throws RuntimeException. The controller
        // catches the throw, logs at DEBUG, and continues with the next
        // field. Pins the catch(RuntimeException) branch in applyValue —
        // without it, one broken field would abort the entire fill.
        var throwing = new ThrowingSetValueField();
        var ok = new TestField();
        var controller = controllerFor(throwing, ok);

        var args = JacksonUtils.createObjectNode();
        args.put(idOf(throwing), "doesn't matter");
        args.put(idOf(ok), "landed");
        fillFormPayload(controller, args);

        Assertions.assertEquals("landed", ok.getValue(),
                "A throw on one field's setValue must not prevent the "
                        + "next field's write");
    }

    /** Domain-typed item used by the select-field tests. */
    private record Project(String code, String name) {
    }

    /** Minimal bean used by the binder-validator tests. */
    private static class TestBean {
        private String name;

        @SuppressWarnings("unused")
        public String getName() {
            return name;
        }

        @SuppressWarnings("unused")
        public void setName(String name) {
            this.name = name;
        }
    }

    /**
     * Bean driving the binder-level cross-field-validator tests. {@code format}
     * and {@code length} feed the cross-field rule; {@code notes} is an
     * unrelated property for binding a field the cross-field tests leave
     * untouched. Public visibility is required because
     * {@code Binder.setBean(...)} reflects through the property getters via
     * {@code BeanPropertySet}.
     */
    public static class TwoFieldBean {
        private String format;
        private Integer length;
        private String notes;

        @SuppressWarnings("unused")
        public String getFormat() {
            return format;
        }

        @SuppressWarnings("unused")
        public void setFormat(String format) {
            this.format = format;
        }

        @SuppressWarnings("unused")
        public Integer getLength() {
            return length;
        }

        @SuppressWarnings("unused")
        public void setLength(Integer length) {
            this.length = length;
        }

        @SuppressWarnings("unused")
        public String getNotes() {
            return notes;
        }

        @SuppressWarnings("unused")
        public void setNotes(String notes) {
            this.notes = notes;
        }
    }

    /**
     * Bean with a non-String property — drives the converter-failure rejection
     * test where the binder's chain (not the controller's own converter) is the
     * source of the error.
     */
    private static class IntegerBean {
        private Integer count;

        @SuppressWarnings("unused")
        public Integer getCount() {
            return count;
        }

        @SuppressWarnings("unused")
        public void setCount(Integer count) {
            this.count = count;
        }
    }

    /**
     * Field whose {@link #setValue} always throws — used to pin the
     * controller's catch(RuntimeException) branch around setValue.
     */
    @com.vaadin.flow.component.Tag("throwing-setvalue-field")
    private static class ThrowingSetValueField extends
            com.vaadin.flow.component.AbstractField<ThrowingSetValueField, String> {
        ThrowingSetValueField() {
            super("");
        }

        @Override
        public void setValue(String value) {
            throw new RuntimeException("internal-detail-from-setvalue");
        }

        @Override
        protected void setPresentationValue(String value) {
            // not exercised
        }
    }

    /**
     * Field whose state reads fail once told to, standing in for a field that
     * breaks while a fill runs.
     */
    @Tag("failing-field")
    private static class FailingField
            extends AbstractField<FailingField, String> {
        final IllegalStateException failure = new IllegalStateException(
                "field state lost");
        boolean failing;

        FailingField() {
            super("");
        }

        @Override
        public boolean isReadOnly() {
            if (failing) {
                throw failure;
            }
            return super.isReadOnly();
        }

        @Override
        protected void setPresentationValue(String value) {
            // not exercised
        }
    }

    /**
     * Field whose {@link #getEmptyValue} throws — exercises the path where
     * {@code FormValueConverter.convert} raises a non-{@code
     * RejectedValueException} for a JSON {@code null} payload.
     */
    @com.vaadin.flow.component.Tag("empty-value-throwing-field")
    private static class EmptyValueThrowingField extends
            com.vaadin.flow.component.AbstractField<EmptyValueThrowingField, String> {
        EmptyValueThrowingField() {
            super("");
        }

        @Override
        public String getEmptyValue() {
            throw new RuntimeException("internal-detail-from-getemptyvalue");
        }

        @Override
        protected void setPresentationValue(String value) {
            // not exercised
        }
    }

    /**
     * Field that records the Vaadin thread locals in force while its value is
     * written, so a test can tell whether the fill ran with them bound.
     */
    @com.vaadin.flow.component.Tag("current-instance-capturing-field")
    private static class CurrentInstanceCapturingField extends
            com.vaadin.flow.component.AbstractField<CurrentInstanceCapturingField, String> {

        private transient UI uiDuringWrite;
        private transient VaadinSession sessionDuringWrite;

        CurrentInstanceCapturingField() {
            super("");
        }

        @Override
        public void setValue(String value) {
            uiDuringWrite = UI.getCurrent();
            sessionDuringWrite = VaadinSession.getCurrent();
            super.setValue(value);
        }

        @Override
        protected void setPresentationValue(String value) {
            // not exercised
        }
    }

    // --- helpers ---

    private FormAiController controllerFor(Component... fields) {
        var controller = newController(fields);
        // Drive onRequest() so each discovered field has its UUID id
        // stamped — payload helpers use idOf() to look the id up.
        controller.onRequest(requestEvent());
        return controller;
    }

    /**
     * Builds a controller around a form attached to {@code MockUIExtension}'s
     * UI but stops short of {@code onRequest()} so callers can register
     * {@code fieldValueOptions} before the first turn. Attaching the form is
     * required: {@code executeFill} throws {@link IllegalStateException} on a
     * detached form, matching the production contract.
     */
    /** Reusable group of fields built the recommended way. */
    private static class FieldGroup extends Composite<Div> {
        FieldGroup(Component... children) {
            getContent().add(children);
        }
    }

    private FormAiController newController(Component... fields) {
        var form = new Div(fields);
        ui.add(form);
        return new FormAiController(form);
    }

    private FormAiController controllerForBound(Binder<?> binder,
            Component... fields) {
        var form = new Div(fields);
        ui.add(form);
        var controller = new FormAiController(form, binder);
        controller.onRequest(requestEvent());
        return controller;
    }

    private static JsonNode payload(HasValue<?, ?> field, String jsonValue) {
        return JacksonUtils
                .readTree("{\"" + idOf(field) + "\":" + jsonValue + "}");
    }

    /**
     * Executes the {@code fill_form} tool with a field-id → value map and
     * returns the raw response string. Wraps the map in the {@code values} key
     * the tool's parameter schema requires so individual tests can stay focused
     * on the field map.
     */
    private static String fillFormPayload(FormAiController controller,
            JsonNode fieldMap) {
        var wrapped = JacksonUtils.createObjectNode();
        wrapped.set("values", fieldMap);
        return findTool(controller.getTools(), "fill_form").execute(wrapped);
    }

    /**
     * Same as {@link #fillFormPayload(FormAiController, JsonNode)} but parses
     * the response as JSON. Use for happy-path tests asserting on the
     * {@code success}/{@code written}/{@code rejected} structure.
     */
    private static JsonNode fillFormResult(FormAiController controller,
            JsonNode fieldMap) {
        return parseResult(fillFormPayload(controller, fieldMap));
    }

    private static JsonNode parseResult(String response) {
        try {
            return JacksonUtils.getMapper().readTree(response);
        } catch (Exception ex) {
            throw new AssertionError("Response is not valid JSON: " + response,
                    ex);
        }
    }

    private static boolean success(JsonNode result) {
        // The new response shape doesn't carry a `success` key — the LLM
        // (and these tests) derive success from the `rejected` block being
        // empty.
        return !result.path("rejected").iterator().hasNext();
    }

    private static List<String> rejectedIds(JsonNode result) {
        var ids = new ArrayList<String>();
        result.path("rejected")
                .forEach(node -> ids.add(node.path("id").asString()));
        return ids;
    }

    /**
     * Returns the rejection reason recorded for the given id, or {@code null}
     * if the id is not in {@code rejected}.
     */
    private static String rejectionReason(JsonNode result, String id) {
        for (var entry : result.path("rejected")) {
            if (id.equals(entry.path("id").asString())) {
                return entry.path("reason").asString();
            }
        }
        return null;
    }

    /**
     * Returns the JSON text of the {@code value} field on the rejected entry
     * for the given id (the LLM input that was rejected), or {@code null} if
     * the id is not in {@code rejected}.
     */
    private static String rejectionValue(JsonNode result, String id) {
        for (var entry : result.path("rejected")) {
            if (id.equals(entry.path("id").asString())) {
                return entry.path("value").toString();
            }
        }
        return null;
    }

    /**
     * Returns the entry for the given id in the {@code fields} block, or
     * {@code null} if the id is not present.
     */
    private static JsonNode fieldEntry(JsonNode result, String id) {
        for (var entry : result.path("fields")) {
            if (id.equals(entry.path("id").asString())) {
                return entry;
            }
        }
        return null;
    }

    /**
     * @return whether the field's marker is in the "AI is working" state, which
     *         carries the turn lock; {@code false} when the field has no marker
     */
    private static boolean isWorking(Component field) {
        return field.getElement().getChildren().filter(
                child -> "vaadin-ai-field-marker".equals(child.getTag()))
                .anyMatch(marker -> marker.getProperty("working", false));
    }

    /**
     * Returns a {@link FormAiTools.Callbacks} whose {@code executeFill} throws
     * the given exception — lets a test pin the outer execute() catches in
     * {@link FormAiTools#fillForm(FormAiTools.Callbacks)} without going through
     * the controller layer.
     */
    private static FormAiTools.Callbacks throwingCallbacks(
            RuntimeException toThrow) {
        return new FormAiTools.Callbacks() {
            @Override
            public List<FormAiTools.FormFieldDescriptor> visibleFields() {
                return List.of();
            }

            @Override
            public List<String> queryFieldOptions(String fieldId, String filter,
                    int limit) {
                throw new AssertionError(
                        "queryFieldOptions must not be called from "
                                + "fill_form execute()");
            }

            @Override
            public String sourceInstructions() {
                return "";
            }

            @Override
            public boolean isSourceTrackingEnabled() {
                return false;
            }

            @Override
            public String executeFill(JsonNode arguments) {
                throw toThrow;
            }
        };
    }

    /**
     * Replaces the mock session's {@code access()} — which runs the command
     * inline — with the contract a real
     * {@link com.vaadin.flow.server.VaadinSession} has: the command is queued
     * and runs only when the session lock is ultimately released, never on the
     * thread that already holds it. The mock session is locked by the test
     * thread for the whole test, so that thread stands in for a UI thread
     * inside {@code prompt()}.
     *
     * @return the queue the fills land in, for the test to assert on and to
     *         drain where a real purge would
     */
    private Queue<Command> queueAccessCommands() {
        var queued = new ConcurrentLinkedQueue<Command>();
        Mockito.doAnswer(invocation -> {
            queued.add(invocation.getArgument(0));
            // Never completed: the caller learns the command ran from the
            // command itself, exactly as with a real deferred access.
            return new CompletableFuture<Void>();
        }).when(ui.getSession()).access(Mockito.any());
        return queued;
    }

    /**
     * Waits for a fill to be queued with {@code ui.access()} by a background
     * thread and returns it.
     */
    private static Command awaitQueuedCommand(Queue<Command> queued)
            throws InterruptedException {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (queued.isEmpty() && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        var command = queued.poll();
        Assertions.assertNotNull(command,
                "fill_form must queue the fill with ui.access() when the "
                        + "calling thread does not hold the session lock");
        return command;
    }

    /** Minimal valid {@code fill_form} arguments — an empty values object. */
    private static JsonNode wrappedValues() {
        var args = JacksonUtils.createObjectNode();
        args.set("values", JacksonUtils.createObjectNode());
        return args;
    }
}
