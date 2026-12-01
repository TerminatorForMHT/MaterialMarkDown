(function () {
  'use strict';

  var phone = document.getElementById('phone');
  var screenTitle = document.getElementById('screenTitle');
  var themeToggle = document.getElementById('themeToggle');
  var docScroll = document.getElementById('docScroll');
  var currentScreen = 'library';
  var snackbarTimer;
  var saveTimer;
  var linkTimer;

  var screens = {
    library: { title: '文档库', feature: 'feature-library' },
    editor: { title: '源码编辑', feature: 'feature-editor' },
    reader: { title: '沉浸阅读', feature: 'feature-reader' },
    search: { title: '全局搜索', feature: 'feature-search' },
    dark: { title: '沉浸阅读', feature: 'feature-dark', dark: true }
  };

  function isDark() {
    return phone.classList.contains('dark');
  }

  function updateThemeButton() {
    var dark = isDark();
    themeToggle.querySelector('use').setAttribute('href', dark ? '#i-sun' : '#i-moon');
    themeToggle.querySelector('span').textContent = dark ? '切换浅色' : '切换深色';
    var config = screens[currentScreen];
    screenTitle.textContent = config.title + ' · ' + (dark ? '深色' : '浅色');
  }

  function switchTab(tabName) {
    document.querySelectorAll('.tab-btn').forEach(function (button) {
      button.classList.toggle('active', button.dataset.tab === tabName);
    });
    document.querySelectorAll('.tab-pane').forEach(function (pane) {
      pane.classList.toggle('active', pane.id === 'tab-' + tabName);
    });
  }

  function linkToFeature(screen) {
    if (document.body.classList.contains('text-mode')) return;
    var target = document.getElementById(screens[screen].feature);
    if (!target) return;
    switchTab('screens');
    window.setTimeout(function () {
      docScroll.scrollTo({ top: Math.max(0, target.offsetTop - 18), behavior: 'smooth' });
      document.querySelectorAll('[data-link-section]').forEach(function (section) {
        section.classList.remove('highlight');
      });
      target.classList.add('highlight');
      var indicator = document.getElementById('linkIndicator');
      indicator.classList.add('show');
      window.clearTimeout(linkTimer);
      linkTimer = window.setTimeout(function () { indicator.classList.remove('show'); }, 1500);
    }, 30);
  }

  function navigate(screen, shouldLink) {
    if (!screens[screen]) return;
    currentScreen = screen;
    document.querySelectorAll('.app-page').forEach(function (page) {
      page.classList.toggle('active', page.id === 'page-' + screen);
    });
    document.querySelectorAll('.screen-btn').forEach(function (button) {
      button.classList.toggle('active', button.dataset.screen === screen);
    });
    if (screens[screen].dark) phone.classList.add('dark');
    if (screen === 'reader') phone.classList.remove('dark');
    updateThemeButton();
    closeSheet();
    if (shouldLink !== false) linkToFeature(screen);
  }

  function showToast(message) {
    var snackbar = document.getElementById('appSnackbar');
    snackbar.querySelector('span').textContent = message;
    snackbar.classList.add('show');
    window.clearTimeout(snackbarTimer);
    snackbarTimer = window.setTimeout(function () { snackbar.classList.remove('show'); }, 2400);
  }

  function openSheet(type) {
    document.getElementById('sheetTitle').textContent = type === 'reader' ? '阅读与文档操作' : '文档库操作';
    document.getElementById('sheetScrim').classList.add('open');
  }

  function closeSheet() {
    document.getElementById('sheetScrim').classList.remove('open');
  }

  document.querySelectorAll('[data-go]').forEach(function (button) {
    button.addEventListener('click', function () { navigate(button.dataset.go); });
  });

  document.querySelectorAll('.screen-btn').forEach(function (button) {
    button.addEventListener('click', function () { navigate(button.dataset.screen); });
  });

  document.querySelectorAll('[data-toast]').forEach(function (button) {
    button.addEventListener('click', function () {
      closeSheet();
      showToast(button.dataset.toast);
    });
  });

  document.querySelectorAll('[data-sheet]').forEach(function (button) {
    button.addEventListener('click', function () { openSheet(button.dataset.sheet); });
  });

  document.getElementById('closeSheet').addEventListener('click', closeSheet);
  document.getElementById('sheetScrim').addEventListener('click', function (event) {
    if (event.target === event.currentTarget) closeSheet();
  });

  themeToggle.addEventListener('click', function () {
    if (currentScreen === 'dark') {
      navigate('reader');
      return;
    }
    phone.classList.toggle('dark');
    updateThemeButton();
  });

  function leaveDarkTheme() {
    navigate('reader');
  }
  document.getElementById('darkToLight').addEventListener('click', leaveDarkTheme);
  document.getElementById('darkThemeButton').addEventListener('click', leaveDarkTheme);

  document.querySelectorAll('.tab-btn').forEach(function (button) {
    button.addEventListener('click', function () {
      switchTab(button.dataset.tab);
      docScroll.scrollTo({ top: 0, behavior: 'smooth' });
    });
  });

  function setMode(mode) {
    var textMode = mode === 'text';
    document.body.classList.toggle('text-mode', textMode);
    document.getElementById('previewMode').classList.toggle('active', !textMode);
    document.getElementById('textMode').classList.toggle('active', textMode);
    window.scrollTo(0, 0);
  }
  document.getElementById('previewMode').addEventListener('click', function () { setMode('preview'); });
  document.getElementById('textMode').addEventListener('click', function () { setMode('text'); });

  var sourceInput = document.getElementById('sourceInput');
  var saveStatus = document.getElementById('saveStatus');

  function queueSave() {
    saveStatus.textContent = '正在保存…';
    window.clearTimeout(saveTimer);
    saveTimer = window.setTimeout(function () { saveStatus.textContent = '所有更改已保存'; }, 800);
  }
  sourceInput.addEventListener('input', queueSave);

  document.querySelectorAll('[data-format], [data-prefix]').forEach(function (button) {
    button.addEventListener('click', function () {
      var start = sourceInput.selectionStart;
      var end = sourceInput.selectionEnd;
      var selected = sourceInput.value.slice(start, end);
      var replacement;
      var cursorOffset = 0;

      if (button.dataset.prefix) {
        var lineStart = sourceInput.value.lastIndexOf('\n', start - 1) + 1;
        replacement = button.dataset.prefix;
        sourceInput.setRangeText(replacement, lineStart, lineStart, 'end');
        sourceInput.focus();
        queueSave();
        return;
      }

      if (button.dataset.format === 'link') {
        replacement = '[' + (selected || '链接描述') + '](https://)';
        cursorOffset = replacement.length;
      } else if (button.dataset.format === 'code') {
        replacement = '`' + (selected || '代码') + '`';
        cursorOffset = replacement.length;
      } else {
        var marker = button.dataset.format;
        var placeholder = marker === '**' ? '粗体文本' : '斜体文本';
        replacement = marker + (selected || placeholder) + marker;
        cursorOffset = replacement.length;
      }

      sourceInput.setRangeText(replacement, start, end, 'end');
      sourceInput.focus();
      sourceInput.setSelectionRange(start + cursorOffset, start + cursorOffset);
      queueSave();
    });
  });

  var searchInput = document.getElementById('searchInput');
  var results = Array.prototype.slice.call(document.querySelectorAll('.search-result'));
  function filterResults() {
    var query = searchInput.value.trim().toLocaleLowerCase();
    var visible = 0;
    results.forEach(function (result) {
      var matches = !query || result.dataset.keywords.toLocaleLowerCase().indexOf(query) !== -1;
      result.hidden = !matches;
      if (matches) visible += 1;
    });
    document.getElementById('resultCount').textContent = query ? '找到 ' + visible + ' 篇相关文档 · 按相关度排序' : '输入关键词，检索标题与正文';
    document.getElementById('emptySearch').style.display = visible === 0 ? 'block' : 'none';
  }
  searchInput.addEventListener('input', filterResults);
  document.getElementById('clearSearch').addEventListener('click', function () {
    searchInput.value = '';
    filterResults();
    searchInput.focus();
  });
  document.querySelectorAll('.filter-row .app-chip').forEach(function (chip) {
    chip.addEventListener('click', function () {
      document.querySelectorAll('.filter-row .app-chip').forEach(function (item) { item.classList.remove('selected'); });
      chip.classList.add('selected');
      showToast('搜索范围：' + chip.textContent);
    });
  });

  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape') closeSheet();
  });
})();
