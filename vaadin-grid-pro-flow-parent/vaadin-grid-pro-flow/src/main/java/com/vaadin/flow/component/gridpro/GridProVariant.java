/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.gridpro;

import com.vaadin.flow.component.shared.ThemeVariant;

/**
 * Set of theme variants applicable for {@code vaadin-grid-pro} component.
 * 
 * @since 23.1
 */
public enum GridProVariant implements ThemeVariant {
    LUMO_NO_BORDER("no-border"),
    LUMO_NO_ROW_BORDERS("no-row-borders"),
    LUMO_COLUMN_BORDERS("column-borders"),
    LUMO_ROW_STRIPES("row-stripes"),
    LUMO_COMPACT("compact"),
    LUMO_WRAP_CELL_CONTENT("wrap-cell-content"),
    LUMO_HIGHLIGHT_EDITABLE_CELLS("highlight-editable-cells"),
    LUMO_HIGHLIGHT_READ_ONLY_CELLS("highlight-read-only-cells"),
    /**
     * @deprecated Use {@link #NO_BORDER} instead.
     * @since 25.0
     */
    @Deprecated
    AURA_NO_BORDER("no-border"),
    /**
     * @deprecated Use {@link #NO_ROW_BORDERS} instead.
     * @since 25.0
     */
    @Deprecated
    AURA_NO_ROW_BORDERS("no-row-borders"),
    /**
     * @deprecated Use {@link #COLUMN_BORDERS} instead.
     * @since 25.0
     */
    @Deprecated
    AURA_COLUMN_BORDERS("column-borders"),
    /**
     * @deprecated Use {@link #ROW_STRIPES} instead.
     * @since 25.0
     */
    @Deprecated
    AURA_ROW_STRIPES("row-stripes"),
    /**
     * @deprecated Use {@link #WRAP_CELL_CONTENT} instead.
     * @since 25.0
     */
    @Deprecated
    AURA_WRAP_CELL_CONTENT("wrap-cell-content"),
    /**
     * @deprecated Use {@link #HIGHLIGHT_EDITABLE_CELLS} instead.
     * @since 25.0
     */
    @Deprecated
    AURA_HIGHLIGHT_EDITABLE_CELLS("highlight-editable-cells"),
    /**
     * @deprecated Use {@link #HIGHLIGHT_READ_ONLY_CELLS} instead.
     * @since 25.0
     */
    @Deprecated
    AURA_HIGHLIGHT_READ_ONLY_CELLS("highlight-read-only-cells"),
    NO_BORDER("no-border"),
    NO_ROW_BORDERS("no-row-borders"),
    COLUMN_BORDERS("column-borders"),
    ROW_STRIPES("row-stripes"),
    WRAP_CELL_CONTENT("wrap-cell-content"),
    HIGHLIGHT_EDITABLE_CELLS("highlight-editable-cells"),
    HIGHLIGHT_READ_ONLY_CELLS("highlight-read-only-cells");

    private final String variant;

    GridProVariant(String variant) {
        this.variant = variant;
    }

    /**
     * Gets the variant name.
     *
     * @return variant name
     */
    @Override
    public String getVariantName() {
        return variant;
    }
}
