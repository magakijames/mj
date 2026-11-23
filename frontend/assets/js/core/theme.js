// Sets the colour theme before the page is drawn, so it never flashes the wrong colours.
// The choice (light, dark or system) is saved on the Account page; "system" follows the device.
// This is a plain script, not a module, so it can run in <head> before anything else.
(function () {
  // Works out whether to show dark or light, and marks the page with it.
  function apply() {
    var choice = localStorage.getItem('sp_theme') || 'system';
    var dark = choice === 'dark' || (choice === 'system' && matchMedia('(prefers-color-scheme: dark)').matches);
    document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light');
  }
  apply();
  // Follow the device when it switches between light and dark, if the choice is "system".
  matchMedia('(prefers-color-scheme: dark)').addEventListener('change', apply);
  window.spApplyTheme = apply;
})();
