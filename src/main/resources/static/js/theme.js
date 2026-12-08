(() => {
  const storageKey = 'gather-grain-theme';
  const root = document.documentElement;
  const buttons = document.querySelectorAll('[data-theme-choice]');

  function applyTheme(theme) {
    root.dataset.theme = theme;
    buttons.forEach((button) => {
      button.setAttribute('aria-pressed', String(button.dataset.themeChoice === theme));
    });
  }

  let savedTheme = null;
  try {
    savedTheme = localStorage.getItem(storageKey);
  } catch (error) {
    // Keep theme switching available if browser storage is disabled.
  }

  const initialTheme = savedTheme === 'light' || savedTheme === 'dark'
    ? savedTheme
    : (window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light');
  applyTheme(initialTheme);

  buttons.forEach((button) => {
    button.addEventListener('click', () => {
      const theme = button.dataset.themeChoice;
      applyTheme(theme);
      try {
        localStorage.setItem(storageKey, theme);
      } catch (error) {
        // The selected theme still applies for this page if browser storage is disabled.
      }
    });
  });
})();
