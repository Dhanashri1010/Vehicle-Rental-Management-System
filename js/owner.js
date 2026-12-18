/**
 * PedalPal Bike Owner Portal Controller (js/owner.js)
 * Powers owner-dashboard.html, owner-bikes.html, add-bike.html,
 * owner-bookings.html, and owner-earnings.html.
 */

const Owner = (function () {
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

  return {
    initDashboard() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const ownerId = user.id;
      const myBikes = PedalPalStorage.getBikes({ ownerId });
      const myBookings = PedalPalStorage.getBookings({ ownerId });

      const totalBikes = myBikes.length;
      const activeBikes = myBikes.filter(b => b.isAvailable).length;
      const pendingRequests = myBookings.filter(b => b.bookingStatus === 'Requested').length;
      const acceptedBookings = myBookings.filter(b => ['Accepted', 'Confirmed', 'Ongoing'].includes(b.bookingStatus)).length;
      const completedBookings = myBookings.filter(b => b.bookingStatus === 'Completed');
      const totalEarnings = completedBookings.reduce((sum, b) => sum + (b.rentAmount || 0), 0) + (user.totalEarnings || 42500);

      // DOM Stats
      $('#ownerTotalBikes').text(totalBikes);
      $('#ownerActiveBikes').text(activeBikes);
      $('#ownerPendingReqs').text(pendingRequests);
      $('#ownerAcceptedBookings').text(acceptedBookings);
      $('#ownerTotalEarnings').text(`₹${totalEarnings.toLocaleString('en-IN')}`);
      $('#ownerWelcomeName').text(user.name.split(' ')[0]);

      // Recent Requests Container
      const $reqsContainer = $('#ownerRecentRequestsList');
      const imgPrefix = getImgPrefix();
      $reqsContainer.empty();

      const requests = myBookings.filter(b => b.bookingStatus === 'Requested');
      if (requests.length === 0) {
        $reqsContainer.html(`
          <div class="p-4 bg-white rounded-4 border text-center" style="border-color: var(--host-warm-border) !important;">
            <div class="mb-2">
              <i class="bi bi-check-circle-fill text-success fs-1"></i>
            </div>
            <h6 class="fw-bold mb-1 text-dark">No Pending Requests</h6>
            <p class="text-muted small mb-0">All booking requests have been answered. Your fleet is fully up to date!</p>
          </div>
        `);
      } else {
        requests.forEach(req => {
          $reqsContainer.append(`
            <div class="owner-req-card needs-attention" id="req-card-${req.id}">
              <div class="d-flex justify-content-between align-items-center flex-wrap gap-3">
                <div class="d-flex gap-3 align-items-center">
                  <div class="position-relative">
                    <img src="${imgPrefix + req.bikeImage}" alt="${req.bikeName}" width="68" height="52" class="rounded-3 shadow-xs" style="object-fit: cover;">
                  </div>
                  <div>
                    <div class="d-flex align-items-center gap-2 mb-1 flex-wrap">
                      <h6 class="fw-bold mb-0 text-dark">${req.bikeName}</h6>
                      <span class="badge bg-amber-subtle text-amber fw-bold small rounded-pill px-2">New Request</span>
                    </div>
                    <div class="small text-muted mb-1">
                      <i class="bi bi-person-fill text-secondary me-1"></i>Customer: <strong class="text-dark">${req.customerName}</strong> &bull; <span class="text-muted">${req.customerPhone}</span>
                    </div>
                    <div class="small text-secondary d-flex align-items-center gap-1">
                      <i class="bi bi-clock-history text-amber me-1"></i><span>${req.pickupDate.replace('T', ' ')} &rarr; ${req.returnDate.replace('T', ' ')}</span>
                    </div>
                  </div>
                </div>
                <div class="d-flex align-items-center gap-3">
                  <div class="text-end">
                    <div class="fs-4 fw-bold text-dark mb-0">₹${req.totalAmount}</div>
                    <span class="small text-success fw-semibold"><i class="bi bi-shield-check me-1"></i>Deposit Safe</span>
                  </div>
                  <div class="d-flex gap-2">
                    <button class="btn btn-host-accept btn-owner-accept" data-id="${req.id}">
                      <i class="bi bi-check-lg"></i> Accept
                    </button>
                    <button class="btn btn-host-reject btn-owner-reject" data-id="${req.id}">
                      <i class="bi bi-x-lg"></i> Reject
                    </button>
                  </div>
                </div>
              </div>
            </div>
          `);
        });
      }

      // Event handlers for quick accept/reject
      $(document).on('click', '.btn-owner-accept', function () {
        const id = $(this).data('id');
        PedalPalStorage.updateBookingStatus(id, 'Accepted');
        PedalPalNotifications.showToast(`Booking ${id} accepted! Customer notified.`, 'success');
        Owner.initDashboard();
      });

      $(document).on('click', '.btn-owner-reject', function () {
        const id = $(this).data('id');
        if (confirm(`Decline rental request ${id}? Safety money will be refunded to customer.`)) {
          PedalPalStorage.updateBookingStatus(id, 'Rejected');
          PedalPalNotifications.showToast(`Booking ${id} declined.`, 'info');
          Owner.initDashboard();
        }
      });
    },

    initBikes() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const ownerId = user.id;
      const myBikes = PedalPalStorage.getBikes({ ownerId });
      const $tbody = $('#ownerBikesTbody');
      const imgPrefix = getImgPrefix();

      function updateFleetStats(bikes) {
        const total = bikes.length;
        const active = bikes.filter(b => b.isAvailable).length;
        const paused = total - active;

        $('#fleetCountBadge').text(`${total} ${total === 1 ? 'Two-Wheeler' : 'Two-Wheelers'}`);
        $('#fleetTotalCount').text(total);
        $('#fleetActiveCount').text(active);
        $('#fleetPausedCount').text(paused);
      }

      function renderBikesList(bikes) {
        $tbody.empty();
        updateFleetStats(myBikes);

        if (bikes.length === 0) {
          $tbody.html(`
            <tr>
              <td colspan="7" class="text-center py-5">
                <div class="mb-3">
                  <div class="d-inline-flex align-items-center justify-content-center rounded-circle" style="width: 60px; height: 60px; background: #fffbeb; color: #d97706;">
                    <i class="bi bi-bicycle fs-2"></i>
                  </div>
                </div>
                <h5 class="fw-bold mb-1 text-dark">No Two-Wheelers Found</h5>
                <p class="text-muted small mb-3">Adjust your search filter or list a new two-wheeler to begin earning in Pune.</p>
                <a href="add-bike.html" class="btn btn-host-accent px-4 py-2">
                  <i class="bi bi-plus-lg me-1"></i> List New Bike
                </a>
              </td>
            </tr>
          `);
          return;
        }

        bikes.forEach(bike => {
          const isAvail = bike.isAvailable;
          const fuelBadge = bike.fuelType === 'Electric'
            ? '<span class="badge bg-success-subtle text-success border border-success-subtle fw-semibold px-2.5 py-1"><i class="bi bi-lightning-charge-fill me-1"></i>Electric</span>'
            : '<span class="badge bg-amber-subtle text-amber fw-semibold px-2.5 py-1"><i class="bi bi-fuel-pump-fill me-1"></i>Petrol</span>';

          $tbody.append(`
            <tr id="bike-row-${bike.id}">
              <td>
                <div class="d-flex align-items-center gap-3">
                  <div class="position-relative">
                    <img src="${imgPrefix + bike.image}" alt="${bike.name}" width="70" height="52" class="rounded-3 shadow-xs" style="object-fit: cover;">
                  </div>
                  <div>
                    <div class="fw-bold text-dark fs-6 mb-0">${bike.name}</div>
                    <div class="small text-muted d-flex align-items-center gap-1">
                      <i class="bi bi-geo-alt text-teal"></i>
                      <span>${bike.location || 'Pune Hub'}</span>
                      <span class="text-muted">&bull;</span>
                      <span class="font-monospace text-secondary">${bike.registrationNumber || 'MH12-PUNE'}</span>
                    </div>
                  </div>
                </div>
              </td>
              <td>
                <span class="badge bg-light text-secondary border fw-medium px-2.5 py-1 rounded-pill">${bike.category}</span>
              </td>
              <td>${fuelBadge}</td>
              <td>
                <div>
                  <span class="fw-bold text-dark fs-6">₹${bike.pricePerDay}</span>
                  <span class="text-muted small">/ day</span>
                </div>
              </td>
              <td>
                <div class="d-flex align-items-center gap-1">
                  <i class="bi bi-star-fill text-warning"></i>
                  <span class="fw-bold text-dark">${bike.rating}</span>
                  <span class="text-muted small">(${bike.reviewCount})</span>
                </div>
              </td>
              <td>
                <div class="d-flex align-items-center gap-2">
                  <label class="switch-custom mb-0">
                    <input type="checkbox" class="bike-avail-toggle" data-id="${bike.id}" ${isAvail ? 'checked' : ''}>
                    <span class="slider-custom"></span>
                  </label>
                  <span class="small fw-semibold ${isAvail ? 'text-success' : 'text-muted'}" id="avail-status-${bike.id}">
                    ${isAvail ? 'Live' : 'Paused'}
                  </span>
                </div>
              </td>
              <td>
                <div class="d-flex gap-2">
                  <a href="add-bike.html?editId=${bike.id}" class="btn-host-action-edit" title="Edit Vehicle Details">
                    <i class="bi bi-pencil"></i>
                  </a>
                  <button class="btn-host-action-delete btn-delete-bike" data-id="${bike.id}" title="Remove Listing">
                    <i class="bi bi-trash"></i>
                  </button>
                </div>
              </td>
            </tr>
          `);
        });
      }

      // Initial render
      renderBikesList(myBikes);

      // Filtering handler
      function applyFilters() {
        const query = ($('#fleetSearchInput').val() || '').toLowerCase().trim();
        const cat = $('#fleetCategoryFilter').val() || 'all';
        const status = $('#fleetStatusFilter').val() || 'all';

        const filtered = myBikes.filter(bike => {
          const matchQuery = !query ||
            bike.name.toLowerCase().includes(query) ||
            (bike.registrationNumber && bike.registrationNumber.toLowerCase().includes(query)) ||
            (bike.location && bike.location.toLowerCase().includes(query));

          const matchCat = cat === 'all' || bike.category.toLowerCase() === cat.toLowerCase();
          const matchStatus = status === 'all' ||
            (status === 'live' && bike.isAvailable) ||
            (status === 'paused' && !bike.isAvailable);

          return matchQuery && matchCat && matchStatus;
        });

        renderBikesList(filtered);
      }

      $(document).off('input', '#fleetSearchInput').on('input', '#fleetSearchInput', applyFilters);
      $(document).off('change', '#fleetCategoryFilter, #fleetStatusFilter').on('change', '#fleetCategoryFilter, #fleetStatusFilter', applyFilters);
      $(document).off('click', '#resetFleetFilterBtn').on('click', '#resetFleetFilterBtn', function () {
        $('#fleetSearchInput').val('');
        $('#fleetCategoryFilter').val('all');
        $('#fleetStatusFilter').val('all');
        renderBikesList(myBikes);
      });

      // Toggle availability switch
      $(document).off('change', '.bike-avail-toggle').on('change', '.bike-avail-toggle', function () {
        const id = $(this).data('id');
        const isNowAvailable = PedalPalStorage.toggleBikeAvailability(id);
        const targetBike = myBikes.find(b => b.id === id);
        if (targetBike) {
          targetBike.isAvailable = isNowAvailable;
        }

        const $statusLabel = $(`#avail-status-${id}`);
        if ($statusLabel.length) {
          $statusLabel
            .text(isNowAvailable ? 'Live' : 'Paused')
            .toggleClass('text-success', isNowAvailable)
            .toggleClass('text-muted', !isNowAvailable);
        }
        updateFleetStats(myBikes);
        PedalPalNotifications.showToast(`Vehicle status updated to: ${isNowAvailable ? 'Live on Catalog' : 'Paused'}`, 'info');
      });

      // Delete bike action
      $(document).off('click', '.btn-delete-bike').on('click', '.btn-delete-bike', function () {
        const id = $(this).data('id');
        if (confirm(`Are you sure you want to remove this bike listing from PedalPal?`)) {
          PedalPalStorage.deleteBike(id);
          const index = myBikes.findIndex(b => b.id === id);
          if (index !== -1) {
            myBikes.splice(index, 1);
          }
          PedalPalNotifications.showToast('Bike listing removed.', 'warning');
          $(`#bike-row-${id}`).fadeOut(250, function () {
            $(this).remove();
            applyFilters();
          });
        }
      });
    },

    initAddBike() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const urlParams = new URLSearchParams(window.location.search);
      const editId = urlParams.get('editId');
      const imgPrefix = getImgPrefix();

      // Multi-image state: up to 3 images
      const uploadedPhotos = [null, null, null];

      function updateSlotUI(slotNum, dataUrl) {
        uploadedPhotos[slotNum - 1] = dataUrl;
        const $slot = $(`#slotCard${slotNum}`);
        const $empty = $(`#slotEmpty${slotNum}`);
        const $filled = $(`#slotFilled${slotNum}`);
        const $preview = $(`#slotPreview${slotNum}`);

        if (dataUrl) {
          $preview.attr('src', dataUrl);
          $empty.addClass('d-none');
          $filled.removeClass('d-none');
          $slot.css('border-style', 'solid').css('border-color', '#cbd5e1');
        } else {
          $preview.attr('src', '');
          $empty.removeClass('d-none');
          $filled.addClass('d-none');
          $slot.css('border-style', 'dashed').css('border-color', '#e2d9cc');
          $(`#bikePhotoInput${slotNum}`).val('');
        }

        const count = uploadedPhotos.filter(Boolean).length;
        $('#uploadedPhotosCountBadge').text(`${count} of 3 Uploaded`);
      }

      function handleFileSelected(file, slotNum) {
        if (!file) return;
        if (!file.type.startsWith('image/')) {
          alert('Please select a valid image file (PNG, JPG, WebP).');
          return;
        }
        if (file.size > 5 * 1024 * 1024) {
          alert('Image size exceeds 5MB. Please choose a smaller photo.');
          return;
        }

        const reader = new FileReader();
        reader.onload = function (event) {
          updateSlotUI(slotNum, event.target.result);
        };
        reader.readAsDataURL(file);
      }

      // Slot click & change handlers
      $(document).off('click', '.btn-choose-slot').on('click', '.btn-choose-slot', function (e) {
        e.stopPropagation();
        const slot = $(this).data('slot');
        $(`#bikePhotoInput${slot}`).click();
      });

      $(document).off('click', '.bike-photo-upload-slot').on('click', '.bike-photo-upload-slot', function (e) {
        if ($(e.target).closest('.btn-slot-remove, .btn-slot-replace').length) return;
        const slot = $(this).data('slot');
        if (!uploadedPhotos[slot - 1]) {
          $(`#bikePhotoInput${slot}`).click();
        }
      });

      $(document).off('click', '.btn-slot-remove').on('click', '.btn-slot-remove', function (e) {
        e.stopPropagation();
        const slot = $(this).data('slot');
        updateSlotUI(slot, null);
      });

      // Bind file inputs
      [1, 2, 3].forEach(slotNum => {
        $(`#bikePhotoInput${slotNum}`).on('change', function (e) {
          const file = e.target.files[0];
          handleFileSelected(file, slotNum);
        });

        // Drag & drop support
        const $slotCard = $(`#slotCard${slotNum}`);
        $slotCard.on('dragover dragenter', function (e) {
          e.preventDefault();
          e.stopPropagation();
          $(this).addClass('drag-over');
        });
        $slotCard.on('dragleave dragend drop', function (e) {
          e.preventDefault();
          e.stopPropagation();
          $(this).removeClass('drag-over');
        });
        $slotCard.on('drop', function (e) {
          const dt = e.originalEvent.dataTransfer;
          if (dt && dt.files && dt.files.length) {
            handleFileSelected(dt.files[0], slotNum);
          }
        });
      });

      if (editId) {
        const bike = PedalPalStorage.getBikeById(editId);
        if (bike) {
          $('#addBikePageTitle').text('Edit Bike Listing');
          $('#addBikeSubmitBtnText').text('Save Changes');
          $('#bikeName').val(bike.name);
          $('#bikeBrand').val(bike.brand);
          $('#bikeModel').val(bike.model);
          $('#bikeRegNum').val(bike.registrationNumber);
          $('#bikeCategory').val(bike.category);
          $('#bikeFuel').val(bike.fuelType);
          $('#bikeTransmission').val(bike.transmission);
          $('#bikeYear').val(bike.manufacturingYear);
          $('#bikeMileage').val(bike.mileageOrRange);
          $('#bikeSeating').val(bike.seatingCapacity);
          $('#bikeLocation').val(bike.location);
          $('#bikePriceHour').val(bike.pricePerHour);
          $('#bikePriceDay').val(bike.pricePerDay);
          $('#bikePriceWeek').val(bike.pricePerWeek);
          $('#bikeDeposit').val(bike.securityDeposit);
          $('#bikeDesc').val(bike.description);

          // Populate existing photos
          const existingImages = Array.isArray(bike.images) && bike.images.length > 0
            ? bike.images
            : (bike.image ? [bike.image] : []);

          existingImages.forEach((img, idx) => {
            if (idx < 3) {
              const src = (img.startsWith('data:') || img.startsWith('http://') || img.startsWith('https://'))
                ? img
                : (imgPrefix + img);
              updateSlotUI(idx + 1, src);
            }
          });
        }
      }

      $('#addBikeForm').off('submit').on('submit', function (e) {
        e.preventDefault();

        const name = $('#bikeName').val().trim();
        const brand = $('#bikeBrand').val().trim();
        const model = $('#bikeModel').val().trim();
        const reg = $('#bikeRegNum').val().trim();
        const category = $('#bikeCategory').val();
        const fuel = $('#bikeFuel').val();
        const transmission = $('#bikeTransmission').val();
        const year = parseInt($('#bikeYear').val()) || 2023;
        const mileage = $('#bikeMileage').val().trim() || '45 km/l';
        const seating = parseInt($('#bikeSeating').val()) || 2;
        const location = $('#bikeLocation').val().trim() || `${user.area || 'Kothrud'}, Pune`;
        const pHour = parseFloat($('#bikePriceHour').val()) || 40;
        const pDay = parseFloat($('#bikePriceDay').val()) || 299;
        const pWeek = parseFloat($('#bikePriceWeek').val()) || (pDay * 6);
        const deposit = parseFloat($('#bikeDeposit').val()) || 500;
        const desc = $('#bikeDesc').val().trim() || 'Clean, serviced two-wheeler ready for ride in Pune.';

        if (!name || !brand || !reg) {
          alert('Please fill in the required fields (Name, Brand, Registration Number).');
          return;
        }

        // Choose appropriate fallback vector image if no custom photos uploaded
        let chosenFallbackImage = 'images/bikes/honda-activa-6g.svg';
        if (category === 'Motorcycles') chosenFallbackImage = 'images/bikes/re-classic-350.svg';
        else if (category === 'Electric Scooters') chosenFallbackImage = 'images/bikes/ather-450x.svg';
        else if (category === 'Electric Bikes') chosenFallbackImage = 'images/bikes/revolt-rv400.svg';

        const validPhotos = uploadedPhotos.filter(Boolean);
        const finalImages = validPhotos.length > 0 ? validPhotos : [chosenFallbackImage];
        const primaryImage = finalImages[0];

        const bikeData = {
          id: editId || 'bk-' + Date.now().toString().slice(-4),
          ownerId: user.id,
          name,
          brand,
          model,
          registrationNumber: reg,
          category,
          fuelType: fuel,
          transmission,
          manufacturingYear: year,
          mileageOrRange: mileage,
          seatingCapacity: seating,
          location,
          pincode: "411038",
          description: desc,
          features: ["Sanitized Helmet Included", "Regularly Serviced", "Full Fuel / Charge Given"],
          image: primaryImage,
          images: finalImages,
          pricePerHour: pHour,
          pricePerDay: pDay,
          pricePerWeek: pWeek,
          securityDeposit: deposit,
          isAvailable: true,
          isApproved: true
        };

        PedalPalStorage.saveBike(bikeData);
        PedalPalNotifications.showToast(editId ? 'Bike listing updated!' : 'New bike listed successfully with photos!', 'success');
        setTimeout(() => {
          window.location.href = 'owner-bikes.html';
        }, 1200);
      });
    },

    initBookings() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const ownerId = user.id;
      const imgPrefix = getImgPrefix();
      let activeTab = 'all';

      function formatDateTime(str) {
        if (!str) return 'TBD';
        const d = new Date(str);
        if (isNaN(d.getTime())) return str.replace('T', ' ');
        return d.toLocaleDateString('en-IN', {
          day: 'numeric',
          month: 'short',
          hour: '2-digit',
          minute: '2-digit',
          hour12: true
        });
      }

      function updateMetricCounters(allBookings) {
        const pending = allBookings.filter(b => b.bookingStatus === 'Requested').length;
        const confirmed = allBookings.filter(b => ['Accepted', 'Confirmed', 'Ongoing'].includes(b.bookingStatus)).length;
        const completed = allBookings.filter(b => b.bookingStatus === 'Completed').length;
        const rejected = allBookings.filter(b => b.bookingStatus === 'Rejected').length;
        const total = allBookings.length;

        $('#reqPendingBadge').text(`${pending} ${pending === 1 ? 'Action Required' : 'Actions Required'}`);
        $('#reqPendingCount').text(pending);
        $('#reqConfirmedCount').text(confirmed);
        $('#reqCompletedCount').text(completed);
        $('#reqTotalCount').text(total);

        // Update tab count badges
        $('#tabCountAll').text(total);
        $('#tabCountRequested').text(pending);
        $('#tabCountAccepted').text(allBookings.filter(b => ['Accepted', 'Confirmed'].includes(b.bookingStatus)).length);
        $('#tabCountOngoing').text(allBookings.filter(b => b.bookingStatus === 'Ongoing').length);
        $('#tabCountCompleted').text(completed);
        $('#tabCountRejected').text(rejected);
      }

      function renderList() {
        const allBookings = PedalPalStorage.getBookings({ ownerId });
        updateMetricCounters(allBookings);

        const query = ($('#bookingSearchInput').val() || '').toLowerCase().trim();

        const filtered = allBookings.filter(b => {
          let matchStatus = true;
          if (activeTab === 'Requested') matchStatus = b.bookingStatus === 'Requested';
          else if (activeTab === 'Accepted') matchStatus = ['Accepted', 'Confirmed'].includes(b.bookingStatus);
          else if (activeTab === 'Ongoing') matchStatus = b.bookingStatus === 'Ongoing';
          else if (activeTab === 'Completed') matchStatus = b.bookingStatus === 'Completed';
          else if (activeTab === 'Rejected') matchStatus = b.bookingStatus === 'Rejected';

          const matchQuery = !query ||
            (b.bookingReference && b.bookingReference.toLowerCase().includes(query)) ||
            (b.id && b.id.toLowerCase().includes(query)) ||
            (b.bikeName && b.bikeName.toLowerCase().includes(query)) ||
            (b.customerName && b.customerName.toLowerCase().includes(query)) ||
            (b.customerPhone && b.customerPhone.toLowerCase().includes(query));

          return matchStatus && matchQuery;
        });

        const $container = $('#ownerBookingsTableBody');
        $container.empty();

        if (filtered.length === 0) {
          $container.html(`
            <tr>
              <td colspan="7" class="text-center py-5">
                <div class="mb-3">
                  <div class="d-inline-flex align-items-center justify-content-center rounded-circle" style="width: 54px; height: 54px; background: #fffbeb; color: #d97706;">
                    <i class="bi bi-inbox fs-3"></i>
                  </div>
                </div>
                <h6 class="fw-bold mb-1 text-dark">No Rental Records Found</h6>
                <p class="text-muted small mb-0">There are no rental bookings matching the selected status filter or search criteria.</p>
              </td>
            </tr>
          `);
          return;
        }

        filtered.forEach(b => {
          // Resolve bike image
          const bikeObj = PedalPalStorage.getBikeById(b.bikeId);
          const rawImg = (bikeObj && bikeObj.image) || b.bikeImage || 'images/bikes/honda-activa-6g.svg';
          const bikeImg = (rawImg.startsWith('data:') || rawImg.startsWith('http')) ? rawImg : (imgPrefix + rawImg);

          let statusBadgeHtml = '';
          if (b.bookingStatus === 'Requested') {
            statusBadgeHtml = '<span class="badge badge-alert-decision px-2.5 py-1.5 rounded-pill"><i class="bi bi-bell-fill me-1"></i>Requested</span>';
          } else if (b.bookingStatus === 'Accepted' || b.bookingStatus === 'Confirmed') {
            statusBadgeHtml = '<span class="badge bg-teal-subtle text-teal border px-2.5 py-1.5 rounded-pill"><i class="bi bi-check2-circle me-1"></i>Accepted</span>';
          } else if (b.bookingStatus === 'Ongoing') {
            statusBadgeHtml = '<span class="badge bg-success-subtle text-success border px-2.5 py-1.5 rounded-pill"><span class="pulse-dot-sm me-1"></span>Ongoing Trip</span>';
          } else if (b.bookingStatus === 'Completed') {
            statusBadgeHtml = '<span class="badge bg-light text-secondary border px-2.5 py-1.5 rounded-pill"><i class="bi bi-flag-fill me-1"></i>Completed</span>';
          } else if (b.bookingStatus === 'Rejected') {
            statusBadgeHtml = '<span class="badge bg-danger-subtle text-danger border px-2.5 py-1.5 rounded-pill"><i class="bi bi-x-circle me-1"></i>Declined</span>';
          } else {
            statusBadgeHtml = `<span class="badge bg-light text-secondary border px-2.5 py-1.5 rounded-pill">${b.bookingStatus}</span>`;
          }

          let actionBtns = '';
          if (b.bookingStatus === 'Requested') {
            actionBtns = `
              <div class="d-flex gap-2">
                <button class="btn-host-accept btn-owner-accept" data-id="${b.id}" title="Confirm Rental">
                  <i class="bi bi-check-lg"></i> Accept
                </button>
                <button class="btn-host-reject btn-owner-reject" data-id="${b.id}" title="Decline Request">
                  <i class="bi bi-x-lg"></i> Reject
                </button>
              </div>
            `;
          } else if (b.bookingStatus === 'Accepted' || b.bookingStatus === 'Confirmed') {
            actionBtns = `
              <button class="btn btn-sm btn-outline-success btn-owner-handover fw-semibold px-2.5 py-1.5 rounded-3 d-inline-flex align-items-center gap-1 shadow-xs" data-id="${b.id}">
                <i class="bi bi-key-fill text-success"></i> Handover Bike
              </button>
            `;
          } else if (b.bookingStatus === 'Ongoing') {
            actionBtns = `
              <button class="btn btn-sm btn-outline-primary btn-owner-complete fw-semibold px-2.5 py-1.5 rounded-3 d-inline-flex align-items-center gap-1 shadow-xs" data-id="${b.id}">
                <i class="bi bi-check2-all text-primary"></i> Complete Return
              </button>
            `;
          } else if (b.bookingStatus === 'Completed') {
            actionBtns = `
              <span class="text-success small fw-semibold d-inline-flex align-items-center gap-1">
                <i class="bi bi-check-circle-fill"></i> Trip Settled
              </span>
            `;
          } else if (b.bookingStatus === 'Rejected') {
            actionBtns = `
              <span class="text-muted small">Refunded to Rider</span>
            `;
          }

          $container.append(`
            <tr id="booking-row-${b.id}">
              <td>
                <div class="fw-bold text-dark font-monospace fs-6">${b.bookingReference || b.id}</div>
                <div class="small text-muted" style="font-size: 0.72rem;">
                  <i class="bi bi-clock me-1"></i>${formatDateTime(b.createdAt)}
                </div>
              </td>
              <td>
                <div class="d-flex align-items-center gap-2.5">
                  <img src="${bikeImg}" alt="${b.bikeName}" width="52" height="38" class="rounded-3 shadow-xs" style="object-fit: cover;">
                  <div>
                    <div class="fw-bold text-dark mb-0">${b.bikeName}</div>
                    <div class="small text-muted d-flex align-items-center gap-1">
                      <i class="bi bi-geo-alt text-teal"></i>
                      <span>${bikeObj ? bikeObj.location : 'Pune Hub'}</span>
                    </div>
                  </div>
                </div>
              </td>
              <td>
                <div class="fw-bold text-dark d-flex align-items-center gap-1">
                  <span>${b.customerName}</span>
                  <span class="badge bg-success-subtle text-success py-0 px-1" style="font-size: 0.65rem;" title="KYC Document Verified">
                    <i class="bi bi-patch-check-fill"></i>
                  </span>
                </div>
                <div class="small text-muted d-flex align-items-center gap-1 mt-0.5">
                  <i class="bi bi-telephone text-secondary"></i>
                  <a href="tel:${b.customerPhone}" class="text-decoration-none text-muted">${b.customerPhone}</a>
                </div>
              </td>
              <td>
                <div class="fw-semibold text-dark small">
                  <i class="bi bi-calendar-event text-amber me-1"></i>${formatDateTime(b.pickupDate)}
                </div>
                <div class="text-muted small d-flex align-items-center gap-1">
                  <span>&rarr; ${formatDateTime(b.returnDate)}</span>
                </div>
              </td>
              <td>
                <div class="fw-bold text-dark fs-6">&#8377;${b.totalAmount}</div>
                <span class="badge bg-light text-secondary border" style="font-size: 0.68rem;">Deposit Included</span>
              </td>
              <td>${statusBadgeHtml}</td>
              <td>${actionBtns}</td>
            </tr>
          `);
        });
      }

      // Filter tabs event
      $(document).off('click', '.host-booking-tab').on('click', '.host-booking-tab', function () {
        $('.host-booking-tab').removeClass('active');
        $(this).addClass('active');
        activeTab = $(this).data('status');
        renderList();
      });

      // Search input event
      $(document).off('input', '#bookingSearchInput').on('input', '#bookingSearchInput', function () {
        renderList();
      });

      // Initial render
      renderList();

      // Accept booking
      $(document).off('click', '.btn-owner-accept').on('click', '.btn-owner-accept', function () {
        const id = $(this).data('id');
        PedalPalStorage.updateBookingStatus(id, 'Accepted');
        PedalPalNotifications.showToast(`Booking ${id} accepted! Customer notified.`, 'success');
        renderList();
      });

      // Reject booking
      $(document).off('click', '.btn-owner-reject').on('click', '.btn-owner-reject', function () {
        const id = $(this).data('id');
        if (confirm(`Reject booking request ${id}? Pre-authorized deposit will be returned immediately to customer.`)) {
          PedalPalStorage.updateBookingStatus(id, 'Rejected');
          PedalPalNotifications.showToast(`Booking ${id} declined.`, 'info');
          renderList();
        }
      });

      // Handover bike
      $(document).off('click', '.btn-owner-handover').on('click', '.btn-owner-handover', function () {
        const id = $(this).data('id');
        if (confirm(`Confirm physical keys handover to customer for ${id}? Trip will become Ongoing.`)) {
          PedalPalStorage.updateBookingStatus(id, 'Ongoing');
          PedalPalNotifications.showToast(`Vehicle handed over. Trip is now Ongoing!`, 'success');
          renderList();
        }
      });

      // Complete return
      $(document).off('click', '.btn-owner-complete').on('click', '.btn-owner-complete', function () {
        const id = $(this).data('id');
        if (confirm(`Confirm return and vehicle inspection for ${id}? Trip will be marked Completed.`)) {
          PedalPalStorage.updateBookingStatus(id, 'Completed');
          PedalPalNotifications.showToast(`Trip ${id} completed. Payout added to ledger!`, 'success');
          renderList();
        }
      });
    },

    initEarnings() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const ownerId = user.id;
      const myBookings = PedalPalStorage.getBookings({ ownerId });
      const completed = myBookings.filter(b => b.bookingStatus === 'Completed');

      let earnedThisMonth = 42500;
      let pendingPayout = 3450;
      const totalRides = completed.length + 14;

      function updateEarningsDisplay() {
        $('#earnMonthVal').text(`₹${earnedThisMonth.toLocaleString('en-IN')}`);
        $('#earnPayoutVal').text(`₹${pendingPayout.toLocaleString('en-IN')}`);
        $('#earnTotalRides').text(totalRides);
        $('#modalPayoutAmount').text(`₹${pendingPayout.toLocaleString('en-IN')}`);
      }

      updateEarningsDisplay();

      // Payout modal trigger
      $(document).off('click', '#btnRequestPayout').on('click', '#btnRequestPayout', function () {
        if (pendingPayout <= 0) {
          PedalPalNotifications.showToast('No pending balance available for withdrawal.', 'info');
          return;
        }
        const modal = new bootstrap.Modal(document.getElementById('instantPayoutModal'));
        modal.show();
      });

      // Confirm payout submission
      $(document).off('click', '#btnConfirmPayout').on('click', '#btnConfirmPayout', function () {
        const $btn = $(this);
        $btn.prop('disabled', true).html('<span class="spinner-border spinner-border-sm me-1"></span> Processing IMPS...');

        setTimeout(() => {
          const withdrawn = pendingPayout;
          const netTransfer = Math.round(withdrawn * 0.99); // after 1% TDS
          pendingPayout = 0;
          updateEarningsDisplay();

          const now = new Date();
          const dateStr = now.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) +
            ', ' + now.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: true });
          const newId = 'PO-2026-092';
          const randomUtr = 'UTR' + Math.floor(1000000000 + Math.random() * 9000000000);

          $('#settlementHistoryTbody').prepend(`
            <tr class="table-success table-opacity-10">
              <td>
                <span class="fw-bold text-dark font-monospace">${newId}</span>
                <span class="badge bg-amber-subtle text-amber ms-1" style="font-size: 0.65rem;">INSTANT</span>
              </td>
              <td>${dateStr}</td>
              <td>
                <div class="d-flex align-items-center gap-1.5">
                  <i class="bi bi-lightning-charge-fill text-warning"></i>
                  <span>IMPS Fast Transfer to HDFC</span>
                </div>
              </td>
              <td class="fw-bold text-success fs-6">₹${netTransfer.toLocaleString('en-IN')}</td>
              <td><span class="badge bg-success-subtle text-success border"><i class="bi bi-check-circle-fill me-1"></i>Success</span></td>
              <td class="font-monospace text-secondary small">${randomUtr}</td>
              <td>
                <button type="button" class="btn btn-sm btn-outline-secondary btn-download-receipt rounded-3 py-1 px-2" title="Download Receipt">
                  <i class="bi bi-download"></i>
                </button>
              </td>
            </tr>
          `);

          const modalEl = document.getElementById('instantPayoutModal');
          const modalInstance = bootstrap.Modal.getInstance(modalEl);
          if (modalInstance) modalInstance.hide();

          $btn.prop('disabled', false).html('<i class="bi bi-check-lg me-1"></i> Confirm &amp; Transfer');
          PedalPalNotifications.showToast(`₹${netTransfer.toLocaleString('en-IN')} transferred via IMPS to HDFC Bank!`, 'success');
        }, 800);
      });

      // Filter settlement table
      $(document).off('input', '#payoutSearchInput').on('input', '#payoutSearchInput', function () {
        const q = $(this).val().toLowerCase().trim();
        $('#settlementHistoryTbody tr').each(function () {
          const text = $(this).text().toLowerCase();
          $(this).toggle(!q || text.includes(q));
        });
      });

      // Download receipt
      $(document).off('click', '.btn-download-receipt').on('click', '.btn-download-receipt', function () {
        PedalPalNotifications.showToast('Downloading settlement invoice & TDS summary (PDF)...', 'info');
      });
    },

    initProfile() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const imgPrefix = getImgPrefix();

      function resolveAvatar(avatarPath) {
        if (!avatarPath || avatarPath.includes('default-user') || avatarPath.includes('user-suresh') || avatarPath.includes('user-rahul')) {
          return imgPrefix + 'images/avatars/default-user.svg';
        }
        if (avatarPath.startsWith('data:') || avatarPath.startsWith('http://') || avatarPath.startsWith('https://')) {
          return avatarPath;
        }
        return imgPrefix + avatarPath;
      }

      function populateFields() {
        const u = PedalPalStorage.getCurrentUser() || user;
        const avSrc = resolveAvatar(u.avatar);
        $('#hostAvatarImg').attr('src', avSrc);
        $('#navTopAvatar').attr('src', avSrc);

        $('#profHostNameDisplay').text(u.name || 'Suresh Deshmukh');
        $('#profHostTradeDisplay').text(u.businessName || 'Suresh Two-Wheeler Rentals Pune');
        $('#profHostAreaDisplay').text(`${u.area || 'Kothrud'}, Pune, Maharashtra`);
        $('#navUserName').text(u.name ? (u.name.split(' ')[0] + (u.name.split(' ')[1] ? ' ' + u.name.split(' ')[1][0] + '.' : '')) : 'Suresh D.');

        $('#hostLegalName').val(u.name || 'Suresh Deshmukh');
        $('#hostBusinessName').val(u.businessName || 'Suresh Two-Wheeler Rentals');
        $('#hostPhone').val(u.phone || '9822012345');
        $('#hostSecondaryPhone').val(u.secondaryPhone || '+91 9876543210');
        $('#hostEmail').val(u.email || 'suresh.bikes@gmail.com');
        $('#hostArea').val(u.area || 'Kothrud');
        $('#hostWorkshopAddress').val(u.workshopAddress || 'Shop 4, Gandhi Bhavan Chowk, Near City Pride, Kothrud, Pune - 411038');
        $('#hostLandmark').val(u.landmark || 'Opposite City Pride Multiplex, 200m from Kothrud Bus Depot');
        $('#hostPanNumber').val(u.panNumber || 'ABCDE1234F');
        $('#hostGstin').val(u.gstin || '');
        $('#hostOperatingHours').val(u.operatingHours || '08:00 AM – 09:30 PM');
        $('#hostAdvanceNotice').val(u.advanceNotice || '1 hour');
        $('#hostInstantBooking').prop('checked', u.instantBooking !== false);
        $('#hostDeliveryAvailable').prop('checked', u.deliveryAvailable === true);
      }

      populateFields();

      // Trigger photo input
      $(document).off('click', '#btnTriggerHostPhoto').on('click', '#btnTriggerHostPhoto', function () {
        $('#hostAvatarInput').click();
      });

      // Photo upload change
      $(document).off('change', '#hostAvatarInput').on('change', '#hostAvatarInput', function (e) {
        const file = e.target.files[0];
        if (!file) return;

        if (!file.type.match(/image\/(png|jpeg|jpg|webp)/)) {
          alert('Please select a valid image file (JPG, PNG or WebP).');
          $(this).val('');
          return;
        }

        if (file.size > 5 * 1024 * 1024) {
          alert('File is too large. Please select an image under 5MB.');
          $(this).val('');
          return;
        }

        const reader = new FileReader();
        reader.onload = function (evt) {
          const base64 = evt.target.result;
          $('#hostAvatarImg').attr('src', base64);
          $('#navTopAvatar').attr('src', base64);

          const cur = PedalPalStorage.getCurrentUser();
          if (cur) {
            cur.avatar = base64;
            PedalPalStorage.setCurrentUser(cur);
            if (PedalPalStorage.saveUser) PedalPalStorage.saveUser(cur);
          }
          PedalPalNotifications.showToast('Host profile photo updated successfully!', 'success');
        };
        reader.readAsDataURL(file);
      });

      // Remove photo
      $(document).off('click', '#btnRemoveHostPhoto').on('click', '#btnRemoveHostPhoto', function () {
        const defaultAvatar = '../images/avatars/default-user.svg';
        $('#hostAvatarImg').attr('src', defaultAvatar);
        $('#navTopAvatar').attr('src', defaultAvatar);
        $('#hostAvatarInput').val('');

        const cur = PedalPalStorage.getCurrentUser();
        if (cur) {
          cur.avatar = 'images/avatars/default-user.svg';
          PedalPalStorage.setCurrentUser(cur);
          if (PedalPalStorage.saveUser) PedalPalStorage.saveUser(cur);
        }
        PedalPalNotifications.showToast('Host photo reset.', 'info');
      });

      // Save form
      $(document).off('submit', '#ownerProfileForm').on('submit', function (e) {
        e.preventDefault();

        const cur = PedalPalStorage.getCurrentUser() || user;
        cur.name = $('#hostLegalName').val().trim();
        cur.businessName = $('#hostBusinessName').val().trim();
        cur.phone = $('#hostPhone').val().trim();
        cur.secondaryPhone = $('#hostSecondaryPhone').val().trim();
        cur.area = $('#hostArea').val();
        cur.workshopAddress = $('#hostWorkshopAddress').val().trim();
        cur.landmark = $('#hostLandmark').val().trim();
        cur.panNumber = $('#hostPanNumber').val().trim().toUpperCase();
        cur.gstin = $('#hostGstin').val().trim().toUpperCase();
        cur.operatingHours = $('#hostOperatingHours').val().trim();
        cur.advanceNotice = $('#hostAdvanceNotice').val();
        cur.instantBooking = $('#hostInstantBooking').is(':checked');
        cur.deliveryAvailable = $('#hostDeliveryAvailable').is(':checked');

        PedalPalStorage.setCurrentUser(cur);
        if (PedalPalStorage.saveUser) PedalPalStorage.saveUser(cur);

        populateFields();
        PedalPalNotifications.showToast('Host Profile & KYC settings saved successfully!', 'success');
      });

      // Reset button
      $(document).off('click', '#btnResetHostProfile').on('click', '#btnResetHostProfile', function () {
        setTimeout(populateFields, 50);
        PedalPalNotifications.showToast('Changes reverted.', 'info');
      });
    }
  };
})();

window.PedalPalOwner = Owner;
