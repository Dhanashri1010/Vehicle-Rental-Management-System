/**
 * PedalPal Customer Portal Controller (js/customer.js)
 * Powers customer-dashboard.html, my-bookings.html, and profile.html.
 */

const Customer = (function () {
  function getPathPrefix() {
    return window.location.pathname.includes('/pages/') ? '' : 'pages/';
  }

  function getImgPrefix() {
    return window.location.pathname.includes('/pages/') ? '../' : '';
  }

  function getStatusBadge(status) {
    const s = status.toLowerCase();
    return `<span class="badge-status status-${s}">${status}</span>`;
  }

  function getStoredAvatar(user) {
    try {
      if (user && user.id) {
        const saved = localStorage.getItem(`pedalpal_avatar_${user.id}`);
        if (saved) return saved;
      }
    } catch (e) {}
    return (user && user.avatar) || 'images/avatars/default-user.svg';
  }

  return {
    initDashboard() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;
      const av = getStoredAvatar(user);
      if (av.startsWith('data:image/') || av.startsWith('http')) {
        $('.nav-user-avatar-img, .nav-user-header-avatar').attr('src', av);
      }

      const customerId = user.id;
      const bookings = [];

      const ongoing = bookings.filter(b => b.bookingStatus === 'Ongoing').length;
      const upcoming = bookings.filter(b => ['Accepted', 'Confirmed', 'Requested'].includes(b.bookingStatus)).length;
      const completed = bookings.filter(b => b.bookingStatus === 'Completed').length;
      const total = bookings.length;

      // Stats DOM
      $('#custStatOngoing').text(ongoing);
      $('#custStatUpcoming').text(upcoming);
      $('#custStatCompleted').text(completed);
      $('#custStatTotal').text(total);

      // Welcome Banner
      $('#custWelcomeName').text(user.name.split(' ')[0]);

      // Upcoming / Active Hero Card
      const activeTrip = bookings.find(b => b.bookingStatus === 'Ongoing') || bookings.find(b => ['Confirmed', 'Accepted'].includes(b.bookingStatus));
      const $activeContainer = $('#activeTripCardContainer');
      const imgPrefix = getImgPrefix();
      const prefix = getPathPrefix();

      function resolveBookingBikeImg(booking) {
        let img = booking && booking.bikeImage ? booking.bikeImage : '';
        if (!img || img.endsWith('.svg')) {
          const bike = booking && booking.bikeId ? PedalPalStorage.getBikeById(booking.bikeId) : null;
          if (bike && bike.image) img = bike.image;
        }
        if (!img) img = 'images/bikes/honda-activa-6g-1.jpg';
        if (img.startsWith('data:') || img.startsWith('http://') || img.startsWith('https://')) return img;
        return imgPrefix + img;
      }

      if (activeTrip) {
        const activeImgSrc = resolveBookingBikeImg(activeTrip);
        $activeContainer.html(`
          <div class="active-trip-hero-box">
            <div class="row align-items-center g-3">
              <div class="col-12 col-md-4 text-center">
                <div class="p-3 bg-light rounded-4 d-flex align-items-center justify-content-center" style="height: 150px;">
                  <img src="${activeImgSrc}" alt="${activeTrip.bikeName}" class="img-fluid" style="max-height: 100%; object-fit: contain;" onerror="this.src='${imgPrefix}images/bikes/honda-activa-6g-1.jpg'">
                </div>
              </div>
              <div class="col-12 col-md-8">
                <div class="d-flex justify-content-between align-items-center mb-2 flex-wrap gap-1">
                  <span class="badge bg-teal-subtle text-teal fw-bold px-3 py-1 rounded-pill">${activeTrip.bookingStatus.toUpperCase()} RIDE</span>
                  ${getStatusBadge(activeTrip.bookingStatus)}
                </div>
                <h4 class="fw-bold mb-1 text-dark">${activeTrip.bikeName}</h4>
                <p class="text-muted small mb-2"><i class="bi bi-calendar2-check text-teal me-1"></i>${activeTrip.pickupDate.replace('T', ' ')} &rarr; ${activeTrip.returnDate.replace('T', ' ')}</p>
                <div class="d-flex flex-wrap gap-2 mb-3">
                  <span class="badge bg-light text-dark border">Ref: ${activeTrip.bookingReference}</span>
                  <span class="badge bg-light text-dark border"><i class="bi bi-person me-1"></i>Owner: ${activeTrip.ownerName}</span>
                  <span class="badge bg-success-subtle text-success border"><i class="bi bi-shield-check me-1"></i>Paid: ₹${activeTrip.totalAmount}</span>
                </div>
                <div class="d-flex gap-2">
                  <a href="${prefix}my-bookings.html" class="btn btn-sm btn-pedal-accent px-3 py-1">
                    <i class="bi bi-card-checklist me-1"></i> View Booking
                  </a>
                  <a href="tel:${activeTrip.ownerPhone}" class="btn btn-sm btn-pedal-outline px-3 py-1">
                    <i class="bi bi-telephone me-1"></i> Call Host
                  </a>
                </div>
              </div>
            </div>
          </div>
        `);
      } else {
        $activeContainer.html(`
          <div class="customer-empty-state-card p-4 p-md-5 rounded-4 border text-center">
            <img src="${imgPrefix}images/empty-bookings.svg" alt="No active trips" width="120" height="94" class="mb-3">
            <h5 class="fw-bold mb-1 text-dark">No Active Trips</h5>
            <p class="text-muted small mb-3" style="max-width: 420px; margin: 0 auto;">You don't have any vehicle booked for today. Ready for a ride in Pune?</p>
            <a href="${prefix}bikes.html" class="btn btn-pedal-accent px-4 py-2 rounded-pill fw-semibold">
              <i class="bi bi-search me-1"></i> Book a Bike in Pune
            </a>
          </div>
        `);
      }

      // Recent Bookings Table
      const $tbody = $('#custRecentBookingsTbody');
      $tbody.empty();
      if (bookings.length === 0) {
        $tbody.html(`
          <tr>
            <td colspan="6" class="text-center py-3 border-0">
              <div class="customer-empty-state-card w-100 py-5 px-4 rounded-4 border">
                <img src="${imgPrefix}images/empty-bookings.svg" alt="No booking history" width="175" height="135" class="mb-3">
                <h5 class="fw-bold text-dark mb-1">No Booking History Yet</h5>
                <p class="text-muted small mb-3 mx-auto" style="max-width: 420px;">Once you book a two-wheeler, your rental receipts and trip history will appear here.</p>
                <a href="${prefix}bikes.html" class="btn btn-sm btn-outline-teal rounded-pill px-4 py-2 fw-semibold">
                  <i class="bi bi-compass me-1"></i> Explore Bikes
                </a>
              </div>
            </td>
          </tr>
        `);
      } else {
        bookings.slice(0, 5).forEach(b => {
          $tbody.append(`
            <tr>
              <td class="fw-bold text-dark">${b.bookingReference}</td>
              <td class="fw-semibold">${b.bikeName}</td>
              <td class="small text-muted">${b.pickupDate.split('T')[0]}</td>
              <td class="fw-bold text-teal">₹${b.totalAmount}</td>
              <td>${getStatusBadge(b.bookingStatus)}</td>
              <td class="text-end">
                <a href="${prefix}my-bookings.html" class="btn btn-sm btn-outline-teal px-3 py-1 rounded-pill fw-semibold">
                  View
                </a>
              </td>
            </tr>
          `);
        });
      }
    },

    initMyBookings() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const customerId = user.id;

      function renderList(statusFilter = 'all') {
        const bookings = [];
        const $container = $('#myBookingsList');
        const imgPrefix = getImgPrefix();
        $container.empty();

        if (bookings.length === 0) {
          $container.html(`
            <div class="empty-state-card my-4">
              <div class="empty-state-icon"><i class="bi bi-calendar-x"></i></div>
              <h5 class="fw-bold">No Bookings Found</h5>
              <p class="text-muted">You do not have any bookings matching "${statusFilter}".</p>
            </div>
          `);
          return;
        }

        bookings.forEach(b => {
          const canCancel = ['Requested', 'Accepted', 'Confirmed'].includes(b.bookingStatus);
          const cancelBtn = canCancel ? `
            <button class="btn btn-sm btn-outline-danger btn-cancel-booking px-3 py-2 rounded-pill fw-semibold" data-id="${b.id}">
              <i class="bi bi-x-circle me-1"></i> Cancel Booking
            </button>
          ` : '';

          const html = `
            <div class="customer-booking-card p-3 p-md-4 mb-3" id="booking-card-${b.id}">
              <div class="d-flex flex-column flex-md-row align-items-md-center justify-content-between gap-3">
                <div class="d-flex align-items-center gap-3">
                  <div class="booking-thumb-box shadow-sm">
                    <img src="${(function(){ let img = b.bikeImage || ''; if (!img || img.endsWith('.svg')) { const bk = PedalPalStorage.getBikeById(b.bikeId); if (bk && bk.image) img = bk.image; } return img.startsWith('data:') || img.startsWith('http') ? img : imgPrefix + (img || 'images/bikes/honda-activa-6g-1.jpg'); })()}" alt="${b.bikeName}" onerror="this.src='${imgPrefix}images/bikes/honda-activa-6g-1.jpg'">
                  </div>
                  <div>
                    <div class="d-flex align-items-center gap-2 mb-1 flex-wrap">
                      <span class="badge bg-dark text-white fw-bold px-2 py-1 rounded-pill">${b.bookingReference}</span>
                      ${getStatusBadge(b.bookingStatus)}
                    </div>
                    <h5 class="fw-bold mb-1 text-dark">${b.bikeName}</h5>
                    <p class="text-muted small mb-1">
                      <i class="bi bi-calendar-range text-teal me-1"></i>${b.pickupDate.replace('T', ' ')} &rarr; ${b.returnDate.replace('T', ' ')}
                    </p>
                    <p class="text-secondary small mb-0">
                      <i class="bi bi-geo-alt text-teal me-1"></i>${b.pickupType === 'doorstep' ? 'Doorstep: ' + (b.deliveryAddress || 'Pune City') : 'Self Pickup at Host Hub'}
                    </p>
                  </div>
                </div>

                <div class="d-flex flex-row flex-md-column align-items-end justify-content-between gap-2 pt-2 pt-md-0 border-top border-md-0">
                  <div class="text-start text-md-end">
                    <span class="fs-4 fw-bold text-teal d-block">₹${b.totalAmount}</span>
                    <small class="text-muted fw-medium">(Deposit: ₹${b.securityDeposit})</small>
                  </div>
                  <div class="d-flex align-items-center gap-2">
                    <button class="btn btn-sm btn-outline-teal btn-view-booking-detail px-3 py-2 rounded-pill fw-semibold" data-id="${b.id}">
                      <i class="bi bi-receipt me-1"></i> View Bill
                    </button>
                    ${cancelBtn}
                  </div>
                </div>
              </div>
            </div>
          `;
          $container.append(html);
        });
      }

      // Filter tabs
      $('.booking-filter-btn').on('click', function () {
        $('.booking-filter-btn').removeClass('active');
        $(this).addClass('active');
        renderList($(this).data('status'));
      });

      // Initial render
      renderList('all');

      // Cancel booking handler (pending Spring Boot Booking Service)
      $(document).on('click', '.btn-cancel-booking', function () {
        PedalPalNotifications.showToast('Booking cancellation will connect to Spring Boot Booking Service once ready.', 'info');
      });

      // View bill modal
      $(document).on('click', '.btn-view-booking-detail', function () {
        const id = $(this).data('id');
        const b = PedalPalStorage.getBookingById(id);
        if (!b) return;

        $('#billModalRef').text(b.bookingReference);
        $('#billModalBike').text(b.bikeName);
        $('#billModalDates').text(`${b.pickupDate.replace('T', ' ')} to ${b.returnDate.replace('T', ' ')} (${b.rentalDurationHours} hrs)`);
        $('#billModalPickup').text(b.deliveryAddress || 'Owner Hub, Pune');
        $('#billModalOwner').text(`${b.ownerName} (${b.ownerPhone})`);
        $('#billModalRent').text(`₹${b.rentAmount}`);
        $('#billModalDeposit').text(`₹${b.securityDeposit}`);
        $('#billModalDelivery').text(b.deliveryFee === 0 ? 'FREE' : `₹${b.deliveryFee}`);
        $('#billModalTaxes').text(`₹${b.taxes}`);
        $('#billModalTotal').text(`₹${b.totalAmount}`);
        $('#billModalPayment').text(`${b.paymentMethod} • Status: ${b.paymentStatus}`);
        $('#billModalStatus').html(getStatusBadge(b.bookingStatus));

        const modal = new bootstrap.Modal(document.getElementById('bookingBillModal'));
        modal.show();
      });
    },

    initProfile() {
      let user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      function getCustMeta(u) {
        try {
          if (u && u.id) {
            return JSON.parse(localStorage.getItem(`pedalpal_cust_meta_${u.id}`) || '{}');
          }
        } catch (e) {}
        return {};
      }

      // Resolve Avatar (no AI cartoon - fallback to clean neutral vector silhouette)
      function getResolvedAvatar(av) {
        if (!av) return getImgPrefix() + 'images/avatars/default-user.svg';
        if (av.startsWith('data:image/') || av.startsWith('http')) return av;
        if (av.endsWith('.svg') || av.endsWith('user-rahul.jpg') || av.endsWith('user-suresh.jpg') || av.endsWith('user-priya.jpg')) return getImgPrefix() + 'images/avatars/default-user.svg';
        return getImgPrefix() + av;
      }

      function populateCustomerFields(u) {
        const meta = getCustMeta(u);
        const avSrc = getResolvedAvatar(getStoredAvatar(u));
        $('#profAvatar').attr('src', avSrc);
        $('.nav-user-avatar-img, .nav-user-header-avatar').attr('src', avSrc);

        $('#profNameDisplay').text(u.name || 'Rider');
        $('#profAreaCityText').text(
          [meta.area || u.area, meta.city || u.city].filter(Boolean).join(', ') || 'Pune, Maharashtra'
        );
        $('#navUserNameText').text(u.name ? u.name.split(' ')[0] : 'Rider');
        $('#profRoleBadge').text((u.role || 'RENTER').toUpperCase());
        if (u.accountStatus) {
          $('#profStatusBadge').html(`<i class="bi bi-patch-check-fill me-1"></i>${u.accountStatus}`);
        }

        // View Profile fields
        $('#viewCustName').text(u.name || '--');
        $('#viewCustEmail').text(u.email || '--');
        $('#viewCustPhone').text(u.phone || '--');
        $('#viewCustLicence').text(meta.licenceNumber || u.licenceNumber || 'Not set');
        $('#viewCustCity').text(meta.city || u.city || 'Not set');
        $('#viewCustArea').text(meta.area || u.area || 'Not set');

        // Edit Profile inputs
        $('#profFullName').val(u.name || '');
        $('#profEmail').val(u.email || '');
        $('#profPhone').val(u.phone || '');
        $('#profCity').val(meta.city || u.city || '');
        $('#profArea').val(meta.area || u.area || '');
        $('#profLicence').val(meta.licenceNumber || u.licenceNumber || '');
      }

      populateCustomerFields(user);

      if (PedalPalAuth.fetchProfile) {
        PedalPalAuth.fetchProfile().then(res => {
          if (res.success && res.user) {
            populateCustomerFields(res.user);
          }
        });
      }

      // Handle Avatar File Upload via FileReader
      $('#avatarFileInput').off('change').on('change', function (e) {
        const file = e.target.files && e.target.files[0];
        if (!file) return;

        if (!file.type.startsWith('image/')) {
          PedalPalNotifications.showToast('Please select a valid image file (JPG, PNG, or WebP).', 'danger');
          return;
        }

        if (file.size > 5 * 1024 * 1024) {
          PedalPalNotifications.showToast('Image size exceeds 5MB limit. Please choose a smaller file.', 'warning');
          return;
        }

        const reader = new FileReader();
        reader.onload = function (evt) {
          const dataUrl = evt.target.result;
          $('#profAvatar').attr('src', dataUrl);

          const curUser = PedalPalStorage.getCurrentUser();
          if (curUser) {
            curUser.avatar = dataUrl;
            try { localStorage.setItem(`pedalpal_avatar_${curUser.id}`, dataUrl); } catch (err) {}
            PedalPalStorage.saveUser(curUser);
            PedalPalStorage.setCurrentUser(curUser);
            $('.nav-user-avatar-img, .nav-user-header-avatar').attr('src', dataUrl);
            PedalPalNotifications.showToast('Profile photo uploaded and saved successfully!', 'success');
          }
        };
        reader.readAsDataURL(file);
      });

      // Handle Reset / Remove Photo
      $('#btnRemovePhoto').off('click').on('click', function () {
        const defaultAvatar = 'images/avatars/default-user.svg';
        const fullDefaultSrc = getImgPrefix() + defaultAvatar;
        $('#profAvatar').attr('src', fullDefaultSrc);

        const curUser = PedalPalStorage.getCurrentUser();
        if (curUser) {
          curUser.avatar = defaultAvatar;
          try { localStorage.removeItem(`pedalpal_avatar_${curUser.id}`); } catch (err) {}
          PedalPalStorage.saveUser(curUser);
          PedalPalStorage.setCurrentUser(curUser);
          $('.nav-user-avatar-img, .nav-user-header-avatar').attr('src', fullDefaultSrc);
          PedalPalNotifications.showToast('Profile photo reset to default.', 'info');
        }
      });

      // Handle Profile Form Submit -> sync fullName to Spring Boot PUT /api/users/me
      $('#profileForm').off('submit').on('submit', async function (e) {
        e.preventDefault();
        const curUser = PedalPalStorage.getCurrentUser();
        if (!curUser) return;

        const newFullName = $('#profFullName').val().trim();
        const apiRes = await PedalPalAuth.updateProfile(newFullName);
        if (!apiRes.success) {
          PedalPalNotifications.showToast(apiRes.message, 'danger');
          return;
        }

        const meta = {
          city: $('#profCity').val().trim(),
          area: $('#profArea').val().trim(),
          licenceNumber: $('#profLicence').val().trim()
        };
        try {
          if (curUser.id) localStorage.setItem(`pedalpal_cust_meta_${curUser.id}`, JSON.stringify(meta));
        } catch (err) {}

        const updated = {
          ...apiRes.user,
          city: meta.city,
          area: meta.area,
          licenceNumber: meta.licenceNumber
        };

        PedalPalStorage.setCurrentUser(updated);
        populateCustomerFields(updated);
        PedalPalNotifications.showToast('Profile information updated!', 'success');
        setTimeout(() => { window.location.href = 'profile.html'; }, 700);
      });

      // Eye toggle for Customer Security page
      $(document).off('click', '.btn-toggle-cust-pwd').on('click', '.btn-toggle-cust-pwd', function () {
        const $input = $($(this).data('target'));
        if (!$input.length) return;
        const isPwd = $input.attr('type') === 'password';
        $input.attr('type', isPwd ? 'text' : 'password');
        $(this).find('i').toggleClass('bi-eye bi-eye-slash');
      });

      // Handle Change Password -> PUT /api/users/me/password
      $('#changePasswordForm').off('submit').on('submit', async function (e) {
        e.preventDefault();
        const $alert = $('#custPwdAlert');
        $alert.addClass('d-none').text('');

        const curPwd = $('#custCurPwd').val();
        const newPwd = $('#custNewPwd').val();
        const confPwd = $('#custConfirmNewPwd').val();

        if (!curPwd || !newPwd) {
          $alert.text('Please fill in your current and new password.').removeClass('d-none');
          return;
        }
        if (newPwd !== confPwd) {
          $alert.text('New passwords do not match.').removeClass('d-none');
          return;
        }

        const res = await PedalPalAuth.changePassword(curPwd, newPwd);
        if (res.success) {
          $('#changePasswordForm')[0].reset();
          PedalPalNotifications.showToast(res.message, 'success');
        } else {
          $alert.text(res.message).removeClass('d-none');
        }
      });
    }
  };
})();

window.PedalPalCustomer = Customer;
