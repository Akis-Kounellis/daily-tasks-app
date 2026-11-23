/* Daily Tasks shared core.
   One data model and one set of business rules for both platform prototypes (iOS and Android).
   The two pages only differ in their interface layer; everything here is platform-neutral.
   No dependencies. Exposes window.DailyTasksCore. */
(function () {
  'use strict';
  if (window.DailyTasksCore) return;

  var SCHEMA = 1;

  // ---------------------------------------------------------------------------
  // Dates. Due dates are calendar days stored as "YYYY-MM-DD" keys in local time;
  // createdAt / completedAt are Date objects in memory and ISO strings in storage.
  // ---------------------------------------------------------------------------
  var WD = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  var MO = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

  function pad(n) { return String(n).padStart(2, '0'); }
  function keyOf(d) { return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()); }
  function fromKey(k) { var p = k.split('-').map(Number); return new Date(p[0], p[1] - 1, p[2]); }
  function today() { var n = new Date(); return new Date(n.getFullYear(), n.getMonth(), n.getDate()); }
  function addDays(d, n) { return new Date(d.getFullYear(), d.getMonth(), d.getDate() + n); }
  function todayKey() { return keyOf(today()); }
  /** Whole days from today to the key's day (negative = past). */
  function diff(k) { return Math.round((fromKey(k) - today()) / 864e5); }
  /** "Sat, Nov 7", plus the year when it is not the current year. */
  function short(k) {
    var d = fromKey(k);
    return WD[d.getDay()] + ', ' + MO[d.getMonth()] + ' ' + d.getDate() + (d.getFullYear() !== new Date().getFullYear() ? ', ' + d.getFullYear() : '');
  }
  function rel(k) { var n = diff(k); return n === 0 ? 'Today' : n === 1 ? 'Tomorrow' : n === -1 ? 'Yesterday' : short(k); }
  function dateText(d) { return short(keyOf(d)); }
  function longToday() { return today().toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' }); }
  function monthLabel(k) { return fromKey(k).toLocaleDateString('en-US', { month: 'long', year: 'numeric' }); }
  function fullLabel(d) { return d.toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric', year: 'numeric' }); }

  // ---------------------------------------------------------------------------
  // Tasks
  // ---------------------------------------------------------------------------
  var LIMITS = { title: 80, notes: 500 };

  function newId() { return 't' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6); }

  function makeTask(fields) {
    return {
      id: newId(),
      title: fields.title.trim(),
      notes: (fields.notes || '').trim(),
      due: fields.due || null,
      done: false,
      completedAt: null,
      createdAt: new Date()
    };
  }

  /** The demo's starting list, relative to today so it always reads naturally. */
  function sampleTasks() {
    var t = today(), k = function (n) { return keyOf(addDays(t, n)); }, c = function (n) { return addDays(t, n); };
    return [
      { id: 't1', title: 'Submit Q4 budget draft to Priya', notes: 'Include the revised travel line items and the two vendor quotes from Tuesday.', due: k(0), done: false, completedAt: null, createdAt: c(-3) },
      { id: 't2', title: 'Renew car registration', notes: 'Online at the DMV portal. Have the insurance card and current mileage ready.', due: k(-2), done: false, completedAt: null, createdAt: c(-9) },
      { id: 't3', title: 'Review pull request #482', notes: 'Auth token refresh: check the edge cases for expired sessions.', due: k(0), done: false, completedAt: null, createdAt: c(-1) },
      { id: 't4', title: 'Book dentist appointment', notes: 'Dr. Alvarez’s office. Ask about Saturday morning slots.', due: k(1), done: false, completedAt: null, createdAt: c(-4) },
      { id: 't5', title: 'Prepare slides for Monday stand-up', notes: '', due: k(3), done: false, completedAt: null, createdAt: c(-2) },
      { id: 't6', title: 'Call Mom about Thanksgiving plans', notes: '', due: null, done: false, completedAt: null, createdAt: c(-6) },
      { id: 't7', title: 'Pick up dry cleaning', notes: 'Ticket #2291: two shirts and the navy blazer.', due: k(0), done: true, completedAt: c(0), createdAt: c(-2) },
      { id: 't8', title: 'Order replacement water filter', notes: '', due: k(-1), done: true, completedAt: c(-1), createdAt: c(-5) }
    ];
  }

  /** "Today's tasks" for the All done card: due today, or overdue and still open or completed today. */
  function todaySet(tasks) {
    return tasks.filter(function (t) {
      if (!t.due) return false;
      var n = diff(t.due);
      if (n === 0) return true;
      return n < 0 && (!t.done || (t.completedAt && diff(keyOf(t.completedAt)) === 0));
    });
  }

  /** Open tasks due after today or without a date. */
  function laterOpenCount(tasks) {
    return tasks.filter(function (x) { return !x.done && (!x.due || diff(x.due) > 0); }).length;
  }

  function sortActive(a, b) {
    if (a.due && b.due) return a.due < b.due ? -1 : a.due > b.due ? 1 : a.createdAt - b.createdAt;
    if (a.due) return -1;
    if (b.due) return 1;
    return a.createdAt - b.createdAt;
  }

  function bucket(t) {
    if (!t.due) return 'nodate';
    var s = Math.sign(diff(t.due));
    return s < 0 ? 'overdue' : s === 0 ? 'today' : 'upcoming';
  }

  /**
   * Sections for the Today list. `settling` holds ids of just-completed tasks that stay in their
   * open section (struck through) for a moment. `labels` lets each platform use its own casing.
   */
  function sections(tasks, filter, settling, labels) {
    settling = settling || {};
    var out = [];
    if (filter !== 'completed') {
      var active = tasks.filter(function (t) { return !t.done || settling[t.id]; }).sort(sortActive);
      ['overdue', 'today', 'upcoming', 'nodate'].forEach(function (key) {
        var items = active.filter(function (t) { return bucket(t) === key; });
        if (items.length) out.push({ key: key, label: labels[key], items: items });
      });
    }
    if (filter !== 'active') {
      var done = tasks.filter(function (t) { return t.done && !settling[t.id]; })
        .sort(function (a, b) { return (b.completedAt || 0) - (a.completedAt || 0); });
      if (done.length) out.push({ key: 'done', label: labels.done, items: done });
    }
    return out;
  }

  function counts(tasks) {
    var done = tasks.filter(function (t) { return t.done; }).length;
    return { total: tasks.length, done: done, open: tasks.length - done };
  }

  /** Row subtitle: completion, due status, or the notes. */
  function meta(t) {
    var n = t.due ? diff(t.due) : null, overdue = !t.done && n !== null && n < 0;
    if (t.done) {
      var c = diff(keyOf(t.completedAt || today()));
      return { text: c === 0 ? 'Completed today' : c === -1 ? 'Completed yesterday' : 'Completed ' + short(keyOf(t.completedAt)), icon: 'check', overdue: false };
    }
    if (overdue) return { text: n === -1 ? 'Due yesterday' : 'Due ' + (-n) + ' days ago', icon: 'calendar', overdue: true };
    if (n !== null && n > 0) return { text: n === 1 ? 'Tomorrow' : short(t.due), icon: 'calendar', overdue: false };
    if (t.notes) return { text: t.notes, icon: null, overdue: false };
    return null;
  }

  function isOverdue(t) { return !t.done && !!t.due && diff(t.due) < 0; }

  function emptyState(tasks, filter) {
    if (!tasks.length) return 'none';
    if (filter === 'active') return 'caughtUp';
    return 'noneCompleted';
  }

  function allDoneMessage(tasks) {
    var later = laterOpenCount(tasks);
    return later ? 'Nice work. ' + later + (later === 1 ? ' task is' : ' tasks are') + ' still coming up.' : 'Nice work. Enjoy the rest of your day.';
  }

  function filterAnnouncement(tasks, filter) {
    var n = filter === 'all' ? tasks.length : tasks.filter(function (t) { return filter === 'active' ? !t.done : t.done; }).length;
    var noun = n === 1 ? 'task' : 'tasks';
    return filter === 'all' ? 'Showing all ' + n + ' ' + noun : 'Showing ' + n + ' ' + filter + ' ' + noun;
  }

  // ---------------------------------------------------------------------------
  // Form rules (shared by New task and Edit task on both platforms)
  // ---------------------------------------------------------------------------
  function blankForm() { return { title: '', notes: '', due: 'today', customKey: null, origDue: null, submitted: false, saving: false, saveError: false }; }
  function formFor(task) { return Object.assign(blankForm(), { title: task.title, notes: task.notes, due: modeFor(task.due), customKey: task.due, origDue: task.due }); }
  function dueKey(f) {
    if (f.due === 'none') return null;
    if (f.due === 'today') return todayKey();
    if (f.due === 'tomorrow') return keyOf(addDays(today(), 1));
    return f.customKey;
  }
  function modeFor(k) { if (!k) return 'none'; var n = diff(k); return n === 0 ? 'today' : n === 1 ? 'tomorrow' : 'custom'; }
  /** Title is required; a picked date can't be in the past unless it is the task's existing date. */
  function validate(f) {
    var k = f.due === 'custom' ? f.customKey : null;
    return { title: !f.title.trim(), date: !!k && k < todayKey() && k !== f.origDue };
  }
  function formDirty(f, task) {
    if (!task) return !!(f.title.trim() || f.notes.trim());
    return f.title !== task.title || f.notes !== task.notes || dueKey(f) !== task.due;
  }

  // ---------------------------------------------------------------------------
  // Storage: one localStorage entry per platform, so each prototype is independent.
  // Falls back to memory when storage is blocked (some private modes and embeds).
  // ---------------------------------------------------------------------------
  function storageAvailable() {
    try { var k = '__dt_probe__'; localStorage.setItem(k, '1'); localStorage.removeItem(k); return true; } catch (e) { return false; }
  }

  function serialize(tasks) {
    return JSON.stringify({
      schema: SCHEMA,
      savedAt: new Date().toISOString(),
      tasks: tasks.map(function (t) {
        return { id: t.id, title: t.title, notes: t.notes, due: t.due, done: t.done,
          completedAt: t.completedAt ? new Date(t.completedAt).toISOString() : null,
          createdAt: new Date(t.createdAt).toISOString() };
      })
    });
  }

  // Throws only when the file itself is unreadable. A task without a text id or title is skipped and counted, so one
  // damaged entry doesn't cost the others (UAT D-08).
  function revive(raw) {
    var data = JSON.parse(raw);
    if (!data || data.schema !== SCHEMA || !Array.isArray(data.tasks)) throw new Error('Unsupported data');
    var tasks = [], skipped = 0;
    data.tasks.forEach(function (t) {
      if (!t || typeof t.id !== 'string' || typeof t.title !== 'string') { skipped++; return; }
      tasks.push({ id: t.id, title: t.title, notes: t.notes || '', due: /^\d{4}-\d{2}-\d{2}$/.test(t.due || '') ? t.due : null,
        done: !!t.done, completedAt: t.completedAt ? new Date(t.completedAt) : null, createdAt: new Date(t.createdAt || Date.now()) });
    });
    return { tasks: tasks, skipped: skipped };
  }

  /**
   * createStore('ios' | 'android')
   *   load()  -> { tasks, status: 'saved' | 'sample' | 'partial' (with skipped) | 'recovered' | 'memory' }
   *   save(tasks), reset() -> sample tasks, onExternalChange(cb) for other tabs
   * Preference keys are passed in so each page keeps the names its boot script reads.
   */
  function createStore(platform, prefKeys) {
    var key = 'dailyTasks.' + platform + '.tasks';
    var persistent = storageAvailable();
    return {
      key: key,
      persistent: persistent,
      load: function () {
        if (!persistent) return { tasks: sampleTasks(), status: 'memory' };
        var raw = localStorage.getItem(key);
        if (!raw) { var fresh = sampleTasks(); this.save(fresh); return { tasks: fresh, status: 'sample' }; }
        try {
          var r = revive(raw);
          if (!r.skipped) return { tasks: r.tasks, status: 'saved' };
          // Some tasks were damaged: keep the original as a backup, then keep the readable ones.
          try { localStorage.setItem(key + '.unreadable', raw); } catch (e2) {}
          if (!r.tasks.length) throw new Error('No readable tasks');
          this.save(r.tasks); return { tasks: r.tasks, status: 'partial', skipped: r.skipped };
        } catch (e) {
          try { localStorage.setItem(key + '.unreadable', raw); } catch (e2) {}
          var s = sampleTasks(); this.save(s); return { tasks: s, status: 'recovered' };
        }
      },
      save: function (tasks) {
        if (!persistent) return false;
        try { localStorage.setItem(key, serialize(tasks)); return true; } catch (e) { return false; }
      },
      /** Restores the demo's initial state: sample tasks, and the saved preferences cleared. */
      reset: function () {
        var s = sampleTasks();
        if (persistent) {
          try { (prefKeys || []).forEach(function (k) { localStorage.removeItem(k); }); } catch (e) {}
          this.save(s);
        }
        return s;
      },
      onExternalChange: function (cb) {
        var h = function (e) { if (e.key === key && e.newValue) { try { cb(revive(e.newValue).tasks); } catch (err) {} } };
        window.addEventListener('storage', h);
        return function () { window.removeEventListener('storage', h); };
      }
    };
  }

  /**
   * Presentation shell: on wide, tall enough windows the app is shown in a device frame (scaled down to fit
   * short windows); on phones, narrow windows and embeds it fills the viewport.
   */
  function shellLayout(winW, winH, device) {
    var wide = winW >= 640;
    var scale = Math.min(1, (winH - 112) / device.h);
    var frame = wide && scale >= 0.7;
    return { frame: frame, wide: wide, scale: frame ? Math.round(scale * 1000) / 1000 : 1 };
  }

  /**
   * Calls cb(dayKey) when the calendar day changes while the page stays open (UAT D-07): a timer for just after
   * local midnight, plus a check whenever the page is shown or focused again, since timers sleep in background tabs.
   */
  function onDayChange(cb) {
    var day = todayKey(), t = null;
    function check() { var k = todayKey(); if (k !== day) { day = k; cb(k); } }
    function arm() {
      clearTimeout(t);
      var n = new Date(), next = new Date(n.getFullYear(), n.getMonth(), n.getDate() + 1, 0, 0, 1);
      t = setTimeout(function () { check(); arm(); }, next - n);
    }
    function wake() { if (document.visibilityState !== 'hidden') { check(); arm(); } }
    arm();
    document.addEventListener('visibilitychange', wake);
    window.addEventListener('focus', wake);
    return function () { clearTimeout(t); document.removeEventListener('visibilitychange', wake); window.removeEventListener('focus', wake); };
  }

  /** ?state=loading|error|error-retry-fails|save-error|empty shows a state for review and screenshots. */
  function reviewState() {
    var s = new URLSearchParams(window.location.search).get('state');
    return { loading: 'Loading', error: 'Load error', 'error-retry-fails': 'Load error (retry fails)', 'save-error': 'Save error', empty: 'Empty list' }[s] || 'None';
  }

  window.DailyTasksCore = {
    SCHEMA: SCHEMA, LIMITS: LIMITS,
    date: { pad: pad, keyOf: keyOf, fromKey: fromKey, today: today, addDays: addDays, todayKey: todayKey, diff: diff,
      short: short, rel: rel, dateText: dateText, longToday: longToday, monthLabel: monthLabel, fullLabel: fullLabel },
    tasks: { makeTask: makeTask, sampleTasks: sampleTasks, todaySet: todaySet, laterOpenCount: laterOpenCount, sortActive: sortActive,
      bucket: bucket, sections: sections, counts: counts, meta: meta, isOverdue: isOverdue, emptyState: emptyState,
      allDoneMessage: allDoneMessage, filterAnnouncement: filterAnnouncement },
    form: { blank: blankForm, forTask: formFor, dueKey: dueKey, modeFor: modeFor, validate: validate, dirty: formDirty },
    createStore: createStore,
    onDayChange: onDayChange,
    shellLayout: shellLayout,
    reviewState: reviewState
  };
})();
