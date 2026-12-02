import { Tooltip } from '@vaadin/tooltip/src/vaadin-tooltip.js';

/**
 * Sets the default hide delay of all tooltips.
 */
export function setDefaultHideDelay(hideDelay: number): void {
  Tooltip.setDefaultHideDelay(hideDelay);
}

/**
 * Sets the default focus delay of all tooltips.
 */
export function setDefaultFocusDelay(focusDelay: number): void {
  Tooltip.setDefaultFocusDelay(focusDelay);
}

/**
 * Sets the default hover delay of all tooltips.
 */
export function setDefaultHoverDelay(hoverDelay: number): void {
  Tooltip.setDefaultHoverDelay(hoverDelay);
}
