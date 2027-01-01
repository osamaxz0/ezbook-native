/* ezBookkeeping Native site behaviour: theme toggle (persisted), appbar
   elevation on scroll, scroll reveal, screenshot lightbox, and the latest
   release line fetched from the same-origin /api/latest-release Pages
   Function (which caches GitHub's release data at the edge). No analytics. */
(function () {
  var STORAGE_KEY = 'ezbook-site-theme';

  function applyTheme(theme) {
    if (theme === 'light') {
      document.documentElement.setAttribute('data-theme', 'light');
    } else {
      document.documentElement.setAttribute('data-theme', 'dark');
    }
    var btn = document.getElementById('theme-toggle');
    if (btn) {
      btn.setAttribute('aria-label', theme === 'light' ? 'Switch to dark theme' : 'Switch to light theme');
      btn.setAttribute('title', theme === 'light' ? 'Dark theme' : 'Light theme');
    }
  }

  var stored = null;
  try { stored = localStorage.getItem(STORAGE_KEY); } catch (e) {}
  if (!stored && window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches) {
    stored = 'light';
  }
  applyTheme(stored === 'light' ? 'light' : 'dark');

  var toggle = document.getElementById('theme-toggle');
  if (toggle) {
    toggle.addEventListener('click', function () {
      var isLight = document.documentElement.getAttribute('data-theme') === 'light';
      var next = isLight ? 'dark' : 'light';
      applyTheme(next);
      try { localStorage.setItem(STORAGE_KEY, next); } catch (e) {}
    });
  }

  /* app bar: tonal + elevated once the page scrolls */
  (function () {
    var bar = document.getElementById('appbar');
    var s = document.getElementById('sentinel');
    if (!bar || !s) return;
    if (!('IntersectionObserver' in window)) return;
    new IntersectionObserver(function (e) {
      bar.classList.toggle('scrolled', !e[0].isIntersecting);
    }).observe(s);
  })();

  /* scroll reveal */
  (function () {
    var sections = document.querySelectorAll('main > section');
    var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (!('IntersectionObserver' in window) || reduce) return;
    sections.forEach(function (s) { s.classList.add('reveal'); });
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('in');
          io.unobserve(entry.target);
        }
      });
    }, { threshold: 0.1 });
    sections.forEach(function (s) { io.observe(s); });
  })();

  /* screenshots lightbox */
  (function () {
    var dialog = document.getElementById('lightbox');
    if (!dialog || typeof dialog.showModal !== 'function') return;
    var img = dialog.querySelector('.lightbox-img img');
    var title = dialog.querySelector('.lightbox-title');
    var desc = dialog.querySelector('.lightbox-desc');

    document.querySelectorAll('.gallery-item').forEach(function (item) {
      item.addEventListener('click', function () {
        img.src = item.getAttribute('data-src') || '';
        img.alt = item.getAttribute('data-alt') || '';
        title.textContent = item.getAttribute('data-title') || '';
        desc.textContent = item.getAttribute('data-desc') || '';
        dialog.showModal();
      });
    });

    dialog.addEventListener('click', function (e) {
      if (e.target === dialog) dialog.close();
    });
    dialog.querySelectorAll('[data-close]').forEach(function (btn) {
      btn.addEventListener('click', function () { dialog.close(); });
    });
  })();
})();

/* M3 Expressive wavy scroll indicator: a vertical wave rail on the right
   (desktop), rotated into a horizontal wave at the top edge on compact
   viewports. Draggable, keyboard accessible, respects reduced motion. */
