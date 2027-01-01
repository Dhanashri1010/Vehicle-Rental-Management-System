/**
 * PedalPal Master App Coordinator (js/app.js)
 * Loaded across all portals. Initializes Storage, I18n, Auth, Navigation,
 * Speech Synthesis, Notification Badge, and Global Event Delegation.
 */

$(document).ready(async function () {
  console.log('PedalPal App Coordinator initializing...');

  // 1. Initialize Storage & Translations
  await PedalPalStorage.init();
  await PedalPalI18n.init();

  // 2. Setup Top Navbar User & Demo Switcher
  setupNavbar();
  PedalPalNotifications.updateBadge();

  // 3. Setup Global Speech Reader
  setupSpeechReader();

  // 4. Setup Language Switcher
  setupLanguageSwitcher();

  // 5. Setup Wishlist & Compare Event Delegation
  setupGlobalActions();

  console.log('PedalPal App Coordinator ready.');
});

function setupNavbar() {
  const user = PedalPalAuth.getCurrentUser();
  const isPagesDir = window.location.pathname.includes('/pages/');
  const prefix = isPagesDir ? '' : 'pages/';
  const rootPrefix = isPagesDir ? '../' : '';

  const $navLinks = $('.desktop-nav-links');
  const $userArea = $('#navAuthArea, .nav-auth-controls');

  if (!user) {
    // -------------------------------------------------------------
    // GUEST (LOGGED OUT) STATE
    // -------------------------------------------------------------
    // 1. Menu Links for Guests
    if ($navLinks.length) {
      const isHome = window.location.pathname.endsWith('index.html') || window.location.pathname.endsWith('/');
      const isBikes = window.location.pathname.endsWith('bikes.html');
      const isCompare = window.location.pathname.endsWith('compare.html');
      $navLinks.html(`
        <a href="${rootPrefix}index.html" class="nav-menu-link ${isHome ? 'active' : ''}">Home</a>
        <a href="${prefix}bikes.html" class="nav-menu-link ${isBikes ? 'active' : ''}">Explore Bikes</a>
        <a href="${prefix}compare.html" class="nav-menu-link ${isCompare ? 'active' : ''}">Compare</a>
        <a href="${rootPrefix}index.html#howItWorksSection" class="nav-menu-link">How It Works</a>
        <a href="${rootPrefix}index.html#faqSection" class="nav-menu-link">FAQs</a>
      `);
    }

    // 2. Hide Notification Bell for guests
    $('#navNotifBellBtn, #notificationsBellBtn').addClass('d-none');

    // 3. Show Elevated Login Dropdown & Register button (Role-specific for Customer & Owner; Admin is restricted)
    if ($userArea.length) {
      $userArea.html(`
        <div class="dropdown">
          <button class="btn btn-sm btn-pedal-accent fw-bold px-3 py-1 rounded-pill dropdown-toggle d-flex align-items-center gap-1 border-0" type="button" id="navLoginDropdown" data-bs-toggle="dropdown" aria-expanded="false" style="box-shadow: none !important;">
            <i class="bi bi-box-arrow-in-right me-1"></i> Login
          </button>
          <div class="dropdown-menu dropdown-menu-end nav-login-menu-panel mt-2 p-2 border-0" aria-labelledby="navLoginDropdown">
            <div class="nav-login-menu-header">
              <span><i class="bi bi-shield-lock me-1"></i> Choose Portal</span>
              <span class="badge bg-light text-muted border">Pune</span>
            </div>
            <a class="nav-role-dropdown-card card-customer" href="${prefix}login.html?role=customer">
              <div class="nav-role-icon-box icon-box-customer">
                <i class="bi bi-person-fill"></i>
              </div>
              <div class="flex-grow-1">
                <div class="nav-role-title-row">
                  <span class="nav-role-name">Customer Login</span>
                  <span class="nav-role-pill-badge badge-rider">Rider</span>
                </div>
                <div class="nav-role-subtitle">Rent two-wheelers in Pune</div>
              </div>
              <i class="bi bi-chevron-right nav-role-chevron"></i>
            </a>
            <a class="nav-role-dropdown-card card-owner" href="${prefix}login.html?role=owner">
              <div class="nav-role-icon-box icon-box-owner">
                <i class="bi bi-shop"></i>
              </div>
              <div class="flex-grow-1">
                <div class="nav-role-title-row">
                  <span class="nav-role-name">Bike Owner / Host</span>
                  <span class="nav-role-pill-badge badge-host">Host</span>
                </div>
                <div class="nav-role-subtitle">Manage fleet &amp; bookings</div>
              </div>
              <i class="bi bi-chevron-right nav-role-chevron"></i>
            </a>
            <div class="nav-login-menu-footer">
              <span class="text-muted">New user?</span>
              <a href="${prefix}register.html" class="fw-bold text-teal text-decoration-none">Create Account &rarr;</a>
            </div>
          </div>
        </div>
        <a href="${prefix}register.html" class="btn btn-sm btn-outline-teal fw-bold px-3 py-1 rounded-pill">
          <i class="bi bi-person-plus me-1"></i> Register
        </a>
      `);
    }
  } else {
    // -------------------------------------------------------------
    // LOGGED IN USER STATE (Customer, Owner, or Admin)
    // -------------------------------------------------------------
    // 1. Show Notification Bell
    $('#navNotifBellBtn, #notificationsBellBtn').removeClass('d-none');

    // 2. Role-specific Menu Links
    if ($navLinks.length) {
      const path = window.location.pathname;
      if (user.role === 'customer') {
        const isCustomerHome = path.endsWith('customer-dashboard.html');
        if (document.body.classList.contains('home-page') || path.endsWith('bikes.html') || path.endsWith('compare.html') || path.endsWith('bike-details.html')) {
          document.body.classList.remove('home-page');
          document.body.classList.add('bg-light', 'customer-portal-view');
          $('.brand-tagline').html('Customer Portal &bull; Pune');
        }
        $navLinks.html(`
          <a href="${prefix}customer-dashboard.html" class="nav-menu-link ${isCustomerHome ? 'active' : ''}">Home</a>
          <a href="${prefix}bikes.html" class="nav-menu-link ${path.endsWith('bikes.html') ? 'active' : ''}">Explore Bikes</a>
          <a href="${prefix}compare.html" class="nav-menu-link ${path.endsWith('compare.html') ? 'active' : ''}">Compare</a>
          <a href="${prefix}wishlist.html" class="nav-menu-link ${path.endsWith('wishlist.html') ? 'active' : ''}">Wishlist</a>
          <a href="${prefix}my-bookings.html" class="nav-menu-link ${path.endsWith('my-bookings.html') ? 'active' : ''}">My Bookings</a>
        `);
        $('.brand-wrapper').attr('href', `${prefix}customer-dashboard.html`);
      } else if (user.role === 'owner') {
        const isOwnerHome = path.endsWith('owner-dashboard.html');
        $navLinks.html(`
          <a href="${prefix}owner-dashboard.html" class="nav-menu-link ${isOwnerHome ? 'active' : ''}">Home</a>
          <a href="${prefix}owner-bikes.html" class="nav-menu-link ${path.endsWith('owner-bikes.html') ? 'active' : ''}">My Bikes</a>
          <a href="${prefix}add-bike.html" class="nav-menu-link ${path.endsWith('add-bike.html') ? 'active' : ''}">Add Bike</a>
          <a href="${prefix}owner-bookings.html" class="nav-menu-link ${path.endsWith('owner-bookings.html') ? 'active' : ''}">Rental Requests</a>
          <a href="${prefix}owner-earnings.html" class="nav-menu-link ${path.endsWith('owner-earnings.html') ? 'active' : ''}">Earnings</a>
        `);
        $('.brand-wrapper').attr('href', `${prefix}owner-dashboard.html`);
      } else if (user.role === 'admin') {
        $navLinks.html(`
          <a href="${prefix}admin-dashboard.html" class="nav-menu-link ${path.endsWith('admin-dashboard.html') ? 'active' : ''}">Overview</a>
          <a href="${prefix}admin-customers.html" class="nav-menu-link ${path.endsWith('admin-customers.html') ? 'active' : ''}">Customers</a>
          <a href="${prefix}admin-owners.html" class="nav-menu-link ${path.endsWith('admin-owners.html') ? 'active' : ''}">Owners</a>
          <a href="${prefix}admin-bikes.html" class="nav-menu-link ${path.endsWith('admin-bikes.html') ? 'active' : ''}">Fleet</a>
          <a href="${prefix}admin-bookings.html" class="nav-menu-link ${path.endsWith('admin-bookings.html') ? 'active' : ''}">Bookings</a>
          <a href="${prefix}admin-reports.html" class="nav-menu-link ${path.endsWith('admin-reports.html') ? 'active' : ''}">Reports</a>
        `);
      }
    }

    // 2.5 Update static portal navbar user pill (#navUserName / #navTopAvatar / #navDropdownName / #navDropdownEmail) if present
    const $staticNavName = $('#navUserName');
    if ($staticNavName.length && user.name) {
      const parts = user.name.trim().split(/\s+/);
      const shortName = parts[0] + (parts[1] ? ' ' + parts[1][0] + '.' : '');
      $staticNavName.text(shortName);
    }
    const $staticDropdownName = $('#navDropdownName');
    if ($staticDropdownName.length && user.name) {
      $staticDropdownName.text(user.name);
    }
    const $staticDropdownEmail = $('#navDropdownEmail');
    if ($staticDropdownEmail.length) {
      const roleTitle = user.role === 'admin' ? 'Operations Admin' : user.role === 'owner' ? 'Host Partner' : 'Verified Rider';
      $staticDropdownEmail.text(user.email ? `${user.email} • ${roleTitle}` : roleTitle);
    }
    const $staticNavAvatar = $('#navTopAvatar');
    if ($staticNavAvatar.length) {
      let av = user.avatar || 'images/avatars/default-user.svg';
      if (!av.startsWith('data:image/') && !av.startsWith('http')) {
        av = rootPrefix + av;
      }
      if (av.endsWith('user-rahul.svg') || av.endsWith('user-suresh.svg') || av.endsWith('user-rahul.jpg') || av.endsWith('user-suresh.jpg') || av.endsWith('user-priya.jpg')) {
        av = rootPrefix + 'images/avatars/default-user.svg';
      }
      $staticNavAvatar.attr('src', av).attr('alt', user.name || 'User');
      $('.mobile-drawer-profile-avatar').attr('src', av).attr('alt', user.name || 'Profile');
    }

    // 3. Role-specific User Profile Dropdown
    if ($userArea.length) {
      let avatarSrc = user.avatar || 'images/avatars/default-user.svg';
      if (!avatarSrc.startsWith('data:image/')) {
        avatarSrc = rootPrefix + avatarSrc;
      }
      if (avatarSrc.endsWith('user-rahul.svg') || avatarSrc.endsWith('user-suresh.svg') || avatarSrc.endsWith('user-rahul.jpg') || avatarSrc.endsWith('user-suresh.jpg') || avatarSrc.endsWith('user-priya.jpg')) {
        avatarSrc = rootPrefix + 'images/avatars/default-user.svg';
      }
      const firstName = user.name ? user.name.split(' ')[0] : 'User';
      const roleLabel = user.role === 'customer' ? 'Rider' : user.role === 'owner' ? 'Host' : 'Admin';

      let menuItemsHtml = '';
      if (user.role === 'customer') {
        menuItemsHtml = `
          <div class="nav-user-menu-section-label">Account &amp; Profile</div>
          <a class="nav-user-menu-item" href="${prefix}profile.html">
            <div class="nav-user-item-icon icon-profile"><i class="bi bi-person-gear"></i></div>
            <div class="nav-user-item-text">
              <span class="nav-user-item-title">My Profile &amp; KYC</span>
              <span class="nav-user-item-sub">View &amp; manage account details</span>
            </div>
            <i class="bi bi-chevron-right nav-user-item-arrow"></i>
          </a>
        `;
      } else if (user.role === 'owner') {
        menuItemsHtml = `
          <div class="nav-user-menu-section-label">Host Management</div>
          <a class="nav-user-menu-item" href="${prefix}owner-dashboard.html">
            <div class="nav-user-item-icon icon-dashboard"><i class="bi bi-speedometer2"></i></div>
            <div class="nav-user-item-text">
              <span class="nav-user-item-title">Owner Dashboard</span>
              <span class="nav-user-item-sub">Performance &amp; fleet stats</span>
            </div>
            <i class="bi bi-chevron-right nav-user-item-arrow"></i>
          </a>
          <a class="nav-user-menu-item" href="${prefix}owner-bikes.html">
            <div class="nav-user-item-icon icon-bikes"><i class="bi bi-bicycle"></i></div>
            <div class="nav-user-item-text">
              <span class="nav-user-item-title">My Fleet</span>
              <span class="nav-user-item-sub">Manage listed two-wheelers</span>
            </div>
            <i class="bi bi-chevron-right nav-user-item-arrow"></i>
          </a>
          <a class="nav-user-menu-item" href="${prefix}add-bike.html">
            <div class="nav-user-item-icon icon-add"><i class="bi bi-plus-circle"></i></div>
            <div class="nav-user-item-text">
              <span class="nav-user-item-title">Add New Bike</span>
              <span class="nav-user-item-sub">List vehicle for rental</span>
            </div>
            <i class="bi bi-chevron-right nav-user-item-arrow"></i>
          </a>
          <a class="nav-user-menu-item" href="${prefix}owner-bookings.html">
            <div class="nav-user-item-icon icon-bookings"><i class="bi bi-inbox"></i></div>
            <div class="nav-user-item-text">
              <span class="nav-user-item-title">Rental Requests</span>
              <span class="nav-user-item-sub">Incoming bookings &amp; approvals</span>
            </div>
            <i class="bi bi-chevron-right nav-user-item-arrow"></i>
          </a>
          <a class="nav-user-menu-item" href="${prefix}owner-earnings.html">
            <div class="nav-user-item-icon icon-earnings"><i class="bi bi-cash-stack"></i></div>
            <div class="nav-user-item-text">
              <span class="nav-user-item-title">Earnings &amp; Payouts</span>
              <span class="nav-user-item-sub">Direct bank transfers</span>
            </div>
            <i class="bi bi-chevron-right nav-user-item-arrow"></i>
          </a>
        `;
      } else if (user.role === 'admin') {
        menuItemsHtml = `
          <div class="nav-user-menu-section-label">Admin Console</div>
          <a class="nav-user-menu-item" href="${prefix}admin-dashboard.html">
            <div class="nav-user-item-icon icon-dashboard"><i class="bi bi-speedometer2"></i></div>
            <div class="nav-user-item-text">
              <span class="nav-user-item-title">Admin Dashboard</span>
              <span class="nav-user-item-sub">Fleet &amp; city oversight</span>
            </div>
            <i class="bi bi-chevron-right nav-user-item-arrow"></i>
          </a>
        `;
      }

      if (user.role === 'customer' || user.role === 'owner') {
        const targetRole = user.role === 'customer' ? 'owner' : 'customer';
        const switchLabel = user.role === 'customer' ? 'Switch to Owner Portal' : 'Switch to Customer Portal';
        const switchSub = user.role === 'customer' ? 'List & manage your bikes' : 'Browse & rent two-wheelers';
        menuItemsHtml += `
          <button type="button" class="nav-user-menu-item w-100 text-start border-0 bg-transparent btn-switch-portal" data-target-role="${targetRole}">
            <div class="nav-user-item-icon" style="background:#fef3c7;color:#b45309;"><i class="bi bi-arrow-left-right"></i></div>
            <div class="nav-user-item-text">
              <span class="nav-user-item-title">${switchLabel}</span>
              <span class="nav-user-item-sub">${switchSub}</span>
            </div>
            <i class="bi bi-chevron-right nav-user-item-arrow"></i>
          </button>
        `;
      }

      const roleSubtext = user.role === 'owner' ? 'Fleet Host' : (user.role === 'admin' ? 'Admin Console' : 'Verified Rider');
      $userArea.html(`
        <div class="dropdown">
          <button class="nav-user-btn dropdown-toggle border" type="button" data-bs-toggle="dropdown" aria-expanded="false">
            <img src="${avatarSrc}" alt="${user.name}" class="nav-user-avatar-img">
            <div class="nav-user-info-stack d-none d-sm-flex">
              <span class="nav-user-name-title">${firstName}</span>
              <span class="nav-user-subtext"><span class="role-dot dot-${user.role}"></span>${roleSubtext}</span>
            </div>
            <i class="bi bi-chevron-down nav-user-chevron"></i>
          </button>
          <div class="dropdown-menu dropdown-menu-end nav-user-menu-panel border-0">
            <div class="nav-user-menu-header">
              <div class="d-flex align-items-center gap-3">
                <img src="${avatarSrc}" alt="${user.name}" class="nav-user-header-avatar">
                <div class="flex-grow-1 overflow-hidden">
                  <div class="d-flex align-items-center gap-1">
                    <span class="nav-user-fullname text-truncate">${user.name}</span>
                    <i class="bi bi-patch-check-fill text-teal small" title="Verified Account"></i>
                  </div>
                  <span class="nav-user-email text-truncate">${user.email}</span>
                  <span class="nav-user-meta-badge"><i class="bi bi-geo-alt-fill me-1"></i>Pune Verified ${roleLabel}</span>
                </div>
              </div>
            </div>
            <div class="nav-user-menu-body">
              ${menuItemsHtml}
            </div>
            <div class="nav-user-menu-footer">
              <button class="nav-user-signout-btn" id="navLogoutBtn">
                <div class="nav-user-item-icon icon-logout"><i class="bi bi-box-arrow-right"></i></div>
                <span>Sign Out</span>
              </button>
            </div>
          </div>
        </div>
      `);
    }
  }

  // Handle Logout button clicks
  $(document).off('click', '#navLogoutBtn').on('click', '#navLogoutBtn', function (e) {
    e.preventDefault();
    PedalPalAuth.logout();
  });

  // Handle Customer <-> Owner Portal Switcher
  $(document).off('click', '.btn-switch-portal').on('click', '.btn-switch-portal', async function (e) {
    e.preventDefault();
    const targetRole = $(this).data('target-role');
    const $btn = $(this);
    $btn.prop('disabled', true);
    const res = await PedalPalAuth.switchPortalRole(targetRole);
    if (!res.success) {
      $btn.prop('disabled', false);
      if (typeof PedalPalNotifications !== 'undefined') {
        PedalPalNotifications.showToast(res.message || 'Could not switch portal.', 'error');
      }
    }
  });
}

