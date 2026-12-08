/* ==========================================================================
   Cadrage rectangulaire avant ajout d'une photo (back-office)
   --------------------------------------------------------------------------
   Chaque bloc [data-rcrop] contient un cadre au format exact de la vignette
   publique. L'exploitant choisit un fichier, déplace l'image dans le cadre et
   règle le zoom ; les trois valeurs envoyées au serveur sont cropFocusX,
   cropFocusY (0-100 %) et cropZoom. Le fichier d'origine reste intact : seul
   le point de vue est mémorisé, puis restitué en CSS sur le site.
   ========================================================================== */
(function () {
  'use strict';

  // Sous 1 : dézoom, l'image rétrécit et laisse voir le fond du cadre.
  var MIN_ZOOM = 0.5;
  var DEFAULT_ZOOM = 1;
  var MAX_ZOOM = 3;

  function clamp(value, min, max) {
    return Math.max(min, Math.min(max, value));
  }

  function initCropper(widget) {
    var frame = widget.querySelector('[data-rcrop-frame]');
    var image = widget.querySelector('[data-rcrop-image]');
    var video = widget.querySelector('[data-rcrop-video]');
    var zoomInput = widget.querySelector('[data-rcrop-zoom]');
    var xInput = widget.querySelector('[data-rcrop-x]');
    var yInput = widget.querySelector('[data-rcrop-y]');
    var resetButton = widget.querySelector('[data-rcrop-reset]');
    if (!frame || !image || !zoomInput || !xInput || !yInput) {
      return;
    }

    var form = widget.closest('form');
    var fileInput = form ? form.querySelector('input[type="file"]') : null;

    function apply() {
      frame.style.setProperty('--crop-x', xInput.value + '%');
      frame.style.setProperty('--crop-y', yInput.value + '%');
      frame.style.setProperty('--crop-zoom', zoomInput.value);
    }

    function reset() {
      xInput.value = '50';
      yInput.value = '50';
      zoomInput.value = String(DEFAULT_ZOOM);
      apply();
    }

    /**
     * Course de déplacement disponible sur un axe, en pixels écran : le
     * débordement du recadrage « cover » plus celui créé par le zoom. Sert à
     * convertir un glissement en points de pourcentage.
     */
    function travel(axis) {
      var zoom = parseFloat(zoomInput.value) || DEFAULT_ZOOM;
      var frameWidth = frame.clientWidth;
      var frameHeight = frame.clientHeight;
      var showingVideo = video && !video.hidden;
      var naturalWidth = (showingVideo ? video.videoWidth : image.naturalWidth) || frameWidth;
      var naturalHeight = (showingVideo ? video.videoHeight : image.naturalHeight) || frameHeight;
      var coverScale = Math.max(frameWidth / naturalWidth, frameHeight / naturalHeight);
      var overflow = axis === 'x'
        ? naturalWidth * coverScale - frameWidth
        : naturalHeight * coverScale - frameHeight;
      var frameSize = axis === 'x' ? frameWidth : frameHeight;
      var zoomOverflow = frameSize * (zoom - 1);
      // Dézoom : la course correspond à la marge vide autour de l'image réduite.
      if (zoom < 1) {
        return Math.max(Math.abs(overflow * zoom + zoomOverflow), frameSize * 0.25);
      }
      // Plancher : même quand l'image épouse le cadre, le glissement reste
      // utilisable dès qu'on a zoomé.
      return Math.max(overflow + zoomOverflow, 1);
    }

    var dragging = false;
    var lastX = 0;
    var lastY = 0;

    frame.addEventListener('pointerdown', function (event) {
      if (frame.classList.contains('is-empty')) {
        return;
      }
      dragging = true;
      lastX = event.clientX;
      lastY = event.clientY;
      frame.classList.add('is-dragging');
      frame.setPointerCapture(event.pointerId);
      event.preventDefault();
    });

    frame.addEventListener('pointermove', function (event) {
      if (!dragging) {
        return;
      }
      var dx = event.clientX - lastX;
      var dy = event.clientY - lastY;
      lastX = event.clientX;
      lastY = event.clientY;
      // Tirer l'image vers la droite revient à regarder plus à gauche.
      xInput.value = clamp(parseFloat(xInput.value) - (dx / travel('x')) * 100, 0, 100).toFixed(1);
      yInput.value = clamp(parseFloat(yInput.value) - (dy / travel('y')) * 100, 0, 100).toFixed(1);
      apply();
    });

    function endDrag(event) {
      if (!dragging) {
        return;
      }
      dragging = false;
      frame.classList.remove('is-dragging');
      if (frame.hasPointerCapture && frame.hasPointerCapture(event.pointerId)) {
        frame.releasePointerCapture(event.pointerId);
      }
    }

    frame.addEventListener('pointerup', endDrag);
    frame.addEventListener('pointercancel', endDrag);

    zoomInput.addEventListener('input', apply);

    if (resetButton) {
      resetButton.addEventListener('click', reset);
    }

    /** Affiche l'aperçu dans la balise adaptée : <img> pour une photo, <video> pour une vidéo. */
    function show(url, isVideo) {
      if (video) {
        video.hidden = !isVideo;
        if (isVideo) {
          video.src = url;
        } else {
          video.removeAttribute('src');
          video.load();
        }
      }
      if (isVideo && video) {
        image.removeAttribute('src');
      } else if (url) {
        image.src = url;
      } else {
        image.removeAttribute('src');
      }
    }

    if (fileInput) {
      fileInput.addEventListener('change', function () {
        var file = fileInput.files && fileInput.files[0];
        if (!file) {
          frame.classList.add('is-empty');
          show(null, false);
          reset();
          return;
        }
        if (image.dataset.objectUrl) {
          URL.revokeObjectURL(image.dataset.objectUrl);
        }
        var url = URL.createObjectURL(file);
        image.dataset.objectUrl = url;
        show(url, /^video\//.test(file.type) || /\.(mp4|mov|webm)$/i.test(file.name));
        frame.classList.remove('is-empty');
        reset();
      });
    }

    // Réinitialisation du formulaire (fermeture de la fenêtre sans enregistrer) :
    // on revient au cadrage et à l'image publiés. Les champs cachés ne sont pas
    // restaurés par le reset natif, d'où la copie de leur valeur initiale.
    var initial = {
      x: xInput.value,
      y: yInput.value,
      zoom: zoomInput.value,
      src: image.getAttribute('src'),
      videoSrc: video ? video.getAttribute('src') : null
    };
    if (form) {
      form.addEventListener('reset', function () {
        // Le reset natif s'applique après l'événement : on restaure juste après.
        setTimeout(function () {
          xInput.value = initial.x;
          yInput.value = initial.y;
          zoomInput.value = initial.zoom;
          if (image.dataset.objectUrl) {
            URL.revokeObjectURL(image.dataset.objectUrl);
            delete image.dataset.objectUrl;
          }
          if (initial.videoSrc) {
            show(initial.videoSrc, true);
          } else {
            show(initial.src, false);
          }
          frame.classList.toggle('is-empty', !initial.src && !initial.videoSrc);
          apply();
        }, 0);
      });
    }

    // Garde-fous : bornes du zoom alignées sur celles du serveur.
    zoomInput.min = String(MIN_ZOOM);
    zoomInput.max = String(MAX_ZOOM);

    frame.classList.toggle('is-empty', !image.getAttribute('src') && !(video && video.getAttribute('src')));
    apply();
  }

  function initAll(root) {
    (root || document).querySelectorAll('[data-rcrop]').forEach(function (widget) {
      if (widget.dataset.rcropReady === 'true') {
        return;
      }
      widget.dataset.rcropReady = 'true';
      initCropper(widget);
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () {
      initAll(document);
    });
  } else {
    initAll(document);
  }

  // Les cadres rangés dans un <details> ou une <dialog> sont déjà dans le DOM :
  // rien de plus à faire à l'ouverture, mais on expose l'initialisation au cas
  // où une carte serait ajoutée dynamiquement plus tard.
  window.JbAdminCropper = { init: initAll };
})();
