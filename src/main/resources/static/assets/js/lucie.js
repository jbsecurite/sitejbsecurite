/* Lucie — assistante virtuelle de JB Sécurité.
   La conversation est conservée le temps de la visite (sessionStorage) pour
   suivre le visiteur de page en page. Les réponses viennent de /api/lucie. */
(function () {
  'use strict';

  var STORAGE_KEY = 'jb-lucie';
  var API = '/api/lucie';

  function init() {
    var root = document.querySelector('[data-lucie]');
    if (!root) return;
    // Pas de chat dans les aperçus du back-office (pages affichées en iframe).
    if (window.self !== window.top) { root.remove(); return; }

    var launcher = root.querySelector('[data-lucie-open]');
    var panel = root.querySelector('.lucie__panel');
    var closeBtn = root.querySelector('[data-lucie-close]');
    var log = root.querySelector('[data-lucie-log]');
    var chips = root.querySelector('[data-lucie-chips]');
    var form = root.querySelector('[data-lucie-form]');
    var input = root.querySelector('[data-lucie-input]');
    var send = root.querySelector('[data-lucie-send]');
    var remainingEl = root.querySelector('[data-lucie-remaining]');
    var maxQuestions = parseInt(root.getAttribute('data-max-questions'), 10) || 5;

    var state = load();
    var session = null; // { header, token } obtenu à la première ouverture
    var busy = false;

    function load() {
      try {
        var saved = JSON.parse(sessionStorage.getItem(STORAGE_KEY));
        if (saved && Array.isArray(saved.messages)) return saved;
      } catch (e) { /* stockage indisponible ou corrompu */ }
      return { open: false, messages: [], remaining: null };
    }

    function save() {
      try { sessionStorage.setItem(STORAGE_KEY, JSON.stringify(state)); } catch (e) { /* ignore */ }
    }

    /* ---------- Rendu sûr : texte brut + liens construits dans le DOM ---------- */
    var LINK = /(\b[a-z0-9-]+\.html\b)|(\b0\d(?:[ .]?\d{2}){4}\b)|([\w.+-]+@[\w-]+(?:\.[\w-]+)+)|(\bhttps?:\/\/[^\s<>()]+[^\s<>().,;:!?])/gi;

    function fillText(el, text) {
      var last = 0, match;
      LINK.lastIndex = 0;
      while ((match = LINK.exec(text)) !== null) {
        if (match.index > last) el.appendChild(document.createTextNode(text.slice(last, match.index)));
        var a = document.createElement('a');
        var value = match[0];
        if (match[1]) a.href = '/' + value;
        else if (match[2]) a.href = 'tel:+33' + value.replace(/\D/g, '').slice(1);
        else if (match[3]) a.href = 'mailto:' + value;
        else { a.href = value; a.target = '_blank'; a.rel = 'noopener noreferrer'; }
        a.textContent = value;
        el.appendChild(a);
        last = match.index + value.length;
      }
      if (last < text.length) el.appendChild(document.createTextNode(text.slice(last)));
    }

    function bubble(role, text) {
      var p = document.createElement('p');
      p.className = 'lucie__msg ' + (role === 'user' ? 'lucie__msg--user' : role === 'error' ? 'lucie__msg--error' : 'lucie__msg--bot');
      if (role === 'user') p.textContent = text; else fillText(p, text);
      log.appendChild(p);
      return p;
    }

    function scrollDown() { log.scrollTop = log.scrollHeight; }

    /* Questions proposées après une réponse : seules celles de la dernière
       réponse restent affichées. */
    function clearFollowUps() {
      log.querySelectorAll('[data-lucie-followups]').forEach(function (el) { el.remove(); });
    }

    function followUps(list) {
      clearFollowUps();
      if (!list || !list.length) return;
      var box = document.createElement('div');
      box.className = 'lucie__chips';
      box.setAttribute('data-lucie-followups', '');
      list.slice(0, 5).forEach(function (q) {
        var b = document.createElement('button');
        b.type = 'button';
        b.className = 'lucie__chip';
        b.textContent = q;
        b.disabled = remaining() <= 0;
        box.appendChild(b);
      });
      log.appendChild(box);
    }

    function renderHistory() {
      state.messages.forEach(function (m) { bubble(m.role, m.content); });
      if (chips) chips.hidden = state.messages.length > 0;
      updateQuota();
      scrollDown();
    }

    function remaining() { return state.remaining == null ? maxQuestions : state.remaining; }

    function updateQuota() {
      var left = remaining();
      if (remainingEl) remainingEl.textContent = String(left);
      var exhausted = left <= 0;
      input.disabled = exhausted || busy;
      send.disabled = exhausted || busy;
      input.placeholder = exhausted ? 'Nombre maximal de questions atteint' : 'Écrivez votre question…';
      log.querySelectorAll('.lucie__chip').forEach(function (b) { b.disabled = exhausted || busy; });
    }

    /* ---------- Ouverture / fermeture ---------- */
    function open(focusInput) {
      panel.hidden = false;
      launcher.hidden = true;
      launcher.setAttribute('aria-expanded', 'true');
      state.open = true;
      save();
      scrollDown();
      if (focusInput !== false) {
        if (!input.disabled) input.focus(); else closeBtn.focus();
      }
      ensureSession();
    }

    function close() {
      panel.hidden = true;
      launcher.hidden = false;
      launcher.setAttribute('aria-expanded', 'false');
      state.open = false;
      save();
      launcher.focus();
    }

    function ensureSession() {
      if (session) return Promise.resolve(session);
      return fetch(API + '/session', { credentials: 'same-origin', headers: { Accept: 'application/json' } })
        .then(function (r) { if (!r.ok) throw new Error('session ' + r.status); return r.json(); })
        .then(function (data) {
          session = { header: data.csrfHeader, token: data.csrfToken };
          if (typeof data.maxQuestions === 'number') maxQuestions = data.maxQuestions;
          if (typeof data.remaining === 'number') { state.remaining = data.remaining; save(); updateQuota(); }
          return session;
        });
    }

    /* ---------- Envoi d'une question ---------- */
    function ask(question) {
      question = (question || '').trim();
      if (!question || busy || remaining() <= 0) return;

      if (chips) chips.hidden = true;
      clearFollowUps();
      bubble('user', question);
      state.messages.push({ role: 'user', content: question });
      save();
      input.value = '';
      busy = true;
      updateQuota();

      var typing = document.createElement('div');
      typing.className = 'lucie__msg lucie__msg--bot lucie__typing';
      typing.setAttribute('aria-label', 'Lucie écrit…');
      typing.innerHTML = '<span></span><span></span><span></span>';
      log.appendChild(typing);
      scrollDown();

      ensureSession()
        .then(function (s) {
          var headers = { 'Content-Type': 'application/json', Accept: 'application/json' };
          headers[s.header] = s.token;
          var history = state.messages
            .filter(function (m) { return m.role === 'user' || m.role === 'assistant'; })
            .slice(-12);
          return fetch(API + '/messages', {
            method: 'POST',
            credentials: 'same-origin',
            headers: headers,
            body: JSON.stringify({ messages: history })
          });
        })
        .then(function (r) {
          if (r.status === 403) session = null; // jeton expiré : on le redemandera
          return r.json().catch(function () { return {}; }).then(function (data) { return { ok: r.ok, data: data }; });
        })
        .then(function (res) {
          if (typeof res.data.remaining === 'number') state.remaining = res.data.remaining;
          if (res.ok && res.data.reply) {
            state.messages.push({ role: 'assistant', content: res.data.reply });
            bubble('assistant', res.data.reply);
            followUps(res.data.suggestions);
          } else {
            dropLastQuestion();
            bubble('error', res.data.error || 'Je n’ai pas pu répondre. Réessayez dans un instant ou appelez le 09 80 26 55 90.');
          }
        })
        .catch(function () {
          dropLastQuestion();
          bubble('error', 'Connexion impossible. Vérifiez votre réseau ou appelez le 09 80 26 55 90.');
        })
        .then(function () {
          typing.remove();
          busy = false;
          save();
          updateQuota();
          scrollDown();
          if (!input.disabled && !panel.hidden) input.focus();
        });
    }

    /* Une question restée sans réponse n'est pas gardée dans l'historique
       (l'IA attend une alternance visiteur / assistante). */
    function dropLastQuestion() {
      var last = state.messages[state.messages.length - 1];
      if (last && last.role === 'user') state.messages.pop();
    }

    /* ---------- Événements ---------- */
    launcher.addEventListener('click', function () { open(); });
    closeBtn.addEventListener('click', close);
    panel.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') { e.preventDefault(); close(); }
    });
    form.addEventListener('submit', function (e) { e.preventDefault(); ask(input.value); });
    // Suggestions d'accueil et questions proposées après chaque réponse.
    log.addEventListener('click', function (e) {
      var chip = e.target.closest('.lucie__chip');
      if (chip && !chip.disabled) ask(chip.textContent);
    });

    renderHistory();
    if (state.open) open(false);
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
