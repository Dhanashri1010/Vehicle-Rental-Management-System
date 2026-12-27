/**
 * PedalPal Notifications & Toast Controller (js/notifications.js)
 */

const Notifications = (function () {
  function getIcon(type) {
    switch (type) {
      case 'success': return 'bi-check-circle-fill text-success';
      case 'danger': return 'bi-exclamation-triangle-fill text-danger';
      case 'warning': return 'bi-bell-fill text-warning';
      default: return 'bi-info-circle-fill text-info';
    }
  }

  return {
    updateBadge() {
      const user = PedalPalStorage.getCurrentUser();
      const count = PedalPalStorage.getUnreadNotifCount(user ? user.id : null);
      const $badge = $('.nav-notif-badge');
      if (count > 0) {
        $badge.text(count).removeClass('d-none');
      } else {
        $badge.addClass('d-none');
      }
    },

    showToast(message, type = 'info') {
      if (!document.getElementById('pedalpalToastStyles')) {
        const styleEl = document.createElement('style');
        styleEl.id = 'pedalpalToastStyles';
        styleEl.textContent = `
          .pedal-toast-card {
            background: #ffffff;
            color: #1e293b;
            border: 1px solid #e2e8f0;
            border-radius: 14px;
            box-shadow: 0 12px 30px rgba(15, 23, 42, 0.14);
            min-width: 290px;
            max-width: 380px;
            padding: 12px 14px;
            display: flex;
            align-items: center;
            gap: 12px;
            border-left: 4px solid #0284c7;
            animation: pedalToastSlideIn 0.22s ease-out;
          }
          .pedal-toast-card.toast-success { border-left-color: #16a34a; }
          .pedal-toast-card.toast-danger,
          .pedal-toast-card.toast-error { border-left-color: #dc2626; }
          .pedal-toast-card.toast-warning { border-left-color: #d97706; }
          .pedal-toast-card.toast-info { border-left-color: #0284c7; }
          .pedal-toast-icon {
            width: 34px;
            height: 34px;
            border-radius: 50%;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            flex-shrink: 0;
            font-size: 16px;
          }
          .toast-success .pedal-toast-icon { background: #dcfce7; color: #16a34a; }
          .toast-danger .pedal-toast-icon,
          .toast-error .pedal-toast-icon { background: #fee2e2; color: #dc2626; }
          .toast-warning .pedal-toast-icon { background: #fef3c7; color: #d97706; }
          .toast-info .pedal-toast-icon { background: #e0f2fe; color: #0284c7; }
          .pedal-toast-msg {
            flex: 1;
            font-size: 14.08px;
            font-weight: 600;
            line-height: 1.35;
            color: #1e293b;
          }
          @keyframes pedalToastSlideIn {
            from { opacity: 0; transform: translateY(10px) scale(0.98); }
            to { opacity: 1; transform: translateY(0) scale(1); }
          }
        `;
        document.head.appendChild(styleEl);
      }

      let $container = $('#toastContainer');
      if (!$container.length) {
        $container = $('<div id="toastContainer" class="toast-container position-fixed bottom-0 end-0 p-3 d-flex flex-column gap-2" style="z-index: 2050;"></div>').appendTo('body');
      }

      const id = 'toast-' + Date.now() + '-' + Math.floor(Math.random() * 1000);
      const normType = type === 'error' ? 'danger' : (['success', 'danger', 'warning', 'info'].includes(type) ? type : 'info');
      const iconClass = normType === 'success'
        ? 'bi-check-lg'
        : normType === 'danger'
          ? 'bi-x-lg'
          : normType === 'warning'
            ? 'bi-exclamation-lg'
            : 'bi-info-lg';

      const html = `
        <div id="${id}" class="toast pedal-toast-card toast-${normType}" role="alert" aria-live="assertive" aria-atomic="true">
          <span class="pedal-toast-icon"><i class="bi ${iconClass}"></i></span>
          <div class="pedal-toast-msg">${message}</div>
          <button type="button" class="btn-close btn-sm ms-1" data-bs-dismiss="toast" aria-label="Close" style="font-size: 11.2px;"></button>
        </div>
      `;
      $container.append(html);
      const el = document.getElementById(id);
      const toast = new bootstrap.Toast(el, { delay: 3500 });
      toast.show();
      el.addEventListener('hidden.bs.toast', () => el.remove());
    },

    renderModalList() {
      const user = PedalPalStorage.getCurrentUser();
      const notifs = PedalPalStorage.getNotifications(user ? user.id : null);
      const $list = $('#notificationsListContainer');
      if (!$list.length) return;

      const $footerBtn = $('#btnMarkAllNotifsRead');
      $list.empty();
      if (!notifs || notifs.length === 0) {
        if ($footerBtn.length) $footerBtn.closest('.modal-footer').addClass('d-none');
        $list.html(`
          <div class="text-center py-5 px-3">
            <div class="d-inline-flex align-items-center justify-content-center rounded-circle mb-3" style="width: 68px; height: 68px; background: linear-gradient(135deg, #ccfbf1 0%, #f0fdfa 100%); color: #0d9488; border: 1px solid rgba(13, 148, 136, 0.2);">
              <i class="bi bi-bell-check fs-2"></i>
            </div>
            <h5 class="fw-bold text-dark mb-1">You're all caught up!</h5>
            <p class="text-muted small mb-0">No new notifications right now. Booking updates and alerts will appear here.</p>
          </div>
        `);
        return;
      }

      if ($footerBtn.length) $footerBtn.closest('.modal-footer').removeClass('d-none');
      notifs.forEach(n => {
        const itemHtml = `
          <div class="p-3 mb-2 rounded-4 border ${n.read ? 'bg-white' : 'bg-light border-teal-subtle'}" style="${!n.read ? 'border-left: 4px solid #0d9488 !important;' : ''}">
            <div class="d-flex gap-3 align-items-start">
              <span class="d-inline-flex align-items-center justify-content-center rounded-circle flex-shrink-0" style="width: 36px; height: 36px; background: #f8fafc;">
                <i class="bi ${getIcon(n.type)} fs-5"></i>
              </span>
              <div class="flex-grow-1">
                <div class="d-flex justify-content-between align-items-center mb-1">
                  <h6 class="fw-bold mb-0 text-dark" style="font-size: 14.4px;">${n.title}</h6>
                  <small class="text-muted" style="font-size: 11.84px;">${n.time || 'Today'}</small>
                </div>
                <p class="mb-0 text-secondary" style="font-size: 13.44px; line-height: 1.4;">${n.message}</p>
              </div>
            </div>
          </div>
        `;
        $list.append(itemHtml);
      });
    }
  };
})();

window.PedalPalNotifications = Notifications;