function setupLanguageSwitcher() {
  $(document).on('click', '.lang-btn', async function () {
    const lang = $(this).data('lang');
    await PedalPalI18n.setLanguage(lang);
    PedalPalNotifications.showToast(`Language: ${lang === 'hi' ? 'हिंदी' : lang === 'mr' ? 'मराठी' : 'English'}`, 'info');
  });
}

let speechUtterance = null;
function setupSpeechReader() {
  const $btn = $('#btnListenAloud');
  if (!('speechSynthesis' in window)) {
    $btn.hide();
    return;
  }

  $btn.on('click', function () {
    if (window.speechSynthesis.speaking) {
      window.speechSynthesis.cancel();
      $btn.removeClass('speaking').find('span').text(PedalPalI18n.t('listen'));
      $btn.find('i').removeClass('bi-stop-circle-fill').addClass('bi-volume-up-fill');
      return;
    }

    const lang = PedalPalI18n.getLanguage();
    let text = "Welcome to PedalPal. Rent verified bikes and scooters across Pune with doorstep delivery and zero deposit delay.";
    if (lang === 'hi') {
      text = "पेडलपाल में आपका स्वागत है। पुणे में अपनी मनपसंद बाइक या स्कूटर किराए पर लें। घर तक डिलीवरी और मुफ्त हेलमेट।";
    } else if (lang === 'mr') {
      text = "पेडलपाल मध्ये आपले स्वागत आहे. पुण्यात खात्रीशीर बाईक किंवा स्कूटर भाड्याने घ्या. दारात डिलिव्हरी आणि मोफत हेल्मेट.";
    }

    speechUtterance = new SpeechSynthesisUtterance(text);
    speechUtterance.rate = 0.95;

    speechUtterance.onstart = function () {
      $btn.addClass('speaking').find('span').text(PedalPalI18n.t('stop_listen'));
      $btn.find('i').removeClass('bi-volume-up-fill').addClass('bi-stop-circle-fill');
    };

    speechUtterance.onend = function () {
      $btn.removeClass('speaking').find('span').text(PedalPalI18n.t('listen'));
      $btn.find('i').removeClass('bi-stop-circle-fill').addClass('bi-volume-up-fill');
    };

    window.speechSynthesis.speak(speechUtterance);
  });
}