(function () {
  var rail = document.getElementById('m3e-scrollbar');
  var svg = document.getElementById('m3e-scroll-svg');
  var track = document.getElementById('m3e-scroll-track');
  var stopDot = document.getElementById('m3e-scroll-stop');
  var wave = document.getElementById('m3e-scroll-wave');
  if (!rail || !svg || !track || !stopDot || !wave) return;

  var reducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var hovered = false;
  var dragging = false;
  var rafId = 0;
  var lastTime = 0;

  var railW = 22;
  var railH = 0;
  var railTop = 0;
  var railLeft = 0;
  var isHorizontal = false;
  var maxScroll = 0;

  var targetProgress = 0;
  var currentProgress = 0;
  var targetAmp = 3.4;
  var currentAmp = 3.4;
  var phase = 0;
  var lastValNow = -1;

  function clamp(val, min, max) { return Math.min(max, Math.max(min, val)); }
  function smoothstep(t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }
  function getBaseAmp() {
    if (isHorizontal) return 2.6;
    return (hovered || dragging) ? 4.4 : 3.4;
  }
  function readProgress() {
    if (maxScroll <= 1) return 0;
    var y = window.scrollY || document.documentElement.scrollTop || 0;
    return clamp(y / maxScroll, 0, 1);
  }

  function measure() {
    var rect = rail.getBoundingClientRect();
    var prevHorizontal = isHorizontal;
    railW = rect.width || rail.clientWidth || 22;
    railH = rect.height || rail.clientHeight || 0;
    railTop = rect.top;
    railLeft = rect.left;
    isHorizontal = railW > railH;
    if (prevHorizontal !== isHorizontal) {
      rail.setAttribute('aria-orientation', isHorizontal ? 'horizontal' : 'vertical');
    }
    targetAmp = getBaseAmp();
    maxScroll = Math.max(0, document.documentElement.scrollHeight - window.innerHeight);

    if (maxScroll <= 1 || (isHorizontal ? railW <= 24 : railH <= 24)) {
      rail.classList.add('is-hidden');
      if (lastValNow !== 0) {
        lastValNow = 0;
        rail.setAttribute('aria-valuenow', '0');
      }
      targetProgress = 0;
      currentProgress = 0;
      return;
    }
    rail.classList.remove('is-hidden');
    svg.setAttribute('viewBox', '0 0 ' + railW + ' ' + railH);
    targetProgress = readProgress();
  }

  function draw(progress, amp) {
    if (maxScroll <= 1 || (isHorizontal ? railW <= 24 : railH <= 24)) return;
    var wavelength = isHorizontal ? 40 : 48;
    var d = '';
    var i;

    if (isHorizontal) {
      var cy = railH * 0.5;
      var xStart = 8;
      var xEnd = railW - 8;
      var hSpan = Math.max(0, xEnd - xStart);
      var hActiveEnd = Math.min(xEnd, xStart + Math.max(8, hSpan * progress));
      var hWaveLen = hActiveEnd - xStart;
      var hAmpScale = clamp((hWaveLen - 14) / 28, 0, 1);
      var hSteps = Math.max(4, Math.ceil(hWaveLen / 2.5));
      for (i = 0; i <= hSteps; i++) {
        var hu = i / hSteps;
        var hx = xStart + hWaveLen * hu;
        var hDistStart = hx - xStart;
        var hDistEnd = hActiveEnd - hx;
        var hEnv = Math.min(smoothstep(hDistStart / 22), smoothstep(hDistEnd / 22)) * hAmpScale;
        var hy = cy + Math.sin((hDistStart / wavelength) * Math.PI * 2 - phase) * amp * hEnv;
        d += (i === 0 ? 'M' : 'L') + hx.toFixed(2) + ' ' + hy.toFixed(2) + ' ';
      }
      wave.setAttribute('d', d.trim());
      var hTrackStart = hActiveEnd + 8;
      var hTrackEnd = xEnd - 7;
      if (hTrackStart < hTrackEnd) {
        track.setAttribute('x1', hTrackStart.toFixed(2));
        track.setAttribute('x2', hTrackEnd.toFixed(2));
        track.setAttribute('y1', cy.toFixed(2));
        track.setAttribute('y2', cy.toFixed(2));
        track.style.opacity = '1';
      } else {
        track.style.opacity = '0';
      }
      stopDot.setAttribute('cx', xEnd.toFixed(2));
      stopDot.setAttribute('cy', cy.toFixed(2));
      stopDot.style.opacity = progress >= 0.99 ? '0' : '1';
    } else {
      var cx = railW * 0.5;
      var yStart = 6;
      var yEnd = railH - 6;
      var span = Math.max(0, yEnd - yStart);
      var activeEnd = Math.min(yEnd, yStart + Math.max(8, span * progress));
      var waveLen = activeEnd - yStart;
      var ampScale = clamp((waveLen - 14) / 28, 0, 1);
      var steps = Math.max(4, Math.ceil(waveLen / 2.5));
      for (i = 0; i <= steps; i++) {
        var u = i / steps;
        var y = yStart + waveLen * u;
        var distStart = y - yStart;
        var distEnd = activeEnd - y;
        var env = Math.min(smoothstep(distStart / 22), smoothstep(distEnd / 22)) * ampScale;
        var x = cx + Math.sin((distStart / wavelength) * Math.PI * 2 - phase) * amp * env;
        d += (i === 0 ? 'M' : 'L') + x.toFixed(2) + ' ' + y.toFixed(2) + ' ';
      }
      wave.setAttribute('d', d.trim());
      var trackStart = activeEnd + 9;
      var trackEnd = yEnd - 8;
      if (trackStart < trackEnd) {
        track.setAttribute('x1', cx.toFixed(2));
        track.setAttribute('x2', cx.toFixed(2));
        track.setAttribute('y1', trackStart.toFixed(2));
        track.setAttribute('y2', trackEnd.toFixed(2));
        track.style.opacity = '1';
      } else {
        track.style.opacity = '0';
      }
      stopDot.setAttribute('cx', cx.toFixed(2));
      stopDot.setAttribute('cy', yEnd.toFixed(2));
      stopDot.style.opacity = progress >= 0.99 ? '0' : '1';
    }

    var pct = Math.round(progress * 100);
    if (pct !== lastValNow) {
      lastValNow = pct;
      rail.setAttribute('aria-valuenow', String(pct));
    }
  }

  function needsWaveLoop() {
    return !document.hidden && !reducedMotion && maxScroll > 1 &&
      (currentProgress > 0.001 || targetProgress > 0.001);
  }

  function tick(now) {
    if (document.hidden) {
      rafId = 0;
      lastTime = 0;
      return;
    }
    var dt = lastTime ? Math.min(0.05, Math.max(0.001, (now - lastTime) / 1000)) : 0.016;
    lastTime = now;
    if (!reducedMotion) phase = (phase + dt * 2.4) % (Math.PI * 2);
    if (dragging || reducedMotion) {
      currentProgress = targetProgress;
    } else {
      currentProgress += (targetProgress - currentProgress) * (1 - Math.exp(-13 * dt));
    }
    if (reducedMotion) {
      currentAmp = targetAmp;
    } else {
      currentAmp += (targetAmp - currentAmp) * (1 - Math.exp(-14 * dt));
    }
    var settled = Math.abs(targetProgress - currentProgress) < 0.00025 &&
      Math.abs(targetAmp - currentAmp) < 0.01;
    if (settled && !needsWaveLoop()) {
      currentProgress = targetProgress;
      currentAmp = targetAmp;
      draw(currentProgress, currentAmp);
      rafId = 0;
      lastTime = 0;
      return;
    }
    draw(currentProgress, currentAmp);
    rafId = requestAnimationFrame(tick);
  }

  function startLoop() {
    if (!rafId && !document.hidden) {
      lastTime = 0;
      rafId = requestAnimationFrame(tick);
    }
  }

  function scrollFromPointer(clientX, clientY) {
    if (maxScroll <= 1) return;
    var ratio;
    if (isHorizontal) {
      var usableLeft = railLeft + 8;
      var usableHSpan = Math.max(1, railW - 16);
      ratio = clamp((clientX - usableLeft) / usableHSpan, 0, 1);
    } else {
      var usableTop = railTop + 6;
      var usableVSpan = Math.max(1, railH - 12);
      ratio = clamp((clientY - usableTop) / usableVSpan, 0, 1);
    }
    window.scrollTo(0, ratio * maxScroll);
    targetProgress = ratio;
    currentProgress = ratio;
    startLoop();
  }

  rail.addEventListener('pointerdown', function (e) {
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    dragging = true;
    rail.classList.add('is-dragging');
    targetAmp = getBaseAmp();
    document.documentElement.style.scrollBehavior = 'auto';
    if (rail.setPointerCapture) {
      try { rail.setPointerCapture(e.pointerId); } catch (err) {}
    }
    scrollFromPointer(e.clientX, e.clientY);
  });
  rail.addEventListener('pointermove', function (e) {
    if (!dragging) return;
    scrollFromPointer(e.clientX, e.clientY);
  });
  function stopDrag(e) {
    if (!dragging) return;
    dragging = false;
    rail.classList.remove('is-dragging');
    document.documentElement.style.scrollBehavior = '';
    targetAmp = getBaseAmp();
    if (rail.releasePointerCapture) {
      try { rail.releasePointerCapture(e.pointerId); } catch (err) {}
    }
    startLoop();
  }
  rail.addEventListener('pointerup', stopDrag);
  rail.addEventListener('pointercancel', stopDrag);

  rail.addEventListener('mouseenter', function () { hovered = true; targetAmp = getBaseAmp(); startLoop(); });
  rail.addEventListener('mouseleave', function () { hovered = false; targetAmp = getBaseAmp(); startLoop(); });

  rail.addEventListener('keydown', function (e) {
    if (maxScroll <= 1) return;
    var stepSmall = 120;
    var stepPage = Math.max(240, window.innerHeight * 0.85);
    var target = null;
    if (e.key === 'ArrowDown' || e.key === 'ArrowRight') target = window.scrollY + stepSmall;
    else if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') target = window.scrollY - stepSmall;
    else if (e.key === 'PageDown') target = window.scrollY + stepPage;
    else if (e.key === 'PageUp') target = window.scrollY - stepPage;
    else if (e.key === 'Home') target = 0;
    else if (e.key === 'End') target = maxScroll;
    if (target !== null) {
      e.preventDefault();
      window.scrollTo({ top: clamp(target, 0, maxScroll), behavior: reducedMotion ? 'auto' : 'smooth' });
    }
  });

  window.addEventListener('scroll', function () {
    targetProgress = readProgress();
    startLoop();
  }, { passive: true });

  function onLayoutChange() {
    measure();
    draw(currentProgress, currentAmp);
    startLoop();
  }
  window.addEventListener('resize', onLayoutChange, { passive: true });
  window.addEventListener('load', onLayoutChange);
  if ('ResizeObserver' in window) {
    var ro = new ResizeObserver(onLayoutChange);
    ro.observe(document.body);
  }
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      if (rafId) { cancelAnimationFrame(rafId); rafId = 0; }
      lastTime = 0;
    } else if (needsWaveLoop()) {
      startLoop();
    }
  });

  measure();
  currentProgress = targetProgress;
  draw(currentProgress, currentAmp);
  startLoop();
})();

