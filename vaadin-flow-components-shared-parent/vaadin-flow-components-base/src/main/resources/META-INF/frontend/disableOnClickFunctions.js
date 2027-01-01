/**
 * Shows the loading indicator that is configured for a component that is disabled on click,
 * and clears it when the component is enabled again.
 */
function showLoadingIndicator(target) {
  if (!target.hasAttribute('disable-on-click-loading-indicator') || !target.disabled) {
    return;
  }
  target.loadingIndicator = target.getAttribute('disable-on-click-loading-indicator');
  const observer = new MutationObserver(() => {
    if (!target.disabled) {
      observer.disconnect();
      target.loadingIndicator = null;
    }
  });
  observer.observe(target, { attributes: true, attributeFilter: ['disabled'] });
}

window.Vaadin ||= {};
window.Vaadin.Flow ||= {};
window.Vaadin.Flow.disableOnClick = { showLoadingIndicator };

document.addEventListener('click', (event) => {
  const target = event.composedPath().find((node) => node.hasAttribute && node.hasAttribute('disableonclick'));
  if (target) {
    target.disabled = true;
    showLoadingIndicator(target);
  }
});
