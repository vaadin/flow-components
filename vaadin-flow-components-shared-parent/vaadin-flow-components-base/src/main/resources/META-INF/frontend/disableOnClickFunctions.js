function clearLoadingIndicatorWhenEnabled(target) {
  const observer = new MutationObserver(() => {
    if (!target.disabled) {
      observer.disconnect();
      target.loadingIndicator = null;
    }
  });
  observer.observe(target, { attributes: true, attributeFilter: ['disabled'] });
}

document.addEventListener('click', (event) => {
  const target = event.composedPath().find((node) => node.hasAttribute && node.hasAttribute('disableonclick'));
  if (target) {
    target.disabled = true;
    if (target.hasAttribute('disable-on-click-loading-indicator')) {
      target.loadingIndicator = target.getAttribute('disable-on-click-loading-indicator');
      clearLoadingIndicatorWhenEnabled(target);
    }
  }
});