/* latest GitHub release: same-origin Pages Function caches GitHub data at the
   edge. The Pages middleware already writes the same values into the HTML on the
   server; this keeps pages that were served from a browser/HTTP cache fresh too.
   The static HTML carries no version number, so any failure here is silently ignored. */
(function () {
  var versionEls = document.querySelectorAll('[data-release-version]');
  var releaseLinks = document.querySelectorAll('[data-release-link]');
  var apkLinks = document.querySelectorAll('[data-release-apk]');
  var publishedEls = document.querySelectorAll('[data-release-published]');
  if (!versionEls.length && !releaseLinks.length && !apkLinks.length && !publishedEls.length) return;

  var controller = typeof AbortController === 'function' ? new AbortController() : null;
  var timer = controller ? setTimeout(function () { controller.abort(); }, 5000) : 0;
  var opts = { headers: { Accept: 'application/json' } };
  if (controller) opts.signal = controller.signal;

  function done() { if (timer) { clearTimeout(timer); timer = 0; } }

  fetch('/api/latest-release', opts)
    .then(function (res) {
      if (!res.ok) throw new Error('HTTP ' + res.status);
      return res.json();
    })
    .then(function (rel) {
      if (!rel || !rel.version) return;
      var version = String(rel.version);
      versionEls.forEach(function (el) { el.textContent = 'v' + version; });
      if (rel.html_url) {
        releaseLinks.forEach(function (el) { el.href = rel.html_url; });
      }
      var dateLabel = '';
      if (rel.published_at) {
        var d = new Date(rel.published_at);
        if (!isNaN(d.getTime())) {
          dateLabel = d.toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' });
        }
      }
      publishedEls.forEach(function (el) { el.textContent = dateLabel ? ' · ' + dateLabel : ''; });

      var apk = null;
      if (rel.assets && rel.assets.length) {
        for (var i = 0; i < rel.assets.length; i++) {
          if (/\.apk$/i.test(rel.assets[i].name || '')) { apk = rel.assets[i]; break; }
        }
      }
      apkLinks.forEach(function (el) {
        var label = el.querySelector('[data-release-apk-label]');
        if (apk && apk.browser_download_url) {
          el.href = apk.browser_download_url;
          el.setAttribute('download', '');
          if (label) label.textContent = 'Download v' + version + ' APK';
        } else if (rel.source !== 'fallback' && rel.html_url) {
          el.href = rel.html_url;
          el.removeAttribute('download');
          if (label) label.textContent = 'GitHub Releases';
        }
      });
      document.querySelectorAll('[data-release-root]').forEach(function (el) { el.classList.add('is-live'); });
    })
    .catch(function () { /* keep the static fallback */ })
    .then(done);
})();
