// Quran landing page behaviour: theme choice, reveal on scroll, digit roll. No network requests.
(function () {
  window.__quranReady = true; // Tells the inline fallback in <head> that this script ran.
  var root = document.documentElement;
  var reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Theme: "Auto" follows the system. The choice also switches the screenshots.
  var buttons = document.querySelectorAll('[data-theme-choice]');
  var sources = document.querySelectorAll('picture source[media*="prefers-color-scheme"]');
  var DARK = '(prefers-color-scheme: dark)';
  var themeTimer;
  function update(choice) {
    if (choice === 'light' || choice === 'dark') root.dataset.theme = choice; else delete root.dataset.theme;
    sources.forEach(function (s) { s.media = choice === 'dark' ? 'all' : choice === 'light' ? 'not all' : DARK; });
    buttons.forEach(function (b) { b.setAttribute('aria-pressed', String(b.dataset.themeChoice === choice)); });
    try { if (choice === 'auto') localStorage.removeItem('theme'); else localStorage.setItem('theme', choice); } catch (e) {}
  }
  // Wait (briefly) for the screenshots on screen to switch, so the cross-fade shows the new ones.
  function screenshotsReady() {
    var visible = Array.prototype.filter.call(document.querySelectorAll('.frame img'), function (i) {
      var r = i.getBoundingClientRect(); return r.bottom > 0 && r.top < innerHeight && r.right > 0 && r.left < innerWidth;
    });
    var decoded = new Promise(function (done) { setTimeout(done, 0); }).then(function () {
      return Promise.all(visible.map(function (i) { return i.decode().catch(function () {}); }));
    });
    return Promise.race([decoded, new Promise(function (done) { setTimeout(done, 700); })]);
  }
  function apply(choice, animate) {
    if (animate && document.startViewTransition) {
      document.startViewTransition(function () { update(choice); return screenshotsReady(); });
      return;
    }
    if (animate) { root.classList.add('theming'); clearTimeout(themeTimer); themeTimer = setTimeout(function () { root.classList.remove('theming'); }, 400); }
    update(choice);
  }
  var saved = 'auto';
  try { saved = localStorage.getItem('theme') || 'auto'; } catch (e) {}
  apply(saved);
  buttons.forEach(function (b) { b.addEventListener('click', function () { apply(b.dataset.themeChoice, true); }); });

  // Digit roll: each digit sits in its own cell and rolls up, right to left.
  document.querySelectorAll('[data-roll]').forEach(function (el) {
    var text = el.dataset.roll;
    el.textContent = '';
    el.setAttribute('role', 'img');
    var chars = text.split('');
    chars.forEach(function (ch, i) {
      var cell = document.createElement('span');
      cell.className = 'roll-cell';
      cell.setAttribute('aria-hidden', 'true');
      var strip = document.createElement('span');
      var d = parseInt(ch, 10);
      strip.style.setProperty('--d', d);
      strip.style.setProperty('--i', chars.length - 1 - i);
      for (var n = 0; n <= 9; n++) { var g = document.createElement('i'); g.textContent = n; strip.appendChild(g); }
      cell.appendChild(strip);
      el.appendChild(cell);
    });
    if (reduced) el.classList.add('rolled');
  });

  // Screenshots fade in once loaded.
  document.querySelectorAll('.frame img').forEach(function (img) {
    function shown() { img.classList.add('loaded'); }
    if (img.complete && img.naturalWidth) shown();
    else { img.addEventListener('load', shown, { once: true }); img.addEventListener('error', shown, { once: true }); }
  });

  // The slow hero shape only turns while the hero is on screen.
  var stageEl = document.querySelector('.hero-stage');
  if (stageEl && 'IntersectionObserver' in window) {
    new IntersectionObserver(function (entries) { entries.forEach(function (en) { stageEl.classList.toggle('paused', !en.isIntersecting); }); }).observe(stageEl);
  }

  // Sideways screenshot rows: size the phones so a whole number fits the row, so none is cut at the edge.
  // The row still scrolls when there are more phones than fit.
  function fitRows() {
    document.querySelectorAll('.stage .scroller').forEach(function (row) {
      var phones = row.querySelectorAll('.phone');
      if (!phones.length) return;
      var cs = getComputedStyle(row);
      var gap = parseFloat(cs.columnGap) || 16;
      var pad = parseFloat(cs.paddingLeft) + parseFloat(cs.paddingRight);
      // Measure the stage, not the row: the row's own width is capped below, so it can't be the reference.
      var avail = row.parentElement.clientWidth - parseFloat(getComputedStyle(row.parentElement).paddingLeft) - parseFloat(getComputedStyle(row.parentElement).paddingRight);
      var w = avail - pad;
      var n = Math.max(1, Math.floor((w + gap) / (150 + gap)));
      var pw = Math.min(230, w, (w - (n - 1) * gap) / n);
      phones.forEach(function (p) { p.style.width = pw + 'px'; });
      // Cap the row to whole phones and centre it, so the phone at the edge is never half-visible.
      var rowW = n >= phones.length ? avail : Math.min(avail, n * pw + (n - 1) * gap + pad);
      row.style.maxWidth = rowW + 'px';
      row.style.marginInline = 'auto';
    });
  }
  fitRows();
  window.addEventListener('resize', fitRows);

  // Reveal on scroll: one spring per section; screenshots rise one after another.
  var items = document.querySelectorAll('.reveal');
  items.forEach(function (s) { s.querySelectorAll('.stage .phone').forEach(function (p, i) { p.style.setProperty('--n', Math.min(i, 5)); }); });
  if (!('IntersectionObserver' in window)) { items.forEach(function (s) { s.classList.add('in'); s.querySelectorAll('[data-roll]').forEach(function (r) { r.classList.add('rolled'); }); }); return; }
  var io = new IntersectionObserver(function (entries) {
    entries.forEach(function (en) {
      if (!en.isIntersecting) return;
      en.target.classList.add('in');
      en.target.querySelectorAll('[data-roll]').forEach(function (r) { r.classList.add('rolled'); });
      io.unobserve(en.target);
    });
  }, { rootMargin: '0px 0px -12% 0px', threshold: 0.08 });
  items.forEach(function (s) { io.observe(s); });
})();
