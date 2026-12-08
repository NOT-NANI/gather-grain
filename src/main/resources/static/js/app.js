(() => {
  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // --- Cursor-tracking spotlight glow on cards ---
  if (!prefersReducedMotion) {
    document.querySelectorAll('.dish-card, .hero-feature-card').forEach((card) => {
      card.addEventListener('mousemove', (e) => {
        const rect = card.getBoundingClientRect();
        const x = ((e.clientX - rect.left) / rect.width) * 100;
        const y = ((e.clientY - rect.top) / rect.height) * 100;
        card.style.setProperty('--mx', `${x.toFixed(1)}%`);
        card.style.setProperty('--my', `${y.toFixed(1)}%`);
      });
    });
  }

  // --- Fly-to-cart particle animation ---
  function flyToCart(sourceEl) {
    if (prefersReducedMotion || !sourceEl) return;
    const target = document.querySelector('.main-nav [data-cart-count]');
    if (!target) return;
    const start = sourceEl.getBoundingClientRect();
    const end = target.getBoundingClientRect();
    const dot = document.createElement('span');
    dot.className = 'fly-dot';
    dot.style.left = `${start.left + start.width / 2}px`;
    dot.style.top = `${start.top + start.height / 2}px`;
    document.body.appendChild(dot);

    const dx = end.left + end.width / 2 - (start.left + start.width / 2);
    const dy = end.top + end.height / 2 - (start.top + start.height / 2);

    const anim = dot.animate(
      [
        { transform: 'translate(-50%, -50%) scale(1)', opacity: 1 },
        { transform: `translate(calc(-50% + ${dx * 0.5}px), calc(-50% + ${dy * 0.5 - 48}px)) scale(1.25)`, opacity: 0.95, offset: 0.5 },
        { transform: `translate(calc(-50% + ${dx}px), calc(-50% + ${dy}px)) scale(0.35)`, opacity: 0.2 }
      ],
      { duration: 540, easing: 'cubic-bezier(0.22, 1, 0.36, 1)' }
    );
    anim.onfinish = () => dot.remove();
  }

  // --- Promo ticker click-to-copy ---
  document.querySelectorAll('[data-copy-code]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const code = btn.dataset.copyCode;
      try {
        await navigator.clipboard?.writeText(code);
      } catch (_) {
        // Clipboard may be unavailable; still show toast
      }
      showToast(`Promo code ${code} ready — apply it in your cart!`, 'info');
    });
  });

  // --- Sticky header elevation & back-to-top ---
  const header = document.querySelector('.site-header');
  const backToTop = document.getElementById('back-to-top');

  function handleScroll() {
    const y = window.scrollY;
    if (header) header.classList.toggle('scrolled', y > 10);
    if (backToTop) {
      backToTop.hidden = y < 420;
      backToTop.classList.toggle('visible', y >= 420);
    }
  }
  handleScroll();
  window.addEventListener('scroll', handleScroll, { passive: true });
  backToTop?.addEventListener('click', () => window.scrollTo({ top: 0, behavior: 'smooth' }));

  // --- Scroll-triggered reveal animations (with safety sweep so no card stays hidden) ---
  const revealTargets = document.querySelectorAll('.dish-card, .cart-line, .bill-card, .checkout-card, .order-receipt');
  if (!prefersReducedMotion && 'IntersectionObserver' in window && revealTargets.length > 0) {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.01, rootMargin: '80px 0px 80px 0px' }
    );
    revealTargets.forEach((el, idx) => {
      el.classList.add('reveal-on-scroll');
      el.style.setProperty('--reveal-delay', `${Math.min((idx % 4) * 45, 135)}ms`);
      observer.observe(el);
    });
    // Safety fallback: ensure any card in/above viewport or after initial load is always visible
    setTimeout(() => {
      revealTargets.forEach((el) => {
        if (!el.classList.contains('is-visible')) {
          const rect = el.getBoundingClientRect();
          if (rect.top < window.innerHeight + 250) {
            el.classList.add('is-visible');
            observer.unobserve(el);
          }
        }
      });
    }, 350);
    setTimeout(() => {
      revealTargets.forEach((el) => el.classList.add('is-visible'));
    }, 1200);
  } else {
    revealTargets.forEach((el) => el.classList.add('is-visible'));
  }

  // --- Toast notifications ---
  let toastStack = document.querySelector('.toast-stack');
  if (!toastStack) {
    toastStack = document.createElement('div');
    toastStack.className = 'toast-stack';
    toastStack.setAttribute('aria-live', 'polite');
    document.body.appendChild(toastStack);
  }

  function showToast(message, type = 'success', actionLabel = null, onAction = null) {
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    const text = document.createElement('span');
    text.textContent = message;
    toast.appendChild(text);

    if (actionLabel && typeof onAction === 'function') {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'toast-action';
      btn.textContent = actionLabel;
      btn.addEventListener('click', () => {
        onAction();
        toast.remove();
      });
      toast.appendChild(btn);
    }

    toastStack.appendChild(toast);
    requestAnimationFrame(() => toast.classList.add('show'));
    setTimeout(() => {
      toast.classList.remove('show');
      setTimeout(() => toast.remove(), 280);
    }, 3600);
  }

  // --- API helper ---
  async function apiJson(url, options = {}) {
    const response = await fetch(url, {
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      ...options
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || 'Request failed. Please try again.');
    }
    return data;
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function money(val) {
    const num = Number(val || 0);
    return `₹${num.toFixed(2)}`;
  }

  // --- Header cart badge & Floating cart bar ---
  const floatingCartBar = document.getElementById('floating-cart-bar');

  function updateCartBadges(count, billTotal = null, couponHints = null) {
    document.querySelectorAll('[data-cart-count]').forEach((el) => {
      el.textContent = String(count);
      el.classList.remove('badge-bump');
      void el.offsetWidth;
      el.classList.add('badge-bump');
    });
    if (floatingCartBar) {
      const countEl = floatingCartBar.querySelector('[data-floating-count]');
      const totalEl = floatingCartBar.querySelector('[data-floating-total]');
      const hintEl = floatingCartBar.querySelector('[data-floating-hint]');
      if (count > 0) {
        if (countEl) countEl.textContent = `${count} ${count === 1 ? 'item' : 'items'} in cart`;
        if (totalEl && billTotal !== null) totalEl.textContent = money(billTotal);
        if (hintEl && Array.isArray(couponHints)) {
          const applied = couponHints.find((h) => h.applied);
          const unlocked = couponHints.find((h) => h.unlocked && !h.applied);
          const next = couponHints.find((h) => !h.unlocked);
          if (applied) hintEl.textContent = `· ${applied.code} active`;
          else if (unlocked) hintEl.textContent = `· ${unlocked.code} unlocked!`;
          else if (next) hintEl.textContent = `· ${money(next.amountRemaining)} to ${next.code}`;
          else hintEl.textContent = '';
        }
        floatingCartBar.hidden = false;
        requestAnimationFrame(() => floatingCartBar.classList.add('visible'));
      } else {
        floatingCartBar.classList.remove('visible');
        setTimeout(() => {
          if (!floatingCartBar.classList.contains('visible')) floatingCartBar.hidden = true;
        }, 250);
      }
    }
  }

  // Sync floating cart bar on menu page load
  if (floatingCartBar) {
    apiJson('/api/cart')
      .then((snap) => updateCartBadges(snap.itemCount, snap.bill?.total, snap.couponHints))
      .catch(() => {});
  }

  // --- Drawer & Modal helpers ---
  const cartDrawer = document.getElementById('cart-drawer');
  const cartDrawerBody = document.getElementById('cart-drawer-body');
  const ordersDrawer = document.getElementById('orders-drawer');
  const ordersDrawerBody = document.getElementById('orders-drawer-body');
  const dishModal = document.getElementById('dish-modal');
  const dishModalBody = document.getElementById('dish-modal-body');
  const wishlistDrawer = document.getElementById('wishlist-drawer');
  const wishlistDrawerBody = document.getElementById('wishlist-drawer-body');
  let ordersRefreshTimer = null;

  function openOverlay(overlay) {
    if (!overlay) return;
    overlay.hidden = false;
    requestAnimationFrame(() => overlay.classList.add('open'));
    document.body.classList.add('drawer-open');
  }

  function closeOverlay(overlay) {
    if (!overlay) return;
    overlay.classList.remove('open');
    document.body.classList.remove('drawer-open');
    if (overlay === ordersDrawer && ordersRefreshTimer) {
      clearInterval(ordersRefreshTimer);
      ordersRefreshTimer = null;
    }
    setTimeout(() => {
      if (!overlay.classList.contains('open')) overlay.hidden = true;
    }, 280);
  }

  document.querySelectorAll('[data-close-drawer]').forEach((btn) => {
    btn.addEventListener('click', () => closeOverlay(btn.closest('.drawer-backdrop')));
  });
  document.querySelectorAll('[data-close-modal]').forEach((btn) => {
    btn.addEventListener('click', () => closeOverlay(btn.closest('.modal-backdrop')));
  });
  document.querySelectorAll('.drawer-backdrop, .modal-backdrop').forEach((backdrop) => {
    backdrop.addEventListener('click', (e) => {
      if (e.target === backdrop) closeOverlay(backdrop);
    });
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      document.querySelectorAll('.drawer-backdrop.open, .modal-backdrop.open').forEach(closeOverlay);
    }
  });

  // --- Slide-over Cart Drawer ---
  function renderCartDrawer(snapshot) {
    if (!cartDrawerBody) return;
    updateCartBadges(snapshot.itemCount, snapshot.bill?.total, snapshot.couponHints);

    if (!snapshot.items || snapshot.items.length === 0) {
      cartDrawerBody.innerHTML = `
        <div class="drawer-empty">
          <div class="empty-illustration" aria-hidden="true">♡</div>
          <h3>Your cart is empty</h3>
          <p>Add a few dishes from the menu to see your live bill &amp; coupon savings.</p>
          <button type="button" class="button button-dark" data-drawer-browse>Browse menu</button>
        </div>
      `;
      cartDrawerBody.querySelector('[data-drawer-browse]')?.addEventListener('click', () => closeOverlay(cartDrawer));
      return;
    }

    const hintsHtml = (snapshot.couponHints || [])
      .map((hint) => {
        if (hint.applied) {
          return `<div class="coupon-chip applied"><span>✳ ${escapeHtml(hint.code)} applied</span><button type="button" class="chip-remove" data-remove-coupon>Remove</button></div>`;
        }
        if (hint.unlocked) {
          return `<button type="button" class="coupon-chip unlocked" data-apply-code="${escapeHtml(hint.code)}">✳ ${escapeHtml(hint.code)} unlocked — Tap to apply</button>`;
        }
        const pct = Math.min(100, Math.round((Number(snapshot.bill.subtotal) / Number(hint.minSubtotal)) * 100));
        return `
          <div class="coupon-progress">
            <div class="coupon-progress-text">Add <strong>${money(hint.amountRemaining)}</strong> more for <strong>${escapeHtml(hint.code)}</strong></div>
            <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
          </div>
        `;
      })
      .join('');

    const itemsHtml = snapshot.items
      .map(
        (item) => `
        <div class="drawer-item" data-item-id="${item.itemId}">
          <div class="drawer-item-info">
            <h4>${escapeHtml(item.name)}</h4>
            <p>${money(item.unitPrice)} each</p>
          </div>
          <div class="drawer-item-controls">
            <div class="qty-stepper">
              <button type="button" class="stepper-btn" data-step="-1" data-item-id="${item.itemId}" aria-label="Decrease quantity">−</button>
              <span class="stepper-val">${item.quantity}</span>
              <button type="button" class="stepper-btn" data-step="1" data-item-id="${item.itemId}" ${item.quantity >= snapshot.maxQuantityPerItem ? 'disabled' : ''} aria-label="Increase quantity">+</button>
            </div>
            <div class="drawer-item-right">
              <strong>${money(item.lineTotal)}</strong>
              <button type="button" class="remove-button" data-remove-item="${item.itemId}">Remove</button>
            </div>
          </div>
        </div>
      `
      )
      .join('');

    const couponFormHtml = snapshot.appliedCoupon
      ? ''
      : `
        <form class="drawer-coupon-form" id="drawer-coupon-form">
          <input type="text" name="code" placeholder="Promo code (SAVE10 / FLAT50)" autocomplete="off" required>
          <button type="submit">Apply</button>
        </form>
      `;

    const couponMsgHtml = snapshot.couponMessage
      ? `<div class="drawer-coupon-msg">${escapeHtml(snapshot.couponMessage)}</div>`
      : '';

    cartDrawerBody.innerHTML = `
      <div class="drawer-items-list">${itemsHtml}</div>
      <div class="drawer-coupons">
        ${hintsHtml}
        ${couponFormHtml}
        ${couponMsgHtml}
      </div>
      <div class="drawer-bill">
        <div class="bill-rows">
          <div><span>Subtotal</span><span>${money(snapshot.bill.subtotal)}</span></div>
          <div class="discount-row"><span>Discount</span><span>− ${money(snapshot.bill.discount)}</span></div>
          <div><span>Taxable amount</span><span>${money(snapshot.bill.taxableAmount)}</span></div>
          <div><span>Tax (5%)</span><span>${money(snapshot.bill.tax)}</span></div>
        </div>
        <div class="bill-total"><span>Total</span><strong>${money(snapshot.bill.total)}</strong></div>
        <div class="drawer-actions">
          <a class="button button-dark button-wide" href="/checkout">Proceed to checkout <span aria-hidden="true">→</span></a>
          <a class="drawer-full-link" href="/cart">Open full cart page</a>
        </div>
      </div>
    `;

    cartDrawerBody.querySelectorAll('.stepper-btn').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const itemId = Number(btn.dataset.itemId);
        const step = Number(btn.dataset.step);
        const currentItem = snapshot.items.find((i) => i.itemId === itemId);
        if (!currentItem) return;
        const nextQty = currentItem.quantity + step;
        try {
          const updated =
            nextQty <= 0
              ? await apiJson('/api/cart/remove', { method: 'POST', body: JSON.stringify({ itemId }) })
              : await apiJson('/api/cart/update', { method: 'POST', body: JSON.stringify({ itemId, quantity: nextQty }) });
          renderCartDrawer(updated);
        } catch (err) {
          showToast(err.message, 'error');
        }
      });
    });

    cartDrawerBody.querySelectorAll('[data-remove-item]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const itemId = Number(btn.dataset.removeItem);
        try {
          const updated = await apiJson('/api/cart/remove', { method: 'POST', body: JSON.stringify({ itemId }) });
          renderCartDrawer(updated);
          showToast('Item removed from cart.', 'info');
        } catch (err) {
          showToast(err.message, 'error');
        }
      });
    });

    cartDrawerBody.querySelectorAll('[data-apply-code]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        try {
          const updated = await apiJson('/api/cart/coupon', {
            method: 'POST',
            body: JSON.stringify({ code: btn.dataset.applyCode })
          });
          renderCartDrawer(updated);
          showToast(updated.couponMessage || 'Coupon applied!', 'success');
        } catch (err) {
          showToast(err.message, 'error');
        }
      });
    });

    cartDrawerBody.querySelector('[data-remove-coupon]')?.addEventListener('click', async () => {
      try {
        const updated = await apiJson('/api/cart/coupon/remove', { method: 'POST' });
        renderCartDrawer(updated);
        showToast('Coupon removed.', 'info');
      } catch (err) {
        showToast(err.message, 'error');
      }
    });

    cartDrawerBody.querySelector('#drawer-coupon-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const input = e.target.querySelector('input[name="code"]');
      try {
        const updated = await apiJson('/api/cart/coupon', {
          method: 'POST',
          body: JSON.stringify({ code: input.value })
        });
        renderCartDrawer(updated);
        showToast(updated.couponMessage || 'Coupon updated!', 'success');
      } catch (err) {
        showToast(err.message, 'error');
      }
    });
  }

  async function openCartDrawer() {
    if (!cartDrawer) return;
    openOverlay(cartDrawer);
    try {
      const snapshot = await apiJson('/api/cart');
      renderCartDrawer(snapshot);
    } catch (err) {
      showToast(err.message, 'error');
    }
  }

  document.querySelectorAll('[data-open-cart-drawer]').forEach((trigger) => {
    trigger.addEventListener('click', (e) => {
      if (!cartDrawer) return;
      e.preventDefault();
      openCartDrawer();
    });
  });

  // --- Recent Orders Drawer (with live auto-refresh & 1-click Reorder) ---
  async function loadRecentOrders() {
    if (!ordersDrawerBody) return;
    try {
      const recent = await apiJson('/api/orders/recent');
      if (!recent || recent.length === 0) {
        ordersDrawerBody.innerHTML = `
          <div class="drawer-empty">
            <div class="empty-illustration" aria-hidden="true">✳</div>
            <h3>No recent orders yet</h3>
            <p>Once you place an order, you can track its live kitchen progress and reorder in one click.</p>
          </div>
        `;
        return;
      }
      ordersDrawerBody.innerHTML = recent
        .map(
          ({ order, liveStatus }) => `
          <div class="recent-order-card">
            <a class="recent-order-link" href="/order/${encodeURIComponent(order.orderNumber)}">
              <div class="recent-order-top">
                <strong>${escapeHtml(order.orderNumber)}</strong>
                <span class="status-pill status-${escapeHtml(liveStatus.status.toLowerCase())}">${escapeHtml(liveStatus.label)}</span>
              </div>
              <div class="recent-order-meta">
                <span>${order.items.length} dish${order.items.length === 1 ? '' : 'es'} · ${money(order.bill.total)}</span>
                <span>Track live →</span>
              </div>
              <div class="progress-track"><div class="progress-fill" style="width:${liveStatus.progressPercent}%"></div></div>
            </a>
            <div class="recent-order-actions">
              <button type="button" class="reorder-btn" data-reorder-items='${escapeHtml(JSON.stringify(order.items.map((i) => ({ itemId: i.itemId, quantity: i.quantity }))))}'>↻ Reorder items</button>
            </div>
          </div>
        `
        )
        .join('');

      ordersDrawerBody.querySelectorAll('[data-reorder-items]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          btn.disabled = true;
          btn.textContent = 'Adding…';
          try {
            const items = JSON.parse(btn.dataset.reorderItems);
            let lastSnap = null;
            for (const entry of items) {
              lastSnap = await apiJson('/api/cart/add', {
                method: 'POST',
                body: JSON.stringify(entry)
              });
            }
            if (lastSnap) updateCartBadges(lastSnap.itemCount, lastSnap.bill?.total, lastSnap.couponHints);
            closeOverlay(ordersDrawer);
            showToast('Previous order added to your cart!', 'success', 'View cart', cartDrawer ? openCartDrawer : () => { window.location.href = '/cart'; });
          } catch (err) {
            showToast(err.message, 'error');
            btn.disabled = false;
            btn.textContent = '↻ Reorder items';
          }
        });
      });
    } catch (err) {
      ordersDrawerBody.innerHTML = `<div class="drawer-empty"><p>${escapeHtml(err.message)}</p></div>`;
    }
  }

  function openOrdersDrawer() {
    if (!ordersDrawer || !ordersDrawerBody) return;
    openOverlay(ordersDrawer);
    ordersDrawerBody.innerHTML = '<div class="drawer-loading">Loading live kitchen orders…</div>';
    loadRecentOrders();
    if (ordersRefreshTimer) clearInterval(ordersRefreshTimer);
    ordersRefreshTimer = setInterval(loadRecentOrders, 5000);
  }

  document.querySelectorAll('[data-open-orders-drawer]').forEach((trigger) => {
    trigger.addEventListener('click', (e) => {
      e.preventDefault();
      openOrdersDrawer();
    });
  });

  // --- Wishlist (Saved Favourites) ---
  let wishlistIds = new Set();

  function syncWishlistUI(snapshot) {
    if (!snapshot) return;
    wishlistIds = new Set(snapshot.itemIds || []);
    document.querySelectorAll('[data-wishlist-count]').forEach((el) => {
      el.textContent = String(snapshot.count || 0);
      el.classList.remove('badge-bump');
      void el.offsetWidth;
      el.classList.add('badge-bump');
    });
    document.querySelectorAll('[data-wishlist-toggle]').forEach((btn) => {
      const id = Number(btn.dataset.wishlistToggle);
      const saved = wishlistIds.has(id);
      btn.classList.toggle('is-wishlisted', saved);
      btn.setAttribute('aria-pressed', String(saved));
      btn.textContent = saved ? '♥' : '♡';
    });
  }

  function renderWishlistDrawer(snapshot) {
    syncWishlistUI(snapshot);
    if (!wishlistDrawerBody) return;
    if (!snapshot.items || snapshot.items.length === 0) {
      wishlistDrawerBody.innerHTML = `
        <div class="drawer-empty">
          <div class="empty-illustration" aria-hidden="true">♡</div>
          <h3>No saved dishes yet</h3>
          <p>Tap the ♡ heart on any dish to bookmark your favourites for later.</p>
          <button type="button" class="button button-dark" data-wishlist-browse>Browse menu</button>
        </div>
      `;
      wishlistDrawerBody.querySelector('[data-wishlist-browse]')?.addEventListener('click', () => closeOverlay(wishlistDrawer));
      return;
    }

    wishlistDrawerBody.innerHTML = `
      <div class="drawer-items-list">
        ${snapshot.items
          .map(
            (item) => `
          <div class="wishlist-item">
            <img class="wishlist-thumb" src="/images/dishes/${item.id}.svg" alt="${escapeHtml(item.name)}" onerror="this.src='/images/dishes/fallback.svg'">
            <div class="wishlist-item-info">
              <h4>${escapeHtml(item.name)}</h4>
              <p>${money(item.price)} ${item.inStock ? '' : '· <em>Sold out</em>'}</p>
            </div>
            <div class="wishlist-item-actions">
              ${
                item.inStock
                  ? `<button type="button" class="wishlist-move-btn" data-wishlist-move="${item.id}">Add +</button>`
                  : ''
              }
              <button type="button" class="remove-button" data-wishlist-remove="${item.id}">Remove</button>
            </div>
          </div>
        `
          )
          .join('')}
      </div>
    `;

    wishlistDrawerBody.querySelectorAll('[data-wishlist-move]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const itemId = Number(btn.dataset.wishlistMove);
        btn.disabled = true;
        try {
          const snap = await apiJson('/api/wishlist/move-to-cart', {
            method: 'POST',
            body: JSON.stringify({ itemId })
          });
          renderWishlistDrawer(snap);
          if (snap.cartItemCount != null) {
            apiJson('/api/cart').then((c) => updateCartBadges(c.itemCount, c.bill?.total, c.couponHints)).catch(() => {});
          }
          showToast(snap.message || 'Moved to cart!', 'success');
        } catch (err) {
          showToast(err.message, 'error');
          btn.disabled = false;
        }
      });
    });

    wishlistDrawerBody.querySelectorAll('[data-wishlist-remove]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const itemId = Number(btn.dataset.wishlistRemove);
        try {
          const snap = await apiJson('/api/wishlist/remove', {
            method: 'POST',
            body: JSON.stringify({ itemId })
          });
          renderWishlistDrawer(snap);
          showToast('Removed from wishlist.', 'info');
        } catch (err) {
          showToast(err.message, 'error');
        }
      });
    });
  }

  async function toggleWishlist(itemId) {
    try {
      const snap = await apiJson('/api/wishlist/toggle', {
        method: 'POST',
        body: JSON.stringify({ itemId })
      });
      syncWishlistUI(snap);
      if (wishlistDrawer?.classList.contains('open')) {
        renderWishlistDrawer(snap);
      }
      showToast(snap.message, snap.added ? 'success' : 'info');
    } catch (err) {
      showToast(err.message, 'error');
    }
  }

  document.querySelectorAll('[data-wishlist-toggle]').forEach((btn) => {
    btn.addEventListener('click', (e) => {
      e.preventDefault();
      e.stopPropagation();
      toggleWishlist(Number(btn.dataset.wishlistToggle));
    });
  });

  document.querySelectorAll('[data-open-wishlist-drawer]').forEach((trigger) => {
    trigger.addEventListener('click', async (e) => {
      if (!wishlistDrawer) return;
      e.preventDefault();
      openOverlay(wishlistDrawer);
      wishlistDrawerBody.innerHTML = '<div class="drawer-loading">Loading saved dishes…</div>';
      try {
        const snap = await apiJson('/api/wishlist');
        renderWishlistDrawer(snap);
      } catch (err) {
        wishlistDrawerBody.innerHTML = `<div class="drawer-empty"><p>${escapeHtml(err.message)}</p></div>`;
      }
    });
  });

  // Initial wishlist hydration
  apiJson('/api/wishlist').then(syncWishlistUI).catch(() => {});

  // --- Dish Quick-View Modal ---
  async function openDishModal(itemId) {
    if (!dishModal || !dishModalBody) return;
    openOverlay(dishModal);
    dishModalBody.innerHTML = '<div class="drawer-loading">Loading dish details…</div>';
    try {
      const { item, metadata } = await apiJson(`/api/menu/${itemId}`);
      const badges = [
        `<span class="meta-pill">${metadata.prepMinutes} min prep</span>`,
        `<span class="meta-pill">${metadata.calories} kcal</span>`,
        metadata.vegetarian ? '<span class="meta-pill meta-veg">Vegetarian</span>' : '',
        metadata.chefSpecial ? '<span class="meta-pill meta-special">Chef\'s Special</span>' : '',
        metadata.spicy ? '<span class="meta-pill meta-spicy">Spicy</span>' : ''
      ].filter(Boolean).join('');

      const allergensText = metadata.allergens && metadata.allergens.length > 0
        ? `Contains: ${metadata.allergens.join(', ')}`
        : 'No common allergens listed';

      dishModalBody.innerHTML = `
        <div class="modal-visual">
          <img src="/images/dishes/${item.id}.svg" alt="${escapeHtml(item.name)}" onerror="this.src='/images/dishes/fallback.svg'">
        </div>
        <div class="modal-content">
          <p class="eyebrow">${escapeHtml(item.category)}</p>
          <div class="modal-title-row">
            <h2 id="dish-modal-title">${escapeHtml(item.name)}</h2>
            <strong class="modal-price">${money(item.price)}</strong>
          </div>
          <div class="dish-meta-row">${badges}</div>
          <p class="modal-desc">${escapeHtml(item.description)}</p>
          <div class="modal-chef-note">
            <span>✳</span>
            <p>${escapeHtml(metadata.chefNote)}</p>
          </div>
          <p class="modal-allergens">${escapeHtml(allergensText)}</p>
          ${
            item.inStock
              ? `
            <div class="modal-add-row">
              <div class="qty-control">
                <button type="button" class="qty-mini" data-modal-step="-1" aria-label="Decrease quantity">−</button>
                <input class="quantity-input" id="modal-qty" type="number" value="1" min="1" max="10">
                <button type="button" class="qty-mini" data-modal-step="1" aria-label="Increase quantity">+</button>
              </div>
              <button type="button" class="button button-dark modal-add-btn" id="modal-add-btn">Add to cart · ${money(item.price)}</button>
            </div>`
              : '<p class="sold-out-copy">Currently sold out in the kitchen.</p>'
          }
        </div>
      `;

      const qtyInput = dishModalBody.querySelector('#modal-qty');
      const addBtn = dishModalBody.querySelector('#modal-add-btn');
      const syncModalPrice = () => {
        if (addBtn && qtyInput) {
          addBtn.textContent = `Add to cart · ${money(Number(item.price) * Number(qtyInput.value || 1))}`;
        }
      };

      dishModalBody.querySelectorAll('[data-modal-step]').forEach((btn) => {
        btn.addEventListener('click', () => {
          if (!qtyInput) return;
          const next = Math.min(10, Math.max(1, Number(qtyInput.value || 1) + Number(btn.dataset.modalStep)));
          qtyInput.value = String(next);
          syncModalPrice();
        });
      });
      qtyInput?.addEventListener('input', syncModalPrice);

      addBtn?.addEventListener('click', async () => {
        addBtn.disabled = true;
        try {
          const snap = await apiJson('/api/cart/add', {
            method: 'POST',
            body: JSON.stringify({ itemId: item.id, quantity: Number(qtyInput?.value || 1) })
          });
          updateCartBadges(snap.itemCount, snap.bill?.total, snap.couponHints);
          closeOverlay(dishModal);
          showToast(`${item.name} added to your cart.`, 'success', 'View cart', openCartDrawer);
        } catch (err) {
          showToast(err.message, 'error');
          addBtn.disabled = false;
        }
      });
    } catch (err) {
      dishModalBody.innerHTML = `<div class="drawer-empty"><p>${escapeHtml(err.message)}</p></div>`;
    }
  }

  document.addEventListener('click', (e) => {
    const qvBtn = e.target.closest('[data-quick-view]');
    if (qvBtn) {
      e.preventDefault();
      e.stopPropagation();
      openDishModal(Number(qvBtn.dataset.quickView));
    }
  });

  // --- Smart Meal Builder Modal ---
  const mealBuilderModal = document.getElementById('meal-builder-modal');
  document.getElementById('open-meal-builder')?.addEventListener('click', () => {
    openOverlay(mealBuilderModal);
  });

  document.querySelectorAll('[data-meal-items]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const ids = btn.dataset.mealItems.split(',').map((n) => Number(n.trim())).filter(Boolean);
      const coupon = btn.dataset.mealCoupon;
      btn.disabled = true;
      try {
        let snap = null;
        for (const itemId of ids) {
          snap = await apiJson('/api/cart/add', {
            method: 'POST',
            body: JSON.stringify({ itemId, quantity: 1 })
          });
        }
        if (coupon) {
          snap = await apiJson('/api/cart/coupon', {
            method: 'POST',
            body: JSON.stringify({ code: coupon })
          });
        }
        if (snap) updateCartBadges(snap.itemCount, snap.bill?.total, snap.couponHints);
        closeOverlay(mealBuilderModal);
        openCartDrawer();
        showToast(`Combo added with ${coupon} applied!`, 'success');
      } catch (err) {
        showToast(err.message, 'error');
      } finally {
        btn.disabled = false;
      }
    });
  });

  // --- Menu Page: Live Search, Dietary Chips, Sort, Stock Filter & Instant Add ---
  const menuSearch = document.getElementById('menu-search');
  const menuSort = document.getElementById('menu-sort');
  const menuInStockOnly = document.getElementById('menu-instock-only');
  const liveEmptyFilter = document.getElementById('live-empty-filter');
  const offersSpotlight = document.getElementById('offers-spotlight');
  const sortedSection = document.getElementById('sorted-menu-section');
  const sortedGrid = document.getElementById('sorted-menu-grid');
  const sortedCount = document.getElementById('sorted-count');
  const categoryGroups = Array.from(document.querySelectorAll('[data-category-group]'));
  const dietChips = document.querySelectorAll('[data-diet-filter]');
  let activeDiet = 'all';

  // Tag each category dish card with its home group index so sorting can move/restore DOM nodes cleanly
  const allMenuCards = [];
  categoryGroups.forEach((group, groupIdx) => {
    group.dataset.groupIndex = String(groupIdx);
    const cards = Array.from(group.querySelectorAll('.dish-card'));
    cards.forEach((card) => {
      card.dataset.homeGroup = String(groupIdx);
      allMenuCards.push(card);
    });
  });

  function cardMatchesFilter(card, query, inStockOnly) {
    const name = (card.dataset.name || '').toLowerCase();
    const desc = (card.dataset.description || '').toLowerCase();
    const inStock = card.dataset.instock === 'true';
    const matchesQuery = !query || name.includes(query) || desc.includes(query);
    const matchesStock = !inStockOnly || inStock;
    const matchesDiet =
      activeDiet === 'all' ||
      (activeDiet === 'veg' && card.dataset.veg === 'true') ||
      (activeDiet === 'special' && card.dataset.special === 'true') ||
      (activeDiet === 'spicy' && card.dataset.spicy === 'true');
    return matchesQuery && matchesStock && matchesDiet;
  }

  function compareCards(a, b, sortBy) {
    if (sortBy === 'price-asc') return Number(a.dataset.price) - Number(b.dataset.price);
    if (sortBy === 'price-desc') return Number(b.dataset.price) - Number(a.dataset.price);
    if (sortBy === 'name') return (a.dataset.name || '').localeCompare(b.dataset.name || '');
    return Number(a.dataset.order || 0) - Number(b.dataset.order || 0);
  }

  function applyMenuFilters() {
    if (categoryGroups.length === 0) return;

    const query = (menuSearch?.value || '').trim().toLowerCase();
    const sortBy = menuSort?.value || 'featured';
    const inStockOnly = Boolean(menuInStockOnly?.checked);
    const isFiltering = Boolean(query || inStockOnly || activeDiet !== 'all' || sortBy !== 'featured');

    if (offersSpotlight) {
      offersSpotlight.hidden = isFiltering;
    }

    let totalVisible = 0;

    if (sortBy !== 'featured' && sortedSection && sortedGrid) {
      // Global sorted view across all matching dishes
      categoryGroups.forEach((group) => {
        group.hidden = true;
      });
      const matching = allMenuCards.filter((card) => cardMatchesFilter(card, query, inStockOnly));
      matching.sort((a, b) => compareCards(a, b, sortBy));
      allMenuCards.forEach((card) => {
        const show = matching.includes(card);
        card.hidden = !show;
        if (show) card.classList.add('is-visible');
      });
      matching.forEach((card) => sortedGrid.appendChild(card));
      totalVisible = matching.length;
      sortedSection.hidden = totalVisible === 0;
      if (sortedCount) {
        sortedCount.textContent = `${totalVisible} ${totalVisible === 1 ? 'dish' : 'dishes'}`;
      }
    } else {
      // Restore cards to their home category groups in original order
      if (sortedSection) sortedSection.hidden = true;
      categoryGroups.forEach((group, groupIdx) => {
        const grid = group.querySelector('.dish-grid');
        if (!grid) return;
        const homeCards = allMenuCards
          .filter((card) => Number(card.dataset.homeGroup) === groupIdx)
          .sort((a, b) => compareCards(a, b, 'featured'));

        let groupVisible = 0;
        homeCards.forEach((card) => {
          grid.appendChild(card);
          const show = cardMatchesFilter(card, query, inStockOnly);
          card.hidden = !show;
          if (show) {
            card.classList.add('is-visible');
            groupVisible += 1;
            totalVisible += 1;
          }
        });

        group.hidden = groupVisible === 0;
        const countEl = group.querySelector('.item-count');
        if (countEl) {
          countEl.textContent = `${groupVisible} ${groupVisible === 1 ? 'dish' : 'dishes'}`;
        }
      });
    }

    if (liveEmptyFilter) {
      liveEmptyFilter.hidden = totalVisible > 0;
    }
  }

  dietChips.forEach((chip) => {
    chip.addEventListener('click', () => {
      activeDiet = chip.dataset.dietFilter || 'all';
      dietChips.forEach((c) => c.classList.toggle('active', c === chip));
      applyMenuFilters();
    });
  });

  menuSearch?.addEventListener('input', applyMenuFilters);
  menuSort?.addEventListener('change', applyMenuFilters);
  menuInStockOnly?.addEventListener('change', applyMenuFilters);
  document.getElementById('clear-filters-btn')?.addEventListener('click', () => {
    if (menuSearch) menuSearch.value = '';
    if (menuSort) menuSort.value = 'featured';
    if (menuInStockOnly) menuInStockOnly.checked = false;
    activeDiet = 'all';
    dietChips.forEach((c) => c.classList.toggle('active', c.dataset.dietFilter === 'all'));
    applyMenuFilters();
  });

  // Quantity steppers on menu & cart forms
  document.querySelectorAll('[data-qty-step]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const wrapper = btn.closest('.qty-control');
      const input = wrapper?.querySelector('input[type="number"]');
      if (!input) return;
      const min = Number(input.min || 1);
      const max = Number(input.max || 10);
      const next = Math.min(max, Math.max(min, Number(input.value || 1) + Number(btn.dataset.qtyStep)));
      input.value = String(next);
    });
  });

  // Intercept Add-to-Cart forms on Menu for instant real-time updates
  document.querySelectorAll('.add-form').forEach((form) => {
    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      const itemId = Number(form.querySelector('input[name="itemId"]').value);
      const qtyInput = form.querySelector('input[name="quantity"]');
      const quantity = Number(qtyInput.value || 1);
      const button = form.querySelector('.add-button');
      const originalHtml = button.innerHTML;
      button.disabled = true;

      try {
        const snapshot = await apiJson('/api/cart/add', {
          method: 'POST',
          body: JSON.stringify({ itemId, quantity })
        });
        flyToCart(button);
        updateCartBadges(snapshot.itemCount, snapshot.bill?.total, snapshot.couponHints);
        button.classList.add('added');
        button.innerHTML = 'Added <span>✓</span>';
        showToast(snapshot.message || 'Added to your cart.', 'success', 'View cart', openCartDrawer);
        setTimeout(() => {
          button.classList.remove('added');
          button.innerHTML = originalHtml;
          button.disabled = false;
        }, 900);
      } catch (err) {
        button.disabled = false;
        showToast(err.message, 'error');
      }
    });
  });

  // --- Full Cart Page (/cart) Real-Time AJAX Updates ---
  const cartLayout = document.querySelector('.cart-layout');
  if (cartLayout) {
    const hintsContainer = document.getElementById('cart-coupon-hints');
    const couponForm = cartLayout.querySelector('.coupon-form');
    const appliedBox = cartLayout.querySelector('.applied-coupon');
    const appliedCodeEl = appliedBox?.querySelector('b');

    function renderFullCartCouponHints(snapshot) {
      if (!hintsContainer) return;
      const hints = snapshot.couponHints || [];
      hintsContainer.innerHTML = hints
        .map((hint) => {
          if (hint.applied) return '';
          if (hint.unlocked) {
            return `<button type="button" class="coupon-chip unlocked" data-fullcart-apply="${escapeHtml(hint.code)}">✳ ${escapeHtml(hint.code)} unlocked — Click to apply</button>`;
          }
          const pct = Math.min(100, Math.round((Number(snapshot.bill.subtotal) / Number(hint.minSubtotal)) * 100));
          return `
            <div class="coupon-progress">
              <div class="coupon-progress-text">Add <strong>${money(hint.amountRemaining)}</strong> more for <strong>${escapeHtml(hint.code)}</strong></div>
              <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
            </div>
          `;
        })
        .join('');

      hintsContainer.querySelectorAll('[data-fullcart-apply]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          try {
            const snap = await apiJson('/api/cart/coupon', {
              method: 'POST',
              body: JSON.stringify({ code: btn.dataset.fullcartApply })
            });
            syncFullCartBill(snap);
            showToast(snap.couponMessage || 'Coupon applied!', 'success');
          } catch (err) {
            showToast(err.message, 'error');
          }
        });
      });
    }

    function syncFullCartBill(snapshot) {
      if (!snapshot.items || snapshot.items.length === 0) {
        window.location.reload();
        return;
      }
      const listHeadingCount = cartLayout.querySelector('.cart-list-heading span:last-child');
      if (listHeadingCount) listHeadingCount.textContent = `${snapshot.items.length} items`;

      snapshot.items.forEach((item) => {
        const row = cartLayout.querySelector(`.cart-line input[value="${item.itemId}"]`)?.closest('.cart-line');
        if (row) {
          const lineTotalEl = row.querySelector('.cart-line-total span');
          if (lineTotalEl) lineTotalEl.textContent = Number(item.lineTotal).toFixed(2);
        }
      });

      const hasApplied = Boolean(snapshot.appliedCoupon);
      if (couponForm) couponForm.hidden = hasApplied;
      if (appliedBox) appliedBox.hidden = !hasApplied;
      if (appliedCodeEl) appliedCodeEl.textContent = snapshot.appliedCoupon || '';
      renderFullCartCouponHints(snapshot);

      const billCard = cartLayout.querySelector('.bill-card');
      if (billCard) {
        const rows = billCard.querySelectorAll('.bill-rows > div > span:last-child span');
        if (rows[0]) rows[0].textContent = Number(snapshot.bill.subtotal).toFixed(2);
        if (rows[1]) rows[1].textContent = Number(snapshot.bill.discount).toFixed(2);
        if (rows[2]) rows[2].textContent = Number(snapshot.bill.taxableAmount).toFixed(2);
        if (rows[3]) rows[3].textContent = Number(snapshot.bill.tax).toFixed(2);
        const totalEl = billCard.querySelector('.bill-total strong');
        if (totalEl) {
          totalEl.textContent = money(snapshot.bill.total);
          totalEl.classList.remove('badge-bump');
          void totalEl.offsetWidth;
          totalEl.classList.add('badge-bump');
        }
      }
    }

    // Hydrate live coupon chips on initial /cart load
    apiJson('/api/cart').then(renderFullCartCouponHints).catch(() => {});

    // Live AJAX coupon apply on /cart
    couponForm?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const input = couponForm.querySelector('input[name="code"]');
      try {
        const snap = await apiJson('/api/cart/coupon', {
          method: 'POST',
          body: JSON.stringify({ code: input?.value || '' })
        });
        syncFullCartBill(snap);
        showToast(snap.couponMessage || 'Coupon applied!', 'success');
      } catch (err) {
        showToast(err.message, 'error');
      }
    });

    // Live AJAX coupon remove on /cart
    appliedBox?.querySelector('form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const snap = await apiJson('/api/cart/coupon/remove', { method: 'POST' });
        syncFullCartBill(snap);
        showToast(snap.couponMessage || 'Coupon removed.', 'info');
      } catch (err) {
        showToast(err.message, 'error');
      }
    });

    cartLayout.querySelectorAll('.quantity-form').forEach((form) => {
      const submitUpdate = async () => {
        const itemId = Number(form.querySelector('input[name="itemId"]').value);
        const quantity = Number(form.querySelector('input[name="quantity"]').value || 1);
        try {
          const snap = await apiJson('/api/cart/update', {
            method: 'POST',
            body: JSON.stringify({ itemId, quantity })
          });
          syncFullCartBill(snap);
          showToast('Cart updated.', 'success');
        } catch (err) {
          showToast(err.message, 'error');
        }
      };

      form.addEventListener('submit', (e) => {
        e.preventDefault();
        submitUpdate();
      });

      form.querySelectorAll('[data-qty-step]').forEach((btn) => {
        btn.addEventListener('click', () => setTimeout(submitUpdate, 10));
      });
    });

    cartLayout.querySelectorAll('form[action*="/cart/remove"]').forEach((form) => {
      form.addEventListener('submit', async (e) => {
        e.preventDefault();
        const itemId = Number(form.querySelector('input[name="itemId"]').value);
        const row = form.closest('.cart-line');
        try {
          const snap = await apiJson('/api/cart/remove', {
            method: 'POST',
            body: JSON.stringify({ itemId })
          });
          if (row) {
            row.classList.add('removing');
            setTimeout(() => {
              row.remove();
              syncFullCartBill(snap);
            }, 260);
          } else {
            syncFullCartBill(snap);
          }
          showToast('Item removed.', 'info');
        } catch (err) {
          showToast(err.message, 'error');
        }
      });
    });
  }

  // --- Checkout Page Interactive Payment & Submit Feedback ---
  const checkoutForm = document.getElementById('checkout-confirm-form');
  if (checkoutForm) {
    const placeBtn = document.getElementById('place-order-btn');
    const totalAmount = placeBtn?.dataset.total ? Number(placeBtn.dataset.total).toFixed(2) : '0.00';
    const panels = {
      upi: document.getElementById('payment-panel-upi'),
      card: document.getElementById('payment-panel-card'),
      counter: document.getElementById('payment-panel-counter')
    };

    checkoutForm.querySelectorAll('input[name="paymentMethod"]').forEach((radio) => {
      radio.addEventListener('change', () => {
        const key = radio.dataset.payPanel;
        Object.entries(panels).forEach(([k, panel]) => {
          if (panel) panel.hidden = k !== key;
        });
        if (placeBtn) {
          if (key === 'upi') placeBtn.innerHTML = `Pay ₹${totalAmount} via UPI <span aria-hidden="true">→</span>`;
          else if (key === 'card') placeBtn.innerHTML = `Pay ₹${totalAmount} by Card <span aria-hidden="true">→</span>`;
          else placeBtn.innerHTML = `Confirm order (Pay at Counter) <span aria-hidden="true">→</span>`;
        }
      });
    });

    const upiInput = document.getElementById('upi-id-input');
    checkoutForm.querySelectorAll('.upi-chip').forEach((chip) => {
      chip.addEventListener('click', () => {
        checkoutForm.querySelectorAll('.upi-chip').forEach((c) => c.classList.toggle('active', c === chip));
        if (upiInput) {
          const handle = (upiInput.value || 'guest').split('@')[0] || 'guest';
          upiInput.value = `${handle}${chip.dataset.upiSuffix}`;
        }
      });
    });

    const cardNameInput = document.getElementById('sim-card-name');
    const cardHolderEl = document.getElementById('sim-card-holder');
    cardNameInput?.addEventListener('input', () => {
      if (cardHolderEl) {
        cardHolderEl.textContent = (cardNameInput.value || 'GATHER GUEST').toUpperCase();
      }
    });

    checkoutForm.addEventListener('submit', () => {
      if (placeBtn) {
        placeBtn.disabled = true;
        placeBtn.innerHTML = 'Authorizing &amp; sending to kitchen…';
      }
    });
  }

  // --- Real-Time Order Tracker (SSE) on /order/{orderNumber} ---
  const tracker = document.getElementById('live-order-tracker');
  if (tracker) {
    const orderNumber = tracker.dataset.orderNumber;
    const labelEl = tracker.querySelector('[data-tracker-label]');
    const descEl = tracker.querySelector('[data-tracker-description]');
    const etaEl = tracker.querySelector('[data-tracker-eta]');
    const fillEl = tracker.querySelector('[data-tracker-progress]');
    const steps = tracker.querySelectorAll('[data-step-index]');
    const advanceBtn = document.getElementById('advance-order-btn');
    const printBtn = document.getElementById('print-receipt-btn');
    let celebratedReady = false;

    function launchConfetti() {
      if (prefersReducedMotion) return;
      const container = document.createElement('div');
      container.className = 'confetti-burst';
      const colors = ['#315b45', '#e98b5f', '#efd78c', '#7d9b56'];
      for (let i = 0; i < 24; i += 1) {
        const dot = document.createElement('span');
        dot.style.setProperty('--x', `${(Math.random() - 0.5) * 260}px`);
        dot.style.setProperty('--y', `${-40 - Math.random() * 140}px`);
        dot.style.setProperty('--rot', `${Math.random() * 360}deg`);
        dot.style.background = colors[i % colors.length];
        container.appendChild(dot);
      }
      tracker.appendChild(container);
      setTimeout(() => container.remove(), 1200);
    }

    function applyLiveStatus(live) {
      if (!live) return;
      if (labelEl) labelEl.textContent = live.label;
      if (descEl) descEl.textContent = live.description;
      if (fillEl) fillEl.style.width = `${live.progressPercent}%`;
      if (etaEl) {
        etaEl.textContent =
          live.estimatedMinutesRemaining > 0
            ? `~${live.estimatedMinutesRemaining} min remaining`
            : live.status === 'READY_FOR_PICKUP'
              ? 'Ready at counter!'
              : 'Completed';
      }

      steps.forEach((stepEl) => {
        const idx = Number(stepEl.dataset.stepIndex);
        stepEl.classList.toggle('done', idx < live.stepIndex || (live.status === 'COMPLETED' && idx <= live.stepIndex));
        stepEl.classList.toggle('active', idx === live.stepIndex && live.status !== 'COMPLETED');
      });

      if (advanceBtn) {
        advanceBtn.disabled = live.status === 'COMPLETED';
        advanceBtn.textContent = live.status === 'COMPLETED' ? 'Order completed ✓' : 'Simulate next kitchen stage →';
      }

      if (live.status === 'READY_FOR_PICKUP' && !celebratedReady) {
        celebratedReady = true;
        launchConfetti();
        showToast('Your order is ready for pickup!', 'success');
      }
    }

    if ('EventSource' in window && orderNumber) {
      const source = new EventSource(`/api/orders/${encodeURIComponent(orderNumber)}/stream`);
      source.addEventListener('status', (event) => {
        try {
          applyLiveStatus(JSON.parse(event.data));
        } catch (_) {
          // Ignore malformed SSE payload
        }
      });
    }

    advanceBtn?.addEventListener('click', async () => {
      advanceBtn.disabled = true;
      try {
        const next = await apiJson(`/api/orders/${encodeURIComponent(orderNumber)}/advance`, { method: 'POST' });
        applyLiveStatus(next);
      } catch (err) {
        showToast(err.message, 'error');
        advanceBtn.disabled = false;
      }
    });

    printBtn?.addEventListener('click', () => window.print());
  }
})();

