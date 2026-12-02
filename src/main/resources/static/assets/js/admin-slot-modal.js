/* ==========================================================================
   Fenêtre de modification d'un emplacement (back-office)
   --------------------------------------------------------------------------
   Un clic sur une carte [data-slot-open] ouvre la <dialog> correspondante,
   toujours sur l'onglet « Recadrer ». Échap et le piège du focus sont gérés
   nativement par <dialog> ; on ajoute la fermeture au clic sur le fond, les
   onglets, et la remise à zéro des formulaires non enregistrés à la fermeture.
   ========================================================================== */
(function () {
  'use strict';

  var DEFAULT_TAB = 'cadrage';

  function selectTab(dialog, name, focus) {
    dialog.querySelectorAll('[data-slot-tab]').forEach(function (tab) {
      var active = tab.dataset.slotTab === name;
      tab.setAttribute('aria-selected', active ? 'true' : 'false');
      tab.tabIndex = active ? 0 : -1;
      if (active && focus) {
        tab.focus();
      }
    });
    dialog.querySelectorAll('[data-slot-panel]').forEach(function (panel) {
      panel.hidden = panel.dataset.slotPanel !== name;
    });
  }

  function initDialog(dialog) {
    // Fermeture au clic sur le fond : on exige que l'appui ET le relâchement
    // aient lieu sur le fond, sinon un glissement dans le cadre de recadrage
    // relâché hors de la fenêtre la fermerait par erreur.
    var pressedOnBackdrop = false;
    dialog.addEventListener('pointerdown', function (event) {
      pressedOnBackdrop = event.target === dialog;
    });
    dialog.addEventListener('click', function (event) {
      if (pressedOnBackdrop && event.target === dialog) {
        dialog.close();
      }
      pressedOnBackdrop = false;
    });

    // Fermer sans enregistrer abandonne les réglages en cours : à la prochaine
    // ouverture, on retrouve l'état réellement publié.
    dialog.addEventListener('close', function () {
      dialog.querySelectorAll('form').forEach(function (form) {
        form.reset();
      });
    });

    // Navigation clavier entre onglets (flèches gauche / droite).
    var tabList = dialog.querySelector('[role="tablist"]');
    if (tabList) {
      tabList.addEventListener('keydown', function (event) {
        if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') {
          return;
        }
        var tabs = Array.prototype.slice.call(tabList.querySelectorAll('[data-slot-tab]'));
        var current = tabs.indexOf(document.activeElement);
        if (current < 0) {
          return;
        }
        var step = event.key === 'ArrowRight' ? 1 : -1;
        var next = tabs[(current + step + tabs.length) % tabs.length];
        selectTab(dialog, next.dataset.slotTab, true);
        event.preventDefault();
      });
    }
  }

  document.addEventListener('click', function (event) {
    var opener = event.target.closest('[data-slot-open]');
    if (opener) {
      var dialog = document.getElementById(opener.dataset.slotOpen);
      if (dialog && !dialog.open) {
        selectTab(dialog, DEFAULT_TAB, false);
        dialog.showModal();
      }
      return;
    }

    var closer = event.target.closest('[data-slot-close]');
    if (closer) {
      closer.closest('dialog').close();
      return;
    }

    var tab = event.target.closest('[data-slot-tab]');
    if (tab) {
      selectTab(tab.closest('dialog'), tab.dataset.slotTab, false);
    }
  });

  function initAll() {
    document.querySelectorAll('dialog.slot-modal').forEach(initDialog);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initAll);
  } else {
    initAll();
  }
})();
