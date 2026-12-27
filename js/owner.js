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

  function getStoredAvatar(user) {
    try {
      if (user && user.id) {
        const saved = localStorage.getItem(`pedalpal_avatar_${user.id}`);
        if (saved) return saved;
      }
    } catch (e) {}
    return (user && user.avatar) || 'images/avatars/default-user.svg';
  }

  function syncOwnerNavbar(user) {
    if (!user) return;
    const parts = (user.name || 'Host').trim().split(/\s+/);
    const shortName = parts[0] + (parts[1] ? ' ' + parts[1][0] + '.' : '');
    $('#navUserName').text(shortName);
    const imgPrefix = getImgPrefix();
    let av = getStoredAvatar(user);
    if (!av.startsWith('data:image/') && !av.startsWith('http') && !av.startsWith('blob:')) {
      av = imgPrefix + av;
    }
    if (av.includes('user-suresh') || av.includes('user-rahul')) {
      av = imgPrefix + 'images/avatars/default-user.svg';
    }
    $('#navTopAvatar').attr('src', av).attr('alt', user.name || 'Host');
  }

  return {
    async initDashboard() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;
      syncOwnerNavbar(user);

      const ownerId = user.id;
      let myBikes = [];
      if (typeof PedalPalApi !== 'undefined' && PedalPalApi.getToken() && PedalPalApi.vehicleRequest) {
        const res = await PedalPalApi.vehicleRequest('/owner/vehicles?size=50');
        if (res.ok && res.data && Array.isArray(res.data.content)) {
          myBikes = res.data.content.map(v => ({
            id: v.id,
            isAvailable: v.listingStatus === 'ACTIVE'
          }));
        }
      } else {
        myBikes = PedalPalStorage.getBikes({ ownerId });
      }

      const myBookings = [];

      const totalBikes = myBikes.length;
      const activeBikes = myBikes.filter(b => b.isAvailable).length;
      const pendingRequests = myBookings.filter(b => b.bookingStatus === 'Requested').length;
      const acceptedBookings = myBookings.filter(b => ['Accepted', 'Confirmed', 'Ongoing'].includes(b.bookingStatus)).length;
      const completedBookings = myBookings.filter(b => b.bookingStatus === 'Completed');
      const totalEarnings = completedBookings.reduce((sum, b) => sum + (b.rentAmount || 0), 0);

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
          <div class="owner-empty-state-card p-4 rounded-4 text-center">
            <img src="${imgPrefix}images/empty-bookings.svg" alt="No pending requests" width="104" height="80" class="mb-2">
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

      // Event handlers for quick accept/reject (pending Spring Boot Booking Service)
      $(document).on('click', '.btn-owner-accept, .btn-owner-reject', function () {
        PedalPalNotifications.showToast('Rental request actions will connect to Spring Boot Booking Service once ready.', 'info');
      });
    },

    async initBikes() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const ownerId = user.id;
      const $tbody = $('#ownerBikesTbody');
      const imgPrefix = getImgPrefix();
      let myBikes = [];
      let usingBackend = false;

      function mapBackendVehicle(v) {
        const daily = v.pricing && v.pricing.dailyPrice != null ? v.pricing.dailyPrice : 0;
        return {
          id: v.id,
          name: v.name || `${v.brand || ''} ${v.model || ''}`.trim(),
          brand: v.brand,
          model: v.model,
          registrationNumber: v.registrationNumber,
          category: v.category,
          fuelType: v.fuelType,
          location: [v.area, v.city].filter(Boolean).join(', ') || 'Pune',
          pricePerDay: daily,
          listingStatus: v.listingStatus || 'DRAFT',
          verificationStatus: v.verificationStatus || 'NOT_SUBMITTED',
          isAvailable: v.listingStatus === 'ACTIVE',
          image: v.primaryPhotoUrl || 'images/bikes/honda-activa-6g.svg',
          rating: '5.0',
          reviewCount: 0,
          _raw: v
        };
      }

      async function fetchAuthorizedPhotoUrl(vehicleId, photoId) {
        try {
          const token = PedalPalApi.getToken();
          const resp = await fetch(`${PedalPalApi.VEHICLE_BASE_URL}/owner/vehicles/${vehicleId}/photos/${photoId}/file`, {
            headers: token ? { 'Authorization': `Bearer ${token}` } : {}
          });
          if (!resp.ok) return null;
          const blob = await resp.blob();
          return URL.createObjectURL(blob);
        } catch (e) {
          return null;
        }
      }

      async function loadFleetFromBackend() {
        const hasToken = typeof PedalPalApi !== 'undefined' && !!PedalPalApi.getToken();
        if (hasToken && PedalPalApi.vehicleRequest) {
          const res = await PedalPalApi.vehicleRequest('/owner/vehicles?size=50');
          if (res.ok && res.data && Array.isArray(res.data.content)) {
            usingBackend = true;
            const detailed = await Promise.all(
              res.data.content.map(async (summary) => {
                const detailRes = await PedalPalApi.vehicleRequest(`/owner/vehicles/${summary.id}`);
                const full = (detailRes.ok && detailRes.data) ? detailRes.data : summary;
                const mapped = mapBackendVehicle(full);
                const photos = Array.isArray(full.photos) ? full.photos : [];
                const primary = photos.find(p => p.primaryPhoto) || photos[0];
                if (primary && primary.id) {
                  const blobUrl = await fetchAuthorizedPhotoUrl(full.id, primary.id);
                  if (blobUrl) mapped.image = blobUrl;
                }
                return mapped;
              })
            );
            myBikes = detailed;
            return;
          }
          if (res.status === 0) {
            PedalPalNotifications.showToast(res.message, 'warning');
          }
        }
        usingBackend = false;
        myBikes = PedalPalStorage.getBikes({ ownerId });
      }

      await loadFleetFromBackend();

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
          const isEv = String(bike.fuelType || '').toUpperCase() === 'ELECTRIC';
          const fuelBadge = isEv
            ? '<span class="badge bg-success-subtle text-success border border-success-subtle fw-semibold px-2.5 py-1"><i class="bi bi-lightning-charge-fill me-1"></i>Electric</span>'
            : `<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle fw-semibold px-2.5 py-1"><i class="bi bi-fuel-pump-fill me-1"></i>${bike.fuelType || 'Petrol'}</span>`;

          const imgSrc = (bike.image && (bike.image.startsWith('http') || bike.image.startsWith('data:') || bike.image.startsWith('blob:')))
            ? bike.image
            : (bike.image && bike.image.startsWith('/api/')
              ? `http://localhost:8082${bike.image}`
              : imgPrefix + (bike.image || 'images/bikes/honda-activa-6g.svg'));

          const statusHtml = usingBackend
            ? `<div class="d-flex flex-column align-items-center gap-1">
                 <span class="badge ${isAvail ? 'bg-success-subtle text-success' : 'bg-secondary-subtle text-secondary'} border" style="width: fit-content;">${bike.listingStatus}</span>
                 <span class="small text-muted" style="font-size: 11.52px;">KYC: ${bike.verificationStatus}</span>
               </div>`
            : `<div class="d-flex align-items-center justify-content-center gap-2">
                 <label class="switch-custom mb-0">
                   <input type="checkbox" class="bike-avail-toggle" data-id="${bike.id}" ${isAvail ? 'checked' : ''}>
                   <span class="slider-custom"></span>
                 </label>
                 <span class="small fw-semibold ${isAvail ? 'text-success' : 'text-muted'}" id="avail-status-${bike.id}">
                   ${isAvail ? 'Live' : 'Paused'}
                 </span>
               </div>`;

          const backendActions = usingBackend
            ? `${(bike.verificationStatus === 'NOT_SUBMITTED' || bike.verificationStatus === 'CORRECTION_REQUESTED' || bike.verificationStatus === 'REJECTED')
                ? `<button class="btn btn-sm btn-outline-primary btn-owner-lifecycle" data-id="${bike.id}" data-action="submit" title="Submit for Admin Verification"><i class="bi bi-send"></i></button>`
                : ''}
               ${(bike.verificationStatus === 'APPROVED' && bike.listingStatus !== 'ACTIVE')
                ? `<button class="btn btn-sm btn-outline-success btn-owner-lifecycle" data-id="${bike.id}" data-action="activate" title="Activate Listing"><i class="bi bi-play-fill"></i></button>`
                : ''}
               ${(bike.listingStatus === 'ACTIVE')
                ? `<button class="btn btn-sm btn-outline-warning btn-owner-lifecycle" data-id="${bike.id}" data-action="deactivate" title="Pause / Deactivate"><i class="bi bi-pause-fill"></i></button>`
                : ''}
               <button class="btn btn-sm btn-outline-dark btn-open-ops-modal" data-id="${bike.id}" data-name="${bike.name}" title="Photos, Docs, Availability, Maintenance &amp; Damage"><i class="bi bi-sliders"></i></button>
               ${(bike.listingStatus !== 'ARCHIVED')
                ? `<button class="btn btn-sm btn-outline-danger btn-owner-lifecycle" data-id="${bike.id}" data-action="archive" title="Archive Listing"><i class="bi bi-archive"></i></button>`
                : ''}`
            : `<button class="btn-host-action-delete btn-delete-bike" data-id="${bike.id}" title="Remove Listing"><i class="bi bi-trash"></i></button>`;

          $tbody.append(`
            <tr id="bike-row-${bike.id}">
              <td>
                <div class="d-flex align-items-center gap-3">
                  <div class="position-relative">
                    <img src="${imgSrc}" alt="${bike.name}" width="70" height="52" class="rounded-3 shadow-xs" style="object-fit: cover;">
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
              <td class="text-center">
                <span class="badge bg-light text-secondary border fw-medium px-2.5 py-1 rounded-pill">${bike.category}</span>
              </td>
              <td class="text-center">${fuelBadge}</td>
              <td class="text-center">
                <div>
                  <span class="fw-bold text-dark fs-6">₹${bike.pricePerDay}</span>
                  <span class="text-muted small">/ day</span>
                </div>
              </td>
              <td class="text-center">
                <div class="d-flex align-items-center justify-content-center gap-1">
                  <i class="bi bi-star-fill text-warning"></i>
                  <span class="fw-bold text-dark">${bike.rating}</span>
                  <span class="text-muted small">(${bike.reviewCount})</span>
                </div>
              </td>
              <td class="text-center">${statusHtml}</td>
              <td class="text-center">
                <div class="d-flex justify-content-center gap-2 flex-wrap">
                  <a href="add-bike.html?editId=${bike.id}" class="btn-host-action-edit" title="Edit Vehicle Details">
                    <i class="bi bi-pencil"></i>
                  </a>
                  ${backendActions}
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

          const matchCat = cat === 'all' || String(bike.category || '').toLowerCase().includes(cat.toLowerCase());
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

      // Lifecycle buttons (submit / activate / deactivate / archive)
      $(document).off('click', '.btn-owner-lifecycle').on('click', '.btn-owner-lifecycle', async function () {
        const id = $(this).data('id');
        const action = $(this).data('action');
        if (action === 'archive' && !confirm('Archive this vehicle listing permanently?')) return;

        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${id}/${action}`, { method: 'POST' });
        if (!res.ok) {
          PedalPalNotifications.showToast(res.message, 'error');
          return;
        }
        PedalPalNotifications.showToast(`Vehicle #${id}: ${action} succeeded!`, 'success');
        await loadFleetFromBackend();
        renderBikesList(myBikes);
      });

      // Operations Modal state & loaders
      let activeOpsVehicleId = null;

      async function refreshOpsModal(vehicleId) {
        const [photosRes, docsRes, blocksRes, maintRes, dmgRes] = await Promise.all([
          PedalPalApi.vehicleRequest(`/owner/vehicles/${vehicleId}/photos`),
          PedalPalApi.vehicleRequest(`/owner/vehicles/${vehicleId}/documents`),
          PedalPalApi.vehicleRequest(`/owner/vehicles/${vehicleId}/availability-blocks`),
          PedalPalApi.vehicleRequest(`/owner/vehicles/${vehicleId}/maintenance`),
          PedalPalApi.vehicleRequest(`/owner/vehicles/${vehicleId}/damage-records`)
        ]);

        // Photos
        const $photos = $('#opsPhotosList').empty();
        const photos = photosRes.ok && Array.isArray(photosRes.data) ? photosRes.data : [];
        if (photos.length === 0) {
          $photos.html(`
            <div class="col-12">
              <div class="owner-empty-state-card p-4 rounded-4 text-center">
                <img src="../images/empty-bookings.svg" alt="No photos" width="96" height="72" class="mb-2">
                <h6 class="fw-bold text-dark mb-1">No Vehicle Photos Yet</h6>
                <small class="text-muted">Upload at least 1 clear exterior photo so renters can inspect your two-wheeler.</small>
              </div>
            </div>
          `);
        } else {
          const baseVehicleApi = (typeof PedalPalApi !== 'undefined' && PedalPalApi.VEHICLE_API_BASE)
            ? PedalPalApi.VEHICLE_API_BASE
            : 'http://localhost:8082/api';
          photos.forEach(p => {
            const imgSrc = p.url && p.url.startsWith('http')
              ? p.url
              : `${baseVehicleApi}/vehicles/${vehicleId}/photos/${p.id}/file`;
            $photos.append(`
              <div class="col-md-4">
                <div class="rounded-4 border bg-white overflow-hidden h-100 d-flex flex-column" style="border-color: var(--host-warm-border) !important;">
                  <div class="position-relative bg-light" style="height: 150px;">
                    <img src="${imgSrc}" alt="Vehicle Photo #${p.id}" class="w-100 h-100" style="object-fit: cover;"
                         onerror="this.style.display='none'; this.nextElementSibling.style.display='flex';">
                    <div class="w-100 h-100 align-items-center justify-content-center text-muted small" style="display:none; background:#fffbeb;">
                      <i class="bi bi-image fs-3 text-amber-dark"></i>
                    </div>
                    <span class="badge rounded-pill position-absolute top-0 start-0 m-2" style="background: rgba(15,23,42,0.75); color:#fff; font-size:10.5px;">${p.photoType || 'EXTERIOR'}</span>
                    ${p.primaryPhoto ? '<span class="badge rounded-pill bg-success position-absolute top-0 end-0 m-2" style="font-size:10.5px;"><i class="bi bi-star-fill me-1"></i>Primary</span>' : ''}
                  </div>
                  <div class="p-3 d-flex justify-content-between align-items-center gap-2 mt-auto">
                    <span class="small fw-semibold text-dark text-truncate">${p.fileName || ('Photo #' + p.id)}</span>
                    <div class="d-flex gap-1 flex-shrink-0">
                      ${!p.primaryPhoto ? `<button class="btn btn-sm rounded-pill px-2 py-1 btn-outline-warning text-dark fw-semibold btn-ops-primary-photo" data-pid="${p.id}" style="font-size:11.5px;">Set Primary</button>` : ''}
                      <button class="btn btn-sm rounded-pill px-2 py-1 btn-outline-danger btn-ops-del-photo" data-pid="${p.id}" style="font-size:11.5px;" title="Delete photo"><i class="bi bi-trash"></i></button>
                    </div>
                  </div>
                </div>
              </div>
            `);
          });
        }

        // Docs
        const $docs = $('#opsDocsList').empty();
        const docs = docsRes.ok && Array.isArray(docsRes.data) ? docsRes.data : [];
        if (docs.length === 0) {
          $docs.html(`
            <div class="owner-empty-state-card p-4 rounded-4 text-center">
              <img src="../images/empty-bookings.svg" alt="No documents" width="96" height="72" class="mb-2">
              <h6 class="fw-bold text-dark mb-1">No Legal Documents Uploaded</h6>
              <small class="text-muted">Upload RC Book, Insurance, and PUC to pass Pune RTO compliance.</small>
            </div>
          `);
        } else {
          const docMeta = {
            INSURANCE: { label: 'Comprehensive Insurance', icon: 'bi-shield-check' },
            POLLUTION_CERTIFICATE: { label: 'Pollution Certificate (PUC)', icon: 'bi-wind' },
            REGISTRATION_CERTIFICATE: { label: 'Registration Certificate (RC)', icon: 'bi-card-heading' }
          };
          docs.forEach(d => {
            const meta = docMeta[d.documentType] || { label: (d.documentType || 'Document').replace(/_/g, ' '), icon: 'bi-file-earmark-text' };
            const st = String(d.status || 'PENDING').toUpperCase();
            const badge = st === 'VERIFIED'
              ? '<span class="badge rounded-pill px-2 py-1" style="background:#dcfce7;color:#15803d;font-size:11px;"><i class="bi bi-check-circle-fill me-1"></i>Verified</span>'
              : st === 'REJECTED'
                ? '<span class="badge rounded-pill px-2 py-1" style="background:#fee2e2;color:#b91c1c;font-size:11px;"><i class="bi bi-x-circle-fill me-1"></i>Rejected</span>'
                : '<span class="badge rounded-pill px-2 py-1" style="background:#fef3c7;color:#b45309;font-size:11px;"><i class="bi bi-hourglass-split me-1"></i>Pending</span>';
            $docs.append(`
              <div class="p-3 rounded-3 border bg-white d-flex justify-content-between align-items-center flex-wrap gap-2" style="border-color: var(--host-warm-border) !important;">
                <div class="d-flex align-items-center gap-3">
                  <div class="d-inline-flex align-items-center justify-content-center rounded-3" style="width:38px;height:38px;background:#fffbeb;color:var(--host-amber-dark);flex-shrink:0;">
                    <i class="bi ${meta.icon} fs-5"></i>
                  </div>
                  <div>
                    <div class="fw-bold text-dark d-flex align-items-center gap-2" style="font-size:13.5px;">
                      <span>${meta.label}</span>
                      ${badge}
                    </div>
                    <div class="text-muted" style="font-size:12px;">${d.originalFileName || d.fileName || 'Uploaded document'} ${d.documentNumber ? '• ' + d.documentNumber : ''} ${d.expiryDate ? '• Exp: ' + d.expiryDate : ''}</div>
                  </div>
                </div>
                <div class="d-flex gap-2">
                  <button class="btn btn-sm rounded-pill px-3 btn-outline-secondary fw-semibold btn-ops-view-doc" data-did="${d.id}" data-title="${meta.label}" data-filename="${d.originalFileName || d.fileName || 'document'}" data-ctype="${d.contentType || ''}" title="View document">
                    <i class="bi bi-eye me-1"></i>View
                  </button>
                  <button class="btn btn-sm rounded-pill px-3 btn-outline-danger btn-ops-del-doc" data-did="${d.id}"><i class="bi bi-trash me-1"></i>Delete</button>
                </div>
              </div>
            `);
          });
        }

        // Blocks
        const $blocks = $('#opsBlocksList').empty();
        const blocks = blocksRes.ok && Array.isArray(blocksRes.data) ? blocksRes.data : [];
        if (blocks.length === 0) {
          $blocks.html(`
            <div class="owner-empty-state-card p-4 rounded-4 text-center">
              <img src="../images/empty-bookings.svg" alt="No availability blocks" width="96" height="72" class="mb-2">
              <h6 class="fw-bold text-dark mb-1">No Availability Blocks Set</h6>
              <small class="text-muted">Your two-wheeler is open for bookings. Add a block above when you need it for personal use.</small>
            </div>
          `);
        } else {
          blocks.forEach(b => {
            $blocks.append(`
              <div class="p-3 rounded-3 border bg-white d-flex justify-content-between align-items-center flex-wrap gap-2" style="border-color: var(--host-warm-border) !important;">
                <div class="d-flex align-items-center gap-3">
                  <div class="d-inline-flex align-items-center justify-content-center rounded-3" style="width:36px;height:36px;background:#fffbeb;color:var(--host-amber-dark);">
                    <i class="bi bi-calendar-x"></i>
                  </div>
                  <div class="small">
                    <div class="fw-bold text-dark">${(b.reason || 'BLOCKED').replace(/_/g, ' ')}</div>
                    <div class="text-muted" style="font-size:12px;">${b.startTime} → ${b.endTime} ${b.notes ? '• ' + b.notes : ''}</div>
                  </div>
                </div>
                <button class="btn btn-sm rounded-pill px-3 btn-outline-danger btn-ops-del-block" data-bid="${b.id}"><i class="bi bi-trash me-1"></i>Remove</button>
              </div>
            `);
          });
        }

        // Maintenance
        const $maint = $('#opsMaintList').empty();
        const maints = maintRes.ok && Array.isArray(maintRes.data) ? maintRes.data : [];
        if (maints.length === 0) {
          $maint.html(`
            <div class="owner-empty-state-card p-4 rounded-4 text-center">
              <img src="../images/empty-bookings.svg" alt="No maintenance logs" width="96" height="72" class="mb-2">
              <h6 class="fw-bold text-dark mb-1">No Maintenance Logs Yet</h6>
              <small class="text-muted">Log oil changes, brake inspections, or battery checks to keep your fleet 5-star ready.</small>
            </div>
          `);
        } else {
          maints.forEach(m => {
            const done = m.status === 'COMPLETED';
            $maint.append(`
              <div class="p-3 rounded-3 border bg-white d-flex justify-content-between align-items-center flex-wrap gap-2" style="border-color: var(--host-warm-border) !important;">
                <div class="d-flex align-items-center gap-3">
                  <div class="d-inline-flex align-items-center justify-content-center rounded-3" style="width:36px;height:36px;background:${done ? '#dcfce7' : '#fffbeb'};color:${done ? '#15803d' : 'var(--host-amber-dark)'};">
                    <i class="bi bi-wrench-adjustable"></i>
                  </div>
                  <div class="small">
                    <div class="fw-bold text-dark d-flex align-items-center gap-2">
                      <span>${(m.maintenanceType || 'SERVICE').replace(/_/g, ' ')}</span>
                      <span class="badge rounded-pill ${done ? 'bg-success-subtle text-success' : 'bg-warning-subtle text-dark'}" style="font-size:10.5px;">${m.status}</span>
                    </div>
                    <div class="text-muted" style="font-size:12px;">${m.description || 'Scheduled service'} ${m.scheduledDate ? '• ' + m.scheduledDate : ''}</div>
                  </div>
                </div>
                ${!done ? `<button class="btn btn-sm rounded-pill px-3 btn-outline-success fw-semibold btn-ops-complete-maint" data-mid="${m.id}"><i class="bi bi-check2 me-1"></i>Complete</button>` : ''}
              </div>
            `);
          });
        }

        // Damage
        const $dmg = $('#opsDamageList').empty();
        const dmgs = dmgRes.ok && Array.isArray(dmgRes.data) ? dmgRes.data : [];
        if (dmgs.length === 0) {
          $dmg.html(`
            <div class="owner-empty-state-card p-4 rounded-4 text-center">
              <img src="../images/empty-bookings.svg" alt="No damage records" width="96" height="72" class="mb-2">
              <h6 class="fw-bold text-dark mb-1">Zero Damage Records</h6>
              <small class="text-muted">No scratches or damage incidents logged for this two-wheeler.</small>
            </div>
          `);
        } else {
          dmgs.forEach(r => {
            const open = r.status === 'OPEN';
            $dmg.append(`
              <div class="p-3 rounded-3 border bg-white d-flex justify-content-between align-items-center flex-wrap gap-2" style="border-color: var(--host-warm-border) !important;">
                <div class="d-flex align-items-center gap-3">
                  <div class="d-inline-flex align-items-center justify-content-center rounded-3" style="width:36px;height:36px;background:${open ? '#fee2e2' : '#dcfce7'};color:${open ? '#b91c1c' : '#15803d'};">
                    <i class="bi bi-exclamation-triangle"></i>
                  </div>
                  <div class="small">
                    <div class="fw-bold text-dark d-flex align-items-center gap-2">
                      <span>${r.title}</span>
                      <span class="badge rounded-pill ${open ? 'bg-danger-subtle text-danger' : 'bg-success-subtle text-success'}" style="font-size:10.5px;">${r.severity} • ${r.status}</span>
                    </div>
                    <div class="text-muted" style="font-size:12px;">${r.description || ''}</div>
                  </div>
                </div>
                ${open ? `<button class="btn btn-sm rounded-pill px-3 btn-outline-success fw-semibold btn-ops-repair-dmg" data-rid="${r.id}"><i class="bi bi-check2 me-1"></i>Mark Repaired</button>` : ''}
              </div>
            `);
          });
        }
      }

      $(document).off('click', '.btn-open-ops-modal').on('click', '.btn-open-ops-modal', async function () {
        activeOpsVehicleId = $(this).data('id');
        $('#opsModalVehicleTitle').text($(this).data('name') || 'Manage Vehicle');
        $('#opsModalVehicleMeta').text(`Vehicle ID #${activeOpsVehicleId}`);
        await refreshOpsModal(activeOpsVehicleId);
        new bootstrap.Modal(document.getElementById('ownerVehicleOpsModal')).show();
      });

      $(document).off('click', '#btnOpsUploadPhoto').on('click', '#btnOpsUploadPhoto', async function () {
        const file = $('#opsPhotoFile')[0].files[0];
        if (!file) return PedalPalNotifications.showToast('Choose a photo first.', 'warning');
        const fd = new FormData();
        fd.append('file', file);
        const type = $('#opsPhotoType').val();
        const primary = $('#opsPhotoPrimary').is(':checked');
        const res = await PedalPalApi.vehicleUpload(`/owner/vehicles/${activeOpsVehicleId}/photos?photoType=${type}&primaryPhoto=${primary}`, fd);
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        PedalPalNotifications.showToast('Photo uploaded!', 'success');
        $('#opsPhotoFile').val('');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '.btn-ops-primary-photo').on('click', '.btn-ops-primary-photo', async function () {
        const pid = $(this).data('pid');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/photos/${pid}/primary`, { method: 'PATCH' });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '.btn-ops-del-photo').on('click', '.btn-ops-del-photo', async function () {
        const pid = $(this).data('pid');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/photos/${pid}`, { method: 'DELETE' });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '#btnOpsUploadDoc').on('click', '#btnOpsUploadDoc', async function () {
        const file = $('#opsDocFile')[0].files[0];
        if (!file) return PedalPalNotifications.showToast('Choose a document file first.', 'warning');
        const fd = new FormData();
        fd.append('file', file);
        const params = new URLSearchParams({ documentType: $('#opsDocType').val() });
        if ($('#opsDocNumber').val().trim()) params.append('documentNumber', $('#opsDocNumber').val().trim());
        if ($('#opsDocExpiry').val()) params.append('expiryDate', $('#opsDocExpiry').val());
        const res = await PedalPalApi.vehicleUpload(`/owner/vehicles/${activeOpsVehicleId}/documents?${params.toString()}`, fd);
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        PedalPalNotifications.showToast('Document uploaded!', 'success');
        $('#opsDocFile').val('');
        await refreshOpsModal(activeOpsVehicleId);
      });

      let activeDocPreviewUrl = null;
      $(document).off('click', '.btn-ops-view-doc').on('click', '.btn-ops-view-doc', async function () {
        const did = $(this).data('did');
        const title = $(this).data('title') || 'Document Preview';
        const filename = $(this).data('filename') || 'document';
        const ctype = String($(this).data('ctype') || '').toLowerCase();

        $('#ownerDocPreviewTitle').text(title);
        $('#ownerDocPreviewFilename').text(filename);
        $('#ownerDocPreviewBody').html('<div class="py-5 text-muted"><div class="spinner-border text-warning mb-2" role="status"></div><div>Loading document...</div></div>');

        const previewModalEl = document.getElementById('ownerDocPreviewModal');
        const previewModal = bootstrap.Modal.getOrCreateInstance(previewModalEl);
        previewModal.show();

        try {
          const baseVehicleApi = (typeof PedalPalApi !== 'undefined' && PedalPalApi.VEHICLE_API_BASE)
            ? PedalPalApi.VEHICLE_API_BASE
            : 'http://localhost:8082/api';
          const token = typeof PedalPalApi !== 'undefined' ? PedalPalApi.getToken() : null;
          const resp = await fetch(`${baseVehicleApi}/owner/vehicles/${activeOpsVehicleId}/documents/${did}/file`, {
            headers: token ? { Authorization: `Bearer ${token}` } : {}
          });
          if (!resp.ok) throw new Error('Unable to load document file');
          const blob = await resp.blob();
          const mime = (blob.type || ctype || '').toLowerCase();
          if (activeDocPreviewUrl) URL.revokeObjectURL(activeDocPreviewUrl);
          activeDocPreviewUrl = URL.createObjectURL(blob);

          $('#ownerDocPreviewDownload').attr('href', activeDocPreviewUrl).attr('download', filename);

          if (mime.includes('pdf') || filename.toLowerCase().endsWith('.pdf')) {
            $('#ownerDocPreviewBody').html(`<iframe src="${activeDocPreviewUrl}" class="w-100 rounded-3 border bg-white" style="height: 520px;" title="${title}"></iframe>`);
          } else {
            $('#ownerDocPreviewBody').html(`<img src="${activeDocPreviewUrl}" alt="${title}" class="img-fluid rounded-3 shadow-sm" style="max-height: 520px; object-fit: contain;">`);
          }
        } catch (err) {
          $('#ownerDocPreviewBody').html(`<div class="py-5 text-danger"><i class="bi bi-exclamation-circle fs-3 d-block mb-2"></i>Failed to load document preview.</div>`);
        }
      });

      $(document).off('click', '.btn-ops-del-doc').on('click', '.btn-ops-del-doc', async function () {
        const did = $(this).data('did');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/documents/${did}`, { method: 'DELETE' });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '#btnOpsAddBlock').on('click', '#btnOpsAddBlock', async function () {
        const startVal = $('#opsBlockStart').val();
        const endVal = $('#opsBlockEnd').val();
        if (!startVal || !endVal) return PedalPalNotifications.showToast('Select start and end time.', 'warning');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/availability-blocks`, {
          method: 'POST',
          body: {
            startTime: new Date(startVal).toISOString(),
            endTime: new Date(endVal).toISOString(),
            reason: $('#opsBlockReason').val(),
            notes: $('#opsBlockNotes').val().trim() || undefined
          }
        });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        PedalPalNotifications.showToast('Availability block added!', 'success');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '.btn-ops-del-block').on('click', '.btn-ops-del-block', async function () {
        const bid = $(this).data('bid');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/availability-blocks/${bid}`, { method: 'DELETE' });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '#btnOpsAddMaint').on('click', '#btnOpsAddMaint', async function () {
        const desc = $('#opsMaintDesc').val().trim();
        if (!desc) return PedalPalNotifications.showToast('Enter maintenance description.', 'warning');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/maintenance`, {
          method: 'POST',
          body: {
            maintenanceType: $('#opsMaintType').val(),
            description: desc,
            scheduledDate: $('#opsMaintDate').val() || undefined
          }
        });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        PedalPalNotifications.showToast('Maintenance logged!', 'success');
        $('#opsMaintDesc').val('');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '.btn-ops-complete-maint').on('click', '.btn-ops-complete-maint', async function () {
        const mid = $(this).data('mid');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/maintenance/${mid}/complete`, { method: 'POST' });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '#btnOpsAddDamage').on('click', '#btnOpsAddDamage', async function () {
        const title = $('#opsDamageTitle').val().trim();
        const description = $('#opsDamageDesc').val().trim();
        if (!title || !description) return PedalPalNotifications.showToast('Enter damage title and description.', 'warning');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/damage-records`, {
          method: 'POST',
          body: { title, severity: $('#opsDamageSeverity').val(), description }
        });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        PedalPalNotifications.showToast('Damage record added!', 'success');
        $('#opsDamageTitle').val('');
        $('#opsDamageDesc').val('');
        await refreshOpsModal(activeOpsVehicleId);
      });

      $(document).off('click', '.btn-ops-repair-dmg').on('click', '.btn-ops-repair-dmg', async function () {
        const rid = $(this).data('rid');
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${activeOpsVehicleId}/damage-records/${rid}`, {
          method: 'PATCH',
          body: { status: 'REPAIRED' }
        });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        await refreshOpsModal(activeOpsVehicleId);
      });

      // Fallback demo toggle / delete when not connected to backend
      $(document).off('change', '.bike-avail-toggle').on('change', '.bike-avail-toggle', function () {
        $(this).prop('checked', !$(this).prop('checked'));
        PedalPalNotifications.showToast('Sign in with a live Owner account and start vehicle-service (8082) to manage availability.', 'info');
      });

      $(document).off('click', '.btn-delete-bike').on('click', '.btn-delete-bike', function () {
        PedalPalNotifications.showToast('Sign in with a live Owner account and start vehicle-service (8082) to archive vehicles.', 'info');
      });
    },

    async initAddBike() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;

      const urlParams = new URLSearchParams(window.location.search);
      const editId = urlParams.get('editId');
      const isNumericEdit = editId && /^\d+$/.test(String(editId));

      // Multi-image state: up to 3 images (preview + File)
      const uploadedPhotos = [null, null, null];
      const uploadedFiles = [null, null, null];

      function toggleEvSection() {
        const cat = $('#bikeCategory').val() || '';
        const fuel = $('#bikeFuel').val() || '';
        const isEv = fuel === 'ELECTRIC' || cat.startsWith('ELECTRIC_');
        $('#evSpecsSection').toggleClass('d-none', !isEv);
      }
      $(document).off('change', '#bikeCategory, #bikeFuel').on('change', '#bikeCategory, #bikeFuel', toggleEvSection);
      toggleEvSection();

      function updateSlotUI(slotNum, dataUrl, fileObj) {
        uploadedPhotos[slotNum - 1] = dataUrl;
        if (fileObj !== undefined) {
          uploadedFiles[slotNum - 1] = fileObj;
        }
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
          uploadedFiles[slotNum - 1] = null;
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
          updateSlotUI(slotNum, event.target.result, file);
        };
        reader.readAsDataURL(file);
      }

      $(document).off('click', '.bike-photo-upload-slot').on('click', '.bike-photo-upload-slot', function (e) {
        if ($(e.target).closest('label, input, .btn-slot-remove, .btn-slot-replace').length) return;
        const slot = $(this).data('slot');
        if (!uploadedPhotos[slot - 1]) {
          const inputEl = document.getElementById(`bikePhotoInput${slot}`);
          if (inputEl) inputEl.click();
        }
      });

      $(document).off('click', '.btn-slot-remove').on('click', '.btn-slot-remove', function (e) {
        e.stopPropagation();
        updateSlotUI($(this).data('slot'), null, null);
      });

      [1, 2, 3].forEach(slotNum => {
        $(`#bikePhotoInput${slotNum}`).on('change', function (e) {
          handleFileSelected(e.target.files[0], slotNum);
        });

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

      if (isNumericEdit && typeof PedalPalApi !== 'undefined' && PedalPalApi.getToken()) {
        const res = await PedalPalApi.vehicleRequest(`/owner/vehicles/${editId}`);
        if (res.ok && res.data) {
          const v = res.data;
          $('#addBikePageTitle').text('Edit Bike Listing');
          $('#addBikeSubmitBtnText').text('Save Changes');
          $('#bikeName').val(v.name || '');
          $('#bikeBrand').val(v.brand || '');
          $('#bikeModel').val(v.model || '');
          $('#bikeVariant').val(v.variant || '');
          $('#bikeRegNum').val(v.registrationNumber || '');
          $('#bikeCategory').val(v.category || 'SCOOTER');
          $('#bikeFuel').val(v.fuelType || 'PETROL');
          $('#bikeTransmission').val(v.transmission || 'AUTOMATIC');
          $('#bikeYear').val(v.manufacturingYear || 2023);
          $('#bikeColour').val(v.colour || '');
          $('#bikeEngineCc').val(v.engineCapacityCc || '');
          $('#bikeMileageKmpl').val(v.mileageKmpl || '');
          $('#bikeSeating').val(v.seatingCapacity || 2);
          $('#bikeCity').val(v.city || 'Pune');
          $('#bikeArea').val(v.area || 'Kothrud');
          $('#bikePickupAddress').val(v.pickupAddress || '');
          $('#bikeDesc').val(v.description || '');
          if (Array.isArray(v.features)) $('#bikeFeatures').val(v.features.join(', '));
          if (v.pricing) {
            $('#bikePriceHour').val(v.pricing.hourlyPrice ?? '');
            $('#bikePriceDay').val(v.pricing.dailyPrice ?? '');
            $('#bikePriceWeek').val(v.pricing.weeklyPrice ?? '');
            $('#bikeDeposit').val(v.pricing.securityDeposit ?? '');
            $('#bikeIncludedKm').val(v.pricing.includedKmPerDay ?? '');
            $('#bikeExtraKmCharge').val(v.pricing.extraKmCharge ?? '');
            $('#bikeLateFee').val(v.pricing.lateReturnChargePerHour ?? '');
            $('#bikeCancellationPolicy').val(v.pricing.cancellationPolicy || 'MODERATE');
            $('#bikeMinHours').val(v.pricing.minRentalHours ?? '');
            $('#bikeMaxHours').val(v.pricing.maxRentalHours ?? '');
            $('#bikeDeliveryAvailable').prop('checked', !!v.pricing.deliveryAvailable);
            $('#bikeDeliveryCharge').val(v.pricing.deliveryCharge ?? 0);
          }
          if (v.rentalRules) {
            $('#ruleHelmetIncluded').prop('checked', !!v.rentalRules.helmetIncluded);
            $('#ruleHelmetCount').val(v.rentalRules.helmetCount ?? 1);
            $('#ruleMinAge').val(v.rentalRules.minimumRenterAge ?? 18);
            $('#ruleLicenceCategory').val(v.rentalRules.requiredLicenceCategory || 'MOTORCYCLE_WITH_GEAR');
            $('#ruleOwnerInstructions').val(v.rentalRules.ownerInstructions || '');
          }
          if (v.evSpecification) {
            $('#evBatteryKwh').val(v.evSpecification.batteryCapacityKwh ?? '');
            $('#evBatteryHealth').val(v.evSpecification.batteryHealthPercent ?? '');
            $('#evRangeKm').val(v.evSpecification.estimatedRangeKm ?? '');
            $('#evChargeHours').val(v.evSpecification.chargingTimeHours ?? '');
            $('#evConnectorType').val(v.evSpecification.chargingConnectorType || '');
          }
          toggleEvSection();
        }
      }

      async function saveVehicle(submitAfterSave) {
        if (typeof PedalPalApi === 'undefined' || !PedalPalApi.getToken()) {
          PedalPalNotifications.showToast('Please sign in with a live Owner account to save vehicles.', 'warning');
          return;
        }

        const name = $('#bikeName').val().trim();
        const brand = $('#bikeBrand').val().trim();
        const model = $('#bikeModel').val().trim();
        const reg = $('#bikeRegNum').val().trim();
        const pickupAddress = $('#bikePickupAddress').val().trim();
        const colour = $('#bikeColour').val().trim();

        if (!name || !brand || !model || !reg || !pickupAddress || !colour) {
          PedalPalNotifications.showToast('Please fill all required fields (*).', 'warning');
          return;
        }

        const category = $('#bikeCategory').val();
        const fuelType = $('#bikeFuel').val();
        const isEv = fuelType === 'ELECTRIC' || category.startsWith('ELECTRIC_');

        const featuresList = ($('#bikeFeatures').val() || '')
          .split(',')
          .map(s => s.trim())
          .filter(Boolean);

        const deliveryAvailable = $('#bikeDeliveryAvailable').is(':checked');

        const pricingPayload = {
          hourlyPrice: $('#bikePriceHour').val() ? Number($('#bikePriceHour').val()) : undefined,
          dailyPrice: $('#bikePriceDay').val() ? Number($('#bikePriceDay').val()) : undefined,
          weeklyPrice: $('#bikePriceWeek').val() ? Number($('#bikePriceWeek').val()) : undefined,
          securityDeposit: $('#bikeDeposit').val() !== '' ? Number($('#bikeDeposit').val()) : 0,
          includedKmPerDay: $('#bikeIncludedKm').val() ? Number($('#bikeIncludedKm').val()) : undefined,
          extraKmCharge: $('#bikeExtraKmCharge').val() !== '' ? Number($('#bikeExtraKmCharge').val()) : undefined,
          lateReturnChargePerHour: $('#bikeLateFee').val() !== '' ? Number($('#bikeLateFee').val()) : undefined,
          minRentalHours: $('#bikeMinHours').val() ? Number($('#bikeMinHours').val()) : undefined,
          maxRentalHours: $('#bikeMaxHours').val() ? Number($('#bikeMaxHours').val()) : undefined,
          deliveryAvailable,
          deliveryCharge: deliveryAvailable && $('#bikeDeliveryCharge').val() !== '' ? Number($('#bikeDeliveryCharge').val()) : undefined,
          cancellationPolicy: $('#bikeCancellationPolicy').val()
        };

        const basePayload = {
          name,
          category,
          brand,
          model,
          variant: $('#bikeVariant').val().trim() || undefined,
          manufacturingYear: parseInt($('#bikeYear').val(), 10) || 2023,
          registrationNumber: reg,
          fuelType,
          transmission: $('#bikeTransmission').val(),
          engineCapacityCc: $('#bikeEngineCc').val() ? parseInt($('#bikeEngineCc').val(), 10) : undefined,
          seatingCapacity: parseInt($('#bikeSeating').val(), 10) || 2,
          colour,
          mileageKmpl: $('#bikeMileageKmpl').val() ? Number($('#bikeMileageKmpl').val()) : undefined,
          description: $('#bikeDesc').val().trim() || undefined,
          city: $('#bikeCity').val().trim() || 'Pune',
          area: $('#bikeArea').val(),
          pickupAddress,
          features: featuresList,
          rentalRules: {
            helmetIncluded: $('#ruleHelmetIncluded').is(':checked'),
            helmetCount: parseInt($('#ruleHelmetCount').val(), 10) || 1,
            minimumRenterAge: parseInt($('#ruleMinAge').val(), 10) || 18,
            requiredLicenceCategory: $('#ruleLicenceCategory').val(),
            ownerInstructions: $('#ruleOwnerInstructions').val().trim() || undefined
          }
        };

        if (isEv) {
          basePayload.evSpecification = {
            batteryCapacityKwh: $('#evBatteryKwh').val() ? Number($('#evBatteryKwh').val()) : undefined,
            batteryHealthPercent: $('#evBatteryHealth').val() ? parseInt($('#evBatteryHealth').val(), 10) : undefined,
            estimatedRangeKm: $('#evRangeKm').val() ? parseInt($('#evRangeKm').val(), 10) : undefined,
            chargingTimeHours: $('#evChargeHours').val() ? Number($('#evChargeHours').val()) : undefined,
            chargingConnectorType: $('#evConnectorType').val().trim() || undefined
          };
        }

        let vehicleId = isNumericEdit ? editId : null;
        if (isNumericEdit) {
          const upd = await PedalPalApi.vehicleRequest(`/owner/vehicles/${editId}`, { method: 'PUT', body: basePayload });
          if (!upd.ok) return PedalPalNotifications.showToast(upd.message, 'error');
          const pr = await PedalPalApi.vehicleRequest(`/owner/vehicles/${editId}/pricing`, { method: 'PUT', body: pricingPayload });
          if (!pr.ok) return PedalPalNotifications.showToast(pr.message, 'error');
        } else {
          basePayload.pricing = pricingPayload;
          const crt = await PedalPalApi.vehicleRequest('/owner/vehicles', { method: 'POST', body: basePayload });
          if (!crt.ok || !crt.data) return PedalPalNotifications.showToast(crt.message, 'error');
          vehicleId = crt.data.id;
        }

        // Upload selected photos
        for (let i = 0; i < uploadedFiles.length; i++) {
          const f = uploadedFiles[i];
          if (!f) continue;
          const fd = new FormData();
          fd.append('file', f);
          await PedalPalApi.vehicleUpload(`/owner/vehicles/${vehicleId}/photos?photoType=EXTERIOR&primaryPhoto=${i === 0}`, fd);
        }

        // Upload selected legal documents
        const docUploads = [
          { el: '#docRcFile', type: 'REGISTRATION_CERTIFICATE' },
          { el: '#docInsuranceFile', type: 'INSURANCE' },
          { el: '#docPucFile', type: 'POLLUTION_CERTIFICATE' }
        ];
        for (const d of docUploads) {
          const file = $(d.el)[0] && $(d.el)[0].files[0];
          if (!file) continue;
          const fd = new FormData();
          fd.append('file', file);
          await PedalPalApi.vehicleUpload(`/owner/vehicles/${vehicleId}/documents?documentType=${d.type}`, fd);
        }

        if (submitAfterSave) {
          const sub = await PedalPalApi.vehicleRequest(`/owner/vehicles/${vehicleId}/submit`, { method: 'POST' });
          if (!sub.ok) {
            PedalPalNotifications.showToast(`Saved vehicle #${vehicleId}, but submit failed: ${sub.message}`, 'warning');
            return;
          }
          PedalPalNotifications.showToast('Vehicle created and submitted for Admin approval!', 'success');
        } else {
          PedalPalNotifications.showToast('Vehicle saved as draft!', 'success');
        }

        setTimeout(() => { window.location.href = 'owner-bikes.html'; }, 800);
      }

      $('#addBikeForm').off('submit').on('submit', function (e) {
        e.preventDefault();
        saveVehicle(false);
      });

      $(document).off('click', '#btnCreateAndSubmitVehicle').on('click', '#btnCreateAndSubmitVehicle', function () {
        saveVehicle(true);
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
        const allBookings = [];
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
                <div class="small text-muted" style="font-size: 11.52px;">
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
                  <span class="badge bg-success-subtle text-success py-0 px-1" style="font-size: 10.4px;" title="KYC Document Verified">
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
                <span class="badge bg-light text-secondary border" style="font-size: 10.88px;">Deposit Included</span>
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

      // Rental request status actions (pending Spring Boot Booking Service)
      $(document).off('click', '.btn-owner-accept, .btn-owner-reject, .btn-owner-handover, .btn-owner-complete')
        .on('click', '.btn-owner-accept, .btn-owner-reject, .btn-owner-handover, .btn-owner-complete', function () {
          PedalPalNotifications.showToast('Booking status updates will connect to Spring Boot Booking Service once ready.', 'info');
        });
    },

    initEarnings() {
      const user = PedalPalStorage.getCurrentUser();
      if (!user) return;
      syncOwnerNavbar(user);

      const ownerId = user.id;
      const myBookings = [];
      const completed = myBookings.filter(b => b.bookingStatus === 'Completed');

      let earnedThisMonth = completed.reduce((sum, b) => sum + (b.rentAmount || 0), 0);
      let pendingPayout = 0;
      const totalRides = completed.length;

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

      // Payout submission (pending Spring Boot Payment Service)
      $(document).off('click', '#btnConfirmPayout').on('click', '#btnConfirmPayout', function () {
        const modalEl = document.getElementById('instantPayoutModal');
        const modalInstance = modalEl ? bootstrap.Modal.getInstance(modalEl) : null;
        if (modalInstance) modalInstance.hide();
        PedalPalNotifications.showToast('Payout withdrawals will connect to Spring Boot Payment Service once ready.', 'info');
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

      function getHostExtras(u) {
        try {
          if (u && u.id) {
            return JSON.parse(localStorage.getItem(`pedalpal_owner_meta_${u.id}`) || '{}');
          }
        } catch (e) {}
        return {};
      }

      function populateFields() {
        const u = PedalPalStorage.getCurrentUser() || user;
        const meta = getHostExtras(u);
        const avSrc = resolveAvatar(getStoredAvatar(u));
        $('#hostAvatarImg').attr('src', avSrc);
        $('#navTopAvatar').attr('src', avSrc);

        $('#profHostNameDisplay').text(u.name || 'Host');
        $('#profHostTradeDisplay').text(meta.businessName || 'Pune Fleet Host');
        $('#navUserName').text(u.name ? (u.name.split(' ')[0] + (u.name.split(' ')[1] ? ' ' + u.name.split(' ')[1][0] + '.' : '')) : 'Host');

        // View Profile fields
        $('#viewHostName').text(u.name || '--');
        $('#viewHostEmail').text(u.email || '--');
        $('#viewHostPhone').text(u.phone || '--');
        $('#viewHostBusiness').text(meta.businessName || 'Not set');
        $('#viewHostArea').text(meta.area || 'Not set');
        $('#viewHostAddress').text(meta.workshopAddress || 'Not set');
        if (u.accountStatus) {
          $('#profHostStatusBadge').html(`<i class="bi bi-patch-check-fill me-1"></i>${u.accountStatus}`);
        }

        // Edit Profile inputs
        $('#hostLegalName').val(u.name || '');
        $('#hostBusinessName').val(meta.businessName || '');
        $('#hostPhone').val(u.phone || '');
        $('#hostEmail').val(u.email || '');
        $('#hostArea').val(meta.area || '');
        $('#hostWorkshopAddress').val(meta.workshopAddress || '');
      }

      populateFields();

      if (PedalPalAuth.fetchProfile) {
        PedalPalAuth.fetchProfile().then(res => {
          if (res.success && res.user) {
            populateFields();
          }
        });
      }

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
            try { localStorage.setItem(`pedalpal_avatar_${cur.id}`, base64); } catch (err) {}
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
          try { localStorage.removeItem(`pedalpal_avatar_${cur.id}`); } catch (err) {}
          PedalPalStorage.setCurrentUser(cur);
          if (PedalPalStorage.saveUser) PedalPalStorage.saveUser(cur);
        }
        PedalPalNotifications.showToast('Host photo reset.', 'info');
      });

      // Save form -> sync legal name to Spring Boot PUT /api/users/me
      $(document).off('submit', '#ownerProfileForm').on('submit', '#ownerProfileForm', async function (e) {
        e.preventDefault();

        const legalName = $('#hostLegalName').val().trim();
        const apiRes = await PedalPalAuth.updateProfile(legalName);
        if (!apiRes.success) {
          PedalPalNotifications.showToast(apiRes.message, 'danger');
          return;
        }

        const cur = Object.assign({}, PedalPalStorage.getCurrentUser() || user, apiRes.user);
        cur.name = apiRes.user.name;
        const meta = {
          businessName: $('#hostBusinessName').val().trim(),
          area: $('#hostArea').val(),
          workshopAddress: $('#hostWorkshopAddress').val().trim()
        };
        try {
          if (cur.id) localStorage.setItem(`pedalpal_owner_meta_${cur.id}`, JSON.stringify(meta));
        } catch (err) {}

        PedalPalStorage.setCurrentUser(cur);

        populateFields();
        PedalPalNotifications.showToast('Host Profile updated!', 'success');
        setTimeout(() => { window.location.href = 'owner-profile.html'; }, 700);
      });

      // Eye toggle for Owner Security page
      $(document).off('click', '.btn-toggle-owner-pwd').on('click', '.btn-toggle-owner-pwd', function () {
        const $input = $($(this).data('target'));
        if (!$input.length) return;
        const isPwd = $input.attr('type') === 'password';
        $input.attr('type', isPwd ? 'text' : 'password');
        $(this).find('i').toggleClass('bi-eye bi-eye-slash');
      });

      // Owner Change Password -> PUT /api/users/me/password
      $(document).off('submit', '#ownerChangePasswordForm').on('submit', '#ownerChangePasswordForm', async function (e) {
        e.preventDefault();
        const $alert = $('#ownerPwdAlert');
        $alert.addClass('d-none').text('');

        const curPwd = $('#ownerCurPwd').val();
        const newPwd = $('#ownerNewPwd').val();
        const confPwd = $('#ownerConfirmNewPwd').val();

        if (!curPwd || !newPwd) {
          $alert.text('Please enter current and new password.').removeClass('d-none');
          return;
        }
        if (newPwd !== confPwd) {
          $alert.text('New passwords do not match.').removeClass('d-none');
          return;
        }

        const res = await PedalPalAuth.changePassword(curPwd, newPwd);
        if (res.success) {
          $('#ownerChangePasswordForm')[0].reset();
          PedalPalNotifications.showToast(res.message, 'success');
        } else {
          $alert.text(res.message).removeClass('d-none');
        }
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
