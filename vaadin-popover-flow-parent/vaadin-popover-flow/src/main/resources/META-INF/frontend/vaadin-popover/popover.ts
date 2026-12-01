import { Popover } from '@vaadin/popover/src/vaadin-popover.js';

/**
 * Sets the default hide delay of all popovers.
 */
export function setDefaultHideDelay(hideDelay: number): void {
  Popover.setDefaultHideDelay(hideDelay);
}

/**
 * Sets the default focus delay of all popovers.
 */
export function setDefaultFocusDelay(focusDelay: number): void {
  Popover.setDefaultFocusDelay(focusDelay);
}

/**
 * Sets the default hover delay of all popovers.
 */
export function setDefaultHoverDelay(hoverDelay: number): void {
  Popover.setDefaultHoverDelay(hoverDelay);
}
