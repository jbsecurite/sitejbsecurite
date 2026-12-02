/* ==========================================================================
   JB Sécurité – Front office : interactions & animations (JavaScript natif)
   ========================================================================== */
;(function () {
  'use strict'

  const $ = (sel, ctx = document) => ctx.querySelector(sel)
  const $$ = (sel, ctx = document) => Array.from(ctx.querySelectorAll(sel))
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

  /* ------------------------------------------------------------------------
     Envoi des formulaires
     Aucun back-end n'est encore branché : l'envoi est simulé. Remplacer le corps
     de cette fonction par un fetch() vers l'API du back office le moment venu.
     ------------------------------------------------------------------------ */
  async function submitForm(kind, data) {
    await wait(1200)
    console.info('[formulaire:' + kind + ']', data)
  }

  /* Index de la recherche du header */
  const SEARCH_INDEX = [
    { label: 'Accueil', url: 'index.html', keywords: 'accueil jb securite amiens' },
    { label: 'Sécurité événementielle', url: 'nos-prestations.html?filtre=evenementiel', keywords: 'evenement festival concert soiree salon gala foule' },
    { label: 'Gardiennage & surveillance fixe', url: 'nos-prestations.html?filtre=gardiennage', keywords: 'gardiennage chantier btp entrepot usine ronde surveillance ssiap incendie' },
    { label: 'Maître-chien / cynophile', url: 'nos-prestations.html?filtre=cynophile', keywords: 'chien cynophile maitre-chien binome patrouille' },
    { label: 'Filtrage & palpation', url: 'nos-prestations.html?filtre=evenementiel', keywords: 'filtrage palpation controle acces discotheque bar nuit' },
    { label: 'Accueil sécurisé & accréditations', url: 'nos-prestations.html?filtre=protection', keywords: 'accueil hotesse badge accreditation invites liste reception salon entreprise' },
    { label: 'Méthodologie en 4 étapes', url: 'nos-prestations.html#methodologie', keywords: 'audit methode protocole etapes' },
    { label: 'Notre équipe', url: 'notre-equipe.html', keywords: 'equipe agents direction organigramme valeurs' },
    { label: 'Code de déontologie CNAPS', url: 'notre-equipe.html#deontologie', keywords: 'cnaps deontologie csi reglementation loi' },
    { label: 'Recrutement / candidature', url: 'notre-equipe.html#postuler', keywords: 'recrutement emploi candidature postuler carriere' },
    { label: 'Demande de devis', url: 'devis-contact.html', keywords: 'devis cotation tarif prix contact' },
    { label: 'Zone d’intervention', url: 'devis-contact.html#zone', keywords: 'zone amiens lille paris beauvais hauts-de-france ile-de-france' },
    { label: 'FAQ', url: 'devis-contact.html#faq', keywords: 'faq questions delai tarif confidentialite' },
    { label: 'Mentions légales', url: 'mentions-legales.html', keywords: 'mentions legales rgpd confidentialite' },
  ]

  const normalize = (s) => s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '')
  const currentFile = () => location.pathname.split('/').pop() || 'index.html'

  /* ------------------------------------------------------------------------
     Écran de chargement (une seule fois par session)
     ------------------------------------------------------------------------ */
  function runPreloader(onDone) {
    const el = $('.preloader')
    if (!el || document.documentElement.classList.contains('no-preloader')) return onDone()
    try {
      sessionStorage.setItem('jb-preloaded', '1')
    } catch (e) {}
    setTimeout(
      () => {
        el.classList.add('is-done')
        onDone()
        setTimeout(() => el.remove(), 900)
      },
      reducedMotion ? 0 : 1400,
    )
  }

  /* ------------------------------------------------------------------------
     Titres qui apparaissent mot par mot : <h1 data-words>…<span class="hl">…</span></h1>
     ------------------------------------------------------------------------ */
  function initWords() {
    $$('[data-words]').forEach((el) => {
      const full = el.textContent.replace(/\s+/g, ' ').trim()
      const frag = document.createDocumentFragment()
      let i = 0
      const addWords = (text, cls) => {
        text.split(/(\s+)/).forEach((part) => {
          if (!part) return
          if (/^\s+$/.test(part)) return frag.append(' ')
          const outer = document.createElement('span')
          outer.className = 'w'
          outer.setAttribute('aria-hidden', 'true')
          const inner = document.createElement('span')
          inner.className = 'w__i' + (cls ? ' ' + cls : '')
          inner.style.setProperty('--i', i++)
          inner.textContent = part
          outer.append(inner)
          frag.append(outer)
        })
      }
      el.childNodes.forEach((node) => addWords(node.textContent, node.nodeType === 1 ? node.className : ''))
      const sr = document.createElement('span')
      sr.className = 'sr-only'
      sr.textContent = full
      frag.append(sr)
      el.replaceChildren(frag)
      el.style.setProperty('--base', (parseFloat(el.dataset.words) || 0) + 's')
      requestAnimationFrame(() => requestAnimationFrame(() => el.classList.add('words-in')))
    })
  }

  /* ------------------------------------------------------------------------
     Apparition au scroll : [data-reveal], groupes en cascade [data-stagger]
     ------------------------------------------------------------------------ */
  function initReveal() {
    $$('[data-stagger]').forEach((group) => {
      const step = parseFloat(group.dataset.stagger) || 0.12
      const base = parseFloat(group.dataset.delay) || 0
      const type = group.dataset.staggerType || 'up'
      Array.from(group.children).forEach((child, i) => {
        if (!child.hasAttribute('data-reveal')) child.setAttribute('data-reveal', type)
        child.style.setProperty('--d', base + i * step + 's')
      })
    })
    $$('[data-reveal][data-delay]').forEach((el) => el.style.setProperty('--d', el.dataset.delay + 's'))

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return
          const el = entry.target
          el.classList.add('is-visible')
          observer.unobserve(el)
          if (!el.hasAttribute('data-reveal')) return
          // Une fois l'apparition terminée, on rend la main aux transitions propres à l'élément (survol…).
          const done = (ev) => {
            if (ev.target !== el) return
            el.removeAttribute('data-reveal')
            el.style.removeProperty('--d')
            el.removeEventListener('transitionend', done)
          }
          el.addEventListener('transitionend', done)
        })
      },
      { rootMargin: '0px 0px -60px 0px', threshold: 0.01 },
    )
    $$('[data-reveal], [data-observe]').forEach((el) => observer.observe(el))
  }

  /* ------------------------------------------------------------------------
     Compteurs animés : <span data-count="250" data-prefix="+" data-suffix=" Ans">
     ------------------------------------------------------------------------ */
  function initCounters() {
    const els = $$('[data-count]')
    if (!els.length) return
    const format = (el, v) => (el.dataset.prefix || '') + Math.round(v) + (el.dataset.suffix || '')
    els.forEach((el) => (el.textContent = format(el, 0)))
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return
          const el = entry.target
          observer.unobserve(el)
          const target = parseFloat(el.dataset.count)
          const duration = reducedMotion ? 1 : 2000
          const start = performance.now()
          const tick = (now) => {
            const t = Math.min((now - start) / duration, 1)
            const eased = t === 1 ? 1 : 1 - Math.pow(2, -10 * t)
            el.textContent = format(el, target * eased)
            if (t < 1) requestAnimationFrame(tick)
          }
          requestAnimationFrame(tick)
        })
      },
      { threshold: 0.4 },
    )
    els.forEach((el) => observer.observe(el))
  }

  /* ------------------------------------------------------------------------
     Défilement : header compact, barre de progression, parallaxe, boutons flottants
     ------------------------------------------------------------------------ */
  function initScrollEffects() {
    const header = $('.header')
    const progress = $('.progress')
    const toTop = $('.totop')
    const fcall = $('.fcall')
    const parallax = reducedMotion ? [] : $$('[data-parallax]')
    let ticking = false

    const update = () => {
      ticking = false
      const y = window.scrollY
      const max = document.documentElement.scrollHeight - window.innerHeight
      if (header) header.classList.toggle('is-compact', y > 80)
      if (progress) progress.style.transform = 'scaleX(' + (max > 0 ? y / max : 0) + ')'
      if (toTop) toTop.classList.toggle('is-shown', y > 600)
      if (fcall) fcall.classList.toggle('is-shown', y > 300)
      const vh = window.innerHeight
      parallax.forEach((el) => {
        const rect = el.parentElement.getBoundingClientRect()
        if (rect.bottom < 0 || rect.top > vh) return
        const factor = parseFloat(el.dataset.parallax)
        const offset = rect.top + rect.height / 2 - vh / 2
        // Le zoom du cadrage choisi dans la médiathèque (--crop-zoom) s'ajoute à celui de la parallaxe.
        const cropZoom = parseFloat(el.style.getPropertyValue('--crop-zoom')) || 1
        el.style.transform = 'translate3d(0,' + (-offset * factor).toFixed(1) + 'px,0) scale(' + ((el.dataset.scale || 1) * cropZoom) + ')'
      })
    }
    const onScroll = () => {
      if (!ticking) {
        ticking = true
        requestAnimationFrame(update)
      }
    }
    window.addEventListener('scroll', onScroll, { passive: true })
    window.addEventListener('resize', onScroll)
    update()

    if (toTop) toTop.addEventListener('click', () => window.scrollTo({ top: 0, behavior: reducedMotion ? 'auto' : 'smooth' }))
  }

  /* ------------------------------------------------------------------------
     Navigation : lien actif, soulignement glissant, menu mobile
     ------------------------------------------------------------------------ */
  const nav = {
    inner: null,
    indicator: null,
    active: null,
    moveTo(link) {
      if (!this.indicator) return
      if (!link) {
        this.indicator.style.opacity = '0'
        return
      }
      const left = link.getBoundingClientRect().left - this.inner.getBoundingClientRect().left
      this.indicator.style.width = link.offsetWidth + 'px'
      this.indicator.style.transform = 'translateX(' + left + 'px)'
      this.indicator.style.opacity = '1'
    },
    setActive() {
      const here = currentFile() + location.search
      let match = null
      $$('[data-nav]').forEach((a) => {
        a.classList.remove('is-active')
        a.removeAttribute('aria-current')
      })
      $$('.mainnav [data-nav]').forEach((a) => {
        if (a.dataset.nav === here) match = a
      })
      if (!match) $$('.mainnav [data-nav]').forEach((a) => a.dataset.nav === currentFile() && (match = a))
      this.active = match
      if (match) {
        $$('[data-nav="' + match.dataset.nav + '"]').forEach((a) => {
          a.classList.add('is-active')
          a.setAttribute('aria-current', 'page')
        })
      }
      this.moveTo(match)
    },
  }

  function initNav() {
    nav.inner = $('.mainnav__inner')
    nav.indicator = $('.mainnav__indicator')
    nav.setActive()
    if (nav.inner) {
      $$('.mainnav__link', nav.inner).forEach((link) => link.addEventListener('mouseenter', () => nav.moveTo(link)))
      nav.inner.addEventListener('mouseleave', () => nav.moveTo(nav.active))
      window.addEventListener('resize', () => nav.moveTo(nav.active))
      // Les polices chargées modifient la largeur des liens : on recale le soulignement.
      if (document.fonts) document.fonts.ready.then(() => nav.moveTo(nav.active))
    }

    // Menu mobile
    const open = () => document.body.classList.add('menu-open')
    const close = () => document.body.classList.remove('menu-open')
    $$('[data-menu-open]').forEach((b) => b.addEventListener('click', open))
    $$('[data-menu-close]').forEach((b) => b.addEventListener('click', close))
    document.addEventListener('keydown', (e) => e.key === 'Escape' && close())
    $$('.drawer__list > li').forEach((li, i) => li.style.setProperty('--i', i))
    $$('.drawer [data-sub-toggle]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const item = btn.closest('.acc')
        const isOpen = item.classList.toggle('is-open')
        btn.setAttribute('aria-expanded', isOpen)
      })
    })
    $$('.drawer a').forEach((a) => a.addEventListener('click', close))
    nav.closeDrawer = close
  }

  /* ------------------------------------------------------------------------
     Recherche dans le site
     ------------------------------------------------------------------------ */
  function initSearch() {
    $$('[data-search]').forEach((box) => {
      const input = $('input', box)
      const list = $('.search__results', box)
      let results = []
      let hl = 0

      const render = () => {
        const q = normalize(input.value.trim())
        if (!q) {
          list.hidden = true
          return
        }
        results = SEARCH_INDEX.filter((r) => normalize(r.label + ' ' + r.keywords).includes(q)).slice(0, 6)
        hl = Math.min(hl, Math.max(results.length - 1, 0))
        list.innerHTML = results.length
          ? results
              .map(
                (r, i) =>
                  '<li><button type="button" class="search__item' + (i === hl ? ' is-hl' : '') + '" data-url="' + r.url + '">' +
                  '<span class="mi mi-14">arrow_forward</span>' + r.label + '</button></li>',
              )
              .join('')
          : '<li class="search__empty">Aucun résultat</li>'
        list.hidden = false
      }
      const go = (url) => {
        input.value = ''
        list.hidden = true
        navigate(url)
      }
      input.addEventListener('input', () => {
        hl = 0
        render()
      })
      input.addEventListener('focus', render)
      input.addEventListener('blur', () => setTimeout(() => (list.hidden = true), 150))
      input.addEventListener('keydown', (e) => {
        if (e.key === 'ArrowDown') hl = Math.min(hl + 1, results.length - 1)
        else if (e.key === 'ArrowUp') hl = Math.max(hl - 1, 0)
        else if (e.key === 'Enter' && results[hl]) return go(results[hl].url)
        else if (e.key === 'Escape') return input.blur()
        else return
        e.preventDefault()
        render()
      })
      list.addEventListener('mousedown', (e) => e.preventDefault())
      list.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-url]')
        if (btn) go(btn.dataset.url)
      })
    })
  }

  /* ------------------------------------------------------------------------
     Transitions entre pages
     ------------------------------------------------------------------------ */
  function navigate(url) {
    const target = new URL(url, location.href)
    const samePage = target.pathname === location.pathname && target.search === location.search
    if (samePage && target.hash) {
      location.hash = target.hash
      return
    }
    if (reducedMotion) {
      location.href = target.href
      return
    }
    document.body.classList.add('is-leaving')
    setTimeout(() => (location.href = target.href), 280)
  }

  function initPageTransitions() {
    document.addEventListener('click', (e) => {
      const a = e.target.closest('a[href]')
      if (!a || e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return
      if (a.target === '_blank' || a.hasAttribute('download')) return
      const href = a.getAttribute('href')
      if (!href || href.startsWith('#') || href.startsWith('tel:') || href.startsWith('mailto:')) return
      const url = new URL(href, location.href)
      if (url.origin !== location.origin) return
      if (url.pathname === location.pathname && url.search === location.search && url.hash) return
      e.preventDefault()
      navigate(url.href)
    })
    // Retour arrière depuis le cache du navigateur : on réaffiche la page.
    window.addEventListener('pageshow', (e) => e.persisted && document.body.classList.remove('is-leaving'))
  }

  /* ------------------------------------------------------------------------
     Diaporama du hero + inclinaison 3D au survol
     ------------------------------------------------------------------------ */
  function initSlideshow() {
    const root = $('[data-slideshow]')
    if (!root) return
    const slides = $$('.slideshow__img', root)
    const barsBox = $('.slideshow__bars', root)
    const text = $('.slideshow__text', root)
    const label = $('[data-slide-label]', root)
    const title = $('[data-slide-title]', root)
    const tag = $('[data-slide-tag]', root)
    let index = 0
    let timer

    barsBox.innerHTML = slides
      .map((_, i) => '<button type="button" class="slideshow__bar" aria-label="Afficher la photo ' + (i + 1) + '"><span></span></button>')
      .join('')
    const bars = $$('.slideshow__bar', barsBox)

    const show = (i) => {
      index = (i + slides.length) % slides.length
      slides.forEach((s, n) => s.classList.toggle('is-active', n === index))
      bars.forEach((b, n) => {
        b.classList.remove('is-active')
        b.classList.toggle('is-done', n < index)
      })
      void bars[index].offsetWidth // relance l'animation de la barre
      bars[index].classList.add('is-active')
      const s = slides[index]
      label.textContent = s.dataset.label
      title.textContent = s.dataset.title
      tag.textContent = s.dataset.tag
      text.classList.remove('swap')
      void text.offsetWidth
      text.classList.add('swap')
      clearTimeout(timer)
      timer = setTimeout(() => show(index + 1), 5000)
    }
    bars.forEach((b, i) => b.addEventListener('click', () => show(i)))
    show(0)
  }

  function initTilt() {
    if (reducedMotion || !window.matchMedia('(hover: hover)').matches) return
    $$('[data-tilt]').forEach((el) => {
      el.addEventListener('mousemove', (e) => {
        const r = el.getBoundingClientRect()
        const x = (e.clientX - r.left) / r.width - 0.5
        const y = (e.clientY - r.top) / r.height - 0.5
        el.style.transform = 'perspective(1000px) rotateX(' + (-y * 12).toFixed(2) + 'deg) rotateY(' + (x * 12).toFixed(2) + 'deg)'
      })
      el.addEventListener('mouseleave', () => (el.style.transform = ''))
    })
  }

  /* ------------------------------------------------------------------------
     Bandeau photo défilant : on duplique le contenu pour une boucle continue
     ------------------------------------------------------------------------ */
  function initMarquee() {
    $$('[data-marquee]').forEach((track) => {
      Array.from(track.children).forEach((child) => {
        const clone = child.cloneNode(true)
        clone.setAttribute('aria-hidden', 'true')
        clone.setAttribute('tabindex', '-1')
        clone.dataset.clone = ''
        track.append(clone)
      })
    })
  }

  /* ------------------------------------------------------------------------
     Visionneuse photo plein écran
     Éléments : [data-gallery="nom"] avec data-src / data-caption ; bouton [data-gallery-open="nom"]
     ------------------------------------------------------------------------ */
  function initLightbox() {
    if (!$('[data-gallery]')) return
    // Photos d'un groupe actuellement affichées (les photos masquées par un filtre sont exclues).
    const visibleItems = (group) =>
      $$('[data-gallery="' + group + '"]:not([data-clone])')
        // Photos de la galerie : seules celles exclues par le filtre sont écartées (celles au-delà des 6 affichées restent consultables).
        .filter((el) => (el.classList.contains('gal__item') ? !el.classList.contains('is-filtered') : !el.hidden && !el.closest('[hidden]')))
        .map((el) => ({ src: el.dataset.src, caption: el.dataset.caption, video: el.dataset.type === 'video' }))

    const box = document.createElement('div')
    box.className = 'lightbox'
    box.setAttribute('role', 'dialog')
    box.setAttribute('aria-modal', 'true')
    box.setAttribute('aria-label', 'Galerie photo')
    box.innerHTML =
      '<button type="button" class="lightbox__btn lightbox__close" aria-label="Fermer"><span class="mi">close</span></button>' +
      '<button type="button" class="lightbox__btn lightbox__prev" aria-label="Photo précédente"><span class="mi">chevron_left</span></button>' +
      '<button type="button" class="lightbox__btn lightbox__next" aria-label="Photo suivante"><span class="mi">chevron_right</span></button>' +
      '<figure class="lightbox__figure"><img class="lightbox__img" alt="" draggable="false">' +
      '<video class="lightbox__video" controls playsinline preload="metadata" hidden></video>' +
      '<figcaption class="lightbox__caption"><p class="title fw-700"></p><p class="label-sm c-navy-muted mt-xs"></p></figcaption></figure>'
    document.body.append(box)
    const img = $('.lightbox__img', box)
    const video = $('.lightbox__video', box)
    const caption = $('.lightbox__caption .title', box)
    const counter = $('.lightbox__caption .label-sm', box)
    let list = []
    let index = 0
    let lastFocus = null

    // Coupe la vidéo en cours (changement d'élément ou fermeture).
    const stopVideo = () => {
      video.pause()
      video.removeAttribute('src')
      video.load()
    }
    const render = () => {
      const item = list[index]
      stopVideo()
      img.hidden = item.video
      video.hidden = !item.video
      if (item.video) {
        img.removeAttribute('src')
        video.src = item.src
        video.setAttribute('aria-label', item.caption)
        const playing = video.play()
        if (playing && playing.catch) playing.catch(() => {})
      } else {
        img.src = item.src
      }
      img.alt = item.caption
      caption.textContent = item.caption
      counter.textContent = index + 1 + ' / ' + list.length
    }
    const go = (delta) => {
      index = (index + delta + list.length) % list.length
      box.classList.add('is-switching')
      setTimeout(() => {
        render()
        box.classList.remove('is-switching')
      }, reducedMotion ? 0 : 200)
    }
    const open = (group, src) => {
      list = visibleItems(group)
      if (!list.length) return
      index = Math.max(0, list.findIndex((it) => it.src === src))
      render()
      lastFocus = document.activeElement
      box.classList.add('is-open')
      document.body.style.overflow = 'hidden'
      $('.lightbox__close', box).focus()
    }
    const close = () => {
      stopVideo()
      box.classList.remove('is-open')
      document.body.style.overflow = ''
      if (lastFocus) lastFocus.focus()
    }

    document.addEventListener('click', (e) => {
      const opener = e.target.closest('[data-gallery-open]')
      if (opener) return open(opener.dataset.galleryOpen, null)
      const item = e.target.closest('[data-gallery]')
      if (item) open(item.dataset.gallery, item.dataset.src)
    })
    $('.lightbox__close', box).addEventListener('click', close)
    $('.lightbox__prev', box).addEventListener('click', () => go(-1))
    $('.lightbox__next', box).addEventListener('click', () => go(1))
    box.addEventListener('click', (e) => e.target === box && close())
    document.addEventListener('keydown', (e) => {
      if (!box.classList.contains('is-open')) return
      if (e.key === 'Escape') close()
      if (e.key === 'ArrowRight') go(1)
      if (e.key === 'ArrowLeft') go(-1)
    })
    // Glissement au doigt
    let startX = null
    // (pas sur la vidéo : glisser sa barre de lecture ne doit pas changer d'élément)
    box.addEventListener('pointerdown', (e) => (startX = e.target === video ? null : e.clientX))
    box.addEventListener('pointerup', (e) => {
      if (startX === null) return
      const dx = e.clientX - startX
      startX = null
      if (Math.abs(dx) > 60) go(dx < 0 ? 1 : -1)
    })
  }

  /* ------------------------------------------------------------------------
     Accordéons (FAQ, déontologie, sous-menus) : [data-accordion="single"] = un seul ouvert
     ------------------------------------------------------------------------ */
  function initAccordions() {
    $$('[data-accordion]').forEach((group) => {
      const single = group.dataset.accordion === 'single'
      $$('.acc', group).forEach((item) => {
        const btn = $('.acc__btn', item)
        btn.setAttribute('aria-expanded', item.classList.contains('is-open'))
        btn.addEventListener('click', () => {
          const willOpen = !item.classList.contains('is-open')
          if (single)
            $$('.acc', group).forEach((other) => {
              other.classList.remove('is-open')
              $('.acc__btn', other).setAttribute('aria-expanded', 'false')
            })
          item.classList.toggle('is-open', willOpen)
          btn.setAttribute('aria-expanded', willOpen)
        })
      })
    })
  }

  /* ------------------------------------------------------------------------
     Formulaires simples : bouton en chargement puis message de confirmation
     ------------------------------------------------------------------------ */
  function setLoading(btn, loading) {
    if (!btn) return
    btn.classList.toggle('is-loading', loading)
    btn.disabled = loading
  }

  function initForms() {
    const today = new Date().toISOString().slice(0, 10)
    $$('[data-min-today]').forEach((el) => (el.min = today))
    // Date de fin : jamais avant la date de début choisie.
    $$('[data-min-from]').forEach((el) => {
      const start = document.getElementById(el.dataset.minFrom)
      if (!start) return
      start.addEventListener('change', () => {
        el.min = start.value || today
        if (el.value && start.value && el.value < start.value) el.value = start.value
      })
    })

    $$('form[data-form]').forEach((form) => {
      form.addEventListener('submit', async (e) => {
        e.preventDefault()
        const btn = $('button[type="submit"]', form)
        const success = $('[data-success]', form) || $('[data-success]', form.parentElement)
        if (success) success.classList.remove('is-shown')
        setLoading(btn, true)
        if (form.getAttribute('action')) {
          // Envoi réel au back-office (ex. candidature RH : enregistrement, cloche et e-mail).
          let ok = false
          let message = 'La transmission a échoué. Merci de réessayer ou de nous appeler au 07 86 74 77 59.'
          try {
            const res = await fetch(form.action, {
              method: 'POST',
              body: new FormData(form),
              credentials: 'same-origin',
              headers: { 'X-Requested-With': 'fetch', Accept: 'application/json' },
            })
            const data = await res.json().catch(() => ({}))
            ok = res.ok && data.ok
            if (!ok && data.error) message = data.error
          } catch (err) {
            ok = false
          }
          if (!ok) {
            setLoading(btn, false)
            window.alert(message)
            return
          }
        } else {
          await submitForm(form.dataset.form, Object.fromEntries(new FormData(form)))
        }
        setLoading(btn, false)
        // Le jeton CSRF caché doit survivre à la remise à zéro du formulaire.
        const csrf = form.querySelector('input[name="_csrf"]')
        const csrfValue = csrf ? csrf.value : null
        form.reset()
        if (csrf) csrf.value = csrfValue
        if (success) success.classList.add('is-shown')
      })
    })
  }

  /* ------------------------------------------------------------------------
     Page Prestations : filtre animé synchronisé avec l'URL (?filtre=…)
     ------------------------------------------------------------------------ */
  function initFilter() {
    const bar = $('[data-filters]')
    const grid = $('[data-filter-grid]')
    if (!bar || !grid) return
    const buttons = $$('[data-filter]', bar)
    const pill = $('.filters__pill', bar)
    const cards = $$('[data-category]', grid)
    const count = $('[data-filter-count]')
    const valid = buttons.map((b) => b.dataset.filter)
    let current = null

    const movePill = (btn) => {
      pill.style.width = btn.offsetWidth + 'px'
      pill.style.transform = 'translateX(' + btn.offsetLeft + 'px)'
    }
    const scrollToGrid = (delay) =>
      setTimeout(() => {
        const top = grid.getBoundingClientRect().top + window.scrollY - 180
        window.scrollTo({ top, behavior: reducedMotion ? 'auto' : 'smooth' })
      }, delay)

    const apply = (cat, animate) => {
      if (!valid.includes(cat)) cat = 'all'
      if (cat === current) return
      current = cat
      buttons.forEach((b) => {
        const on = b.dataset.filter === cat
        b.classList.toggle('is-active', on)
        b.setAttribute('aria-selected', on)
        if (on) {
          movePill(b)
          if (animate) b.scrollIntoView({ block: 'nearest', inline: 'nearest', behavior: 'smooth' })
        }
      })
      const shows = (c) => cat === 'all' || c.dataset.category === cat
      const n = cards.filter(shows).length
      count.textContent = n + (n > 1 ? ' Prestations Habilitées' : ' Prestation Habilitée')
      count.classList.remove('swap')
      void count.offsetWidth
      count.classList.add('swap')

      const url = location.pathname + (cat === 'all' ? '' : '?filtre=' + cat)
      history.replaceState(null, '', url)
      nav.setActive()

      if (!animate || reducedMotion) {
        grid.classList.toggle('is-filtered', cat !== 'all')
        cards.forEach((c) => (c.hidden = !shows(c)))
        return
      }
      const leaving = cards.filter((c) => !c.hidden && !shows(c))
      leaving.forEach((c) => c.classList.add('is-hiding'))
      setTimeout(
        () => {
          leaving.forEach((c) => {
            c.hidden = true
            c.classList.remove('is-hiding')
          })
          grid.classList.toggle('is-filtered', cat !== 'all')
          const entering = cards.filter(shows)
          entering.forEach((c, i) => {
            c.hidden = false
            c.classList.add('is-entering')
            c.style.transitionDelay = i * 70 + 'ms'
          })
          requestAnimationFrame(() => requestAnimationFrame(() => entering.forEach((c) => c.classList.remove('is-entering'))))
          setTimeout(() => entering.forEach((c) => (c.style.transitionDelay = '')), 900)
        },
        leaving.length ? 280 : 0,
      )
    }

    buttons.forEach((b) => b.addEventListener('click', () => apply(b.dataset.filter, true)))
    window.addEventListener('resize', () => movePill($('.filter.is-active', bar)))
    if (document.fonts) document.fonts.ready.then(() => movePill($('.filter.is-active', bar)))

    // Liens du menu vers cette même page : on filtre sans recharger.
    document.addEventListener(
      'click',
      (e) => {
        const a = e.target.closest('a[href]')
        if (!a) return
        const url = new URL(a.getAttribute('href'), location.href)
        if (url.pathname !== location.pathname || url.hash) return
        e.preventDefault()
        if (nav.closeDrawer) nav.closeDrawer()
        apply(url.searchParams.get('filtre') || 'all', true)
        scrollToGrid(50)
      },
      true,
    )

    const initial = new URLSearchParams(location.search).get('filtre') || 'all'
    apply(initial, false)
    const preloading = $('.preloader') && !document.documentElement.classList.contains('no-preloader')
    if (initial !== 'all') scrollToGrid(preloading ? 1700 : 400)
  }

  /* ------------------------------------------------------------------------
     Page Devis : formulaire en 3 étapes avec récapitulatif en direct
     ------------------------------------------------------------------------ */
  function initWizard() {
    const root = $('[data-wizard]')
    if (!root) return
    const form = $('form', root)
    const body = $('[data-wizard-body]', root)
    const successPanel = $('[data-wizard-success]', root)
    const steps = $$('.wstep', form)
    const items = $$('.stepper__item', root)
    const bars = $$('.stepper__bar', root)
    const summary = {
      mission: $('[data-sum="mission"]'),
      urgence: $('[data-sum="urgence"]'),
      zone: $('[data-sum="zone"]'),
      effectif: $('[data-sum="effectif"]'),
      state: $('[data-sum="state"]'),
      stateDot: $('[data-sum="state-dot"]'),
      progress: $('[data-sum="progress"]'),
      note: $('[data-sum="note"]'),
      noteIcon: $('[data-sum="note-icon"]'),
      noteText: $('[data-sum="note-text"]'),
    }
    let step = 1

    const swapText = (el, text) => {
      if (!el || el.textContent === text) return
      el.textContent = text
      el.classList.remove('swap')
      void el.offsetWidth
      el.classList.add('swap')
    }
    const syncChoices = () => $$('.choice', form).forEach((c) => c.classList.toggle('is-checked', $('input', c).checked))
    const updateSummary = () => {
      const checked = (name) => $('input[name="' + name + '"]:checked', form)
      swapText(summary.mission, checked('mission').dataset.label)
      swapText(summary.urgence, checked('urgence').dataset.label)
      swapText(summary.zone, $('[name="zone"]', form).value)
      swapText(summary.effectif, $('[name="effectif"]', form).value)
      const urgent = checked('urgence').value === 'urgence_24h'
      summary.note.classList.toggle('is-urgent', urgent)
      summary.noteIcon.textContent = urgent ? 'priority_high' : 'bolt'
      summary.noteText.textContent = urgent
        ? 'Priorité maximale : astreinte alertée en premier.'
        : 'Priorité assignée automatiquement selon votre sélection.'
    }
    const updateStepper = () => {
      items.forEach((it, i) => {
        it.classList.toggle('is-current', i + 1 === step)
        it.classList.toggle('is-done', i + 1 < step)
      })
      bars.forEach((b, i) => b.classList.toggle('is-filled', i + 1 < step))
      summary.progress.style.width = (step / 3) * 90 + '%'
    }
    const goTo = (n) => {
      if (n === step) return
      if (n > step) {
        for (const field of $$('[required]', steps[step - 1])) {
          if (!field.checkValidity()) return field.reportValidity()
        }
      }
      const forward = n > step
      const from = steps[step - 1]
      const to = steps[n - 1]
      step = n
      updateStepper()
      from.classList.add(forward ? 'out-left' : 'out-right')
      setTimeout(
        () => {
          from.hidden = true
          from.classList.remove('out-left', 'out-right')
          to.hidden = false
          to.classList.add(forward ? 'in-right' : 'in-left')
          setTimeout(() => to.classList.remove('in-right', 'in-left'), 400)
          const top = root.getBoundingClientRect().top
          if (top < 100) window.scrollTo({ top: window.scrollY + top - 140, behavior: 'smooth' })
        },
        reducedMotion ? 0 : 260,
      )
    }

    form.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-go]')
      if (btn) goTo(+btn.dataset.go)
    })
    form.addEventListener('change', () => {
      syncChoices()
      updateSummary()
    })
    form.addEventListener('submit', async (e) => {
      e.preventDefault()
      const btn = $('button[type="submit"]', form)
      setLoading(btn, true)
      // Envoi réel au back-office : enregistrement du devis, cloche et e-mail.
      let ok = false
      let message = 'La transmission a échoué. Merci de réessayer ou de nous appeler au 07 86 74 77 59.'
      try {
        const res = await fetch(form.action, {
          method: 'POST',
          body: new FormData(form),
          credentials: 'same-origin',
          headers: { 'X-Requested-With': 'fetch', Accept: 'application/json' },
        })
        const data = await res.json().catch(() => ({}))
        ok = res.ok && data.ok
        if (!ok && data.error) message = data.error
      } catch (err) {
        ok = false
      }
      setLoading(btn, false)
      if (!ok) {
        window.alert(message)
        return
      }
      body.hidden = true
      successPanel.hidden = false
      summary.progress.style.width = '100%'
      summary.state.textContent = 'Transmis'
      summary.stateDot.className = 'live'
      root.scrollIntoView({ behavior: 'smooth', block: 'start' })
    })
    $('[data-wizard-reset]', root).addEventListener('click', () => {
      form.reset()
      steps.forEach((s, i) => (s.hidden = i !== 0))
      step = 1
      updateStepper()
      syncChoices()
      updateSummary()
      summary.state.textContent = 'En cours'
      summary.stateDot.className = 'live live--gold'
      successPanel.hidden = true
      body.hidden = false
    })

    // Arrivée depuis « Alertes interventions » : régime d'urgence présélectionné.
    if (new URLSearchParams(location.search).has('urgence')) $('input[value="urgence_24h"]', form).checked = true
    syncChoices()
    updateSummary()
    updateStepper()
  }

  /* ------------------------------------------------------------------------
     Pièce 3D : on empile des disques entre les deux faces pour donner l'épaisseur
     ------------------------------------------------------------------------ */
  function initCoin() {
    $$('[data-coin]').forEach((coin) => {
      const layers = 16
      const thickness = parseFloat(getComputedStyle(coin.closest('.coin-stage')).getPropertyValue('--thickness')) || 14
      const frag = document.createDocumentFragment()
      for (let i = 0; i < layers; i++) {
        const edge = document.createElement('div')
        edge.className = 'coin__edge'
        const z = -thickness / 2 + (thickness * i) / (layers - 1)
        edge.style.transform = 'translateZ(' + z.toFixed(2) + 'px)'
        frag.append(edge)
      }
      coin.prepend(frag)
    })
  }

  /* ------------------------------------------------------------------------
     Hero : les 3 photos partent du cadre photo de la carte. On mesure ce cadre
     par rapport au hero pour que l'arrachement démarre exactement dessus.
     ------------------------------------------------------------------------ */
  function initTakeover() {
    const box = $('.takeover')
    const hero = box && box.closest('.hero')
    const frame = $('.slideshow__frame')
    if (!box || !hero || !frame) return
    const measure = () => {
      const h = hero.getBoundingClientRect()
      const f = frame.getBoundingClientRect()
      box.style.setProperty('--fx', f.left - h.left + 'px')
      box.style.setProperty('--fy', f.top - h.top + 'px')
      box.style.setProperty('--fw', f.width + 'px')
      box.style.setProperty('--fh', f.height + 'px')
    }
    measure()
    // La carte arrive avec une animation d'entrée : on remesure une fois qu'elle est en place.
    setTimeout(measure, 3200)
    window.addEventListener('resize', measure)
  }

  /* ------------------------------------------------------------------------
     Galerie photo de l'accueil : mosaïque paginée (6 photos + « +N photos »)
     ------------------------------------------------------------------------ */
  function initGallery() {
    const grid = $('[data-gal-grid]')
    if (!grid) return
    const PAGE = 10
    const items = $$('.gal__item', grid)
    const moreBtn = $('[data-gal-more]')
    const moreLabel = $('[data-gal-more-label]')
    let limit = PAGE
    let timer

    const updateMore = () => {
      const total = items.length
      moreBtn.parentElement.hidden = total <= limit
      // Sur la dernière photo affichée : « +N photos » pour inviter à ouvrir la visionneuse
      items.forEach((el) => el.removeAttribute('data-more'))
      const last = items.slice(0, limit).pop()
      if (last && total > limit) last.dataset.more = '+' + (total - limit) + ' photos'
      moreLabel.textContent = 'Voir les ' + total + ' photos'
    }
    // Fait apparaître en cascade les photos qui viennent d'être affichées
    const reveal = (els) => {
      els.forEach((el, i) => {
        el.hidden = false
        el.classList.add('is-in')
        el.style.transitionDelay = Math.min(i, 12) * 40 + 'ms'
      })
      requestAnimationFrame(() => requestAnimationFrame(() => els.forEach((el) => el.classList.remove('is-in'))))
      setTimeout(() => els.forEach((el) => (el.style.transitionDelay = '')), 900)
    }
    // Mosaïque sans trou : place les photos affichées comme le ferait la grille
    // (« dense »), puis agrandit une photo voisine dans chaque case restée vide.
    const pack = () => {
      const visible = items.filter((el) => !el.hidden)
      items.forEach((el) => (el.style.gridColumn = el.style.gridRow = ''))
      const cols = getComputedStyle(grid).gridTemplateColumns.split(' ').filter(Boolean).length
      if (!cols || !visible.length) return
      // Si un trou résiste avec les formats choisis, on recommence avec des photos de même taille.
      const boxes = layout(visible, cols, true) || layout(visible, cols, false)
      visible.forEach((el, i) => {
        const b = boxes[i]
        el.style.gridColumn = b.c + 1 + ' / span ' + b.w
        el.style.gridRow = b.r + 1 + ' / span ' + b.h
      })
    }
    const layout = (visible, cols, sized) => {
      const cells = [] // cells[r][c] = index de la photo, undefined = vide
      const at = (r, c) => (cells[r] || [])[c]
      const set = (r, c, i) => ((cells[r] = cells[r] || [])[c] = i)
      const boxes = visible.map((el, i) => {
        const big = sized && el.classList.contains('gal__item--big')
        const w = Math.min(cols, big || (sized && el.classList.contains('gal__item--wide')) ? 2 : 1)
        const h = big || (sized && el.classList.contains('gal__item--tall')) ? 2 : 1
        for (let r = 0; ; r++) {
          for (let c = 0; c + w <= cols; c++) {
            let free = true
            for (let y = r; y < r + h && free; y++) for (let x = c; x < c + w && free; x++) free = at(y, x) === undefined
            if (free) {
              for (let y = r; y < r + h; y++) for (let x = c; x < c + w; x++) set(y, x, i)
              return { r, c, w, h }
            }
          }
        }
      })
      const rows = Math.max(...boxes.map((b) => b.r + b.h))
      const colFree = (x, r0, r1) => { for (let y = r0; y < r1; y++) if (at(y, x) !== undefined) return false; return true }
      const rowFree = (y, c0, c1) => { for (let x = c0; x < c1; x++) if (at(y, x) !== undefined) return false; return true }
      const grow = (i, dir) => {
        const b = boxes[i]
        if (dir === 'right' && b.c + b.w < cols && colFree(b.c + b.w, b.r, b.r + b.h)) { for (let y = b.r; y < b.r + b.h; y++) set(y, b.c + b.w, i); b.w++; return true }
        if (dir === 'left' && b.c > 0 && colFree(b.c - 1, b.r, b.r + b.h)) { b.c--; b.w++; for (let y = b.r; y < b.r + b.h; y++) set(y, b.c, i); return true }
        if (dir === 'down' && b.r + b.h < rows && rowFree(b.r + b.h, b.c, b.c + b.w)) { for (let x = b.c; x < b.c + b.w; x++) set(b.r + b.h, x, i); b.h++; return true }
        if (dir === 'up' && b.r > 0 && rowFree(b.r - 1, b.c, b.c + b.w)) { b.r--; b.h++; for (let x = b.c; x < b.c + b.w; x++) set(b.r, x, i); return true }
        return false
      }
      for (let changed = true; changed; ) {
        changed = false
        for (let r = 0; r < rows; r++) {
          for (let c = 0; c < cols; c++) {
            if (at(r, c) !== undefined) continue
            const tries = [[at(r, c - 1), 'right'], [at(r - 1, c), 'down'], [at(r, c + 1), 'left'], [at(r + 1, c), 'up']]
            changed = tries.some(([i, dir]) => i !== undefined && grow(i, dir)) || changed
          }
        }
      }
      for (let r = 0; r < rows; r++) for (let c = 0; c < cols; c++) if (at(r, c) === undefined) return null
      return boxes
    }
    let resizeTimer
    window.addEventListener('resize', () => { clearTimeout(resizeTimer); resizeTimer = setTimeout(pack, 150) })

    const render = (animate) => {
      const show = new Set(items.slice(0, limit))
      if (!animate) {
        items.forEach((el) => (el.hidden = !show.has(el)))
        pack()
        return updateMore()
      }
      clearTimeout(timer)
      items.forEach((el) => !el.hidden && !show.has(el) && el.classList.add('is-out'))
      timer = setTimeout(
        () => {
          items.forEach((el) => {
            el.classList.remove('is-out')
            if (!show.has(el)) el.hidden = true
          })
          reveal([...show])
          pack()
          updateMore()
        },
        reducedMotion ? 0 : 300,
      )
    }

    // Ouvre la visionneuse sur la première photo : on y parcourt toutes les photos.
    moreBtn.addEventListener('click', () => items[0].click())

    render(false)
  }

  /* Accroche du hero : fait défiler les métiers verticalement */
  function initRotator() {
    $$('[data-rotator]').forEach((box) => {
      const words = Array.from(box.children)
      // La largeur s'adapte au mot affiché
      const fit = (i) => (box.style.width = words[i].scrollWidth + 'px')
      let i = 0
      box.style.transition = 'width 0.6s cubic-bezier(0.22, 1, 0.36, 1)'
      fit(0)
      if (document.fonts) document.fonts.ready.then(() => fit(i))
      if (reducedMotion) return
      setInterval(() => {
        i = (i + 1) % words.length
        words.forEach((w) => (w.style.transform = 'translateY(' + -i * 100 + '%)'))
        fit(i)
      }, 2400)
    })
  }

  /* Carte radar : surbrillance de la liaison au survol d'une ville */
  function initRadar() {
    $$('.radar__city').forEach((city) => {
      const line = $('.radar__line[data-city="' + city.dataset.city + '"]')
      city.addEventListener('mouseenter', () => line && line.classList.add('is-hot'))
      city.addEventListener('mouseleave', () => line && line.classList.remove('is-hot'))
    })
  }

  /* ------------------------------------------------------------------------
     Démarrage
     ------------------------------------------------------------------------ */
  document.addEventListener('DOMContentLoaded', () => {
    $$('[data-year]').forEach((el) => (el.textContent = new Date().getFullYear()))
    initNav()
    initSearch()
    initPageTransitions()
    initScrollEffects()
    initTilt()
    initMarquee()
    initLightbox()
    initAccordions()
    initForms()
    initFilter()
    initWizard()
    initRadar()
    initCoin()
    initTakeover()
    initGallery()
    initRotator()
    initCounters()
    initSlideshow()
    runPreloader(() => {
      initWords()
      initReveal()
    })
  })
})()
