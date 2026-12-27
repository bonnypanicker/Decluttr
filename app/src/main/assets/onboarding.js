/*
 * Decluttr onboarding controller.
 * Local-only script: no network calls, no storage, no inline handlers.
 */
(function () {
  'use strict';

  var app = document.getElementById('app');
  if (!app) return;

  var slideNodes = document.querySelectorAll('.slide');
  var slides = Array.prototype.slice.call(slideNodes);
  var total = slides.length;
  if (!total) return;

  var progress = document.getElementById('progress');
  var dotsContainer = document.getElementById('dots');
  var continueBtn = document.getElementById('continue');
  var skipBtn = document.getElementById('skip');
  var finalActions = document.getElementById('final-actions');
  var googleBtn = document.getElementById('google-btn');
  var googleLabel = googleBtn ? googleBtn.querySelector('.btn-label') : null;
  var guestBtn = document.getElementById('maybe-later');
  var authStatus = document.getElementById('auth-status');
  var slideStatus = document.getElementById('slide-status');
  var legalLinks = document.querySelectorAll('.legal-link');
  var slidesContainer = document.getElementById('slides');

  /* Keep these URLs in sync with AppLinks.kt. The native bridge validates them again. */
  var LEGAL_URLS = {
    terms: 'https://decluttr-3c299.web.app/terms-and-conditions.html',
    privacy: 'https://decluttr-3c299.web.app/privacy-policy.html'
  };

  var current = 0;
  var authLoading = false;
  var dots = [];
  var touchStartX = null;
  var touchStartY = null;

  function getBridge() {
    return window.AndroidAuth || null;
  }

  function setAuthStatus(message) {
    if (authStatus) authStatus.textContent = message || '';
  }

  function buildProgress() {
    if (!progress) return;
    while (progress.firstChild) progress.removeChild(progress.firstChild);
    slides.forEach(function () {
      var segment = document.createElement('span');
      segment.className = 'progress-seg';
      segment.setAttribute('aria-hidden', 'true');
      progress.appendChild(segment);
    });
  }

  function buildDots() {
    if (!dotsContainer) return;
    while (dotsContainer.firstChild) dotsContainer.removeChild(dotsContainer.firstChild);
    dots = slides.map(function (slide, index) {
      var dot = document.createElement('button');
      dot.type = 'button';
      dot.className = 'dot';
      var tag = slide.getAttribute('data-tag') || ('Step ' + (index + 1));
      dot.setAttribute('aria-label', 'Go to step ' + (index + 1) + ' of ' + total + ': ' + tag);
      dot.addEventListener('click', function () {
        goTo(index, { moveFocus: true });
      });
      dotsContainer.appendChild(dot);
      return dot;
    });
  }

  function render() {
    app.setAttribute('data-slide', String(current));

    slides.forEach(function (slide, index) {
      var active = index === current;
      slide.hidden = !active;
      if (active) {
        slide.removeAttribute('aria-hidden');
      } else {
        slide.setAttribute('aria-hidden', 'true');
      }
    });

    if (progress) {
      var segments = progress.children;
      for (var i = 0; i < segments.length; i += 1) {
        segments[i].classList.toggle('is-complete', i < current);
        segments[i].classList.toggle('is-active', i === current);
      }
      progress.setAttribute('aria-label', 'Step ' + (current + 1) + ' of ' + total);
    }

    dots.forEach(function (dot, index) {
      dot.classList.toggle('is-active', index === current);
      dot.classList.toggle('is-complete', index < current);
      if (index === current) {
        dot.setAttribute('aria-current', 'step');
      } else {
        dot.removeAttribute('aria-current');
      }
    });

    var isFinal = current === total - 1;
    if (skipBtn) skipBtn.hidden = isFinal;
    if (continueBtn) continueBtn.hidden = isFinal;
    if (finalActions) finalActions.hidden = !isFinal;
    if (slideStatus) {
      var tag = slides[current].getAttribute('data-tag') || '';
      slideStatus.textContent = 'Step ' + (current + 1) + ' of ' + total + (tag ? ': ' + tag : '');
    }
  }

  function goTo(index, options) {
    options = options || {};
    var target = Math.max(0, Math.min(total - 1, index));
    if (target === current) return;

    app.setAttribute('data-direction', target > current ? 'next' : 'prev');
    current = target;
    render();

    var activeSlide = slides[current];
    if (activeSlide) {
      activeSlide.scrollTop = 0;
      if (options.moveFocus) {
        var heading = activeSlide.querySelector('.title');
        if (heading) {
          if (!heading.hasAttribute('tabindex')) heading.setAttribute('tabindex', '-1');
          try {
            heading.focus({ preventScroll: true });
          } catch (error) {
            heading.focus();
          }
        }
      }
    }
  }

  function setAuthLoading(loading) {
    authLoading = !!loading;
    if (!googleBtn) return;
    googleBtn.classList.toggle('is-loading', authLoading);
    googleBtn.disabled = authLoading;
    googleBtn.setAttribute('aria-busy', authLoading ? 'true' : 'false');
    if (googleLabel) {
      googleLabel.textContent = authLoading ? 'Signing in…' : 'Continue with Google';
    }
  }

  /* Called by AuthFragment through evaluateJavascript after sign-in state changes. */
  window.setAuthLoading = setAuthLoading;

  if (continueBtn) {
    continueBtn.addEventListener('click', function () {
      goTo(current + 1, { moveFocus: true });
    });
  }

  if (skipBtn) {
    skipBtn.addEventListener('click', function () {
      goTo(total - 1, { moveFocus: true });
    });
  }

  if (googleBtn) {
    googleBtn.addEventListener('click', function () {
      if (authLoading) return;
      setAuthStatus('');
      var bridge = getBridge();
      if (!bridge || typeof bridge.startGoogleSignIn !== 'function') {
        setAuthStatus('Sign-in is unavailable right now. Please reopen Decluttr and try again.');
        return;
      }
      setAuthLoading(true);
      try {
        bridge.startGoogleSignIn();
      } catch (error) {
        setAuthLoading(false);
        setAuthStatus('Couldn’t start sign-in. Please try again.');
      }
    });
  }

  if (guestBtn) {
    guestBtn.addEventListener('click', function () {
      setAuthStatus('');
      var bridge = getBridge();
      if (!bridge || typeof bridge.continueAsGuest !== 'function') {
        setAuthStatus('Offline mode isn’t available right now. Please reopen Decluttr and try again.');
        return;
      }
      try {
        bridge.continueAsGuest();
      } catch (error) {
        setAuthStatus('Couldn’t continue right now. Please try again.');
      }
    });
  }

  Array.prototype.forEach.call(legalLinks, function (link) {
    link.addEventListener('click', function () {
      var url = LEGAL_URLS[link.getAttribute('data-legal')];
      if (!url) return;
      var bridge = getBridge();
      if (!bridge || typeof bridge.openUrl !== 'function') return;
      try {
        bridge.openUrl(url);
      } catch (error) {
        /* The native layer shows a toast if the browser cannot be opened. */
      }
    });
  });

  document.addEventListener('keydown', function (event) {
    if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey) return;
    if (event.key === 'ArrowRight') {
      if (current < total - 1) {
        event.preventDefault();
        goTo(current + 1, { moveFocus: true });
      }
    } else if (event.key === 'ArrowLeft') {
      if (current > 0) {
        event.preventDefault();
        goTo(current - 1, { moveFocus: true });
      }
    }
  });

  if (slidesContainer) {
    slidesContainer.addEventListener('touchstart', function (event) {
      if (event.touches.length !== 1) {
        touchStartX = null;
        touchStartY = null;
        return;
      }
      touchStartX = event.touches[0].clientX;
      touchStartY = event.touches[0].clientY;
    }, { passive: true });

    slidesContainer.addEventListener('touchend', function (event) {
      if (touchStartX === null || !event.changedTouches || event.changedTouches.length !== 1) {
        touchStartX = null;
        touchStartY = null;
        return;
      }
      var deltaX = touchStartX - event.changedTouches[0].clientX;
      var deltaY = touchStartY - event.changedTouches[0].clientY;
      touchStartX = null;
      touchStartY = null;
      if (Math.abs(deltaX) < 48 || Math.abs(deltaX) < Math.abs(deltaY) * 1.5) return;

      if (deltaX > 0 && current < total - 1) {
        goTo(current + 1);
      } else if (deltaX < 0 && current > 0) {
        goTo(current - 1);
      }
    }, { passive: true });
  }

  buildProgress();
  buildDots();
  render();
  setAuthLoading(false);
})();