function setupGlobalActions() {
  // Wishlist toggle
  $(document).on('click', '.bike-card-wishlist-btn', function (e) {
    e.preventDefault();
    e.stopPropagation();
    const bikeId = $(this).data('id');
    const isSaved = PedalPalStorage.toggleWishlist(bikeId);
    $(this).toggleClass('active', isSaved);
    $(this).find('i').toggleClass('bi-heart-fill', isSaved).toggleClass('bi-heart', !isSaved);
    PedalPalNotifications.showToast(isSaved ? 'Bike saved to your wishlist!' : 'Removed from wishlist.', 'info');
  });

  // Remove from wishlist on wishlist.html
  $(document).on('click', '.btn-remove-wishlist', function () {
    const bikeId = $(this).data('id');
    PedalPalStorage.toggleWishlist(bikeId);
    $(`#wishlist-item-${bikeId}`).remove();
    PedalPalNotifications.showToast('Removed from wishlist.', 'info');
  });

  // Add to Compare
  $(document).on('click', '.btn-add-compare', function (e) {
    e.preventDefault();
    const bikeId = $(this).data('id');
    const res = PedalPalStorage.addToCompare(bikeId);
    if (res.success) {
      PedalPalNotifications.showToast(`Bike added to comparison! (${res.count}/3 selected)`, 'success');
    } else {
      PedalPalNotifications.showToast(res.message, 'warning');
    }
  });

  // Remove from compare table
  $(document).on('click', '.btn-remove-compare', function () {
    const bikeId = $(this).data('id');
    PedalPalStorage.removeFromCompare(bikeId);
    PedalPalComparison.renderComparisonMatrix('#compareMatrixContainer');
    PedalPalNotifications.showToast('Removed from comparison.', 'info');
  });

  // Global Notification Bell Click -> Render notification list & show modal
  $(document).on('click', '#navNotifBellBtn, #notificationsBellBtn', function (e) {
    e.preventDefault();
    if (window.PedalPalNotifications && PedalPalNotifications.renderModalList) {
      PedalPalNotifications.renderModalList();
    }
    const modalEl = document.getElementById('notificationsModal');
    if (modalEl && window.bootstrap) {
      const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
      modal.show();
    }
  });

  // Mark all notifications read
  $(document).on('click', '#btnMarkAllNotifsRead', function (e) {
    e.preventDefault();
    const user = PedalPalStorage.getCurrentUser();
    if (window.PedalPalStorage && PedalPalStorage.markAllNotificationsRead) {
      PedalPalStorage.markAllNotificationsRead(user ? user.id : null);
    }
    if (window.PedalPalNotifications) {
      PedalPalNotifications.updateBadge();
      PedalPalNotifications.renderModalList();
      PedalPalNotifications.showToast('All notifications marked as read.', 'info');
    }
  });

  // Custom Search Dropdown selection for Location in Pune
  $(document).on('click', '#locationDropdownWrapper .search-dropdown-item', function (e) {
    e.preventDefault();
    const val = $(this).data('value');
    const label = $(this).data('label');
    $('#homeSearchLocation').val(val);
    $('#locationTriggerText').text(label);
    $('#locationDropdownWrapper .search-dropdown-item').removeClass('active');
    $(this).addClass('active');

    // Close Bootstrap dropdown menu
    const triggerEl = document.querySelector('#locationDropdownWrapper [data-bs-toggle="dropdown"]');
    if (triggerEl && window.bootstrap) {
      const dd = bootstrap.Dropdown.getInstance(triggerEl);
      if (dd) dd.hide();
    }
  });

  // Custom Search Dropdown selection for Vehicle Category
  $(document).on('click', '#categoryDropdownWrapper .search-dropdown-item', function (e) {
    e.preventDefault();
    const val = $(this).data('value');
    const label = $(this).data('label');
    $('#homeSearchCategory').val(val);
    $('#categoryTriggerText').text(label);
    $('#categoryDropdownWrapper .search-dropdown-item').removeClass('active');
    $(this).addClass('active');

    // Close Bootstrap dropdown menu
    const triggerEl = document.querySelector('#categoryDropdownWrapper [data-bs-toggle="dropdown"]');
    if (triggerEl && window.bootstrap) {
      const dd = bootstrap.Dropdown.getInstance(triggerEl);
      if (dd) dd.hide();
    }
  });
}
