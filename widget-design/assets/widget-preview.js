(function () {
  'use strict';

  var phone = document.getElementById('phone');
  var previewTitle = document.getElementById('previewTitle');
  var toast = document.getElementById('homeToast');
  var toastTimer;
  var currentVariant = 'continue';

  var variants = {
    quick: { title: '2×2 · 快速记录' },
    continue: { title: '4×2 · 继续编辑' },
    recent: { title: '4×4 · 最近文档' }
  };

  function selectVariant(name) {
    if (!variants[name]) return;
    currentVariant = name;
    previewTitle.textContent = variants[name].title;
    document.querySelectorAll('.variant-tab').forEach(function (button) {
      var selected = button.dataset.variant === name;
      button.classList.toggle('active', selected);
      button.setAttribute('aria-pressed', selected ? 'true' : 'false');
    });
    document.querySelectorAll('.app-widget').forEach(function (widget) {
      widget.dataset.active = widget.id === 'widget-' + name ? 'true' : 'false';
    });
    document.querySelectorAll('.variant-info').forEach(function (info) {
      info.classList.toggle('active', info.id === 'info-' + name);
    });
    toast.classList.remove('show');
  }

  function setTheme(theme) {
    var dark = theme === 'dark';
    phone.classList.toggle('dark', dark);
    document.getElementById('lightTheme').classList.toggle('active', !dark);
    document.getElementById('darkTheme').classList.toggle('active', dark);
    document.getElementById('lightTheme').setAttribute('aria-pressed', dark ? 'false' : 'true');
    document.getElementById('darkTheme').setAttribute('aria-pressed', dark ? 'true' : 'false');
  }

  document.querySelectorAll('.variant-tab').forEach(function (button) {
    button.addEventListener('click', function () { selectVariant(button.dataset.variant); });
  });

  document.getElementById('lightTheme').addEventListener('click', function () { setTheme('light'); });
  document.getElementById('darkTheme').addEventListener('click', function () { setTheme('dark'); });

  document.querySelectorAll('[data-toast]').forEach(function (button) {
    button.addEventListener('click', function () {
      toast.textContent = button.dataset.toast;
      toast.classList.add('show');
      window.clearTimeout(toastTimer);
      toastTimer = window.setTimeout(function () { toast.classList.remove('show'); }, 2300);
    });
  });

  selectVariant(currentVariant);
  setTheme('light');
})();
