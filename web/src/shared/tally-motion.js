/* Tally motion — Web Animations on Mascot.dc.html data-part hooks.
   Approved (Phase A, used by Daily Tasks): welcome, empty, done — timings/easings identical to Tally Motion Exploration.
   Experimental (Phase B, board only): loading, error, offline.
   Only transform / opacity / stroke-dashoffset are animated; every sequence ends on the approved static pose. */
(function () {
  if (window.TallyMotion) return; // helmet scripts can re-run on remount; keep the first instance (its controllers stay valid)
  var E = {
    std: 'cubic-bezier(0.2, 0, 0, 1)', dec: 'cubic-bezier(0.05, 0.7, 0.1, 1)',
    acc: 'cubic-bezier(0.3, 0, 0.8, 0.15)', sine: 'cubic-bezier(0.45, 0, 0.55, 1)'
  };
  var RMQ = '(prefers-reduced-motion: reduce)';
  var live = []; // active controllers (QA / cleanup checks)
  var log = []; // QA trace of play() calls (id, time, whether motion ran)

  function reduced(stage) {
    return !!((window.matchMedia && window.matchMedia(RMQ).matches) || (stage && stage.closest && stage.closest('[data-reduce-motion="true"]')));
  }
  // Element.getAnimations({subtree}) misses SVG targets in some engines; filter the document list instead.
  function anims(stage) {
    if (!stage || !document.getAnimations) return [];
    return document.getAnimations().filter(function (a) { return a.effect && a.effect.target && stage.contains(a.effect.target); });
  }
  function stop(stage) { anims(stage).forEach(function (a) { a.cancel(); }); }
  function ready(stage) { return !!(stage && stage.querySelector('[data-part="rig"]')); }

  function play(stage, id) {
    if (!stage || !ready(stage)) return false;
    stop(stage);
    if (reduced(stage)) { log.push({ id: id, t: Math.round(performance.now()), played: false }); return false; }
    log.push({ id: id, t: Math.round(performance.now()), played: true });
    var P = function (n) { return Array.prototype.slice.call(stage.querySelectorAll('[data-part="' + n + '"]')); };
    var pivot = function (el, x, y) { el.style.transformBox = 'view-box'; el.style.transformOrigin = x + 'px ' + y + 'px'; };
    var run = function (els, frames, o) { els.forEach(function (el) { el.animate(frames, Object.assign({ fill: 'none' }, o)); }); };
    var rig = P('rig'), sh = P('shadow');
    rig.forEach(function (e) { pivot(e, 60, 110); }); sh.forEach(function (e) { pivot(e, 60, 112); });
    P('eyes').forEach(function (e) { pivot(e, 60, 54); }); P('mouth').forEach(function (e) { pivot(e, 60, 68); });
    var blink = function (delay) { run(P('eyes'), [{ transform: 'scaleY(1)' }, { transform: 'scaleY(0.1)', offset: 0.45 }, { transform: 'scaleY(1)' }], { duration: 180, delay: delay, easing: E.std }); };

    if (id === 'welcome') {
      run(rig, [{ transform: 'translateY(5px)' }, { transform: 'translateY(-1.5px)', offset: 0.55 }, { transform: 'translateY(0)' }], { duration: 600, easing: E.std });
      run(sh, [{ transform: 'scaleX(0.9)' }, { transform: 'scaleX(1)' }], { duration: 600, easing: E.std });
      P('arm-r').forEach(function (e) { pivot(e, 92, 66); });
      run(P('arm-r'), [
        { transform: 'rotate(104deg)', easing: E.dec }, { transform: 'rotate(0deg)', offset: 0.33, easing: 'ease-in-out' },
        { transform: 'rotate(-16deg)', offset: 0.5, easing: 'ease-in-out' }, { transform: 'rotate(10deg)', offset: 0.67, easing: 'ease-in-out' },
        { transform: 'rotate(-8deg)', offset: 0.83, easing: E.std }, { transform: 'rotate(0deg)' }
      ], { duration: 1150 });
      run(P('mouth'), [{ transform: 'scale(0.6)' }, { transform: 'scale(1)' }], { duration: 300, delay: 150, easing: E.dec, fill: 'backwards' });
      blink(820);
    } else if (id === 'empty') {
      run(rig, [{ transform: 'translateY(0) scale(1)' }, { transform: 'translateY(-1px) scale(1.012)' }], { duration: 3000, iterations: 4, direction: 'alternate', easing: E.sine });
      P('arm-r').forEach(function (e) { pivot(e, 92, 72); });
      run(P('arm-r'), [{ transform: 'rotate(0deg)' }, { transform: 'rotate(-7deg)', offset: 0.45 }, { transform: 'rotate(0deg)' }], { duration: 800, delay: 600, easing: E.std });
      run(P('plus'), [{ opacity: 1 }, { opacity: 0.55, offset: 0.4 }, { opacity: 1 }], { duration: 800, delay: 600, easing: E.std });
      [1600, 6200, 10400].forEach(blink);
    } else if (id === 'done') {
      P('check2').forEach(function (e) { e.style.strokeDasharray = '10'; });
      run(P('check2'), [{ strokeDashoffset: 10 }, { strokeDashoffset: 0 }], { duration: 220, easing: E.std, fill: 'backwards' });
      run(rig, [
        { transform: 'translateY(0)', easing: E.dec }, { transform: 'translateY(-8px)', offset: 0.35, easing: E.acc },
        { transform: 'translateY(0)', offset: 0.7, easing: E.dec }, { transform: 'translateY(-1.5px)', offset: 0.85, easing: E.std }, { transform: 'translateY(0)' }
      ], { duration: 900, delay: 150 });
      run(sh, [{ transform: 'scaleX(1)', opacity: 0.1 }, { transform: 'scaleX(0.8)', opacity: 0.06, offset: 0.35 }, { transform: 'scaleX(1)', opacity: 0.1, offset: 0.7 }, { transform: 'scaleX(1)', opacity: 0.1 }], { duration: 900, delay: 150, easing: E.std });
      P('arm-l').forEach(function (e) { pivot(e, 28, 64); }); P('arm-r').forEach(function (e) { pivot(e, 92, 64); });
      run(P('arm-l'), [{ transform: 'rotate(-104deg)' }, { transform: 'rotate(0deg)' }], { duration: 420, delay: 120, easing: E.dec, fill: 'backwards' });
      run(P('arm-r'), [{ transform: 'rotate(104deg)' }, { transform: 'rotate(0deg)' }], { duration: 420, delay: 120, easing: E.dec, fill: 'backwards' });
      run(P('mouth'), [{ transform: 'scale(0.7)' }, { transform: 'scale(1.08)', offset: 0.6 }, { transform: 'scale(1)' }], { duration: 320, delay: 150, easing: E.std, fill: 'backwards' });
      P('confetti').forEach(function (c, i) {
        var dx = [14, -12, -10, 12][i] || 0, dy = [18, 22, 14, 24][i] || 16;
        pivot(c, [20, 100, 100, 30][i] || 60, [22, 16, 32, 8][i] || 20);
        c.animate([{ opacity: 0, transform: 'translate(' + dx + 'px,' + dy + 'px) scale(0.4)' }, { opacity: 1, transform: 'translate(0,0) scale(1)' }], { duration: 600, delay: 280 + i * 45, easing: E.dec, fill: 'backwards' });
      });
    } else if (id === 'loading') {
      // Experimental. Starts only after the host has waited ≥1 s; caps at 4.8 s, then holds still.
      run(rig, [{ transform: 'scale(1)' }, { transform: 'scale(1.008)' }], { duration: 2400, iterations: 2, direction: 'alternate', easing: E.sine });
      run(P('eyes'), [
        { transform: 'translateX(0)' }, { transform: 'translateX(-1.5px)', offset: 0.25 }, { transform: 'translateX(-1.5px)', offset: 0.4 },
        { transform: 'translateX(2px)', offset: 0.7 }, { transform: 'translateX(2px)', offset: 0.85 }, { transform: 'translateX(0)' }
      ], { duration: 2400, iterations: 2, easing: E.std, composite: 'add' });
      [1150, 3550].forEach(blink);
    } else if (id === 'error') {
      // Experimental. "Hmm" (tilt + small mouth) → reassuring pose with an open hand. No shake, no flash.
      run(rig, [{ transform: 'rotate(0deg)' }, { transform: 'rotate(-4deg)', offset: 0.3 }, { transform: 'rotate(-4deg)', offset: 0.55 }, { transform: 'rotate(0deg)' }], { duration: 1000, easing: E.std });
      run(P('mouth'), [{ transform: 'scale(0.55, 0.45)' }, { transform: 'scale(0.55, 0.45)', offset: 0.45 }, { transform: 'scale(1)' }], { duration: 900, easing: E.std, fill: 'backwards' });
      P('arm-r').forEach(function (e) { pivot(e, 92, 70); });
      run(P('arm-r'), [{ transform: 'rotate(85deg)' }, { transform: 'rotate(0deg)' }], { duration: 420, delay: 560, easing: E.dec, fill: 'backwards' });
      blink(760);
    } else if (id === 'offline') {
      // Experimental. A thoughtful glance toward the connection symbol, then idle.
      run(P('signal'), [{ opacity: 0 }, { opacity: 1 }], { duration: 400, easing: E.std, fill: 'backwards' });
      run(P('signal'), [{ opacity: 1 }, { opacity: 0.6, offset: 0.5 }, { opacity: 1 }], { duration: 700, delay: 700, easing: E.std });
      run(P('eyes'), [{ transform: 'translate(-2px, 2px)' }, { transform: 'translate(0, 0)' }], { duration: 500, delay: 200, easing: E.std, fill: 'backwards' });
      run(rig, [{ transform: 'rotate(0deg)' }, { transform: 'rotate(2deg)', offset: 0.45 }, { transform: 'rotate(0deg)' }], { duration: 1200, easing: E.std });
      blink(1150);
    }
    return true;
  }

  /* Lifecycle wrapper: plays once per appearance, pauses off-screen and in background tabs, resumes only when
     visible and active, cancels on reduced-motion change, and cleans up fully on destroy(). */
  function controller(stage, id, opts) {
    opts = opts || {};
    var destroyed = false, visible = false, pending = opts.autoplay !== false, mo = null, expT = 0;
    var mq = window.matchMedia ? window.matchMedia(RMQ) : null;
    function active() { return visible && !document.hidden; }
    // Synchronous visibility (viewport + every clipping ancestor), so an explicit play() on a just-revealed stage
    // starts in the same frame instead of waiting for the next IntersectionObserver delivery.
    function inView() {
      var r = stage.getBoundingClientRect(); if (!r.width || !r.height) return false;
      var t = r.top, b = r.bottom, l = r.left, rt = r.right;
      for (var p = stage.parentElement; p && p !== document.documentElement; p = p.parentElement) {
        var cs = getComputedStyle(p); if (cs.overflowX === 'visible' && cs.overflowY === 'visible') continue;
        var q = p.getBoundingClientRect(); t = Math.max(t, q.top); b = Math.min(b, q.bottom); l = Math.max(l, q.left); rt = Math.min(rt, q.right);
      }
      t = Math.max(t, 0); b = Math.min(b, window.innerHeight); l = Math.max(l, 0); rt = Math.min(rt, window.innerWidth);
      return (b - t) * (rt - l) >= 0.25 * r.width * r.height;
    }
    function sync() {
      if (destroyed) return;
      var on = active();
      anims(stage).forEach(function (a) { if (!on && a.playState === 'running') a.pause(); else if (on && a.playState === 'paused') a.play(); });
      if (on && pending) start();
    }
    function start() {
      // The Mascot child loads asynchronously; wait for its parts with a MutationObserver (no polling, no time limit).
      if (!ready(stage)) {
        if (!mo) { mo = new MutationObserver(function () { if (ready(stage)) { mo.disconnect(); mo = null; sync(); } }); mo.observe(stage, { childList: true, subtree: true }); }
        return;
      }
      pending = false; clearTimeout(expT); play(stage, id);
    }
    var io = new IntersectionObserver(function (es) { visible = es[es.length - 1].isIntersecting; sync(); }, { threshold: 0.25 });
    io.observe(stage);
    var onVis = function () { sync(); };
    var onMq = function () { if (mq.matches) { pending = false; stop(stage); } };
    document.addEventListener('visibilitychange', onVis);
    mq && mq.addEventListener('change', onMq);
    function arm() { if (opts.expire) { clearTimeout(expT); expT = setTimeout(function () { pending = false; }, opts.expire); } }
    if (pending) arm();
    var api = {
      stage: stage, id: id,
      play: function () { if (destroyed) return; pending = true; arm(); if (!visible) visible = inView(); sync(); },
      stop: function () { pending = false; stop(stage); },
      destroy: function () {
        destroyed = true; pending = false; clearTimeout(expT); if (mo) { mo.disconnect(); mo = null; }
        io.disconnect(); document.removeEventListener('visibilitychange', onVis); mq && mq.removeEventListener('change', onMq);
        stop(stage);
        var i = live.indexOf(api); if (i >= 0) live.splice(i, 1);
      }
    };
    live.push(api);
    return api;
  }

  window.TallyMotion = { log: log, controllers: live, play: play, stop: stop, controller: controller, reduced: reduced, anims: anims, easing: E };
})();
