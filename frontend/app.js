/* TasteTrack — Cinematic Editorial Web Application
   Palette: Deep Forest Green (#173828), Charcoal (#141514), Warm Ivory (#F6F2E9), Terracotta (#E25A2B) */
(function () {
  'use strict';

  const MEALS = [
    { code: 'BREAKFAST', label: 'Breakfast' },
    { code: 'LUNCH', label: 'Lunch' },
    { code: 'SNACKS', label: 'Snacks' },
    { code: 'DINNER', label: 'Dinner' }
  ];

  const TAGS = [
    { code: 'LESS_QUANTITY', label: 'Less Quantity' },
    { code: 'TOO_SPICY', label: 'Too Spicy' },
    { code: 'NOT_FRESH', label: 'Not Fresh' },
    { code: 'HYGIENE_CONCERN', label: 'Hygiene Concern' },
    { code: 'LATE_SERVING', label: 'Late Serving' },
    { code: 'REPETITIVE_MENU', label: 'Repetitive Menu' },
    { code: 'OTHER', label: 'Other' }
  ];

  const STATUSES = ['OPEN', 'ACKNOWLEDGED', 'IN_PROGRESS', 'RESOLVED', 'REOPENED'];

  const API_BASE = (window.TASTETRACK_API_BASE || '').replace(/\/+$/, '');
  let authToken = sessionStorage.getItem('tt_session_token') || '';

  const state = {
    boot: null,
    page: 'login',
    authRole: 'STUDENT',
    theme: localStorage.getItem('tt_theme') || 'dark',
    selectedPostId: null,
    prefillMeal: null,
    feedQuery: { q: '', meal: 'ALL', status: 'ALL', tag: 'ALL', date: '', sort: 'NEWEST', page: 1 },
    expandedFeedComments: {},
    drawerOpen: false
  };

  function applyTheme(theme) {
    state.theme = theme === 'light' ? 'light' : 'dark';
    localStorage.setItem('tt_theme', state.theme);
    document.documentElement.setAttribute('data-theme', state.theme);
  }

  function toggleTheme() {
    applyTheme(state.theme === 'dark' ? 'light' : 'dark');
    render();
  }

  applyTheme(state.theme);

  const esc = (s) => String(s == null ? '' : s)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');

  const todayIso = () => new Date().toISOString().slice(0, 10);

  const fmtTime = (iso) => {
    if (!iso) return '—';
    const d = new Date(iso);
    if (isNaN(d.getTime())) return iso;
    return d.toLocaleString(undefined, { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
  };

  async function api(path, options = {}) {
    const url = /^https?:\/\//i.test(path) ? path : API_BASE + path;
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (authToken && !headers['Authorization']) {
      headers['Authorization'] = 'Bearer ' + authToken;
    }
    const res = await fetch(url, {
      credentials: 'include',
      ...options,
      headers
    });
    const text = await res.text();
    let data = {};
    try { data = text ? JSON.parse(text) : {}; } catch (_) { data = { error: text }; }
    if (!res.ok) throw new Error(data.error || ('Request failed (' + res.status + ')'));
    return data;
  }

  function toast(msg, type = 'info') {
    const c = document.getElementById('toast-container');
    const el = document.createElement('div');
    el.className = 'toast ' + type;
    el.innerHTML = `<span>${esc(msg)}</span><button style="background:none;border:none;color:inherit;cursor:pointer;font-weight:700;" aria-label="Dismiss">&times;</button>`;
    el.querySelector('button').onclick = () => el.remove();
    c.appendChild(el);
    setTimeout(() => el.remove(), 4200);
  }

  function openModal(title, bodyHtml, onMount) {
    const root = document.getElementById('modal-root');
    root.innerHTML = `
      <div class="modal-box">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px;padding-bottom:12px;border-bottom:1px solid var(--rule);">
          <h3 class="serif" style="font-size:26px;font-weight:600;">${esc(title)}</h3>
          <button class="btn btn-ghost btn-sm" id="modal-close-btn" aria-label="Close">&times;</button>
        </div>
        <div id="modal-body">${bodyHtml}</div>
      </div>`;
    root.classList.remove('hidden');
    document.getElementById('modal-close-btn').onclick = closeModal;
    root.onclick = (e) => { if (e.target === root) closeModal(); };
    if (onMount) onMount(root);
  }

  function closeModal() {
    const root = document.getElementById('modal-root');
    root.classList.add('hidden');
    root.innerHTML = '';
  }

  function icon(name, size = 16) {
    const paths = {
      logo: '<rect width="48" height="48" rx="10" fill="#E25A2B"/><path d="M13 24c0-6.075 4.925-11 11-11s11 4.925 11 11" stroke="#F6F2E9" stroke-width="3.2" stroke-linecap="round"/><path d="M11 27.5h26" stroke="#F6F2E9" stroke-width="3.2" stroke-linecap="round"/><path d="M18.5 33.5L22.2 37L29.8 30.2" stroke="#173828" stroke-width="3.4" stroke-linecap="round" stroke-linejoin="round"/>',
      menu: '<path d="M4 6h16M4 12h16M4 18h10"/>',
      bell: '<path d="M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>',
      logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/>',
      starFull: '<polygon points="12 2 15.1 8.3 22 9.3 17 14.1 18.2 21 12 17.7 5.8 21 7 14.1 2 9.3 8.9 8.3 12 2" fill="#F06A3B" stroke="#F06A3B"/>',
      starEmpty: '<polygon points="12 2 15.1 8.3 22 9.3 17 14.1 18.2 21 12 17.7 5.8 21 7 14.1 2 9.3 8.9 8.3 12 2" fill="none" stroke="#5A574E"/>',
      thumb: '<path d="M14 9V5a3 3 0 0 0-3-3l-4 9v11h11.3a2 2 0 0 0 2-1.7l1.4-9a2 2 0 0 0-2-2.3zM7 22H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2h3"/>',
      feed: '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>',
      plus: '<circle cx="12" cy="12" r="9"/><path d="M12 8v8M8 12h8"/>',
      arrow: '<path d="M5 12h14M13 5l7 7-7 7"/>',
      sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/>',
      moon: '<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>'
    };
    if (name === 'logo') return `<svg width="${size}" height="${size}" viewBox="0 0 48 48" fill="none">${paths.logo}</svg>`;
    return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${paths[name] || ''}</svg>`;
  }

  function statusBadge(status, label) {
    const cls = {
      OPEN: 'badge-open',
      ACKNOWLEDGED: 'badge-ack',
      IN_PROGRESS: 'badge-progress',
      RESOLVED: 'badge-resolved',
      REOPENED: 'badge-reopened',
      APPROVED: 'badge-resolved',
      PENDING: 'badge-open',
      REJECTED: 'badge-reopened',
      SUSPENDED: 'badge-reopened',
      REVOKED: 'badge-reopened'
    }[status] || 'badge-neutral';
    return `<span class="badge ${cls}">${esc(label || status)}</span>`;
  }

  function starsHtml(val, interactiveId = null) {
    let html = '<span class="star-row">';
    for (let i = 1; i <= 5; i++) {
      const filled = i <= val;
      if (interactiveId) {
        html += `<button type="button" class="star-btn" data-star-group="${interactiveId}" data-star-val="${i}" aria-label="${i} stars">${icon(filled ? 'starFull' : 'starEmpty', 21)}</button>`;
      } else {
        html += icon(filled ? 'starFull' : 'starEmpty', 14);
      }
    }
    html += `<span style="font-size:12px;font-weight:700;color:var(--text-muted);margin-left:5px;">${val}/5</span></span>`;
    return html;
  }

  function timelineHtml(status) {
    const steps = ['OPEN', 'ACKNOWLEDGED', 'IN_PROGRESS', 'RESOLVED'];
    const labels = ['Open', 'Acknowledged', 'In Progress', 'Resolved'];
    const curIdx = status === 'REOPENED' ? 0 : steps.indexOf(status);
    return `
      <div class="timeline">
        ${steps.map((st, idx) => {
          const cls = idx < curIdx ? 'done' : (idx === curIdx ? 'current' : '');
          return `
            <div class="timeline-step ${cls}">
              <div class="timeline-dot">${idx < curIdx ? '&#10003;' : (idx + 1)}</div>
              <div style="font-size:11px;font-weight:700;letter-spacing:0.04em;text-transform:uppercase;color:${idx <= curIdx ? 'var(--text-main)' : 'var(--text-muted)'};">${labels[idx]}</div>
            </div>`;
        }).join('')}
      </div>
      ${status === 'REOPENED' ? '<div class="badge badge-reopened">Reopened after resident reported issue recurrence</div>' : ''}`;
  }

  function svgTrendChart(points) {
    if (!points || !points.length) {
      return '<div class="empty-state"><p class="helper">No rating trend points recorded yet.</p></div>';
    }
    const w = 520, h = 210, pl = 34, pr = 20, pt = 24, pb = 34;
    const cw = w - pl - pr, ch = h - pt - pb;
    const coords = points.map((p, i) => {
      const x = points.length === 1 ? pl + cw / 2 : pl + (i / (points.length - 1)) * cw;
      const y = pt + ch - (p.averageOverall / 5) * ch;
      return { ...p, x, y };
    });
    const linePts = coords.map(c => `${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' ');
    const areaPts = coords.length > 1
      ? `${coords[0].x.toFixed(1)},${pt + ch} ${linePts} ${coords[coords.length - 1].x.toFixed(1)},${pt + ch}`
      : '';
    return `
      <svg viewBox="0 0 ${w} ${h}" style="width:100%;height:auto;display:block;">
        ${[0, 1, 2, 3, 4, 5].map(t => {
          const y = pt + ch - (t / 5) * ch;
          return `<line x1="${pl}" y1="${y}" x2="${w - pr}" y2="${y}" stroke="var(--rule)" stroke-dasharray="3 4"/>
                  <text x="10" y="${y + 4}" font-size="10" fill="var(--text-muted)">${t}</text>`;
        }).join('')}
        ${areaPts ? `<polygon points="${areaPts}" fill="rgba(240,106,59,0.16)"/>` : ''}
        ${coords.length > 1 ? `<polyline fill="none" stroke="var(--terracotta)" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" points="${linePts}"/>` : ''}
        ${coords.map((c, idx) => `
          <circle cx="${c.x}" cy="${c.y}" r="4.5" fill="var(--forest)" stroke="var(--paper)" stroke-width="2"/>
          <text x="${c.x}" y="${Math.max(12, c.y - 10)}" text-anchor="middle" font-size="10" font-weight="700" fill="var(--text-main)">${c.averageOverall.toFixed(1)} (n=${c.sampleSize})</text>
          ${(idx === 0 || idx === coords.length - 1 || coords.length <= 6 || idx % Math.ceil(coords.length / 5) === 0)
            ? `<text x="${c.x}" y="${h - 8}" text-anchor="middle" font-size="10" fill="var(--text-muted)">${esc(c.label.length > 10 ? c.label.slice(5) : c.label)}</text>` : ''}
        `).join('')}
      </svg>`;
  }

  function svgBarChart(items) {
    if (!items || !items.length) {
      return '<div class="empty-state"><p class="helper">No ratings recorded yet (n = 0).</p></div>';
    }
    const w = 520, h = 210, pl = 34, pr = 16, pt = 24, pb = 34;
    const cw = w - pl - pr, ch = h - pt - pb;
    const slot = cw / items.length;
    const bw = Math.min(44, Math.max(20, slot - 24));
    const palette = ['var(--terracotta)', 'var(--forest)', 'var(--gold-accent)', '#4EA8DE', 'var(--text-muted)'];
    return `
      <svg viewBox="0 0 ${w} ${h}" style="width:100%;height:auto;display:block;">
        ${[0, 1, 2, 3, 4, 5].map(t => {
          const y = pt + ch - (t / 5) * ch;
          return `<line x1="${pl}" y1="${y}" x2="${w - pr}" y2="${y}" stroke="var(--rule)" stroke-dasharray="3 4"/>
                  <text x="10" y="${y + 4}" font-size="10" fill="var(--text-muted)">${t}</text>`;
        }).join('')}
        ${items.map((it, i) => {
          const bh = Math.max(4, (it.value / 5) * ch);
          const x = pl + i * slot + (slot - bw) / 2;
          const y = pt + ch - bh;
          return `
            <rect x="${x}" y="${y}" width="${bw}" height="${bh}" rx="2" fill="${palette[i % palette.length]}"/>
            <text x="${x + bw / 2}" y="${y - 6}" text-anchor="middle" font-size="10.5" font-weight="700" fill="var(--text-main)">${it.value.toFixed(2)}</text>
            <text x="${x + bw / 2}" y="${h - 8}" text-anchor="middle" font-size="10" fill="var(--text-muted)">${esc(it.label)}</text>`;
        }).join('')}
      </svg>`;
  }

  // --- Bootstrap & Navigation ---
  async function bootstrap() {
    try {
      state.boot = await api('/api/bootstrap');
      if (!state.boot.session) {
        if (state.page !== 'register') state.page = 'login';
      } else if (state.boot.session.role === 'STUDENT' && state.boot.student.status !== 'APPROVED') {
        state.page = 'pending';
      } else if (['login', 'register', 'pending'].includes(state.page)) {
        state.page = state.boot.session.role === 'ADMIN' ? 'admin-dashboard' : 'student-dashboard';
      }
      render();
    } catch (e) {
      toast(e.message, 'error');
    }
  }

  function navigate(page, extra = {}) {
    Object.assign(state, extra);
    state.page = page;
    state.drawerOpen = false;
    render();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  function render() {
    const app = document.getElementById('app');
    if (!state.boot) {
      app.innerHTML = '<div style="padding:64px;max-width:760px;margin:0 auto;"><div class="skeleton"></div></div>';
      return;
    }
    if (state.page === 'login') {
      app.innerHTML = renderLoginPage();
      bindLoginEvents();
      return;
    }
    if (state.page === 'register') {
      app.innerHTML = renderRegisterPage();
      bindRegisterEvents();
      return;
    }
    if (state.page === 'pending') {
      app.innerHTML = renderPendingPage();
      bindPendingEvents();
      return;
    }

    const isAdmin = state.boot.session && state.boot.session.role === 'ADMIN';
    app.innerHTML = renderShell(isAdmin);
    bindShellEvents();
    loadPageContent();
  }

  // --- 1. Full-Screen Cinematic Login Experience ---
  function renderLoginPage() {
    const setup = state.boot.needsFirstRunSetup;
    const savedId = localStorage.getItem('tt_remember_id') || '';
    const savedRole = localStorage.getItem('tt_remember_role') || state.authRole;
    state.authRole = savedRole;

    return `
      <div class="cinema-login">
        <div class="cinema-bg" style="background-image:url('/images/hero-campus-dining.jpg');"></div>
        <div class="cinema-scrim"></div>

        <div class="cinema-hero-copy reveal">
          <div style="display:flex;align-items:center;gap:12px;margin-bottom:26px;">
            ${icon('logo', 38)}
            <div>
              <div class="sans-display" style="font-weight:800;font-size:18px;letter-spacing:0.02em;">TASTETRACK</div>
              <div class="eyebrow" style="color:var(--text-on-dark-muted);">Verified Campus Dining</div>
            </div>
          </div>

          <div class="eyebrow" style="color:#F7B977;">Issue 01 &mdash; Hostel Mess Accountability</div>
          <h1 class="cinema-title">
            Your Voice.<br><em>Better Food.</em><br>Better Living.
          </h1>
          <p style="font-size:16px;color:var(--text-on-dark-muted);max-width:520px;line-height:1.65;">
            An editorial, resident-verified platform where hostel students rate daily meals, surface shared concerns, and track official warden action with complete transparency.
          </p>

          <div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:18px;margin-top:34px;padding-top:24px;border-top:1px solid rgba(246,242,233,0.18);">
            <div>
              <div class="serif" style="font-size:28px;font-weight:700;color:#fff;">5-Metric</div>
              <div class="helper" style="color:var(--text-on-dark-muted);">Taste, Quality, Quantity, Hygiene &amp; Overall</div>
            </div>
            <div>
              <div class="serif" style="font-size:28px;font-weight:700;color:#fff;">In-Person</div>
              <div class="helper" style="color:var(--text-on-dark-muted);">Verified against official hostel register</div>
            </div>
            <div>
              <div class="serif" style="font-size:28px;font-weight:700;color:#fff;">Audited</div>
              <div class="helper" style="color:var(--text-on-dark-muted);">Mandatory notes before issue resolution</div>
            </div>
          </div>
        </div>

        <div class="cinema-auth-panel reveal">
          <div style="display:flex;justify-content:flex-end;margin-bottom:8px;">
            <button type="button" class="btn btn-outline btn-sm" id="auth-theme-toggle">
              ${icon(state.theme === 'dark' ? 'sun' : 'moon', 14)} ${state.theme === 'dark' ? 'Light Mode' : 'Dark Mode'}
            </button>
          </div>
          ${setup ? `
            <div class="eyebrow" style="color:var(--terracotta);margin-bottom:8px;">First-Run Initialization</div>
            <h2 class="serif" style="font-size:32px;font-weight:600;margin-bottom:6px;">Set Up Hostel Console</h2>
            <p class="helper" style="margin-bottom:18px;">Create the initial administrator account or load the clearly labelled fictional demo dataset.</p>
            <form id="setup-form">
              <div class="grid-form-2">
                <div class="field"><label>Admin Username</label><input class="input" name="username" required placeholder="warden.cedar"/></div>
                <div class="field"><label>Full Name</label><input class="input" name="fullName" required placeholder="Dr. Kavita Rao"/></div>
                <div class="field"><label>Hostel Code</label><input class="input" name="hostelCode" required placeholder="CEDAR"/></div>
                <div class="field"><label>Hostel Name</label><input class="input" name="hostelName" required placeholder="Cedar Hall"/></div>
              </div>
              <div class="field"><label>Hostel Location</label><input class="input" name="hostelLocation" placeholder="North Campus"/></div>
              <div class="grid-form-2">
                <div class="field"><label>Password</label><input class="input" type="password" name="password" required placeholder="8+ chars, A-z + 0-9"/></div>
                <div class="field"><label>Confirm Password</label><input class="input" type="password" name="confirmPassword" required/></div>
              </div>
              <button type="submit" class="btn btn-primary btn-block">Create Initial Administrator</button>
            </form>
            <div style="text-align:center;margin:14px 0;font-size:12px;color:var(--text-muted);">or</div>
            <button type="button" id="seed-demo-btn" class="btn btn-secondary btn-block">Load Fictional Demo Dataset</button>
          ` : `
            <div class="eyebrow" style="color:var(--forest);margin-bottom:6px;">Resident &amp; Warden Access</div>
            <h2 class="serif" style="font-size:34px;font-weight:600;margin-bottom:16px;">Sign In to TasteTrack</h2>
            <div class="role-tabs">
              <button type="button" data-role="STUDENT" class="${state.authRole === 'STUDENT' ? 'active' : ''}">Student Resident</button>
              <button type="button" data-role="ADMIN" class="${state.authRole === 'ADMIN' ? 'active' : ''}">Hostel Admin</button>
            </div>
            <form id="login-form">
              <div class="field">
                <label id="login-id-label">${state.authRole === 'ADMIN' ? 'Admin Username' : 'Student ID'}</label>
                <input class="input" id="login-id" required value="${esc(savedId)}" placeholder="${state.authRole === 'ADMIN' ? 'warden.cedar' : 'DEMO-CS-101'}"/>
              </div>
              <div class="field">
                <label>Password</label>
                <div class="input-pw-wrap">
                  <input class="input" type="password" id="login-pw" required placeholder="Enter password"/>
                  <button type="button" class="pw-toggle" id="pw-eye-btn">Show</button>
                </div>
              </div>
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:20px;">
                <label style="display:flex;align-items:center;gap:7px;font-size:12.5px;cursor:pointer;">
                  <input type="checkbox" id="remember-me" ${savedId ? 'checked' : ''}/> Remember me
                </label>
                <span class="helper">PBKDF2 protected</span>
              </div>
              <button type="submit" class="btn btn-primary btn-block">Enter Platform ${icon('arrow', 15)}</button>
            </form>
            <div style="margin-top:18px;padding-top:14px;border-top:1px solid var(--rule);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
              <span class="helper">New hostel student?</span>
              <button type="button" class="btn btn-outline btn-sm" id="go-register">Register Student ID</button>
            </div>
            <div style="margin-top:14px;padding:10px 12px;background:rgba(46,139,96,0.16);border-left:2px solid var(--forest);font-size:11.5px;color:var(--text-main);">
              <b>Demo accounts:</b> Student <code>DEMO-CS-101</code> / <code>Student123</code> &bull; Admin <code>warden.cedar</code> / <code>CedarAdmin123</code>
            </div>
          `}
        </div>
      </div>`;
  }

  function bindLoginEvents() {
    const themeBtn = document.getElementById('auth-theme-toggle');
    if (themeBtn) themeBtn.onclick = toggleTheme;
    const setupForm = document.getElementById('setup-form');
    if (setupForm) {
      setupForm.onsubmit = async (e) => {
        e.preventDefault();
        const body = Object.fromEntries(new FormData(setupForm).entries());
        try {
          await api('/api/setup-admin', { method: 'POST', body: JSON.stringify(body) });
          toast('Initial administrator created! Sign in now.', 'success');
          await bootstrap();
        } catch (err) { toast(err.message, 'error'); }
      };
      document.getElementById('seed-demo-btn').onclick = async () => {
        try {
          await api('/api/seed-demo', { method: 'POST', body: '{}' });
          toast('Fictional demo dataset loaded!', 'success');
          await bootstrap();
        } catch (err) { toast(err.message, 'error'); }
      };
      return;
    }

    document.querySelectorAll('.role-tabs button').forEach(btn => {
      btn.onclick = () => {
        state.authRole = btn.dataset.role;
        document.querySelectorAll('.role-tabs button').forEach(b => b.classList.toggle('active', b === btn));
        document.getElementById('login-id-label').textContent = state.authRole === 'ADMIN' ? 'Admin Username' : 'Student ID';
        document.getElementById('login-id').placeholder = state.authRole === 'ADMIN' ? 'warden.cedar' : 'DEMO-CS-101';
      };
    });

    const eye = document.getElementById('pw-eye-btn');
    const pwInput = document.getElementById('login-pw');
    eye.onclick = () => {
      const show = pwInput.type === 'password';
      pwInput.type = show ? 'text' : 'password';
      eye.textContent = show ? 'Hide' : 'Show';
    };

    document.getElementById('go-register').onclick = () => navigate('register');

    document.getElementById('login-form').onsubmit = async (e) => {
      e.preventDefault();
      const id = document.getElementById('login-id').value.trim();
      const pw = pwInput.value;
      const remember = document.getElementById('remember-me').checked;
      try {
        state.boot = await api('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({ identifier: id, password: pw, role: state.authRole })
        });
        if (state.boot.sessionToken) {
          authToken = state.boot.sessionToken;
          sessionStorage.setItem('tt_session_token', authToken);
        }
        if (remember) {
          localStorage.setItem('tt_remember_id', id);
          localStorage.setItem('tt_remember_role', state.authRole);
        } else {
          localStorage.removeItem('tt_remember_id');
          localStorage.removeItem('tt_remember_role');
        }
        toast('Welcome back, ' + state.boot.session.displayName, 'success');
        if (state.boot.session.role === 'ADMIN') navigate('admin-dashboard');
        else if (state.boot.student.status !== 'APPROVED') navigate('pending');
        else navigate('student-dashboard');
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  // --- 2. Split-Composition Registration Page ---
  function renderRegisterPage() {
    const hostels = state.boot.hostels || [];
    return `
      <div class="split-register">
        <div class="split-photo-pane">
          <img src="/images/campus-courtyard.jpg" alt="Indian college hostel courtyard" />
          <div class="split-photo-scrim"></div>
          <div style="position:relative;z-index:2;display:flex;align-items:center;gap:10px;">
            ${icon('logo', 32)}
            <span class="sans-display" style="font-weight:800;font-size:16px;">TASTETRACK</span>
          </div>
          <div style="position:relative;z-index:2;">
            <div class="eyebrow" style="color:#F59D7D;margin-bottom:10px;">Verified Community Access</div>
            <h1 class="serif" style="font-size:44px;line-height:1.02;color:#fff;margin-bottom:14px;">
              Every voice verified at your hostel table.
            </h1>
            <p style="color:var(--text-on-dark-muted);max-width:400px;">
              Registrations start in Pending status. Your Hostel Administrator verifies your Student ID against the resident register and confirms your identity in person.
            </p>
          </div>
        </div>

        <div class="split-form-pane">
          <div style="width:100%;max-width:520px;" class="reveal">
            <div class="eyebrow" style="color:var(--terracotta);margin-bottom:8px;">01 / New Resident</div>
            <h2 class="serif" style="font-size:38px;font-weight:600;margin-bottom:8px;">Register Your Student ID</h2>
            <p class="helper" style="margin-bottom:24px;">Student ID alone does not grant posting rights until approved by your warden.</p>

            <form id="reg-form">
              <div class="grid-form-2">
                <div class="field"><label>Full Name</label><input class="input" name="fullName" required placeholder="Meera Iyer"/></div>
                <div class="field"><label>Student ID</label><input class="input" name="studentId" required placeholder="DEMO-CS-104"/></div>
                <div class="field">
                  <label>Hostel</label>
                  <select class="select" name="hostelId" required>
                    ${hostels.map(h => `<option value="${esc(h.id)}">${esc(h.name)} (${esc(h.code)})</option>`).join('')}
                  </select>
                </div>
                <div class="field"><label>Room Number</label><input class="input" name="roomNumber" required placeholder="C-405"/></div>
                <div class="field"><label>Password</label><input class="input" type="password" name="password" required placeholder="8+ chars, A-z + 0-9"/></div>
                <div class="field"><label>Confirm Password</label><input class="input" type="password" name="confirmPassword" required/></div>
              </div>
              <div style="display:flex;gap:12px;margin-top:10px;">
                <button type="button" id="back-login-btn" class="btn btn-outline" style="flex:1;">Back to Sign In</button>
                <button type="submit" class="btn btn-primary" style="flex:1.4;">Submit Registration</button>
              </div>
            </form>
          </div>
        </div>
      </div>`;
  }

  function bindRegisterEvents() {
    document.getElementById('back-login-btn').onclick = () => navigate('login');
    document.getElementById('reg-form').onsubmit = async (e) => {
      e.preventDefault();
      const body = Object.fromEntries(new FormData(e.target).entries());
      try {
        const created = await api('/api/auth/register', { method: 'POST', body: JSON.stringify(body) });
        toast(`Account registered for ${created.studentId}! Status: Pending verification.`, 'success');
        navigate('login');
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  // --- Pending Verification Page ---
  function renderPendingPage() {
    const s = state.boot.student;
    const isPending = s.status === 'PENDING';
    return `
      <div class="split-register">
        <div class="split-photo-pane">
          <img src="/images/campus-courtyard.jpg" alt="Hostel courtyard" />
          <div class="split-photo-scrim"></div>
          <div style="position:relative;z-index:2;display:flex;justify-content:space-between;align-items:center;">
            <span class="sans-display" style="font-weight:800;">TASTETRACK</span>
            <button class="btn btn-outline-light btn-sm" id="pending-logout">${icon('logout', 14)} Logout</button>
          </div>
          <div style="position:relative;z-index:2;">
            ${statusBadge(s.status, s.statusLabel)}
            <h1 class="serif" style="font-size:44px;color:#fff;margin:14px 0 10px;line-height:1.04;">
              ${isPending ? 'Awaiting In-Person Verification.' : 'Community Access Restricted.'}
            </h1>
            <p style="color:var(--text-on-dark-muted);max-width:420px;">
              ${isPending
                ? 'Please bring your physical college ID to your Hostel Administrator office to complete resident verification.'
                : esc(s.statusReason || 'Your account cannot access community features.')}
            </p>
          </div>
        </div>

        <div class="split-form-pane">
          <div style="width:100%;max-width:500px;" class="reveal">
            <div class="eyebrow" style="color:var(--forest);margin-bottom:8px;">Verification Progress</div>
            <h2 class="serif" style="font-size:34px;margin-bottom:20px;">Account Status Details</h2>

            <div class="timeline" style="margin-bottom:26px;">
              <div class="timeline-step done"><div class="timeline-dot">&#10003;</div><div class="helper">Registered</div></div>
              <div class="timeline-step current"><div class="timeline-dot">2</div><div class="helper">${esc(s.statusLabel)}</div></div>
              <div class="timeline-step"><div class="timeline-dot">3</div><div class="helper">Community Access</div></div>
            </div>

            <div class="ed-card" style="margin-bottom:20px;">
              <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                <div><div class="eyebrow helper">Student Name</div><div style="font-weight:600;">${esc(s.fullName)}</div></div>
                <div><div class="eyebrow helper">Student ID</div><div style="font-weight:600;">${esc(s.studentId)}</div></div>
                <div><div class="eyebrow helper">Hostel</div><div style="font-weight:600;">${esc(state.boot.hostelName)}</div></div>
                <div><div class="eyebrow helper">Room Number</div><div style="font-weight:600;">${esc(s.roomNumber)}</div></div>
              </div>
              <div style="margin-top:14px;padding-top:12px;border-top:1px solid var(--rule);" class="helper">
                ${esc(s.statusReason || 'Pending hostel administrator review.')}
              </div>
            </div>

            <button class="btn btn-primary btn-block" id="pending-refresh">Check Verification Status</button>
          </div>
        </div>
      </div>`;
  }

  function bindPendingEvents() {
    document.getElementById('pending-refresh').onclick = bootstrap;
    document.getElementById('pending-logout').onclick = logout;
  }

  async function logout() {
    try {
      await api('/api/auth/logout', { method: 'POST', body: '{}' });
    } catch (_) { /* ignore */ }
    authToken = '';
    sessionStorage.removeItem('tt_session_token');
    state.boot = null;
    state.page = 'login';
    await bootstrap();
  }

  // --- Floating Glass Navigation Shell ---
  function renderShell(isAdmin) {
    const sess = state.boot.session;
    const links = isAdmin ? [
      { id: 'admin-dashboard', label: 'Overview' },
      { id: 'admin-verify', label: 'Verification' },
      { id: 'admin-residents', label: 'Residents' },
      { id: 'admin-complaints', label: 'Complaints' },
      { id: 'admin-moderation', label: 'Moderation' },
      { id: 'daily-menu', label: 'Menus' },
      { id: 'admin-reports', label: 'Analytics' },
      { id: 'admin-settings', label: 'Settings' }
    ] : [
      { id: 'student-dashboard', label: 'Home' },
      { id: 'community-feed', label: 'Community Feed' },
      { id: 'submit-feedback', label: 'Give Feedback' },
      { id: 'my-feedback', label: 'My Feedback' },
      { id: 'daily-menu', label: 'Daily Menu' },
      { id: 'student-profile', label: 'Profile' }
    ];

    return `
      <div class="app-frame ${isAdmin ? 'admin-theme' : ''}">
        <div class="glass-nav-wrap">
          <nav class="glass-nav">
            <div class="glass-brand" id="nav-brand-home">
              ${icon('logo', 30)}
              <div>
                <div class="sans-display" style="font-weight:800;font-size:14px;letter-spacing:0.04em;">TASTETRACK</div>
                <div style="font-size:10px;opacity:0.72;">${esc(sess.hostelName)}</div>
              </div>
            </div>

            <div class="glass-links">
              ${links.map(l => `<button class="glass-link ${state.page === l.id ? 'active' : ''}" data-nav="${l.id}">${esc(l.label)}</button>`).join('')}
            </div>

            <div class="glass-actions">
              <button class="glass-pill-btn" id="theme-toggle-btn" title="Switch Light/Dark Mode" aria-label="Toggle color theme">
                ${icon(state.theme === 'dark' ? 'sun' : 'moon', 14)}
                <span class="hide-sm">${state.theme === 'dark' ? 'Light' : 'Dark'}</span>
              </button>
              <button class="glass-pill-btn" id="notif-btn" aria-label="Notifications">${icon('bell', 14)}</button>
              <button class="glass-pill-btn" id="nav-logout-btn">${icon('logout', 14)} <span class="hide-sm">Sign Out</span></button>
              <button class="glass-pill-btn mobile-drawer-btn" id="open-drawer-btn" aria-label="Menu">${icon('menu', 16)}</button>
              <div id="topbar-popover" class="popover hidden"></div>
            </div>
          </nav>
        </div>

        ${state.drawerOpen ? `
          <div class="mobile-drawer" id="drawer-backdrop">
            <div class="mobile-drawer-panel">
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
                <span class="sans-display" style="font-weight:800;">NAVIGATION</span>
                <button class="btn btn-ghost btn-sm" style="color:#fff;" id="close-drawer-btn">&times;</button>
              </div>
              ${links.map(l => `<button class="glass-link ${state.page === l.id ? 'active' : ''}" style="text-align:left;padding:11px 14px;" data-nav="${l.id}">${esc(l.label)}</button>`).join('')}
              <div style="margin-top:auto;padding-top:14px;border-top:1px solid rgba(255,255,255,0.14);">
                <div style="font-weight:700;font-size:13px;">${esc(sess.displayName)}</div>
                <div style="font-size:11px;opacity:0.7;margin-bottom:10px;">${esc(sess.roleLabel)}</div>
                <button class="btn btn-outline-light btn-block btn-sm" style="margin-bottom:8px;" id="drawer-theme-btn">
                  ${icon(state.theme === 'dark' ? 'sun' : 'moon', 14)} Switch to ${state.theme === 'dark' ? 'Light' : 'Dark'} Mode
                </button>
                <button class="btn btn-primary btn-block btn-sm" id="drawer-logout">Sign Out</button>
              </div>
            </div>
          </div>` : ''}

        <main class="editorial-shell reveal" id="page-root">
          <div class="skeleton" style="height:280px;margin-bottom:20px;"></div>
          <div class="skeleton" style="height:160px;"></div>
        </main>
      </div>`;
  }

  function bindShellEvents() {
    document.querySelectorAll('[data-nav]').forEach(b => { b.onclick = () => navigate(b.dataset.nav); });
    document.getElementById('nav-brand-home').onclick = () => navigate(state.boot.session.role === 'ADMIN' ? 'admin-dashboard' : 'student-dashboard');
    document.getElementById('nav-logout-btn').onclick = logout;
    document.getElementById('theme-toggle-btn').onclick = toggleTheme;
    document.getElementById('open-drawer-btn').onclick = () => { state.drawerOpen = true; render(); };

    if (state.drawerOpen) {
      document.getElementById('close-drawer-btn').onclick = () => { state.drawerOpen = false; render(); };
      document.getElementById('drawer-backdrop').onclick = (e) => { if (e.target.id === 'drawer-backdrop') { state.drawerOpen = false; render(); } };
      document.getElementById('drawer-theme-btn').onclick = toggleTheme;
      document.getElementById('drawer-logout').onclick = logout;
    }

    const pop = document.getElementById('topbar-popover');
    document.getElementById('notif-btn').onclick = () => {
      pop.classList.toggle('hidden');
      if (!pop.classList.contains('hidden')) {
        pop.innerHTML = `<div class="eyebrow" style="color:var(--terracotta);margin-bottom:6px;">Hostel Scope</div>
          <p class="helper">Signed in as <b>${esc(state.boot.session.displayName)}</b> (${esc(state.boot.session.loginIdentifier)}) for <b>${esc(state.boot.hostelName)}</b>. Local single-computer prototype storage.</p>`;
      }
    };
  }

  async function loadPageContent() {
    const root = document.getElementById('page-root');
    try {
      switch (state.page) {
        case 'student-dashboard': await renderStudentDashboard(root); break;
        case 'community-feed': await renderCommunityFeed(root); break;
        case 'submit-feedback': await renderSubmitFeedback(root); break;
        case 'feedback-detail': await renderFeedbackDetail(root); break;
        case 'my-feedback': await renderMyFeedback(root); break;
        case 'daily-menu': await renderDailyMenu(root); break;
        case 'student-profile': await renderStudentProfile(root); break;
        case 'admin-dashboard': await renderAdminDashboard(root); break;
        case 'admin-verify': await renderAdminVerify(root); break;
        case 'admin-residents': await renderAdminResidents(root); break;
        case 'admin-complaints': await renderAdminComplaints(root); break;
        case 'admin-moderation': await renderAdminModeration(root); break;
        case 'admin-reports': await renderAdminReports(root); break;
        case 'admin-settings': await renderAdminSettings(root); break;
        default: root.innerHTML = '<p>Page not found</p>';
      }
    } catch (e) {
      root.innerHTML = `<div class="ed-card"><h3 style="color:var(--critical-fg);">Unable to load view</h3><p class="helper" style="margin-top:6px;">${esc(e.message)}</p></div>`;
    }
  }

  // --- 3. Student Dashboard (Cinematic Food Hero + Asymmetrical Editorial Grid) ---
  async function renderStudentDashboard(root) {
    const [menusRes, report, feedRes, myRes] = await Promise.all([
      api('/api/menus?date=' + todayIso()),
      api('/api/reports'),
      api('/api/feedback?sort=NEWEST'),
      api('/api/feedback/my')
    ]);

    const avgDisplay = report.totalFeedbackPosts ? report.overallAverageRating.toFixed(2) : '—';
    const topSupported = (report.mostSupportedConcerns || []).slice(0, 3);
    const recent = (feedRes.posts || []).slice(0, 4);

    root.innerHTML = `
      <section class="hero-banner">
        <img class="hero-banner-img" src="/images/indian-thali.jpg" alt="Indian hostel mess thali" />
        <div class="hero-banner-scrim"></div>
        <div class="hero-banner-left">
          <div class="eyebrow" style="color:#F7B977;">${esc(state.boot.hostelName)} &bull; Verified Resident</div>
          <h1 class="hero-headline">Good dining starts<br>with <em>${esc(state.boot.session.displayName.split(' ')[0])}'s</em> voice.</h1>
          <p style="color:var(--text-on-dark-muted);max-width:500px;margin-bottom:20px;">
            Your Voice. Better Food. Better Living. Rate today's mess meals or rally behind shared dining concerns.
          </p>
          <div style="display:flex;gap:10px;flex-wrap:wrap;">
            <button class="btn btn-primary" id="dash-give-fb">${icon('plus', 15)} Give Feedback</button>
            <button class="btn btn-outline-light" id="dash-go-feed">Explore Community Feed</button>
          </div>
        </div>
        <div class="hero-banner-right">
          <div class="ed-dark-glass" style="padding:22px;">
            <div class="eyebrow" style="color:#F7B977;margin-bottom:6px;">Hostel Satisfaction</div>
            <div style="display:flex;align-items:baseline;gap:10px;">
              <span class="serif" style="font-size:48px;font-weight:700;line-height:1;">${avgDisplay}</span>
              <span style="opacity:0.7;">/ 5.00</span>
            </div>
            <div style="font-size:12px;opacity:0.75;margin-top:6px;">Calculated from ${report.totalFeedbackPosts} original meal review(s)</div>
          </div>
        </div>
      </section>

      <section class="kpi-strip">
        <div class="kpi-cell">
          <div class="eyebrow helper">My Submissions</div>
          <div class="kpi-num" style="color:var(--forest);">${myRes.posts.length}</div>
          <div class="helper">1 original post per meal/day</div>
        </div>
        <div class="kpi-cell">
          <div class="eyebrow helper">Open Concerns</div>
          <div class="kpi-num" style="color:var(--terracotta);">${report.openComplaintCount}</div>
          <div class="helper">Active hostel issues</div>
        </div>
        <div class="kpi-cell">
          <div class="eyebrow helper">Resolved Issues</div>
          <div class="kpi-num">${report.resolvedComplaintCount}</div>
          <div class="helper">Closed with action notes</div>
        </div>
        <div class="kpi-cell">
          <div class="eyebrow helper">Warden Responses</div>
          <div class="kpi-num">${report.adminResponseCount}</div>
          <div class="helper">Official administrative replies</div>
        </div>
      </section>

      <div class="grid-asymmetric">
        <div>
          <div class="ed-section-head">
            <div><div class="eyebrow helper">01 / Daily Mess Schedule</div><h2>Today's Menu (${todayIso()})</h2></div>
            <button class="btn btn-outline btn-sm" id="dash-all-menus">Full Calendar</button>
          </div>

          <div class="ed-card" style="padding:0;overflow:hidden;margin-bottom:24px;">
            <div style="position:relative;height:150px;overflow:hidden;">
              <img src="/images/breakfast-poha-chai.jpg" alt="Indian breakfast poha and chai" style="width:100%;height:100%;object-fit:cover;"/>
              <div style="position:absolute;inset:0;background:linear-gradient(180deg,transparent,rgba(20,21,20,0.75));display:flex;align-items:flex-end;padding:16px 20px;color:#fff;">
                <span class="eyebrow">Freshly Prepared Meal Slots</span>
              </div>
            </div>
            <div style="padding:18px 22px;">
              ${menusRes.menus.length ? menusRes.menus.map(m => `
                <div style="padding:12px 0;border-bottom:1px solid var(--rule);display:flex;justify-content:space-between;align-items:center;gap:12px;">
                  <div>
                    <div class="sans-display" style="font-weight:700;font-size:14px;">${esc(m.mealLabel)}</div>
                    <div class="helper">${esc(m.dishes.join(' • '))}</div>
                  </div>
                  <button class="btn btn-outline btn-sm" data-rate-meal="${m.mealType}">Rate Meal</button>
                </div>`).join('')
                : '<p class="helper" style="padding:12px 0;">No menu published for today yet. You can still submit meal feedback.</p>'}
            </div>
          </div>

          <div class="ed-section-head">
            <div><div class="eyebrow helper">02 / Hostel Discourse</div><h2>Recent Community Posts</h2></div>
          </div>
          <div style="display:flex;flex-direction:column;gap:12px;">
            ${recent.length ? recent.map(p => `
              <div class="ed-card ed-card-hover ${p.positiveFeedback ? 'accent-positive' : 'accent-complaint'}" style="padding:18px 20px;cursor:pointer;" data-open-post="${p.id}">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:6px;">
                  <span class="helper">${esc(p.publicAuthorLabel)} &bull; ${esc(p.mealDate)} ${esc(p.mealLabel)}</span>
                  ${statusBadge(p.status, p.statusLabel)}
                </div>
                <div class="sans-display" style="font-weight:700;font-size:15px;margin-bottom:4px;">${esc(p.title)}</div>
                <div class="helper">${p.supportCount} supports &bull; ${p.commentCount} comments &bull; ${p.overallRating}/5</div>
              </div>`).join('') : '<div class="empty-state"><p class="helper">No community posts yet.</p></div>'}
          </div>
        </div>

        <div>
          <div class="ed-section-head">
            <div><div class="eyebrow helper">03 / Trajectory</div><h2>Weekly Food Ratings</h2></div>
          </div>
          <div class="ed-card" style="margin-bottom:24px;">
            ${svgTrendChart(report.weeklyTrends && report.weeklyTrends.length ? report.weeklyTrends : report.dailyTrends)}
          </div>

          <div class="ed-section-head">
            <div><div class="eyebrow helper">04 / Shared Concerns</div><h2>Most Supported</h2></div>
          </div>
          <div class="ed-card">
            ${topSupported.length ? topSupported.map(r => `
              <div style="padding:12px 0;border-bottom:1px solid var(--rule);display:flex;justify-content:space-between;align-items:center;gap:10px;cursor:pointer;" data-open-post="${r.postId}">
                <div>
                  <div style="font-weight:600;font-size:13.5px;">${esc(r.title)}</div>
                  <div class="helper">${esc(r.mealDate)} &bull; ${esc(r.mealLabel)} &bull; ${r.overallRating}/5</div>
                </div>
                <span class="badge badge-terra">${r.supportCount} supports</span>
              </div>`).join('') : '<p class="helper">No supported concerns yet.</p>'}
          </div>
        </div>
      </div>`;

    document.getElementById('dash-give-fb').onclick = () => navigate('submit-feedback');
    document.getElementById('dash-all-menus').onclick = () => navigate('daily-menu');
    document.getElementById('dash-go-feed').onclick = () => navigate('community-feed');
    root.querySelectorAll('[data-rate-meal]').forEach(b => {
      b.onclick = () => navigate('submit-feedback', { prefillMeal: { date: todayIso(), mealType: b.dataset.rateMeal } });
    });
    root.querySelectorAll('[data-open-post]').forEach(el => {
      el.onclick = () => navigate('feedback-detail', { selectedPostId: el.dataset.openPost });
    });
  }

  // --- 4. Community Feed (Editorial Cards) ---
  async function renderCommunityFeed(root) {
    const q = state.feedQuery;
    const params = new URLSearchParams();
    if (q.q) params.set('q', q.q);
    if (q.meal !== 'ALL') params.set('meal', q.meal);
    if (q.status !== 'ALL') params.set('status', q.status);
    if (q.tag !== 'ALL') params.set('tag', q.tag);
    if (q.date) params.set('date', q.date);
    params.set('sort', q.sort);

    const data = await api('/api/feedback?' + params.toString());
    const posts = data.posts || [];
    const perPage = 6;
    const totalPages = Math.max(1, Math.ceil(posts.length / perPage));
    if (q.page > totalPages) q.page = 1;
    const slice = posts.slice((q.page - 1) * perPage, q.page * perPage);
    const isStudent = state.boot.session.role === 'STUDENT';

    root.innerHTML = `
      <div class="ed-section-head">
        <div>
          <div class="eyebrow" style="color:var(--terracotta);">Hostel Dining Discourse</div>
          <h1 class="serif" style="font-size:42px;font-weight:600;">Community Feedback Feed</h1>
          <p class="helper">Verified residents only &bull; Student IDs &amp; rooms stay private &bull; Support votes remain separate from food ratings</p>
        </div>
        ${isStudent ? `<button class="btn btn-primary" id="feed-new-btn">${icon('plus', 15)} Submit Feedback</button>` : ''}
      </div>

      <div class="ed-card" style="margin-bottom:22px;padding:18px;">
        <div class="grid-4" style="gap:10px;margin-bottom:10px;">
          <input class="input" id="f-search" placeholder="Search dish, title, keywords..." value="${esc(q.q)}"/>
          <select class="select" id="f-meal">
            <option value="ALL">All Meals</option>
            ${MEALS.map(m => `<option value="${m.code}" ${q.meal === m.code ? 'selected' : ''}>${m.label}</option>`).join('')}
          </select>
          <select class="select" id="f-tag">
            <option value="ALL">All Issue Tags</option>
            ${TAGS.map(t => `<option value="${t.code}" ${q.tag === t.code ? 'selected' : ''}>${t.label}</option>`).join('')}
          </select>
          <select class="select" id="f-status">
            <option value="ALL">All Statuses</option>
            ${STATUSES.map(s => `<option value="${s}" ${q.status === s ? 'selected' : ''}>${s}</option>`).join('')}
          </select>
        </div>
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div style="display:flex;gap:10px;flex-wrap:wrap;">
            <input class="input" type="date" id="f-date" style="width:auto;" value="${esc(q.date)}"/>
            <select class="select" id="f-sort" style="width:auto;">
              <option value="NEWEST" ${q.sort === 'NEWEST' ? 'selected' : ''}>Latest First</option>
              <option value="MOST_SUPPORTED" ${q.sort === 'MOST_SUPPORTED' ? 'selected' : ''}>Most Supported</option>
              <option value="LOWEST_RATED" ${q.sort === 'LOWEST_RATED' ? 'selected' : ''}>Lowest Rated</option>
            </select>
          </div>
          <div style="display:flex;gap:8px;">
            <button class="btn btn-outline btn-sm" id="f-reset">Reset</button>
            <button class="btn btn-dark btn-sm" id="f-apply">Filter Feed</button>
          </div>
        </div>
      </div>

      <div style="display:flex;flex-direction:column;gap:16px;">
        ${slice.length ? slice.map(p => renderEditorialFeedCard(p, isStudent)).join('') : `
          <div class="empty-state">
            <h3 class="serif" style="font-size:26px;">No matching posts found</h3>
            <p class="helper" style="margin-top:6px;">Clear your filters or share your review of today's meal.</p>
          </div>`}
      </div>

      ${totalPages > 1 ? `
        <div style="display:flex;justify-content:center;align-items:center;gap:12px;margin-top:24px;">
          <button class="btn btn-outline btn-sm" id="pg-prev" ${q.page <= 1 ? 'disabled' : ''}>Previous</button>
          <span class="helper">Page ${q.page} of ${totalPages}</span>
          <button class="btn btn-outline btn-sm" id="pg-next" ${q.page >= totalPages ? 'disabled' : ''}>Next</button>
        </div>` : ''}`;

    if (isStudent && document.getElementById('feed-new-btn')) {
      document.getElementById('feed-new-btn').onclick = () => navigate('submit-feedback');
    }
    document.getElementById('f-apply').onclick = () => {
      q.q = document.getElementById('f-search').value.trim();
      q.meal = document.getElementById('f-meal').value;
      q.tag = document.getElementById('f-tag').value;
      q.status = document.getElementById('f-status').value;
      q.date = document.getElementById('f-date').value;
      q.sort = document.getElementById('f-sort').value;
      q.page = 1;
      loadPageContent();
    };
    document.getElementById('f-reset').onclick = () => {
      state.feedQuery = { q: '', meal: 'ALL', status: 'ALL', tag: 'ALL', date: '', sort: 'NEWEST', page: 1 };
      loadPageContent();
    };
    if (document.getElementById('pg-prev')) {
      document.getElementById('pg-prev').onclick = () => { q.page--; loadPageContent(); };
      document.getElementById('pg-next').onclick = () => { q.page++; loadPageContent(); };
    }
    root.querySelectorAll('[data-support-id]').forEach(btn => {
      btn.onclick = async () => {
        try {
          await api('/api/feedback/support', { method: 'POST', body: JSON.stringify({ postId: btn.dataset.supportId }) });
          loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    });
    root.querySelectorAll('[data-open-detail]').forEach(btn => {
      btn.onclick = () => navigate('feedback-detail', { selectedPostId: btn.dataset.openDetail });
    });
    root.querySelectorAll('[data-toggle-comments]').forEach(btn => {
      btn.onclick = async () => {
        const pid = btn.dataset.toggleComments;
        if (state.expandedFeedComments[pid]) {
          delete state.expandedFeedComments[pid];
          loadPageContent();
        } else {
          const detail = await api('/api/feedback/detail?id=' + encodeURIComponent(pid));
          state.expandedFeedComments[pid] = detail.comments || [];
          loadPageContent();
        }
      };
    });
    root.querySelectorAll('[data-inline-comment-form]').forEach(form => {
      form.onsubmit = async (e) => {
        e.preventDefault();
        const pid = form.dataset.inlineCommentForm;
        const body = form.querySelector('input').value;
        const hide = form.querySelector('[type=checkbox]').checked;
        try {
          await api('/api/comments', { method: 'POST', body: JSON.stringify({ postId: pid, parentCommentId: '', body, hideDisplayName: hide }) });
          const detail = await api('/api/feedback/detail?id=' + encodeURIComponent(pid));
          state.expandedFeedComments[pid] = detail.comments || [];
          toast('Comment posted.', 'success');
          loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    });
  }

  function renderEditorialFeedCard(p, isStudent) {
    const accent = p.positiveFeedback ? 'accent-positive' : (p.status === 'RESOLVED' ? 'accent-resolved' : 'accent-complaint');
    const expanded = state.expandedFeedComments[p.id];
    return `
      <article class="ed-card ed-card-hover ${accent}">
        <div style="display:flex;justify-content:space-between;align-items:flex-start;flex-wrap:wrap;gap:10px;margin-bottom:10px;">
          <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
            <span class="badge ${p.hideDisplayName ? 'badge-neutral' : 'badge-forest'}">
              ${p.hideDisplayName ? 'Verified Resident (Name Hidden)' : esc(p.publicAuthorLabel) + ' &bull; Verified'}
            </span>
            <span class="badge badge-terra">${esc(p.mealDate)} &bull; ${esc(p.mealLabel)}</span>
            ${p.selectedDish ? `<span class="badge badge-neutral">${esc(p.selectedDish)}</span>` : ''}
          </div>
          <div style="display:flex;gap:8px;align-items:center;">
            ${statusBadge(p.status, p.statusLabel)}
            ${p.hasAdminResponse ? '<span class="badge badge-ack">Official Reply</span>' : ''}
          </div>
        </div>

        <h3 class="serif" style="font-size:26px;font-weight:600;line-height:1.15;margin-bottom:8px;cursor:pointer;" data-open-detail="${p.id}">${esc(p.title)}</h3>
        <p style="margin-bottom:14px;color:var(--text-main);">${esc(p.description)}</p>

        <div style="display:flex;flex-wrap:wrap;gap:14px;align-items:center;margin-bottom:12px;">
          ${starsHtml(p.overallRating)}
          <span class="helper">Taste ${p.tasteRating} &bull; Quality ${p.qualityRating} &bull; Quantity ${p.quantityRating} &bull; Hygiene ${p.hygieneRating}</span>
        </div>

        ${p.tags && p.tags.length ? `
          <div style="display:flex;flex-wrap:wrap;gap:6px;margin-bottom:14px;">
            ${p.tags.map(t => `<span class="badge badge-neutral">${esc(t.label)}</span>`).join('')}
          </div>` : ''}

        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;padding-top:14px;border-top:1px solid var(--rule);">
          <span class="helper">${fmtTime(p.createdAt)}</span>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            ${isStudent && !p.authoredByCurrentUser ? `
              <button class="btn btn-sm ${p.supportedByCurrentUser ? 'btn-primary' : 'btn-outline'}" data-support-id="${p.id}">
                ${icon('thumb', 14)} ${p.supportedByCurrentUser ? 'Supported' : 'Support'} (${p.supportCount})
              </button>` : `<span class="badge badge-neutral">${p.supportCount} supports</span>`}
            <button class="btn btn-outline btn-sm" data-toggle-comments="${p.id}">
              ${icon('feed', 14)} ${expanded ? 'Hide' : 'Comments'} (${p.commentCount})
            </button>
            <button class="btn btn-secondary btn-sm" data-open-detail="${p.id}">Open Story</button>
          </div>
        </div>

        ${expanded ? `
          <div style="margin-top:14px;padding-top:14px;border-top:1px dashed var(--rule-strong);">
            ${expanded.length ? expanded.slice(0, 4).map(c => `
              <div style="padding:9px 12px;background:var(--ivory-light);border-left:2px solid var(--rule-strong);margin-bottom:6px;margin-left:${c.parentCommentId ? '22px' : '0'};">
                <div style="font-size:12px;font-weight:700;">${esc(c.publicAuthorLabel)} <span class="helper">${fmtTime(c.createdAt)}</span></div>
                <div style="font-size:13px;margin-top:2px;">${esc(c.body)}</div>
              </div>`).join('') : '<p class="helper" style="margin-bottom:8px;">No comments yet.</p>'}
            ${isStudent ? `
              <form data-inline-comment-form="${p.id}" style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-top:10px;">
                <input class="input" style="flex:1;min-width:180px;" required placeholder="Write a constructive reply..."/>
                <label class="helper" style="display:flex;align-items:center;gap:4px;"><input type="checkbox"/> Verified Resident</label>
                <button class="btn btn-primary btn-sm" type="submit">Post</button>
              </form>` : ''}
          </div>` : ''}
      </article>`;
  }

  // --- 5. Food Feedback Page (Large Food Photography + Interactive 5-Category Ratings) ---
  async function renderSubmitFeedback(root) {
    const initialDate = (state.prefillMeal && state.prefillMeal.date) || todayIso();
    const initialMeal = (state.prefillMeal && state.prefillMeal.mealType) || 'LUNCH';
    state.prefillMeal = null;

    const ratings = { taste: 3, quality: 3, quantity: 3, hygiene: 3, overall: 3 };
    let selectedTags = new Set();

    root.innerHTML = `
      <div class="ed-section-head">
        <div>
          <div class="eyebrow" style="color:var(--terracotta);">Daily Meal Evaluation</div>
          <h1 class="serif" style="font-size:42px;font-weight:600;">Share Your Meal Feedback</h1>
          <p class="helper">One original review per student per meal slot &bull; Submitting again for the same slot updates your existing review</p>
        </div>
      </div>

      <div class="grid-asymmetric-rev">
        <div>
          <div class="ed-card" style="padding:0;overflow:hidden;position:sticky;top:88px;">
            <div style="position:relative;height:280px;">
              <img id="fb-hero-photo" src="/images/indian-thali.jpg" alt="Indian meal" style="width:100%;height:100%;object-fit:cover;"/>
              <div style="position:absolute;inset:0;background:linear-gradient(180deg,transparent 25%,rgba(16,22,18,0.90) 100%);display:flex;flex-direction:column;justify-content:flex-end;padding:24px;color:var(--ivory);">
                <div class="eyebrow" style="color:#F59D7D;">Live Evaluation Score</div>
                <div id="fb-summary-box" style="margin-top:6px;"></div>
              </div>
            </div>
            <div style="padding:20px;">
              <div class="eyebrow helper" style="margin-bottom:6px;">Privacy &amp; Integrity</div>
              <p class="helper">
                Choosing <b>Verified Resident</b> hides your name from other students on the feed, though hostel wardens can still verify authorship if needed. Never include personal room or phone numbers.
              </p>
            </div>
          </div>
        </div>

        <div class="ed-card">
          <form id="fb-form">
            <div class="grid-form-2">
              <div class="field"><label>Meal Date</label><input class="input" type="date" id="fb-date" value="${initialDate}" required/></div>
              <div class="field">
                <label>Meal Slot</label>
                <select class="select" id="fb-meal">
                  ${MEALS.map(m => `<option value="${m.code}" ${m.code === initialMeal ? 'selected' : ''}>${m.label}</option>`).join('')}
                </select>
              </div>
            </div>
            <div id="fb-existing-notice" class="hidden" style="padding:11px 14px;background:var(--info-bg);color:var(--info-fg);border-left:3px solid var(--info-fg);font-size:12.5px;font-weight:600;margin-bottom:16px;"></div>

            <div class="field">
              <label>Food Item / Dish (from menu or custom)</label>
              <input class="input" id="fb-dish" list="fb-dish-list" placeholder="e.g. Paneer Butter Masala"/>
              <datalist id="fb-dish-list"></datalist>
            </div>

            <div style="margin:18px 0;padding:18px;background:var(--ivory-light);border:1px solid var(--rule);">
              <div class="eyebrow" style="color:var(--forest);margin-bottom:10px;">Five-Category Ratings</div>
              ${[
                ['taste', '1. Taste & Spice Balance'],
                ['quality', '2. Quality & Freshness'],
                ['quantity', '3. Portion Quantity'],
                ['hygiene', '4. Hygiene & Cleanliness'],
                ['overall', '5. Overall Satisfaction']
              ].map(([k, lbl]) => `
                <div style="display:flex;justify-content:space-between;align-items:center;padding:7px 0;border-bottom:1px solid var(--rule);gap:10px;flex-wrap:wrap;">
                  <span style="font-weight:600;font-size:13px;">${lbl}</span>
                  <div id="star-slot-${k}">${starsHtml(ratings[k], k)}</div>
                </div>`).join('')}
            </div>

            <div class="field"><label>Headline Title</label><input class="input" id="fb-title" required minlength="4" maxlength="100" placeholder="Concise summary of the meal"/></div>
            <div class="field"><label>Detailed Description</label><textarea class="textarea" id="fb-desc" required minlength="10" maxlength="1500" placeholder="Describe taste, temperature, serving hygiene, or portion consistency..."></textarea></div>

            <div class="field">
              <label>Issue Tags (optional)</label>
              <div style="display:flex;flex-wrap:wrap;gap:8px;" id="fb-tags-box">
                ${TAGS.map(t => `<span class="tag-chip" data-tag="${t.code}">${esc(t.label)}</span>`).join('')}
              </div>
            </div>

            <label style="display:flex;align-items:center;gap:8px;font-weight:600;margin:12px 0;cursor:pointer;">
              <input type="checkbox" id="fb-positive"/> This is positive appreciation feedback
            </label>

            <div style="padding:14px;background:var(--ivory-light);border:1px solid var(--rule);margin-bottom:18px;">
              <div class="eyebrow helper" style="margin-bottom:8px;">Display Identity</div>
              <div style="display:flex;gap:16px;flex-wrap:wrap;">
                <label style="display:flex;align-items:center;gap:6px;cursor:pointer;"><input type="radio" name="fb-vis" value="NAME" checked/> My Name (${esc(state.boot.session.displayName)})</label>
                <label style="display:flex;align-items:center;gap:6px;cursor:pointer;"><input type="radio" name="fb-vis" value="ANON"/> Verified Resident (Hide Name)</label>
              </div>
            </div>

            <button type="submit" class="btn btn-primary btn-block" id="fb-submit-btn">Submit Feedback</button>
          </form>
        </div>
      </div>`;

    const refreshSummary = () => {
      const avg = ((ratings.taste + ratings.quality + ratings.quantity + ratings.hygiene + ratings.overall) / 5).toFixed(2);
      document.getElementById('fb-summary-box').innerHTML = `
        <div style="display:flex;align-items:baseline;gap:10px;">
          <span class="serif" style="font-size:44px;font-weight:700;line-height:1;">${avg}</span>
          <span style="opacity:0.75;">/ 5.00 Composite</span>
        </div>
        <div style="font-size:12px;opacity:0.8;margin-top:6px;">
          Taste ${ratings.taste} &bull; Quality ${ratings.quality} &bull; Quantity ${ratings.quantity} &bull; Hygiene ${ratings.hygiene} &bull; Overall ${ratings.overall}
        </div>`;
    };

    const bindStars = () => {
      root.querySelectorAll('[data-star-group]').forEach(btn => {
        btn.onclick = () => {
          const grp = btn.dataset.starGroup;
          ratings[grp] = Number(btn.dataset.starVal);
          document.getElementById('star-slot-' + grp).innerHTML = starsHtml(ratings[grp], grp);
          bindStars();
          refreshSummary();
        };
      });
    };

    const loadExistingContext = async () => {
      const date = document.getElementById('fb-date').value;
      const meal = document.getElementById('fb-meal').value;
      const heroPhoto = document.getElementById('fb-hero-photo');
      if (heroPhoto) {
        heroPhoto.src = (meal === 'BREAKFAST' || meal === 'SNACKS')
          ? '/images/breakfast-poha-chai.jpg'
          : '/images/indian-thali.jpg';
      }
      if (!date) return;
      try {
        const ctx = await api(`/api/feedback/existing?date=${encodeURIComponent(date)}&meal=${encodeURIComponent(meal)}`);
        document.getElementById('fb-dish-list').innerHTML = ctx.menu ? ctx.menu.dishes.map(d => `<option value="${esc(d)}"></option>`).join('') : '';

        const notice = document.getElementById('fb-existing-notice');
        const submitBtn = document.getElementById('fb-submit-btn');
        if (ctx.existingPost) {
          const p = ctx.existingPost;
          notice.textContent = `Existing review found for ${date} ${p.mealLabel} — submitting will update your existing entry instead of creating a duplicate.`;
          notice.classList.remove('hidden');
          submitBtn.textContent = 'Update Existing Review';
          document.getElementById('fb-dish').value = p.selectedDish || '';
          document.getElementById('fb-title').value = p.title;
          document.getElementById('fb-desc').value = p.description;
          document.getElementById('fb-positive').checked = !!p.positiveFeedback;
          document.querySelector(`input[name="fb-vis"][value="${p.hideDisplayName ? 'ANON' : 'NAME'}"]`).checked = true;
          ratings.taste = p.tasteRating; ratings.quality = p.qualityRating; ratings.quantity = p.quantityRating;
          ratings.hygiene = p.hygieneRating; ratings.overall = p.overallRating;
          selectedTags = new Set((p.tags || []).map(t => t.code));
        } else {
          notice.classList.add('hidden');
          submitBtn.textContent = 'Submit Feedback';
          selectedTags = new Set();
          const hideDef = state.boot.student && state.boot.student.hideDisplayNameByDefault;
          document.querySelector(`input[name="fb-vis"][value="${hideDef ? 'ANON' : 'NAME'}"]`).checked = true;
        }
        Object.keys(ratings).forEach(k => {
          document.getElementById('star-slot-' + k).innerHTML = starsHtml(ratings[k], k);
        });
        document.querySelectorAll('#fb-tags-box .tag-chip').forEach(ch => {
          ch.classList.toggle('selected', selectedTags.has(ch.dataset.tag));
        });
        bindStars();
        refreshSummary();
      } catch (_) {}
    };

    document.querySelectorAll('#fb-tags-box .tag-chip').forEach(ch => {
      ch.onclick = () => {
        if (selectedTags.has(ch.dataset.tag)) selectedTags.delete(ch.dataset.tag);
        else selectedTags.add(ch.dataset.tag);
        ch.classList.toggle('selected', selectedTags.has(ch.dataset.tag));
      };
    });
    document.getElementById('fb-date').onchange = loadExistingContext;
    document.getElementById('fb-meal').onchange = loadExistingContext;

    document.getElementById('fb-form').onsubmit = async (e) => {
      e.preventDefault();
      const hide = document.querySelector('input[name="fb-vis"]:checked').value === 'ANON';
      try {
        const saved = await api('/api/feedback', {
          method: 'POST',
          body: JSON.stringify({
            mealDate: document.getElementById('fb-date').value,
            mealType: document.getElementById('fb-meal').value,
            selectedDish: document.getElementById('fb-dish').value,
            tasteRating: ratings.taste,
            qualityRating: ratings.quality,
            quantityRating: ratings.quantity,
            hygieneRating: ratings.hygiene,
            overallRating: ratings.overall,
            positiveFeedback: document.getElementById('fb-positive').checked,
            title: document.getElementById('fb-title').value,
            description: document.getElementById('fb-desc').value,
            tags: Array.from(selectedTags),
            hideDisplayName: hide
          })
        });
        toast('Feedback saved!', 'success');
        navigate('feedback-detail', { selectedPostId: saved.id });
      } catch (err) { toast(err.message, 'error'); }
    };

    bindStars();
    refreshSummary();
    await loadExistingContext();
  }

  // --- 6. Feedback Details ---
  async function renderFeedbackDetail(root) {
    if (!state.selectedPostId) {
      root.innerHTML = `<div class="empty-state"><h3 class="serif" style="font-size:26px;">No feedback post selected</h3><button class="btn btn-primary" style="margin-top:12px;" id="det-back">Back to Community Feed</button></div>`;
      document.getElementById('det-back').onclick = () => navigate('community-feed');
      return;
    }
    const detail = await api('/api/feedback/detail?id=' + encodeURIComponent(state.selectedPostId));
    const p = detail.post;
    const isStudent = state.boot.session.role === 'STUDENT';
    const isAdmin = state.boot.session.role === 'ADMIN';
    const topComments = (detail.comments || []).filter(c => !c.parentCommentId);
    const repliesMap = {};
    (detail.comments || []).filter(c => c.parentCommentId).forEach(r => {
      repliesMap[r.parentCommentId] = repliesMap[r.parentCommentId] || [];
      repliesMap[r.parentCommentId].push(r);
    });

    root.innerHTML = `
      <div class="ed-section-head">
        <div>
          <div class="eyebrow" style="color:var(--terracotta);">${esc(p.mealDate)} &bull; ${esc(p.mealLabel)} ${p.selectedDish ? '&bull; ' + esc(p.selectedDish) : ''}</div>
          <h1 class="serif" style="font-size:40px;font-weight:600;line-height:1.08;">${esc(p.title)}</h1>
        </div>
        <button class="btn btn-outline btn-sm" id="det-back">Back to Feed</button>
      </div>

      <div class="grid-asymmetric">
        <div>
          <div class="ed-card" style="margin-bottom:22px;">
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:14px;">
              <span class="badge ${p.hideDisplayName ? 'badge-neutral' : 'badge-forest'}">Posted by ${esc(p.publicAuthorLabel)}</span>
              ${statusBadge(p.status, p.statusLabel)}
            </div>
            <p style="font-size:15px;line-height:1.7;margin-bottom:16px;">${esc(p.description)}</p>
            ${p.recurrenceNote ? `<div class="badge badge-reopened" style="margin-bottom:14px;">Recurrence Reported: ${esc(p.recurrenceNote)}</div>` : ''}

            ${timelineHtml(p.status)}

            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-top:18px;padding-top:14px;border-top:1px solid var(--rule);">
              <span class="helper">Shared concern supports: <b>${p.supportCount}</b> (excluded from food ratings)</span>
              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                ${isStudent && !p.authoredByCurrentUser ? `
                  <button class="btn ${p.supportedByCurrentUser ? 'btn-primary' : 'btn-outline'} btn-sm" id="det-support">
                    ${icon('thumb', 14)} ${p.supportedByCurrentUser ? 'Remove Support' : 'Support Concern'} (${p.supportCount})
                  </button>` : ''}
                ${isStudent && p.authoredByCurrentUser ? `<button class="btn btn-outline btn-sm" id="det-edit">Edit Review</button>` : ''}
                ${isStudent && p.status === 'RESOLVED' ? `<button class="btn btn-danger btn-sm" id="det-recur">Report Issue Recurred</button>` : ''}
                ${isAdmin ? `<button class="btn btn-secondary btn-sm" id="det-mod">Manage in Admin Console</button>` : ''}
              </div>
            </div>
          </div>

          <div class="ed-card">
            <h3 class="serif" style="font-size:26px;margin-bottom:4px;">Resident Discussion (${detail.comments.length})</h3>
            <p class="helper" style="margin-bottom:14px;">Keep dialogue constructive. Do not include personal room or phone details.</p>
            ${isStudent ? `
              <form id="det-comment-form" style="margin-bottom:18px;">
                <textarea class="textarea" id="det-comment-body" required minlength="2" maxlength="800" placeholder="Add your comment..."></textarea>
                <div style="display:flex;justify-content:space-between;align-items:center;margin-top:8px;flex-wrap:wrap;gap:8px;">
                  <label class="helper" style="display:flex;align-items:center;gap:6px;cursor:pointer;"><input type="checkbox" id="det-comment-anon"/> Post as "Verified Resident"</label>
                  <button class="btn btn-primary btn-sm" type="submit">Post Comment</button>
                </div>
              </form>` : ''}
            <div style="display:flex;flex-direction:column;gap:10px;">
              ${topComments.length ? topComments.map(c => renderCommentNode(c, repliesMap[c.id] || [], isStudent)).join('')
                : '<div class="empty-state"><p class="helper">No comments yet.</p></div>'}
            </div>
          </div>
        </div>

        <div>
          <div class="ed-card" style="margin-bottom:20px;">
            <div class="eyebrow helper" style="margin-bottom:10px;">Rating Breakdown</div>
            ${[
              ['Taste', p.tasteRating],
              ['Quality / Freshness', p.qualityRating],
              ['Quantity', p.quantityRating],
              ['Hygiene', p.hygieneRating],
              ['Overall Satisfaction', p.overallRating]
            ].map(([lbl, v]) => `
              <div style="display:flex;justify-content:space-between;align-items:center;padding:9px 0;border-bottom:1px solid var(--rule);">
                <span style="font-weight:600;font-size:13px;">${lbl}</span>
                ${starsHtml(v)}
              </div>`).join('')}
          </div>

          <div class="ed-card">
            <div class="eyebrow" style="color:var(--forest);margin-bottom:10px;">Official Warden Responses (${detail.adminResponses.length})</div>
            ${detail.adminResponses.length ? detail.adminResponses.map(r => `
              <div style="padding:12px 14px;background:var(--forest-soft);border-left:3px solid var(--forest);margin-bottom:10px;">
                <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;gap:6px;">
                  <span style="font-weight:700;font-size:12.5px;color:var(--forest);">${esc(r.adminName)}</span>
                  ${statusBadge(r.resultingStatus, r.resultingStatusLabel)}
                </div>
                <div style="font-size:13px;">${esc(r.message)}</div>
                <div class="helper" style="margin-top:4px;">${fmtTime(r.createdAt)}</div>
              </div>`).join('') : '<p class="helper">No official response posted yet.</p>'}
          </div>
        </div>
      </div>`;

    document.getElementById('det-back').onclick = () => navigate('community-feed');
    if (document.getElementById('det-support')) {
      document.getElementById('det-support').onclick = async () => {
        try {
          await api('/api/feedback/support', { method: 'POST', body: JSON.stringify({ postId: p.id }) });
          loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    }
    if (document.getElementById('det-edit')) {
      document.getElementById('det-edit').onclick = () => navigate('submit-feedback', { prefillMeal: { date: p.mealDate, mealType: p.mealType } });
    }
    if (document.getElementById('det-mod')) document.getElementById('det-mod').onclick = () => navigate('admin-complaints');
    if (document.getElementById('det-recur')) {
      document.getElementById('det-recur').onclick = () => {
        openModal('Report Issue Recurrence', `
          <form id="recur-form">
            <div class="field"><label>Describe how the resolved issue recurred</label><textarea class="textarea" id="recur-note" required minlength="5"></textarea></div>
            <button type="submit" class="btn btn-danger btn-block">Reopen Issue</button>
          </form>`, () => {
          document.getElementById('recur-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
              await api('/api/feedback/recur', { method: 'POST', body: JSON.stringify({ postId: p.id, note: document.getElementById('recur-note').value }) });
              closeModal();
              toast('Issue reopened.', 'warn');
              loadPageContent();
            } catch (err) { toast(err.message, 'error'); }
          };
        });
      };
    }
    if (document.getElementById('det-comment-form')) {
      document.getElementById('det-comment-form').onsubmit = async (e) => {
        e.preventDefault();
        try {
          await api('/api/comments', {
            method: 'POST',
            body: JSON.stringify({
              postId: p.id, parentCommentId: '',
              body: document.getElementById('det-comment-body').value,
              hideDisplayName: document.getElementById('det-comment-anon').checked
            })
          });
          toast('Comment posted!', 'success');
          loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    }

    root.querySelectorAll('[data-reply-id]').forEach(b => {
      b.onclick = () => openModal('Reply to Comment', `
        <form id="reply-form">
          <div class="field"><label>Your Reply</label><textarea class="textarea" id="reply-body" required minlength="2"></textarea></div>
          <label class="helper" style="display:flex;align-items:center;gap:6px;margin-bottom:14px;"><input type="checkbox" id="reply-anon"/> Post as "Verified Resident"</label>
          <button type="submit" class="btn btn-primary btn-block">Post Reply</button>
        </form>`, () => {
        document.getElementById('reply-form').onsubmit = async (e) => {
          e.preventDefault();
          try {
            await api('/api/comments', {
              method: 'POST',
              body: JSON.stringify({ postId: p.id, parentCommentId: b.dataset.replyId, body: document.getElementById('reply-body').value, hideDisplayName: document.getElementById('reply-anon').checked })
            });
            closeModal(); toast('Reply posted!', 'success'); loadPageContent();
          } catch (err) { toast(err.message, 'error'); }
        };
      });
    });

    root.querySelectorAll('[data-edit-cmt]').forEach(b => {
      b.onclick = () => openModal('Edit Comment', `
        <form id="edit-cmt-form">
          <div class="field"><label>Updated Comment</label><textarea class="textarea" id="edit-cmt-body" required minlength="2">${esc(b.dataset.body)}</textarea></div>
          <button type="submit" class="btn btn-primary btn-block">Save Changes</button>
        </form>`, () => {
        document.getElementById('edit-cmt-form').onsubmit = async (e) => {
          e.preventDefault();
          try {
            await api('/api/comments/edit', { method: 'POST', body: JSON.stringify({ commentId: b.dataset.editCmt, body: document.getElementById('edit-cmt-body').value }) });
            closeModal(); toast('Comment updated.', 'success'); loadPageContent();
          } catch (err) { toast(err.message, 'error'); }
        };
      });
    });

    root.querySelectorAll('[data-del-cmt]').forEach(b => {
      b.onclick = async () => {
        if (!confirm('Delete your comment permanently?')) return;
        try {
          await api('/api/comments/delete', { method: 'POST', body: JSON.stringify({ commentId: b.dataset.delCmt }) });
          toast('Comment deleted.', 'info'); loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    });

    root.querySelectorAll('[data-rep-cmt]').forEach(b => {
      b.onclick = () => openModal('Report Comment', `
        <form id="rep-cmt-form">
          <div class="field"><label>Reason</label><textarea class="textarea" id="rep-cmt-reason" required minlength="5" placeholder="Describe policy violation or abuse..."></textarea></div>
          <button type="submit" class="btn btn-danger btn-block">Report Comment</button>
        </form>`, () => {
        document.getElementById('rep-cmt-form').onsubmit = async (e) => {
          e.preventDefault();
          try {
            await api('/api/comments/report', { method: 'POST', body: JSON.stringify({ commentId: b.dataset.repCmt, reason: document.getElementById('rep-cmt-reason').value }) });
            closeModal(); toast('Comment flagged for moderation.', 'warn'); loadPageContent();
          } catch (err) { toast(err.message, 'error'); }
        };
      });
    });
  }

  function renderCommentNode(c, replies, isStudent) {
    const single = (cmt, isReply) => `
      <div style="padding:12px 14px;background:${isReply ? 'var(--ivory-light)' : 'var(--paper)'};border:1px solid var(--rule);margin-left:${isReply ? '26px' : '0'};">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;gap:8px;">
          <span style="font-weight:700;font-size:12.5px;">${isReply ? '&#8627; ' : ''}${esc(cmt.publicAuthorLabel)} <span class="helper">${fmtTime(cmt.createdAt)}</span></span>
          ${cmt.hiddenByModerator ? '<span class="badge badge-reopened">Hidden by Moderator</span>' : (cmt.reported ? '<span class="badge badge-open">Reported</span>' : '')}
        </div>
        <div style="color:${cmt.deleted || cmt.hiddenByModerator ? 'var(--text-muted)' : 'var(--text-main)'};">${esc(cmt.body)}</div>
        ${isStudent && !cmt.deleted && !cmt.hiddenByModerator ? `
          <div style="display:flex;gap:8px;margin-top:8px;">
            ${!isReply ? `<button class="btn btn-ghost btn-sm" data-reply-id="${cmt.id}">Reply</button>` : ''}
            ${cmt.authoredByCurrentUser
              ? `<button class="btn btn-ghost btn-sm" data-edit-cmt="${cmt.id}" data-body="${esc(cmt.body)}">Edit</button>
                 <button class="btn btn-ghost btn-sm" data-del-cmt="${cmt.id}">Delete</button>`
              : `<button class="btn btn-ghost btn-sm" data-rep-cmt="${cmt.id}">Report</button>`}
          </div>` : ''}
      </div>`;
    return single(c, false) + replies.map(r => `<div style="margin-top:6px;">${single(r, true)}</div>`).join('');
  }

  // --- 7. My Feedback & Student Profile ---
  async function renderMyFeedback(root) {
    const data = await api('/api/feedback/my');
    root.innerHTML = `
      <div class="ed-section-head">
        <div>
          <div class="eyebrow" style="color:var(--terracotta);">Personal Archive</div>
          <h1 class="serif" style="font-size:40px;font-weight:600;">My Feedback &amp; Activity</h1>
        </div>
        <button class="btn btn-primary" id="my-new-btn">${icon('plus', 15)} Submit Feedback</button>
      </div>
      <div style="display:flex;flex-direction:column;gap:12px;margin-bottom:28px;">
        ${data.posts.length ? data.posts.map(p => `
          <div class="ed-card ed-card-hover" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
            <div>
              <div style="display:flex;gap:8px;align-items:center;margin-bottom:6px;">
                <span class="badge badge-terra">${esc(p.mealDate)} &bull; ${esc(p.mealLabel)}</span>
                ${statusBadge(p.status, p.statusLabel)}
                <span class="badge badge-neutral">${p.supportCount} supports</span>
              </div>
              <h3 class="serif" style="font-size:22px;">${esc(p.title)}</h3>
              <div style="margin-top:4px;">${starsHtml(p.overallRating)}</div>
            </div>
            <div style="display:flex;gap:8px;">
              <button class="btn btn-outline btn-sm" data-edit-meal="${p.mealDate}|${p.mealType}">Edit</button>
              <button class="btn btn-secondary btn-sm" data-open-id="${p.id}">Open Story</button>
            </div>
          </div>`).join('') : '<div class="empty-state"><h3 class="serif" style="font-size:24px;">No submissions yet</h3></div>'}
      </div>
      <div class="ed-section-head"><h2>Comment History (${data.comments.length})</h2></div>
      <div style="display:flex;flex-direction:column;gap:8px;">
        ${data.comments.length ? data.comments.map(c => `
          <div class="ed-card" style="padding:14px 18px;display:flex;justify-content:space-between;align-items:center;gap:12px;">
            <div>
              <div class="helper">${esc(c.publicAuthorLabel)} &bull; ${fmtTime(c.createdAt)}</div>
              <div style="margin-top:3px;">${esc(c.body)}</div>
            </div>
            <button class="btn btn-outline btn-sm" data-open-id="${c.postId}">Thread</button>
          </div>`).join('') : '<p class="helper">No comments posted yet.</p>'}
      </div>`;

    document.getElementById('my-new-btn').onclick = () => navigate('submit-feedback');
    root.querySelectorAll('[data-open-id]').forEach(b => { b.onclick = () => navigate('feedback-detail', { selectedPostId: b.dataset.openId }); });
    root.querySelectorAll('[data-edit-meal]').forEach(b => {
      const [date, mealType] = b.dataset.editMeal.split('|');
      b.onclick = () => navigate('submit-feedback', { prefillMeal: { date, mealType } });
    });
  }

  async function renderDailyMenu(root) {
    const isAdmin = state.boot.session.role === 'ADMIN';
    const selectedDate = state.menuDate || todayIso();
    const res = await api('/api/menus?date=' + encodeURIComponent(selectedDate));

    root.innerHTML = `
      <div class="ed-section-head">
        <div>
          <div class="eyebrow" style="color:var(--forest);">Hostel Dining Schedule</div>
          <h1 class="serif" style="font-size:40px;font-weight:600;">Daily Menu</h1>
        </div>
        <div style="display:flex;gap:8px;align-items:center;">
          <input class="input" type="date" id="menu-date-pick" value="${esc(selectedDate)}" style="width:auto;"/>
          <button class="btn btn-dark btn-sm" id="menu-load-btn">Load Date</button>
        </div>
      </div>
      ${isAdmin ? `
        <div class="ed-card" style="margin-bottom:22px;">
          <h3 class="serif" style="font-size:24px;margin-bottom:12px;">Publish or Update Menu</h3>
          <form id="menu-save-form">
            <div class="grid-form-2">
              <div class="field"><label>Meal Slot</label><select class="select" id="m-slot">${MEALS.map(m => `<option value="${m.code}">${m.label}</option>`).join('')}</select></div>
              <div class="field"><label>Serving Notes</label><input class="input" id="m-notes" placeholder="e.g. Served 12:30 - 14:15"/></div>
            </div>
            <div class="field"><label>Dishes (comma or line separated)</label><textarea class="textarea" id="m-dishes" required placeholder="Jeera Rice, Dal Tadka, Paneer Butter Masala, Phulka"></textarea></div>
            <button type="submit" class="btn btn-secondary">Save Daily Menu</button>
          </form>
        </div>` : ''}
      <div class="grid-2">
        ${res.menus.length ? res.menus.map(m => `
          <div class="ed-card">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
              <h3 class="serif" style="font-size:26px;">${esc(m.mealLabel)}</h3>
              <span class="badge badge-forest">${m.dishes.length} dishes</span>
            </div>
            <ul style="padding-left:18px;margin:0 0 12px;">${m.dishes.map(d => `<li style="margin-bottom:4px;">${esc(d)}</li>`).join('')}</ul>
            ${m.notes ? `<p class="helper" style="margin-bottom:12px;">${esc(m.notes)}</p>` : ''}
            ${!isAdmin ? `<button class="btn btn-outline btn-sm" data-rate-m="${m.mealType}">Give Feedback</button>` : ''}
          </div>`).join('')
          : '<div class="empty-state" style="grid-column:1/-1;"><h3 class="serif" style="font-size:24px;">No menus published for ' + esc(selectedDate) + '</h3></div>'}
      </div>`;

    document.getElementById('menu-load-btn').onclick = () => { state.menuDate = document.getElementById('menu-date-pick').value; loadPageContent(); };
    if (isAdmin) {
      document.getElementById('menu-save-form').onsubmit = async (e) => {
        e.preventDefault();
        const dishes = document.getElementById('m-dishes').value.split(/[\r\n,]+/).map(s => s.trim()).filter(Boolean);
        try {
          await api('/api/menus', { method: 'POST', body: JSON.stringify({ date: document.getElementById('menu-date-pick').value, mealType: document.getElementById('m-slot').value, dishes, notes: document.getElementById('m-notes').value }) });
          toast('Menu saved!', 'success'); loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    } else {
      root.querySelectorAll('[data-rate-m]').forEach(b => {
        b.onclick = () => navigate('submit-feedback', { prefillMeal: { date: selectedDate, mealType: b.dataset.rateM } });
      });
    }
  }

  async function renderStudentProfile(root) {
    const s = state.boot.student;
    const my = await api('/api/feedback/my');
    root.innerHTML = `
      <div class="ed-section-head">
        <div>
          <div class="eyebrow" style="color:var(--forest);">Verified Residency</div>
          <h1 class="serif" style="font-size:40px;font-weight:600;">Student Profile &amp; Settings</h1>
        </div>
      </div>
      <div class="grid-2">
        <div class="ed-card">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
            <h3 class="serif" style="font-size:26px;">Identity &amp; Privacy</h3>
            ${statusBadge(s.status, s.statusLabel)}
          </div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;margin-bottom:16px;">
            <div><div class="eyebrow helper">Full Name</div><b>${esc(s.fullName)}</b></div>
            <div><div class="eyebrow helper">Student ID</div><b>${esc(s.studentId)}</b></div>
            <div><div class="eyebrow helper">Hostel</div><b>${esc(state.boot.hostelName)}</b></div>
            <div><div class="eyebrow helper">Room</div><b>${esc(s.roomNumber)}</b></div>
          </div>
          <div class="helper" style="margin-bottom:14px;">Verified by ${esc(s.verifiedByAdminName || '—')} (${fmtTime(s.verifiedAt)}) &bull; ${my.posts.length} posts &bull; ${my.comments.length} comments</div>
          <hr style="border:none;border-top:1px solid var(--rule);margin:14px 0;"/>
          <label style="display:flex;align-items:center;gap:8px;font-weight:600;cursor:pointer;">
            <input type="checkbox" id="prof-anon" ${s.hideDisplayNameByDefault ? 'checked' : ''}/>
            Default to "Verified Resident" in community posts
          </label>
          <p class="helper" style="margin-top:6px;">Hostel administrators can still resolve hidden identities for accountability.</p>
          <button class="btn btn-secondary btn-sm" style="margin-top:12px;" id="prof-save-priv">Save Privacy Preference</button>
        </div>
        <div class="ed-card">
          <h3 class="serif" style="font-size:26px;margin-bottom:14px;">Security &amp; Password</h3>
          <form id="prof-pw-form">
            <div class="field"><label>Current Password</label><input class="input" type="password" name="currentPassword" required/></div>
            <div class="field"><label>New Password</label><input class="input" type="password" name="newPassword" required/></div>
            <div class="field"><label>Confirm New Password</label><input class="input" type="password" name="confirmPassword" required/></div>
            <button type="submit" class="btn btn-primary">Update Password</button>
          </form>
        </div>
      </div>`;

    document.getElementById('prof-save-priv').onclick = async () => {
      try {
        const hideDisplayName = document.getElementById('prof-anon').checked;
        await api('/api/auth/privacy', { method: 'POST', body: JSON.stringify({ hideDisplayName }) });
        state.boot.student.hideDisplayNameByDefault = hideDisplayName;
        toast('Privacy preference updated.', 'success');
      } catch (err) { toast(err.message, 'error'); }
    };
    document.getElementById('prof-pw-form').onsubmit = async (e) => {
      e.preventDefault();
      try {
        await api('/api/auth/password', { method: 'POST', body: JSON.stringify(Object.fromEntries(new FormData(e.target).entries())) });
        e.target.reset();
        toast('Password updated securely.', 'success');
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  // --- Admin Experience ---
  async function renderAdminDashboard(root) {
    const [report, studentsRes] = await Promise.all([api('/api/reports'), api('/api/admin/students')]);
    const avgDisplay = report.totalFeedbackPosts ? report.overallAverageRating.toFixed(2) : '—';

    root.innerHTML = `
      <section class="hero-banner" style="min-height:260px;">
        <img class="hero-banner-img" src="/images/hero-dining.jpg" alt="Hostel dining hall" />
        <div class="hero-banner-scrim"></div>
        <div class="hero-banner-left">
          <div class="eyebrow" style="color:#F59D7D;">Hostel Administration &bull; ${esc(state.boot.hostelName)}</div>
          <h1 class="hero-headline" style="font-size:clamp(32px,3.8vw,48px);">Dining Intelligence &amp; Operations</h1>
          <div style="display:flex;gap:10px;flex-wrap:wrap;margin-top:14px;">
            <button class="btn btn-primary" id="adm-go-ver">Review Pending (${report.pendingVerificationCount})</button>
            <button class="btn btn-outline-light" id="adm-go-rep">Analytics &amp; CSV Export</button>
          </div>
        </div>
        <div class="hero-banner-right">
          <div class="ed-dark-glass" style="padding:20px;">
            <div class="eyebrow" style="color:#F59D7D;">Satisfaction Index</div>
            <div class="serif" style="font-size:44px;font-weight:700;line-height:1;">${avgDisplay} <span style="font-size:18px;opacity:0.7;">/ 5</span></div>
            <div class="helper" style="color:var(--text-on-dark-muted);margin-top:4px;">n = ${report.totalFeedbackPosts} original review(s)</div>
          </div>
        </div>
      </section>

      <section class="kpi-strip">
        <div class="kpi-cell"><div class="eyebrow helper">Registered Students</div><div class="kpi-num">${studentsRes.students.length}</div><div class="helper">${report.approvedStudentsCount} approved &bull; ${report.pendingVerificationCount} pending</div></div>
        <div class="kpi-cell"><div class="eyebrow helper">Total Submissions</div><div class="kpi-num" style="color:var(--terracotta);">${report.totalFeedbackPosts}</div><div class="helper">Sample size n = ${report.totalFeedbackPosts}</div></div>
        <div class="kpi-cell"><div class="eyebrow helper">Open Complaints</div><div class="kpi-num">${report.openComplaintCount}</div><div class="helper">Requiring attention</div></div>
        <div class="kpi-cell"><div class="eyebrow helper">Resolved</div><div class="kpi-num" style="color:var(--forest);">${report.resolvedComplaintCount}</div><div class="helper">${report.adminResponseCount} admin notes</div></div>
      </section>

      <div class="grid-2" style="margin-bottom:24px;">
        <div class="ed-card"><div class="eyebrow helper" style="margin-bottom:8px;">Daily Trend</div>${svgTrendChart(report.dailyTrends)}</div>
        <div class="ed-card"><div class="eyebrow helper" style="margin-bottom:8px;">Meal-Wise Satisfaction</div>${svgBarChart((report.mealAverages || []).filter(m => m.sampleSize > 0).map(m => ({ label: m.mealLabel, value: m.averageOverall })))}</div>
      </div>

      <div class="grid-2">
        <div class="ed-card">
          <h3 class="serif" style="font-size:24px;margin-bottom:12px;">Lowest-Rated Meal Alerts</h3>
          ${(report.lowRatedAlerts || []).length ? report.lowRatedAlerts.map(a => `
            <div style="padding:10px 12px;background:var(--critical-bg);color:var(--critical-fg);border-left:3px solid var(--critical-fg);margin-bottom:8px;display:flex;justify-content:space-between;">
              <b>${esc(a.date)} &bull; ${esc(a.mealLabel)}</b><b>${a.averageOverall.toFixed(2)} / 5 (n=${a.sampleSize})</b>
            </div>`).join('') : '<p class="helper">No meals below threshold.</p>'}
        </div>
        <div class="ed-card">
          <h3 class="serif" style="font-size:24px;margin-bottom:12px;">Most-Supported Concerns</h3>
          ${(report.mostSupportedConcerns || []).length ? report.mostSupportedConcerns.map(r => `
            <div style="padding:10px 0;border-bottom:1px solid var(--rule);display:flex;justify-content:space-between;align-items:center;gap:10px;">
              <div><b>${esc(r.title)}</b><div class="helper">${esc(r.mealDate)} &bull; ${esc(r.mealLabel)}</div></div>
              <span class="badge badge-terra">${r.supportCount} supports</span>
            </div>`).join('') : '<p class="helper">No concerns yet.</p>'}
        </div>
      </div>`;

    document.getElementById('adm-go-ver').onclick = () => navigate('admin-verify');
    document.getElementById('adm-go-rep').onclick = () => navigate('admin-reports');
  }

  async function renderAdminVerify(root) {
    const filter = state.verifyFilter || 'PENDING';
    const [res, auditRes] = await Promise.all([
      api('/api/admin/students' + (filter !== 'ALL' ? '?status=' + filter : '')),
      api('/api/admin/audit')
    ]);
    const verHistory = (auditRes.entries || []).filter(a => a.actionType.startsWith('STUDENT_')).slice(0, 8);

    root.innerHTML = `
      <div class="ed-section-head">
        <div>
          <div class="eyebrow" style="color:var(--forest);">Access Control</div>
          <h1 class="serif" style="font-size:40px;font-weight:600;">Student Verification</h1>
        </div>
        <select class="select" id="ver-filter" style="width:auto;">
          <option value="PENDING" ${filter === 'PENDING' ? 'selected' : ''}>Pending Only</option>
          <option value="ALL" ${filter === 'ALL' ? 'selected' : ''}>All Accounts</option>
          <option value="APPROVED" ${filter === 'APPROVED' ? 'selected' : ''}>Approved</option>
          <option value="REJECTED" ${filter === 'REJECTED' ? 'selected' : ''}>Rejected</option>
          <option value="SUSPENDED" ${filter === 'SUSPENDED' ? 'selected' : ''}>Suspended</option>
          <option value="REVOKED" ${filter === 'REVOKED' ? 'selected' : ''}>Revoked</option>
        </select>
      </div>

      <div class="table-wrap" style="margin-bottom:24px;">
        <table class="data-table">
          <thead><tr><th>Student</th><th>Room</th><th>Register Match</th><th>Status</th><th>Verified By</th><th>Action</th></tr></thead>
          <tbody>
            ${res.students.length ? res.students.map(({ student: s, residentMatch: r }) => `
              <tr>
                <td><b>${esc(s.fullName)}</b><br><span class="helper">${esc(s.studentId)}</span></td>
                <td>${esc(s.roomNumber)}</td>
                <td>${r ? `<span class="badge ${r.activeResident ? 'badge-forest' : 'badge-reopened'}">${r.activeResident ? 'Active Match' : 'Inactive'} &bull; Rm ${esc(r.roomNumber)}</span>` : '<span class="badge badge-open">Not Found</span>'}</td>
                <td>${statusBadge(s.status, s.statusLabel)}</td>
                <td class="helper">${s.verifiedByAdminName ? esc(s.verifiedByAdminName) + '<br>' + fmtTime(s.verifiedAt) : '—'}</td>
                <td><button class="btn btn-primary btn-sm" data-review-stu="${s.id}">Review</button></td>
              </tr>`).join('') : '<tr><td colspan="6" style="text-align:center;padding:28px;" class="helper">No matching accounts.</td></tr>'}
          </tbody>
        </table>
      </div>

      <div class="ed-card">
        <h3 class="serif" style="font-size:24px;margin-bottom:10px;">Verification Audit Trail</h3>
        ${verHistory.length ? verHistory.map(a => `<div style="padding:8px 0;border-bottom:1px solid var(--rule);font-size:13px;"><b>${esc(a.actionLabel)}</b> &mdash; ${esc(a.details)} <span class="helper">(${esc(a.actorName)} &bull; ${fmtTime(a.timestamp)})</span></div>`).join('') : '<p class="helper">No verification events yet.</p>'}
      </div>`;

    document.getElementById('ver-filter').onchange = (e) => { state.verifyFilter = e.target.value; loadPageContent(); };
    root.querySelectorAll('[data-review-stu]').forEach(btn => {
      btn.onclick = () => {
        const row = res.students.find(x => x.student.id === btn.dataset.reviewStu);
        const s = row.student, r = row.residentMatch;
        openModal('Verify Student Registration', `
          <div class="grid-form-2" style="margin-bottom:14px;">
            <div style="padding:12px;background:var(--ivory);border:1px solid var(--rule);">
              <div class="eyebrow helper">Registration</div>
              <div>ID: <b>${esc(s.studentId)}</b></div><div>Name: ${esc(s.fullName)}</div><div>Room: ${esc(s.roomNumber)}</div>
            </div>
            <div style="padding:12px;background:${r && r.activeResident ? 'var(--forest-soft)' : 'var(--warn-bg)'};border:1px solid var(--rule);">
              <div class="eyebrow helper">Resident Register</div>
              ${r ? `<div>ID: <b>${esc(r.studentId)}</b></div><div>Name: ${esc(r.fullName)}</div><div>Room: ${esc(r.roomNumber)} (${r.activeResident ? 'Active' : 'Inactive'})</div>` : '<div class="helper">No register record found.</div>'}
            </div>
          </div>
          <div class="field"><label>Reason / Note</label><input class="input" id="ver-note" placeholder="Required for reject/suspend/revoke"/></div>
          ${s.status !== 'APPROVED' ? `<label style="display:flex;align-items:center;gap:8px;font-weight:600;font-size:13px;margin-bottom:14px;cursor:pointer;"><input type="checkbox" id="ver-inperson"/> In-person student ID &amp; room verification completed</label>` : ''}
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            ${s.status !== 'APPROVED' ? `<button class="btn btn-secondary" id="act-approve">Approve</button>` : ''}
            ${s.status === 'PENDING' ? `<button class="btn btn-outline" id="act-reject">Reject</button>` : ''}
            ${s.status === 'APPROVED' ? `<button class="btn btn-outline" id="act-suspend">Suspend</button><button class="btn btn-danger" id="act-revoke">Revoke (Left Hostel)</button>` : ''}
          </div>`, () => {
          const runAct = async (action) => {
            try {
              await api('/api/admin/students/action', {
                method: 'POST',
                body: JSON.stringify({ studentRecordId: s.id, action, inPersonConfirmed: document.getElementById('ver-inperson') ? document.getElementById('ver-inperson').checked : false, reason: document.getElementById('ver-note').value })
              });
              closeModal(); toast('Updated (' + action + ').', 'success'); loadPageContent();
            } catch (err) { toast(err.message, 'error'); }
          };
          if (document.getElementById('act-approve')) document.getElementById('act-approve').onclick = () => runAct('APPROVE');
          if (document.getElementById('act-reject')) document.getElementById('act-reject').onclick = () => runAct('REJECT');
          if (document.getElementById('act-suspend')) document.getElementById('act-suspend').onclick = () => runAct('SUSPEND');
          if (document.getElementById('act-revoke')) document.getElementById('act-revoke').onclick = () => runAct('REVOKE');
        });
      };
    });
  }

  async function renderAdminResidents(root) {
    const res = await api('/api/admin/residents');
    root.innerHTML = `
      <div class="ed-section-head">
        <div><div class="eyebrow" style="color:var(--forest);">Official Roster</div><h1 class="serif" style="font-size:40px;font-weight:600;">Hostel Resident Register</h1></div>
        <button class="btn btn-secondary" id="res-csv-btn">Import CSV</button>
      </div>
      <div class="ed-card" style="margin-bottom:20px;">
        <form id="res-form" style="display:flex;flex-wrap:wrap;gap:12px;align-items:flex-end;">
          <div class="field" style="margin:0;flex:1;min-width:140px;"><label>Student ID</label><input class="input" name="studentId" required placeholder="DEMO-CS-106"/></div>
          <div class="field" style="margin:0;flex:1.5;min-width:180px;"><label>Full Name</label><input class="input" name="fullName" required placeholder="Resident Name"/></div>
          <div class="field" style="margin:0;flex:0.8;min-width:100px;"><label>Room</label><input class="input" name="roomNumber" required placeholder="C-210"/></div>
          <label style="display:flex;align-items:center;gap:6px;padding:11px 4px;font-weight:600;"><input type="checkbox" name="activeResident" checked/> Active</label>
          <button type="submit" class="btn btn-primary">Save Resident</button>
        </form>
      </div>
      <div class="table-wrap">
        <table class="data-table">
          <thead><tr><th>Student ID</th><th>Full Name</th><th>Room</th><th>Residency</th><th>Updated</th></tr></thead>
          <tbody>
            ${res.residents.length ? res.residents.map(r => `<tr><td><b>${esc(r.studentId)}</b></td><td>${esc(r.fullName)}</td><td>${esc(r.roomNumber)}</td><td><span class="badge ${r.activeResident ? 'badge-forest' : 'badge-reopened'}">${r.activeResident ? 'Active' : 'Inactive'}</span></td><td class="helper">${fmtTime(r.updatedAt)}</td></tr>`).join('') : '<tr><td colspan="5" style="text-align:center;padding:24px;" class="helper">Register is empty.</td></tr>'}
          </tbody>
        </table>
      </div>`;

    document.getElementById('res-form').onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await api('/api/admin/residents', { method: 'POST', body: JSON.stringify({ studentId: fd.get('studentId'), fullName: fd.get('fullName'), roomNumber: fd.get('roomNumber'), activeResident: !!fd.get('activeResident') }) });
        toast('Resident saved.', 'success'); loadPageContent();
      } catch (err) { toast(err.message, 'error'); }
    };
    document.getElementById('res-csv-btn').onclick = () => openModal('Import Residents CSV', `
      <p class="helper" style="margin-bottom:10px;">Format: <code>studentId,fullName,roomNumber,active</code></p>
      <input type="file" accept=".csv" id="csv-file-input" style="margin-bottom:10px;"/>
      <textarea class="textarea" id="csv-text-area" placeholder="DEMO-CS-110,Ananya Rao,C-301,true"></textarea>
      <button class="btn btn-primary btn-block" style="margin-top:12px;" id="csv-run-import">Validate &amp; Import</button>`, () => {
      document.getElementById('csv-file-input').onchange = async (e) => { if (e.target.files[0]) document.getElementById('csv-text-area').value = await e.target.files[0].text(); };
      document.getElementById('csv-run-import').onclick = async () => {
        try {
          const out = await api('/api/admin/residents/import-csv', { method: 'POST', body: JSON.stringify({ csvText: document.getElementById('csv-text-area').value }) });
          closeModal(); toast(`Imported ${out.importedCount}, errors ${out.errors.length}.`, out.errors.length ? 'warn' : 'success'); loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    });
  }

  async function renderAdminComplaints(root) {
    const statusFilter = state.compFilter || 'ALL';
    const data = await api('/api/feedback?sort=MOST_SUPPORTED' + (statusFilter !== 'ALL' ? '&status=' + statusFilter : ''));
    const posts = data.posts || [];

    root.innerHTML = `
      <div class="ed-section-head">
        <div><div class="eyebrow" style="color:var(--terracotta);">Resolution Workflow</div><h1 class="serif" style="font-size:40px;font-weight:600;">Complaint Management</h1></div>
        <select class="select" id="comp-status-filter" style="width:auto;">
          <option value="ALL">All Statuses</option>
          ${STATUSES.map(s => `<option value="${s}" ${statusFilter === s ? 'selected' : ''}>${s}</option>`).join('')}
        </select>
      </div>
      <div style="display:flex;flex-direction:column;gap:16px;">
        ${posts.length ? posts.map(p => `
          <div class="ed-card">
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:8px;">
              <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
                ${statusBadge(p.status, p.statusLabel)}
                <span class="badge badge-terra">${esc(p.mealDate)} &bull; ${esc(p.mealLabel)}</span>
                <span class="badge badge-neutral">${p.supportCount} supports &bull; ${p.overallRating}/5</span>
              </div>
              <button class="btn btn-ghost btn-sm" data-ident="${p.id}">Identify Author</button>
            </div>
            <h3 class="serif" style="font-size:24px;margin-bottom:4px;">${esc(p.title)}</h3>
            <p class="helper" style="margin-bottom:8px;">Public label: ${esc(p.publicAuthorLabel)}</p>
            <p style="margin-bottom:10px;">${esc(p.description)}</p>
            ${timelineHtml(p.status)}
            <form data-mod-form="${p.id}" style="margin-top:14px;padding-top:14px;border-top:1px solid var(--rule);display:flex;flex-wrap:wrap;gap:10px;align-items:center;">
              <select class="select" name="status" style="width:auto;">
                <option value="ACKNOWLEDGED" ${p.status === 'ACKNOWLEDGED' ? 'selected' : ''}>Acknowledged</option>
                <option value="IN_PROGRESS" ${p.status === 'IN_PROGRESS' ? 'selected' : ''}>In Progress</option>
                <option value="RESOLVED" ${p.status === 'RESOLVED' ? 'selected' : ''}>Resolved</option>
              </select>
              <input class="input" name="message" required minlength="5" style="flex:1;min-width:220px;" placeholder="Mandatory official action note before resolving..."/>
              <button type="submit" class="btn btn-secondary btn-sm">Post Official Update</button>
              <button type="button" class="btn btn-outline btn-sm" data-open-thread="${p.id}">Thread</button>
            </form>
          </div>`).join('') : '<div class="empty-state"><h3 class="serif" style="font-size:24px;">No complaints in this filter</h3></div>'}
      </div>`;

    document.getElementById('comp-status-filter').onchange = (e) => { state.compFilter = e.target.value; loadPageContent(); };
    root.querySelectorAll('[data-open-thread]').forEach(b => { b.onclick = () => navigate('feedback-detail', { selectedPostId: b.dataset.openThread }); });
    root.querySelectorAll('[data-ident]').forEach(b => {
      b.onclick = async () => {
        try {
          const s = await api('/api/admin/moderation/author?postId=' + encodeURIComponent(b.dataset.ident));
          openModal('Authorized Author Identification', `<div><b>Name:</b> ${esc(s.fullName)}</div><div><b>Student ID:</b> ${esc(s.studentId)}</div><div><b>Room:</b> ${esc(s.roomNumber)}</div>`);
        } catch (err) { toast(err.message, 'error'); }
      };
    });
    root.querySelectorAll('[data-mod-form]').forEach(form => {
      form.onsubmit = async (e) => {
        e.preventDefault();
        const fd = new FormData(form);
        try {
          await api('/api/admin/moderation/respond', { method: 'POST', body: JSON.stringify({ postId: form.dataset.modForm, status: fd.get('status'), message: fd.get('message') }) });
          toast('Official response posted.', 'success'); loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    });
  }

  async function renderAdminModeration(root) {
    const [cmtRes, auditRes] = await Promise.all([api('/api/admin/moderation/comments'), api('/api/admin/audit')]);
    const comments = cmtRes.comments || [];
    const modLogs = (auditRes.entries || []).filter(a => a.actionType.includes('COMMENT') || a.actionType.includes('ADMIN_RESPONSE'));

    root.innerHTML = `
      <div class="ed-section-head">
        <div><div class="eyebrow" style="color:var(--terracotta);">Community Safety</div><h1 class="serif" style="font-size:40px;font-weight:600;">Comment Moderation</h1></div>
      </div>
      <div style="display:flex;flex-direction:column;gap:12px;margin-bottom:24px;">
        ${comments.length ? comments.map(c => `
          <div class="ed-card">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
              <div><b>${esc(c.publicAuthorLabel)}</b> <span class="helper">on "${esc(c.postTitle || c.postId)}"</span></div>
              ${c.hiddenByModerator ? '<span class="badge badge-reopened">Hidden</span>' : '<span class="badge badge-open">Reported</span>'}
            </div>
            <p style="margin-bottom:6px;">${esc(c.rawBody || c.body)}</p>
            <p class="helper" style="margin-bottom:10px;">Reason: ${esc(c.reportReason || '—')}</p>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              ${!c.hiddenByModerator ? `<button class="btn btn-danger btn-sm" data-hide-c="${c.id}">Hide Abusive Comment</button>` : ''}
              <button class="btn btn-outline btn-sm" data-restore-c="${c.id}">${c.hiddenByModerator ? 'Restore Comment' : 'Dismiss Report'}</button>
              <button class="btn btn-ghost btn-sm" data-open-p="${c.postId}">View Post</button>
            </div>
          </div>`).join('') : '<div class="empty-state"><h3 class="serif" style="font-size:24px;">No reported comments in queue</h3></div>'}
      </div>
      <div class="ed-card">
        <h3 class="serif" style="font-size:24px;margin-bottom:10px;">Moderation Audit History</h3>
        <div class="table-wrap"><table class="data-table"><thead><tr><th>Time</th><th>Action</th><th>Actor</th><th>Details</th></tr></thead><tbody>
          ${modLogs.slice(0, 20).map(a => `<tr><td class="helper">${fmtTime(a.timestamp)}</td><td><span class="badge badge-neutral">${esc(a.actionLabel)}</span></td><td>${esc(a.actorName)}</td><td>${esc(a.details)}</td></tr>`).join('')}
        </tbody></table></div>
      </div>`;

    root.querySelectorAll('[data-open-p]').forEach(b => { b.onclick = () => navigate('feedback-detail', { selectedPostId: b.dataset.openP }); });
    root.querySelectorAll('[data-hide-c]').forEach(b => {
      b.onclick = () => openModal('Hide Comment', `<form id="hide-c-form"><div class="field"><label>Moderation Reason</label><input class="input" id="hide-reason" required minlength="5"/></div><button type="submit" class="btn btn-danger btn-block">Hide Comment</button></form>`, () => {
        document.getElementById('hide-c-form').onsubmit = async (e) => {
          e.preventDefault();
          try {
            await api('/api/admin/moderation/comment-action', { method: 'POST', body: JSON.stringify({ commentId: b.dataset.hideC, action: 'HIDE', reason: document.getElementById('hide-reason').value }) });
            closeModal(); toast('Comment hidden.', 'warn'); loadPageContent();
          } catch (err) { toast(err.message, 'error'); }
        };
      });
    });
    root.querySelectorAll('[data-restore-c]').forEach(b => {
      b.onclick = async () => {
        try {
          await api('/api/admin/moderation/comment-action', { method: 'POST', body: JSON.stringify({ commentId: b.dataset.restoreC, action: 'UNHIDE', reason: 'Reviewed by moderator' }) });
          toast('Report cleared.', 'success'); loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    });
  }

  async function renderAdminReports(root) {
    const rf = state.reportFilter || { from: '', to: '', meal: 'ALL' };
    const qs = new URLSearchParams();
    if (rf.from) qs.set('from', rf.from);
    if (rf.to) qs.set('to', rf.to);
    if (rf.meal !== 'ALL') qs.set('meal', rf.meal);

    const r = await api('/api/reports?' + qs.toString());
    const cat = r.categoryAverages;

    root.innerHTML = `
      <div class="ed-section-head">
        <div>
          <div class="eyebrow" style="color:var(--forest);">Food Quality Intelligence</div>
          <h1 class="serif" style="font-size:40px;font-weight:600;">Analytics &amp; CSV Reports</h1>
          <p class="helper">Food rating averages strictly exclude support votes and comments</p>
        </div>
        <button class="btn btn-secondary" id="r-export-csv">Export CSV Report</button>
      </div>

      <div class="ed-card" style="margin-bottom:20px;padding:16px;display:flex;flex-wrap:wrap;gap:10px;align-items:center;">
        <label class="helper">From:</label><input class="input" type="date" id="r-from" value="${esc(rf.from)}" style="width:auto;"/>
        <label class="helper">To:</label><input class="input" type="date" id="r-to" value="${esc(rf.to)}" style="width:auto;"/>
        <select class="select" id="r-meal" style="width:auto;"><option value="ALL">All Meals</option>${MEALS.map(m => `<option value="${m.code}" ${rf.meal === m.code ? 'selected' : ''}>${m.label}</option>`).join('')}</select>
        <button class="btn btn-dark btn-sm" id="r-apply">Apply Filter</button>
        <button class="btn btn-outline btn-sm" id="r-clear">Reset</button>
      </div>

      <section class="kpi-strip">
        <div class="kpi-cell"><div class="eyebrow helper">Approved Students</div><div class="kpi-num">${r.approvedStudentsCount}</div><div class="helper">${r.pendingVerificationCount} pending</div></div>
        <div class="kpi-cell"><div class="eyebrow helper">Sample Size</div><div class="kpi-num">n = ${r.totalFeedbackPosts}</div><div class="helper">${r.adminResponseCount} official notes</div></div>
        <div class="kpi-cell"><div class="eyebrow helper">Overall Average</div><div class="kpi-num" style="color:var(--terracotta);">${r.totalFeedbackPosts ? r.overallAverageRating.toFixed(2) : '—'}</div><div class="helper">Out of 5.00</div></div>
        <div class="kpi-cell"><div class="eyebrow helper">Open / Resolved</div><div class="kpi-num">${r.openComplaintCount} / ${r.resolvedComplaintCount}</div><div class="helper">Issue resolution</div></div>
      </section>

      <div class="grid-2" style="margin-bottom:20px;">
        <div class="ed-card"><h3 class="serif" style="font-size:24px;margin-bottom:10px;">Category Comparison (n=${cat.sampleSize})</h3>
          ${cat.sampleSize ? svgBarChart([{ label: 'Taste', value: cat.taste }, { label: 'Quality', value: cat.quality }, { label: 'Quantity', value: cat.quantity }, { label: 'Hygiene', value: cat.hygiene }, { label: 'Overall', value: cat.overall }]) : '<div class="empty-state"><p class="helper">No ratings yet.</p></div>'}
        </div>
        <div class="ed-card"><h3 class="serif" style="font-size:24px;margin-bottom:10px;">Meal-Wise Averages</h3>
          ${svgBarChart((r.mealAverages || []).filter(m => m.sampleSize > 0).map(m => ({ label: `${m.mealLabel} (n=${m.sampleSize})`, value: m.averageOverall })))}
        </div>
      </div>

      <div class="grid-2">
        <div class="ed-card"><h3 class="serif" style="font-size:24px;margin-bottom:10px;">Top Complaint Tags</h3>
          ${(r.topComplaintTags || []).length ? r.topComplaintTags.map(t => `<div style="display:flex;justify-content:space-between;padding:8px 0;border-bottom:1px solid var(--rule);"><span class="badge badge-neutral">${esc(t.label)}</span><b>${t.count}</b></div>`).join('') : '<p class="helper">No tags recorded.</p>'}
        </div>
        <div class="ed-card"><h3 class="serif" style="font-size:24px;margin-bottom:10px;">Weekly Rating Trends</h3>${svgTrendChart(r.weeklyTrends)}</div>
      </div>`;

    document.getElementById('r-export-csv').onclick = async () => {
      try {
        const headers = authToken ? { 'Authorization': 'Bearer ' + authToken } : {};
        const res = await fetch(`${API_BASE}/api/reports/export.csv?${qs.toString()}`, {
          credentials: 'include',
          headers
        });
        if (!res.ok) throw new Error('Export failed (' + res.status + ')');
        const blob = await res.blob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = 'tastetrack-report.csv';
        document.body.appendChild(a);
        a.click();
        a.remove();
        URL.revokeObjectURL(url);
      } catch (err) { toast(err.message, 'error'); }
    };
    document.getElementById('r-apply').onclick = () => {
      state.reportFilter = { from: document.getElementById('r-from').value, to: document.getElementById('r-to').value, meal: document.getElementById('r-meal').value };
      loadPageContent();
    };
    document.getElementById('r-clear').onclick = () => { state.reportFilter = { from: '', to: '', meal: 'ALL' }; loadPageContent(); };
  }

  async function renderAdminSettings(root) {
    const [cfg, audit] = await Promise.all([api('/api/admin/settings'), api('/api/admin/audit')]);
    root.innerHTML = `
      <div class="ed-section-head">
        <div><div class="eyebrow" style="color:var(--forest);">System Administration</div><h1 class="serif" style="font-size:40px;font-weight:600;">Settings, Backups &amp; Audit</h1><p class="helper">Storage: <code>${esc(cfg.dataDir)}</code></p></div>
      </div>
      <div class="grid-2" style="margin-bottom:20px;">
        <div class="ed-card">
          <h3 class="serif" style="font-size:24px;margin-bottom:12px;">Low-Rated Meal Threshold</h3>
          <form id="cfg-form">
            <div class="grid-form-2">
              <div class="field"><label>Flag Avg Rating &le;</label><input class="input" type="number" step="0.1" min="1" max="5" id="cfg-thresh" value="${cfg.lowRatedMealThreshold}"/></div>
              <div class="field"><label>Min Sample Size</label><input class="input" type="number" min="1" max="100" id="cfg-min" value="${cfg.minSampleSizeForMealAlert}"/></div>
            </div>
            <button class="btn btn-primary" type="submit">Save Threshold</button>
          </form>
        </div>
        <div class="ed-card">
          <h3 class="serif" style="font-size:24px;margin-bottom:12px;">Local Backup &amp; Recovery</h3>
          <button class="btn btn-secondary btn-sm" id="bk-create" style="margin-bottom:12px;">Create Backup Snapshot</button>
          <div style="display:flex;gap:8px;align-items:center;">
            <select class="select" id="bk-select" style="flex:1;">${(cfg.backups || []).length ? cfg.backups.map(b => `<option value="${esc(b)}">${esc(b)}</option>`).join('') : '<option value="">No backups yet</option>'}</select>
            <button class="btn btn-danger btn-sm" id="bk-restore" ${(cfg.backups || []).length ? '' : 'disabled'}>Restore</button>
          </div>
        </div>
      </div>
      <div class="ed-card">
        <h3 class="serif" style="font-size:24px;margin-bottom:10px;">Full Audit Log (${(audit.entries || []).length})</h3>
        <div class="table-wrap"><table class="data-table"><thead><tr><th>Timestamp</th><th>Event</th><th>Actor</th><th>Details</th></tr></thead><tbody>
          ${(audit.entries || []).slice(0, 30).map(a => `<tr><td class="helper">${fmtTime(a.timestamp)}</td><td><span class="badge badge-neutral">${esc(a.actionLabel)}</span></td><td>${esc(a.actorName)}</td><td>${esc(a.details)}</td></tr>`).join('')}
        </tbody></table></div>
      </div>`;

    document.getElementById('cfg-form').onsubmit = async (e) => {
      e.preventDefault();
      try {
        await api('/api/admin/settings', { method: 'POST', body: JSON.stringify({ operation: 'THRESHOLD', lowRatedMealThreshold: Number(document.getElementById('cfg-thresh').value), minSampleSizeForMealAlert: Number(document.getElementById('cfg-min').value) }) });
        toast('Threshold updated.', 'success');
      } catch (err) { toast(err.message, 'error'); }
    };
    document.getElementById('bk-create').onclick = async () => {
      try {
        const res = await api('/api/admin/settings', { method: 'POST', body: JSON.stringify({ operation: 'BACKUP' }) });
        toast('Created snapshot ' + res.backupName, 'success'); loadPageContent();
      } catch (err) { toast(err.message, 'error'); }
    };
    if (document.getElementById('bk-restore')) {
      document.getElementById('bk-restore').onclick = async () => {
        const name = document.getElementById('bk-select').value;
        if (!name || !confirm('Restore local data from ' + name + '?')) return;
        try {
          await api('/api/admin/settings', { method: 'POST', body: JSON.stringify({ operation: 'RESTORE', backupName: name }) });
          toast('Backup restored cleanly!', 'success'); loadPageContent();
        } catch (err) { toast(err.message, 'error'); }
      };
    }
  }

  bootstrap();
})();
