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

  function ensureNotificationsModal() {
    const existing = document.getElementById('notificationsModal');
    if (existing) {
      $(existing).find('.modal-dialog').addClass('modal-dialog-centered modal-dialog-scrollable');
      return;
    }
    $('body').append(`
      <div class="modal fade" id="notificationsModal" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered modal-dialog-scrollable">
          <div class="modal-content rounded-4 border-0 shadow-lg overflow-hidden">
            <div class="modal-header border-bottom px-4 py-3" style="background: linear-gradient(135deg, #f0fdfa 0%, #ffffff 100%);">
              <h5 class="modal-title fw-bold text-dark d-flex align-items-center gap-2 mb-0">
                <i class="bi bi-bell-fill text-teal"></i>
                <span>Notifications</span>
              </h5>
              <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
            </div>
            <div class="modal-body p-3" id="notificationsListContainer"></div>
            <div class="modal-footer border-top px-4 py-2 d-none">
              <button type="button" class="btn btn-sm btn-outline-teal rounded-pill px-3 fw-semibold" id="btnMarkAllNotifsRead">
                <i class="bi bi-check2-all me-1"></i>Mark All as Read
              </button>
            </div>
          </div>
        </div>
      </div>
    `);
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
      ensureNotificationsModal();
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
            <div class="mb-3">
              <svg width="128" height="104" viewBox="0 0 128 104" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
                <ellipse cx="64" cy="54" rx="52" ry="40" fill="#F0FDFA"/>
                <circle cx="24" cy="34" r="4" fill="#99F6E4"/>
                <circle cx="105" cy="30" r="5" fill="#FDE68A"/>
                <circle cx="100" cy="78" r="3.5" fill="#A7F3D0"/>
                <path d="M64 22C51.85 22 42 31.85 42 44V58L35 66V70H93V66L86 58V44C86 31.85 76.15 22 64 22Z" fill="#FFFFFF" stroke="#0D9488" stroke-width="2.6" stroke-linejoin="round"/>
                <path d="M56 70C56 74.418 59.582 78 64 78C68.418 78 72 74.418 72 70" stroke="#0D9488" stroke-width="2.6" stroke-linecap="round"/>
                <circle cx="84" cy="32" r="13" fill="#DCFCE7" stroke="#16A34A" stroke-width="2.2"/>
                <path d="M78.5 32L82.2 35.7L89.5 28.5" stroke="#16A34A" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/>
              </svg>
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
