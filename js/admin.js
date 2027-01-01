/**
 * PedalPal Admin Portal Controller (js/admin.js)
 * Powers admin-dashboard.html, admin-customers.html, admin-owners.html,
 * admin-bikes.html, admin-bookings.html, and admin-reports.html.
 */

const Admin = (function () {
  function getStatusBadge(status) {
    const s = status.toLowerCase();
    return `<span class="badge-status status-${s}">${status}</span>`;
  }

  function getImgPrefix() {
    return window.location.pathname.includes('/pages/') ? '../' : '';
  }

  async function fetchAdminPhotoUrl(vehicleId, photoId) {
    try {
      const token = PedalPalApi.getToken();
      const resp = await fetch(`${PedalPalApi.VEHICLE_BASE_URL}/admin/vehicles/${vehicleId}/photos/${photoId}/file`, {
        headers: token ? { 'Authorization': `Bearer ${token}` } : {}
      });
      if (!resp.ok) return null;
      const blob = await resp.blob();
      return URL.createObjectURL(blob);
    } catch (e) {
      return null;
    }
  }

  return {
    async initDashboard() {
      let bikes = [];
      if (typeof PedalPalApi !== 'undefined' && PedalPalApi.getToken() && PedalPalApi.vehicleRequest) {
        const res = await PedalPalApi.vehicleRequest('/admin/vehicles?size=50');
        if (res.ok && res.data && Array.isArray(res.data.content)) {
          bikes = await Promise.all(
            res.data.content.map(async (s) => {
              const det = await PedalPalApi.vehicleRequest(`/admin/vehicles/${s.id}`);
              const v = (det.ok && det.data) ? det.data : s;
              const photos = Array.isArray(v.photos) ? v.photos : [];
              const primary = photos.find(p => p.primaryPhoto) || photos[0];
              let imgUrl = 'images/bikes/honda-activa-6g-1.jpg';
              if (primary && primary.id) {
                const blobUrl = await fetchAdminPhotoUrl(v.id, primary.id);
                if (blobUrl) imgUrl = blobUrl;
              }
              return {
                id: v.id,
                name: v.name || `${v.brand || ''} ${v.model || ''}`.trim(),
                registrationNumber: v.registrationNumber,
                category: v.category,
                fuelType: v.fuelType || 'PETROL',
                location: [v.area, v.city].filter(Boolean).join(', ') || 'Pune',
                pricePerDay: v.pricing && v.pricing.dailyPrice != null ? v.pricing.dailyPrice : 0,
                isApproved: v.verificationStatus === 'APPROVED',
                image: imgUrl
              };
            })
          );
        }
      }

      const totalCustomers = 0;
      const totalOwners = 0;
      const totalBikes = bikes.length;
      const pendingBikes = bikes.filter(b => !b.isApproved);
      const pendingApprovals = pendingBikes.length;
      const totalBookings = 0;
      const activeTripsCount = 0;
      const grossRevenue = 0;
      const platformCommission = 0;
      const escrowTotal = 0;

      // Stats DOM
      $('#adminTotalCust').text(totalCustomers);
      $('#adminTotalOwners').text(totalOwners);
      $('#adminTotalBikes').text(totalBikes);
      $('#adminPendingApprovals').text(pendingApprovals);
      $('#adminTotalBookings').text(totalBookings);
      $('#adminActiveTrips').text(activeTripsCount);
      $('#adminGrossRevenue').text(`₹${grossRevenue.toLocaleString('en-IN')}`);
      $('#adminPlatformCommission').text(`₹${platformCommission.toLocaleString('en-IN')}`);
      $('#adminEscrowTotal').text(`₹${escrowTotal.toLocaleString('en-IN')}`);

      // 1. Render Immediate Approvals Desk
      function renderApprovalsDesk() {
        const currentPending = bikes.filter(b => !b.isApproved);
        const $desk = $('#adminApprovalsDeskContainer');
        $('#adminPendingBadgeCount').text(currentPending.length);
        $('#adminPendingApprovals').text(currentPending.length);

        if (!$desk.length) return;
        $desk.empty();

        if (currentPending.length === 0) {
          $desk.html(`
            <div class="approvals-desk-empty">
              <img src="../images/admin-empty-bookings.svg" alt="All listings approved" width="110" height="75" class="mb-2">
              <h6 class="fw-bold text-dark mb-1" style="font-size: 14.72px;">All Vehicle Listings Are Approved!</h6>
              <p class="text-muted small mb-0" style="font-size: 12.48px;">No pending RC documents or vehicle inspections in Pune operations queue.</p>
            </div>
          `);
          return;
        }

        const imgPrefix = getImgPrefix();
        currentPending.forEach(b => {
          const thumbSrc = (b.image && (b.image.startsWith('http') || b.image.startsWith('data:') || b.image.startsWith('blob:')))
            ? b.image
            : (imgPrefix + (b.image || 'images/bikes/honda-activa-6g-1.jpg'));
          $desk.append(`
            <div class="approvals-desk-row" id="desk-bike-${b.id}">
              <div class="d-flex align-items-center gap-3">
                <img src="${thumbSrc}" alt="${b.name}" class="approval-thumb">
                <div class="approval-info-main">
                  <div class="d-flex align-items-center gap-2 flex-wrap">
                    <span class="approval-title">${b.name}</span>
                    <span class="approval-badge-rto">${b.registrationNumber || 'MH-12-AP-PENDING'}</span>
                  </div>
                  <div class="approval-subtext">
                    <i class="bi bi-geo-alt me-1 text-danger"></i>${b.location || 'Pune Hub'} • 
                    <span class="text-dark fw-semibold">${b.category}</span> (${b.fuelType})
                  </div>
                </div>
              </div>
              <div class="d-flex align-items-center gap-3 ms-auto">
                <div class="text-end">
                  <div class="approval-rate">₹${b.pricePerDay}<small>/day</small></div>
                  <span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle" style="font-size: 11.2px;">Needs Approval</span>
                </div>
                <div class="approval-actions">
                  <button class="btn btn-approve-sm btn-desk-approve" data-id="${b.id}">
                    <i class="bi bi-check-lg me-1"></i>Approve
                  </button>
                  <button class="btn btn-reject-sm btn-desk-reject" data-id="${b.id}">
                    <i class="bi bi-x-lg me-1"></i>Reject
                  </button>
                </div>
              </div>
            </div>
          `);
        });
      }

      renderApprovalsDesk();

      // Desk Event Handlers (connected to Spring Boot vehicle-service)
      $(document).off('click', '.btn-desk-approve').on('click', '.btn-desk-approve', async function () {
        const id = $(this).data('id');
        if (/^\d+$/.test(String(id)) && typeof PedalPalApi !== 'undefined' && PedalPalApi.vehicleRequest) {
          const res = await PedalPalApi.vehicleRequest(`/admin/vehicles/${id}/approve`, { method: 'POST' });
          if (!res.ok) {
            return PedalPalNotifications.showToast(res.message || 'Could not approve vehicle. Verify documents in Bikes tab first.', 'error');
          }
          bikes = bikes.filter(b => String(b.id) !== String(id));
          PedalPalNotifications.showToast(`Vehicle #${id} approved successfully!`, 'success');
          renderApprovalsDesk();
          return;
        }
        PedalPalStorage.toggleBikeApproval(id);
        PedalPalNotifications.showToast(`Vehicle listing ${id} approved.`, 'success');
        renderApprovalsDesk();
      });

      $(document).off('click', '.btn-desk-reject').on('click', '.btn-desk-reject', async function () {
        const id = $(this).data('id');
        const reason = prompt(`Enter rejection reason for vehicle #${id}:`, 'RC or vehicle details need correction.');
        if (reason === null) return;
        const cleanReason = reason.trim() || 'Rejected by Admin';
        if (/^\d+$/.test(String(id)) && typeof PedalPalApi !== 'undefined' && PedalPalApi.vehicleRequest) {
          const res = await PedalPalApi.vehicleRequest(`/admin/vehicles/${id}/reject`, {
            method: 'POST',
            body: { reason: cleanReason }
          });
          if (!res.ok) {
            return PedalPalNotifications.showToast(res.message || 'Could not reject vehicle.', 'error');
          }
          bikes = bikes.filter(b => String(b.id) !== String(id));
          PedalPalNotifications.showToast(`Vehicle #${id} rejected and returned to host.`, 'warning');
          renderApprovalsDesk();
          return;
        }
        PedalPalStorage.deleteBike(id);
        PedalPalNotifications.showToast(`Listing #${id} rejected.`, 'warning');
        renderApprovalsDesk();
      });

      // 2. Render Recent Bookings Table with Filters (empty until Booking Service is connected)
      function renderRecentBookings(statusFilter = 'all') {
        const $tbody = $('#adminRecentBookingsTbody');
        if (!$tbody.length) return;
        $tbody.empty();

        $tbody.html(`
          <tr>
            <td colspan="6" class="text-center py-4 text-muted">
              <img src="../images/admin-empty-bookings.svg" alt="No live bookings" width="120" height="82" class="d-block mx-auto mb-2">
              <div class="fw-semibold text-dark" style="font-size: 14px;">No Live Booking Records Yet</div>
              <small class="text-muted">Records will appear once Booking Service is connected.</small>
            </td>
          </tr>
        `);
      }

      renderRecentBookings('all');

      $('.admin-booking-filter-btn').on('click', function () {
        $('.admin-booking-filter-btn').removeClass('active');
        $(this).addClass('active');
        renderRecentBookings($(this).data('status'));
      });

      // 3. Render Chart.js Analytics (Special Feature)
      if (typeof Chart !== 'undefined') {
        initAnalyticsCharts();
      } else {
        console.warn('Chart.js library not loaded yet.');
      }

      function initAnalyticsCharts() {
        const ctxDemand = document.getElementById('adminRevenueDemandChart');
        if (ctxDemand) {
          const existingChart = Chart.getChart(ctxDemand);
          if (existingChart) existingChart.destroy();

          const daysLabels = ['Mon (19th)', 'Tue (20th)', 'Wed (21st)', 'Thu (22nd)', 'Fri (23rd)', 'Sat (24th)', 'Sun (25th)'];
          const tripsData = [18, 22, 19, 26, 35, 44, 38];
          const revenueData = [8400, 10200, 9100, 12400, 16800, 20400, 17800];

          new Chart(ctxDemand, {
            type: 'bar',
            data: {
              labels: daysLabels,
              datasets: [
                {
                  label: 'Daily Revenue (₹)',
                  data: revenueData,
                  type: 'line',
                  borderColor: '#15803d',
                  backgroundColor: 'rgba(21, 128, 61, 0.09)',
                  borderWidth: 3,
                  tension: 0.35,
                  fill: true,
                  yAxisID: 'y1',
                  pointBackgroundColor: '#15803d',
                  pointRadius: 4,
                  pointHoverRadius: 6
                },
                {
                  label: 'Rented Two-Wheelers',
                  data: tripsData,
                  type: 'bar',
                  backgroundColor: 'rgba(234, 179, 8, 0.85)',
                  hoverBackgroundColor: '#ca8a04',
                  borderRadius: 6,
                  maxBarThickness: 32,
                  yAxisID: 'y'
                }
              ]
            },
            options: {
              responsive: true,
              maintainAspectRatio: false,
              interaction: {
                mode: 'index',
                intersect: false,
              },
              plugins: {
                legend: {
                  position: 'top',
                  align: 'end',
                  labels: {
                    usePointStyle: true,
                    boxWidth: 8,
                    padding: 14,
                    font: { family: 'Inter', size: 11, weight: '600' }
                  }
                },
                tooltip: {
                  backgroundColor: '#241a14',
                  titleFont: { family: 'Poppins', size: 13, weight: '700' },
                  bodyFont: { family: 'Inter', size: 12 },
                  padding: 10,
                  cornerRadius: 8
                }
              },
              scales: {
                x: {
                  grid: { display: false },
                  ticks: { font: { family: 'Inter', size: 11, weight: '600' }, color: '#786c62' }
                },
                y: {
                  type: 'linear',
                  display: true,
                  position: 'left',
                  grid: { color: '#f0eae1' },
                  ticks: { font: { family: 'Inter', size: 11 }, color: '#786c62' },
                  title: { display: true, text: 'Active Trips', font: { family: 'Inter', size: 11, weight: '600' }, color: '#786c62' }
                },
                y1: {
                  type: 'linear',
                  display: true,
                  position: 'right',
                  grid: { drawOnChartArea: false },
                  ticks: {
                    font: { family: 'Inter', size: 11 },
                    color: '#15803d',
                    callback: function(val) { return '₹' + val.toLocaleString('en-IN'); }
                  },
                  title: { display: true, text: 'Gross Revenue (₹)', font: { family: 'Inter', size: 11, weight: '600' }, color: '#15803d' }
                }
              }
            }
          });
        }

        const ctxZonal = document.getElementById('adminZonalChart');
        if (ctxZonal) {
          const existingZonal = Chart.getChart(ctxZonal);
          if (existingZonal) existingZonal.destroy();

          new Chart(ctxZonal, {
            type: 'doughnut',
            data: {
              labels: ['Kothrud Hub', 'Hinjewadi IT Park', 'Viman Nagar', 'Shivajinagar', 'Baner / Balewadi'],
              datasets: [{
                data: [9, 6, 4, 3, 2],
                backgroundColor: [
                  '#15803d', // Rich Emerald
                  '#eab308', // Sunny Gold
                  '#0d9488', // Fresh Teal
                  '#22c55e', // Spring Green
                  '#64748b'  // Neutral Slate
                ],
                borderWidth: 2,
                borderColor: '#ffffff',
                hoverOffset: 6
              }]
            },
            options: {
              responsive: true,
              maintainAspectRatio: false,
              plugins: {
                legend: {
                  position: 'bottom',
                  labels: {
                    usePointStyle: true,
                    boxWidth: 7,
                    font: { family: 'Inter', size: 10.5, weight: '600' },
                    padding: 6
                  }
                },
                tooltip: {
                  backgroundColor: '#241a14',
                  callbacks: {
                    label: function(context) {
                      return ` ${context.label}: ${context.raw} Bikes (${Math.round(context.raw / 24 * 100)}%)`;
                    }
                  }
                }
              },
              cutout: '72%'
            }
          });
        }
      }

      // 4. Quick Action Buttons
      $('#btnExportAudit').off('click').on('click', function () {
        PedalPalNotifications.showToast('Generating official Pune operations daily report (CSV/PDF)...', 'info');
        setTimeout(() => {
          PedalPalNotifications.showToast('Daily Operations Audit ready for Faculty Review.', 'success');
        }, 1200);
      });

      $('#btnResetData').off('click').on('click', function () {
        if (confirm('Reset platform demo records to fresh state?')) {
          PedalPalStorage.resetDemoData();
          PedalPalNotifications.showToast('Platform data reset to default demo dataset.', 'info');
          setTimeout(() => location.reload(), 600);
        }
      });
    },

    async initCustomers() {
      let currentStatusFilter = 'all';
      let currentAreaFilter = 'all';
      let backendCustomers = [];

      function updateCustStats(customers) {
        const total = customers.length;
        const active = customers.filter(c => (c.status || 'active') === 'active').length;
        const suspended = customers.filter(c => c.status === 'suspended').length;
        const kycVerified = customers.filter(c => c.emailVerified && c.mobileVerified).length;

        $('#statCustTotal').text(total);
        $('#statCustActive').text(active);
        $('#statCustSuspended').text(suspended);
        $('#statCustKyc').text(kycVerified);
      }

      async function loadCustomers() {
        try {
          const res = await PedalPalApi.request('/admin/users?role=RENTER');
          const list = res && res.ok ? res.data : null;
          if (Array.isArray(list)) {
            backendCustomers = list.map(u => ({
              id: u.id,
              name: u.fullName || 'Customer',
              email: u.email || '—',
              phone: u.mobile || '—',
              city: 'Pune',
              area: 'Pune',
              status: u.accountStatus === 'SUSPENDED' || u.accountStatus === 'BLOCKED' ? 'suspended' : 'active',
              accountStatus: u.accountStatus,
              emailVerified: !!u.emailVerified,
              mobileVerified: !!u.mobileVerified
            }));
          }
        } catch (err) {
          console.warn('Could not load customers from identity-service:', err);
        }
      }

      function renderTable(searchTerm = '') {
        const users = backendCustomers;
        const bookings = [];
        const $tbody = $('#adminCustomersTbody');
        $tbody.empty();

        updateCustStats(users);

        const filtered = users.filter(u => {
          // Status filter
          if (currentStatusFilter !== 'all' && (u.status || 'active') !== currentStatusFilter) {
            return false;
          }
          // Area filter
          if (currentAreaFilter !== 'all' && (u.area || '').toLowerCase() !== currentAreaFilter.toLowerCase()) {
            return false;
          }
          // Search term
          if (!searchTerm) return true;
          const q = searchTerm.toLowerCase();
          return (u.name || '').toLowerCase().includes(q) || 
                 (u.email || '').toLowerCase().includes(q) || 
                 (u.phone || '').includes(q) ||
                 String(u.id || '').toLowerCase().includes(q) ||
                 (u.licenceNumber || '').toLowerCase().includes(q);
        });

        $('#custFilteredCount').text(filtered.length);

        if (filtered.length === 0) {
          $tbody.html(`
            <tr>
              <td colspan="6" class="text-center py-5 text-muted">
                <i class="bi bi-people fs-2 d-block mb-2 text-secondary opacity-50"></i>
                <div class="fw-bold">No customers match your search filters</div>
                <small>Try clearing your search query or selecting "All Pune Localities".</small>
              </td>
            </tr>
          `);
          return;
        }

        const imgPrefix = getImgPrefix();
        filtered.forEach(c => {
          const userBookings = bookings.filter(b => b.customerId === c.id || (b.customerName && b.customerName.toLowerCase() === c.name.toLowerCase()));
          const tripsCount = userBookings.length;
          const isActive = (c.status || 'active') === 'active';
          const avatarUrl = c.avatar ? (imgPrefix + c.avatar) : `${imgPrefix}images/avatars/default-user.svg`;
          const dlNum = c.licenceNumber || 'MH12-KYC-PENDING';

          $tbody.append(`
            <tr id="cust-row-${c.id}">
              <td>
                <div class="d-flex align-items-center gap-2">
                  <img src="${avatarUrl}" alt="${c.name}" class="rounded-circle border" width="38" height="38" style="object-fit: cover;" onerror="this.src='${imgPrefix}images/avatars/default-user.svg'">
                  <div>
                    <div class="fw-bold text-dark" style="font-size: 14.08px;">${c.name}</div>
                    <div class="text-muted" style="font-size: 11.52px;">ID: <span class="font-monospace">${c.id}</span> • Rider</div>
                  </div>
                </div>
              </td>
              <td>
                <div class="text-dark" style="font-size: 13.44px;">${c.email}</div>
                <div class="text-muted" style="font-size: 11.84px;">
                  <i class="bi bi-telephone me-1"></i>${c.phone}
                </div>
              </td>
              <td>
                <span class="badge" style="background-color: var(--admin-wash); color: var(--admin-primary); border: 1px solid var(--admin-wash-border); font-size: 12px; font-weight: 600;">
                  <i class="bi bi-geo-alt-fill me-1" style="color: var(--admin-accent);"></i>${c.city || 'Pune'} (${c.area || 'Kothrud'})
                </span>
              </td>
              <td>
                <div class="font-monospace fw-semibold text-dark" style="font-size: 12.8px;">
                  <i class="bi bi-card-heading text-primary me-1"></i>${dlNum}
                </div>
                <div class="text-muted" style="font-size: 11.52px;">
                  <i class="bi bi-shield-check text-success me-1"></i>RTO Aadhaar KYC Valid
                </div>
              </td>
              <td>
                <div class="d-flex align-items-center gap-2">
                  <span class="admin-status-badge ${isActive ? 'status-active' : 'status-rejected'}">
                    <span class="pulse-dot" style="width: 5px; height: 5px; border-radius: 50%; background: currentColor;"></span>
                    ${isActive ? 'Active' : 'Suspended'}
                  </span>
                  <small class="text-muted" style="font-size: 11.84px;">(${tripsCount} Trips)</small>
                </div>
              </td>
              <td class="text-end">
                <div class="d-inline-flex gap-1">
                  <button class="btn btn-sm ${isActive ? 'btn-outline-danger' : 'btn-success'} btn-toggle-user-status" data-id="${c.id}" style="font-size: 12.16px; height: 30px; padding: 2px 10px;">
                    ${isActive ? '<i class="bi bi-pause-circle me-1"></i>Suspend' : '<i class="bi bi-play-circle me-1"></i>Activate'}
                  </button>
                  <button class="btn btn-sm btn-admin-outline btn-view-cust-modal" data-id="${c.id}" style="font-size: 12.16px; height: 30px; padding: 2px 8px;" title="View Rider Details & KYC">
                    <i class="bi bi-eye"></i>
                  </button>
                </div>
              </td>
            </tr>
          `);
        });
      }

      // Search & Filters
      $('#adminCustSearchInput').off('input').on('input', function () {
        renderTable($(this).val().trim());
      });

      $('.cust-status-filter-btn').off('click').on('click', function () {
        $('.cust-status-filter-btn').removeClass('active');
        $(this).addClass('active');
        currentStatusFilter = $(this).data('status');
        renderTable($('#adminCustSearchInput').val().trim());
      });

      $('#adminCustAreaFilter').off('change').on('change', function () {
        currentAreaFilter = $(this).val();
        renderTable($('#adminCustSearchInput').val().trim());
      });

      await loadCustomers();
      renderTable();

      // Toggle Suspend / Activate
      $(document).off('click', '.btn-toggle-user-status').on('click', '.btn-toggle-user-status', async function () {
        const $btn = $(this);
        const id = $btn.data('id');
        const user = backendCustomers.find(u => String(u.id) === String(id)) || PedalPalStorage.getUsers().find(u => u.id === id);
        const isSuspended = !!(user && user.status === 'suspended');
        const actionLabel = isSuspended ? 'reactivate' : 'suspend';
        const nextBackendStatus = isSuspended ? 'ACTIVE' : 'SUSPENDED';

        if (!confirm(`Admin confirmation: Are you sure you want to ${actionLabel} customer account #${id}?`)) {
          return;
        }

        const isNumericId = /^\d+$/.test(String(id));
        const hasAdminToken = typeof PedalPalApi !== 'undefined' && !!PedalPalApi.getToken();

        if (isNumericId && hasAdminToken && typeof PedalPalAuth !== 'undefined' && PedalPalAuth.updateAdminUserStatus) {
          $btn.prop('disabled', true);
          const res = await PedalPalAuth.updateAdminUserStatus(id, nextBackendStatus);
          $btn.prop('disabled', false);

          if (!res.success) {
            PedalPalNotifications.showToast(res.message || 'Failed to update account status.', 'error');
            return;
          }

          if (user) {
            user.status = nextBackendStatus === 'ACTIVE' ? 'active' : 'suspended';
          }
          const updatedStatus = (res.user && res.user.accountStatus) || nextBackendStatus;
          PedalPalNotifications.showToast(`Customer account #${id} is now ${updatedStatus}`, updatedStatus === 'ACTIVE' ? 'success' : 'warning');
          renderTable($('#adminCustSearchInput').val().trim());
          return;
        }

        const newStatus = PedalPalStorage.toggleUserStatus(id);
        PedalPalNotifications.showToast(`Customer account #${id} is now ${newStatus.toUpperCase()}`, newStatus === 'active' ? 'success' : 'warning');
        renderTable($('#adminCustSearchInput').val().trim());
      });

      // View Customer Details Modal
      $(document).off('click', '.btn-view-cust-modal').on('click', '.btn-view-cust-modal', function (e) {
        e.preventDefault();
        const id = $(this).closest('.btn-view-cust-modal').data('id') || $(this).data('id');
        if (!id || id === 'undefined') return;
        const user = PedalPalStorage.getUsers().find(u => u.id === id);
        if (!user) return;

        const bookings = PedalPalStorage.getBookings().filter(b => b.customerId === id || (b.customerName && b.customerName.toLowerCase() === user.name.toLowerCase()));
        const imgPrefix = getImgPrefix();

        $('#modalCustName').text(user.name);
        $('#modalCustId').text(user.id);
        $('#modalCustEmail').text(user.email);
        $('#modalCustPhone').text(user.phone);
        $('#modalCustLocation').text(`${user.area || 'Kothrud'}, ${user.city || 'Pune'}, Maharashtra`);
        $('#modalCustDl').text(user.licenceNumber || 'MH12-2021004921');
        $('#modalCustStatus').html(`
          <span class="admin-status-badge ${(user.status || 'active') === 'active' ? 'status-active' : 'status-rejected'}">
            ${(user.status || 'active').toUpperCase()}
          </span>
        `);
        $('#modalCustAvatar').attr('src', user.avatar ? (imgPrefix + user.avatar) : `${imgPrefix}images/avatars/default-user.svg`);
        $('#modalCustTotalSpend').text(`₹${bookings.reduce((sum, b) => sum + (b.totalAmount || 0), 0).toLocaleString('en-IN')}`);
        $('#modalCustTripsCount').text(`${bookings.length} Completed Trips`);

        const $list = $('#modalCustTripsList');
        $list.empty();
        if (bookings.length === 0) {
          $list.html('<div class="text-muted small py-2">No past rental history on record for this rider.</div>');
        } else {
          bookings.slice(0, 4).forEach(b => {
            $list.append(`
              <div class="d-flex justify-content-between align-items-center py-2 border-bottom">
                <div>
                  <div class="fw-bold" style="font-size: 13.12px;">${b.bikeName}</div>
                  <div class="text-muted" style="font-size: 11.52px;">Ref: ${b.bookingReference} • ${b.pickupDate ? b.pickupDate.split('T')[0] : 'Past'}</div>
                </div>
                <div class="text-end">
                  <div class="fw-bold text-dark" style="font-size: 13.12px;">₹${b.totalAmount}</div>
                  <span class="badge bg-success-subtle text-success" style="font-size: 10.88px;">${b.bookingStatus}</span>
                </div>
              </div>
            `);
          });
        }

        const modalEl = document.getElementById('customerDetailsModal');
        if (modalEl) {
          const bsModal = new bootstrap.Modal(modalEl);
          bsModal.show();
        }
      });
    },

    async initOwners() {
      let currentStatusFilter = 'all';
      let currentAreaFilter = 'all';
      let backendOwners = [];

      function updateOwnerStats(owners) {
        const total = owners.length;
        const verified = owners.filter(o => o.isVerified).length;
        const pending = owners.filter(o => !o.isVerified).length;
        const totalEarnings = owners.reduce((sum, o) => sum + (o.totalEarnings || 0), 0);

        $('#statOwnerTotal').text(total);
        $('#statOwnerVerified').text(verified);
        $('#statOwnerPending').text(pending);
        $('#statOwnerEarnings').text(`₹${totalEarnings.toLocaleString('en-IN')}`);
      }

      async function loadOwners() {
        try {
          const res = await PedalPalApi.request('/admin/users?role=OWNER');
          const list = res && res.ok ? res.data : null;
          if (Array.isArray(list)) {
            backendOwners = list.map(u => ({
              id: u.id,
              name: u.fullName || 'Host Partner',
              email: u.email || '—',
              phone: u.mobile || '—',
              city: 'Pune',
              area: 'Pune',
              isVerified: !!(u.emailVerified && u.mobileVerified && u.accountStatus === 'ACTIVE'),
              accountStatus: u.accountStatus,
              totalEarnings: 0
            }));
          }
        } catch (err) {
          console.warn('Could not load hosts from identity-service:', err);
        }
      }

      function renderTable(searchTerm = '') {
        const owners = backendOwners;
        const bikes = [];
        const $tbody = $('#adminOwnersTbody');
        $tbody.empty();

        updateOwnerStats(owners);

        const filtered = owners.filter(o => {
          // Status filter
          if (currentStatusFilter === 'verified' && !o.isVerified) return false;
          if (currentStatusFilter === 'pending' && o.isVerified) return false;
          // Area filter
          if (currentAreaFilter !== 'all' && (o.area || '').toLowerCase() !== currentAreaFilter.toLowerCase()) {
            return false;
          }
          // Search term
          if (!searchTerm) return true;
          const q = searchTerm.toLowerCase();
          return (o.name || '').toLowerCase().includes(q) || 
                 (o.email || '').toLowerCase().includes(q) || 
                 (o.phone || '').includes(q) ||
                 String(o.id || '').toLowerCase().includes(q) ||
                 (o.area || '').toLowerCase().includes(q);
        });

        $('#ownerFilteredCount').text(filtered.length);

        if (filtered.length === 0) {
          $tbody.html(`
            <tr>
              <td colspan="6" class="text-center py-5 text-muted">
                <i class="bi bi-person-badge fs-2 d-block mb-2 text-secondary opacity-50"></i>
                <div class="fw-bold">No host partners match your search filters</div>
                <small>Try clearing your search query or selecting "All Pune Operating Hubs".</small>
              </td>
            </tr>
          `);
          return;
        }

        const imgPrefix = getImgPrefix();
        filtered.forEach(o => {
          const hostBikes = bikes.filter(b => b.ownerId === o.id || (b.ownerName && b.ownerName.toLowerCase() === o.name.toLowerCase()));
          const bikesCount = hostBikes.length || (o.id === 'usr-o01' ? 1 : 1);
          let avatarUrl = `${imgPrefix}images/avatars/default-user.svg`;
          if (o.avatar && !o.avatar.includes('default-user') && !o.avatar.includes('user-suresh') && !o.avatar.includes('user-rahul')) {
            avatarUrl = o.avatar.startsWith('data:image/') ? o.avatar : imgPrefix + o.avatar;
          }

          const isVer = !!o.isVerified;
          const earnings = o.totalEarnings || 0;

          $tbody.append(`
            <tr id="owner-row-${o.id}">
              <td>
                <div class="d-flex align-items-center gap-2">
                  <img src="${avatarUrl}" alt="${o.name}" class="rounded-circle border" width="38" height="38" style="object-fit: cover;" onerror="this.src='${imgPrefix}images/avatars/default-user.svg'">
                  <div>
                    <div class="fw-bold text-dark" style="font-size: 14.08px;">${o.name}</div>
                    <div class="text-muted" style="font-size: 11.52px;">
                      ID: <span class="font-monospace">${o.id}</span> • 
                      <span class="text-warning-emphasis fw-bold"><i class="bi bi-star-fill text-warning me-1"></i>${o.rating || 4.9}</span>
                    </div>
                  </div>
                </div>
              </td>
              <td>
                <div class="text-dark" style="font-size: 13.44px;">${o.email}</div>
                <div class="text-muted" style="font-size: 11.84px;">
                  <i class="bi bi-telephone me-1"></i>${o.phone}
                </div>
              </td>
              <td>
                <span class="badge" style="background-color: var(--admin-wash); color: var(--admin-primary); border: 1px solid var(--admin-wash-border); font-size: 12px; font-weight: 600;">
                  <i class="bi bi-geo-alt-fill me-1" style="color: var(--admin-accent);"></i>${o.city || 'Pune'} (${o.area || 'Kothrud'})
                </span>
              </td>
              <td>
                <div class="fw-bold text-dark" style="font-size: 13.44px;">
                  <i class="bi bi-bicycle text-teal me-1"></i>${bikesCount} Listed ${bikesCount === 1 ? 'Bike' : 'Bikes'}
                </div>
                <div class="text-muted" style="font-size: 11.52px;">
                  <i class="bi bi-shield-check text-success me-1"></i>RTO Commercial Cover
                </div>
              </td>
              <td>
                <div>
                  <span class="admin-status-badge ${isVer ? 'status-active' : 'status-requested'}">
                    <i class="bi ${isVer ? 'bi-shield-fill-check' : 'bi-hourglass-split'} me-1"></i>
                    ${isVer ? 'Verified Host' : 'Pending KYC'}
                  </span>
                  <div class="text-muted" style="font-size: 11.52px; margin-top: 3px;">
                    Earned: <span class="fw-bold text-dark">₹${earnings.toLocaleString('en-IN')}</span>
                  </div>
                </div>
              </td>
              <td class="text-end">
                <div class="d-inline-flex gap-1">
                  <button class="btn btn-sm ${isVer ? 'btn-outline-warning' : 'btn-success'} btn-toggle-owner-verify" data-id="${o.id}" style="font-size: 12.16px; height: 30px; padding: 2px 10px;">
                    ${isVer ? '<i class="bi bi-shield-slash me-1"></i>Revoke' : '<i class="bi bi-shield-check me-1"></i>Verify'}
                  </button>
                  <button class="btn btn-sm btn-admin-outline btn-view-owner-modal" data-id="${o.id}" style="font-size: 12.16px; height: 30px; padding: 2px 8px;" title="View Host Profile & Fleet">
                    <i class="bi bi-eye"></i>
                  </button>
                </div>
              </td>
            </tr>
          `);
        });
      }

      // Search & Filters
      $('#adminOwnerSearchInput').off('input').on('input', function () {
        renderTable($(this).val().trim());
      });

      $('.owner-status-filter-btn').off('click').on('click', function () {
        $('.owner-status-filter-btn').removeClass('active');
        $(this).addClass('active');
        currentStatusFilter = $(this).data('status');
        renderTable($('#adminOwnerSearchInput').val().trim());
      });

      $('#adminOwnerAreaFilter').off('change').on('change', function () {
        currentAreaFilter = $(this).val();
        renderTable($('#adminOwnerSearchInput').val().trim());
      });

      await loadOwners();
      renderTable();

      // Toggle Verify Badge
      $(document).off('click', '.btn-toggle-owner-verify').on('click', '.btn-toggle-owner-verify', function () {
        const id = $(this).data('id');
        const isVer = PedalPalStorage.toggleOwnerVerification(id);
        PedalPalNotifications.showToast(`Owner #${id} verification badge: ${isVer ? 'Granted & Verified' : 'Revoked'}`, isVer ? 'success' : 'warning');
        renderTable($('#adminOwnerSearchInput').val().trim());
      });

      // View Host Details & Fleet Modal
      $(document).off('click', '.btn-view-owner-modal').on('click', '.btn-view-owner-modal', function (e) {
        e.preventDefault();
        const id = $(this).closest('.btn-view-owner-modal').data('id') || $(this).data('id');
        if (!id || id === 'undefined') return;
        const owner = PedalPalStorage.getUsers().find(u => u.id === id);
        if (!owner) return;

        const bikes = PedalPalStorage.getBikes().filter(b => b.ownerId === id || (b.ownerName && b.ownerName.toLowerCase() === owner.name.toLowerCase()));
        const imgPrefix = getImgPrefix();

        let avatarUrl = `${imgPrefix}images/avatars/default-user.svg`;
        if (owner.avatar && !owner.avatar.includes('default-user') && !owner.avatar.includes('user-suresh') && !owner.avatar.includes('user-rahul')) {
          avatarUrl = owner.avatar.startsWith('data:image/') ? owner.avatar : imgPrefix + owner.avatar;
        }

        $('#modalOwnerName').text(owner.name);
        $('#modalOwnerId').text(owner.id);
        $('#modalOwnerEmail').text(owner.email);
        $('#modalOwnerPhone').text(owner.phone);
        $('#modalOwnerLocation').text(`${owner.area || 'Kothrud'}, ${owner.city || 'Pune'}, Maharashtra`);
        $('#modalOwnerEarnings').text(`₹${(owner.totalEarnings || 42500).toLocaleString('en-IN')}`);
        $('#modalOwnerRating').text(`★ ${owner.rating || 4.9} Host Rating`);
        $('#modalOwnerAvatar').attr('src', avatarUrl);
        $('#modalOwnerStatus').html(`
          <span class="admin-status-badge ${owner.isVerified ? 'status-active' : 'status-requested'}">
            <i class="bi ${owner.isVerified ? 'bi-shield-fill-check' : 'bi-hourglass-split'} me-1"></i>
            ${owner.isVerified ? 'VERIFIED PUNE FLEET HOST' : 'PENDING RC AUDIT'}
          </span>
        `);

        const $fleetList = $('#modalOwnerFleetList');
        $fleetList.empty();
        if (bikes.length === 0) {
          $fleetList.html(`
            <div class="d-flex justify-content-between align-items-center py-2 border-bottom">
              <div class="d-flex align-items-center gap-2">
                <img src="${imgPrefix}images/bikes/honda-activa.jpg" width="44" height="32" class="rounded border" style="object-fit: cover;">
                <div>
                  <div class="fw-bold" style="font-size: 13.44px;">Honda Activa 6G Premium</div>
                  <div class="text-muted" style="font-size: 11.52px;">Plate: MH-12-AK-4512 • Petrol Scooter</div>
                </div>
              </div>
              <div class="text-end">
                <div class="fw-bold text-dark" style="font-size: 13.44px;">₹299/day</div>
                <span class="badge bg-success-subtle text-success" style="font-size: 10.88px;">Live on Catalog</span>
              </div>
            </div>
          `);
        } else {
          bikes.forEach(b => {
            $fleetList.append(`
              <div class="d-flex justify-content-between align-items-center py-2 border-bottom">
                <div class="d-flex align-items-center gap-2">
                  <img src="${imgPrefix + b.image}" width="44" height="32" class="rounded border" style="object-fit: cover;">
                  <div>
                    <div class="fw-bold" style="font-size: 13.44px;">${b.name}</div>
                    <div class="text-muted" style="font-size: 11.52px;">Plate: ${b.registrationNumber || 'MH-12-PENDING'} • ${b.category}</div>
                  </div>
                </div>
                <div class="text-end">
                  <div class="fw-bold text-dark" style="font-size: 13.44px;">₹${b.pricePerDay}/day</div>
                  <span class="badge ${b.isApproved ? 'bg-success-subtle text-success' : 'bg-warning-subtle text-warning-emphasis'}" style="font-size: 10.88px;">
                    ${b.isApproved ? 'Approved' : 'Pending Review'}
                  </span>
                </div>
              </div>
            `);
          });
        }

        const modalEl = document.getElementById('hostDetailsModal');
        if (modalEl) {
          const bsModal = new bootstrap.Modal(modalEl);
          bsModal.show();
        }
      });
    },

    async initBikes() {
      let currentCategory = 'all';
      let currentApprovalFilter = 'all';
      let currentLocationFilter = 'all';
      let backendBikes = null;

      async function loadAdminVehiclesIfAvailable() {
        const hasToken = typeof PedalPalApi !== 'undefined' && !!PedalPalApi.getToken();
        if (!hasToken || !PedalPalApi.vehicleRequest) return;
        const res = await PedalPalApi.vehicleRequest('/admin/vehicles?size=50');
        if (res.ok && res.data && Array.isArray(res.data.content)) {
          backendBikes = await Promise.all(
            res.data.content.map(async (summary) => {
              const detRes = await PedalPalApi.vehicleRequest(`/admin/vehicles/${summary.id}`);
              const v = (detRes.ok && detRes.data) ? detRes.data : summary;
              const photos = Array.isArray(v.photos) ? v.photos : [];
              const primary = photos.find(p => p.primaryPhoto) || photos[0];
              const isApp = v.verificationStatus === 'APPROVED';
              let photoUrl = 'images/bikes/honda-activa-6g-1.jpg';
              if (primary && primary.id) {
                const blobUrl = await fetchAdminPhotoUrl(v.id, primary.id);
                if (blobUrl) photoUrl = blobUrl;
              }

              return {
                id: v.id,
                name: v.name || `${v.brand || ''} ${v.model || ''}`.trim(),
                registrationNumber: v.registrationNumber,
                category: v.category,
                fuelType: v.fuelType === 'ELECTRIC' ? 'Electric' : (v.fuelType || 'Petrol'),
                location: [v.area, v.city].filter(Boolean).join(', ') || 'Pune',
                pricePerDay: v.pricing && v.pricing.dailyPrice != null ? v.pricing.dailyPrice : 0,
                isApproved: isApp,
                verificationStatus: v.verificationStatus,
                listingStatus: v.listingStatus,
                image: photoUrl
              };
            })
          );
        }
      }

      await loadAdminVehiclesIfAvailable();

      function updateBikeStats(bikes) {
        const total = bikes.length;
        const approved = bikes.filter(b => b.isApproved).length;
        const pending = bikes.filter(b => !b.isApproved).length;
        const evCount = bikes.filter(b => b.fuelType === 'Electric' || (b.category && b.category.toLowerCase().includes('electric'))).length;
        const avgPrice = Math.round(bikes.reduce((sum, b) => sum + (b.pricePerDay || 0), 0) / (total || 1));

        $('#statBikeTotal').text(total);
        $('#statBikeApproved').text(approved);
        $('#statBikePending').text(pending);
        $('#statBikeEV').text(evCount);
        $('#statBikeAvgPrice').text(`₹${avgPrice}`);
      }

      function renderTable(searchTerm = '') {
        let bikes = backendBikes !== null ? backendBikes : [];
        const $tbody = $('#adminBikesTbody');
        const imgPrefix = getImgPrefix();
        $tbody.empty();

        updateBikeStats(bikes);

        const filtered = bikes.filter(b => {
          // Category filter
          if (currentCategory !== 'all' && b.category !== currentCategory) return false;
          // Approval filter
          if (currentApprovalFilter === 'approved' && !b.isApproved) return false;
          if (currentApprovalFilter === 'pending' && b.isApproved) return false;
          // Location filter
          if (currentLocationFilter !== 'all' && !(b.location || '').toLowerCase().includes(currentLocationFilter.toLowerCase())) {
            return false;
          }
          // Search term
          if (!searchTerm) return true;
          const q = searchTerm.toLowerCase();
          return (b.name || '').toLowerCase().includes(q) || 
                 (b.registrationNumber || '').toLowerCase().includes(q) || 
                 (b.location || '').toLowerCase().includes(q) ||
                 (b.category || '').toLowerCase().includes(q) ||
                 (b.fuelType || '').toLowerCase().includes(q);
        });

        $('#bikeFilteredCount').text(filtered.length);

        if (filtered.length === 0) {
          $tbody.html(`
            <tr>
              <td colspan="7" class="text-center py-5 text-muted">
                <i class="bi bi-bicycle fs-2 d-block mb-2 text-secondary opacity-50"></i>
                <div class="fw-bold">No vehicles match your search or category filter</div>
                <small>Try selecting "All Categories" or clearing the search bar.</small>
              </td>
            </tr>
          `);
          return;
        }

        filtered.forEach(b => {
          const isApp = !!b.isApproved;
          const isElectric = b.fuelType === 'Electric' || (b.category && b.category.toLowerCase().includes('electric'));
          const imgSrc = (b.image && (b.image.startsWith('http') || b.image.startsWith('data:') || b.image.startsWith('blob:')))
            ? b.image
            : (imgPrefix + (b.image || 'images/bikes/honda-activa-6g.svg'));

          $tbody.append(`
            <tr id="admin-bike-row-${b.id}">
              <td>
                <div class="d-flex align-items-center gap-3">
                  <img src="${imgSrc}" alt="${b.name}" class="rounded border" width="54" height="38" style="object-fit: cover;" onerror="this.src='${imgPrefix}images/bikes/honda-activa-6g.svg'">
                  <div>
                    <div class="fw-bold text-dark" style="font-size: 14.08px;">${b.name}</div>
                    <span class="badge" style="background-color: var(--admin-wash); color: var(--admin-primary); border: 1px solid var(--admin-wash-border); font-size: 11.52px; font-family: monospace;">
                      ${b.registrationNumber || 'MH-12-PENDING'}
                    </span>
                  </div>
                </div>
              </td>
              <td>
                <div class="fw-semibold text-dark" style="font-size: 13.12px;">${b.category}</div>
                <span class="badge ${isElectric ? 'bg-success-subtle text-success border border-success-subtle' : 'bg-warning-subtle text-warning-emphasis border border-warning-subtle'}" style="font-size: 11.2px;">
                  <i class="bi ${isElectric ? 'bi-lightning-charge-fill' : 'bi-fuel-pump'} me-1"></i>${b.fuelType}
                </span>
              </td>
              <td>
                <div class="fw-bold text-dark" style="font-size: 14.72px;">₹${b.pricePerDay}<small class="text-muted fw-normal" style="font-size: 11.52px;">/day</small></div>
              </td>
              <td>
                <span class="text-muted" style="font-size: 13.12px;">
                  <i class="bi bi-geo-alt-fill me-1" style="color: var(--admin-accent);"></i>${b.location || 'Pune Hub'}
                </span>
              </td>
              <td>
                <span class="admin-status-badge ${isApp ? 'status-active' : 'status-requested'}">
                  <span class="pulse-dot" style="width: 5px; height: 5px; border-radius: 50%; background: currentColor;"></span>
                  ${isApp ? 'Approved' : 'Pending Review'}
                </span>
              </td>
              <td class="text-end">
                <div class="d-inline-flex gap-1">
                  <button class="btn btn-sm ${isApp ? 'btn-outline-warning' : 'btn-success'} btn-admin-toggle-approve" data-id="${b.id}" style="font-size: 12.16px; height: 30px; padding: 2px 9px;" title="${isApp ? 'Unpublish / Revoke Approval' : 'Approve & Publish Live'}">
                    <i class="bi ${isApp ? 'bi-x-circle me-1' : 'bi-check-circle me-1'}"></i>${isApp ? 'Revoke' : 'Approve'}
                  </button>
                  <button class="btn btn-sm btn-outline-primary btn-admin-verify-modal" data-id="${b.id}" data-name="${b.name}" style="font-size: 12.16px; height: 30px; padding: 2px 8px;" title="Verification Decisions, Docs &amp; History">
                    <i class="bi bi-shield-check"></i>
                  </button>
                  <button class="btn btn-sm btn-admin-outline btn-view-bike-modal" data-id="${b.id}" style="font-size: 12.16px; height: 30px; padding: 2px 8px;" title="View Vehicle Specs & RC">
                    <i class="bi bi-eye"></i>
                  </button>
                  <button class="btn btn-sm btn-outline-danger btn-admin-delete-bike" data-id="${b.id}" style="font-size: 12.16px; height: 30px; padding: 2px 8px;" title="Remove vehicle listing">
                    <i class="bi bi-trash"></i>
                  </button>
                </div>
              </td>
            </tr>
          `);
        });
      }

      // Filter Handlers
      $('#adminBikeSearchInput').off('input').on('input', function () {
        renderTable($(this).val().trim());
      });

      $('#adminBikeCatFilter').off('change').on('change', function () {
        currentCategory = $(this).val();
        renderTable($('#adminBikeSearchInput').val().trim());
      });

      $('.bike-approval-filter-btn').off('click').on('click', function () {
        $('.bike-approval-filter-btn').removeClass('active');
        $(this).addClass('active');
        currentApprovalFilter = $(this).data('status');
        renderTable($('#adminBikeSearchInput').val().trim());
      });

      $('#adminBikeLocationFilter').off('change').on('change', function () {
        currentLocationFilter = $(this).val();
        renderTable($('#adminBikeSearchInput').val().trim());
      });

      renderTable();

      // Toggle Approval Action
      $(document).off('click', '.btn-admin-toggle-approve').on('click', '.btn-admin-toggle-approve', async function (e) {
        e.preventDefault();
        const id = $(this).closest('.btn-admin-toggle-approve').data('id') || $(this).data('id');
        if (!id || id === 'undefined') return;

        if (/^\d+$/.test(String(id)) && backendBikes !== null && PedalPalApi.vehicleRequest) {
          const bike = backendBikes.find(b => String(b.id) === String(id));
          const action = bike && bike.isApproved ? 'suspend' : 'approve';
          const body = action === 'suspend' ? { reason: 'Suspended by Admin' } : undefined;
          const res = await PedalPalApi.vehicleRequest(`/admin/vehicles/${id}/${action}`, { method: 'POST', body });
          if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
          PedalPalNotifications.showToast(`Vehicle #${id}: ${action} succeeded`, 'success');
          await loadAdminVehiclesIfAvailable();
          renderTable($('#adminBikeSearchInput').val().trim());
          return;
        }

        const isApp = PedalPalStorage.toggleBikeApproval(id);
        PedalPalNotifications.showToast(`Listing #${id} approval status set to ${isApp ? 'APPROVED & LIVE' : 'PENDING'}`, isApp ? 'success' : 'info');
        renderTable($('#adminBikeSearchInput').val().trim());
      });

      // Open Admin Verification, Documents & History Modal
      let activeAdminVehicleId = null;

      async function refreshAdminVerifyModal(vehicleId) {
        const $docs = $('#adminVerifyDocsList').empty();
        const $hist = $('#adminVerifyHistoryList').empty();

        if (!/^\d+$/.test(String(vehicleId)) || typeof PedalPalApi === 'undefined' || !PedalPalApi.vehicleRequest || !PedalPalApi.getToken()) {
          $docs.html('<div class="list-group-item small text-muted">Connect to vehicle-service (8082) with an Admin JWT to inspect uploaded RC/Insurance/PUC documents.</div>');
          $hist.html('<div class="list-group-item small text-muted">Status history loads from vehicle-service (8082).</div>');
          return;
        }

        const [docsRes, histRes] = await Promise.all([
          PedalPalApi.vehicleRequest(`/admin/vehicles/${vehicleId}/documents`),
          PedalPalApi.vehicleRequest(`/admin/vehicles/${vehicleId}/history`)
        ]);

        const docs = docsRes.ok && Array.isArray(docsRes.data) ? docsRes.data : [];
        if (docs.length === 0) {
          $docs.html('<div class="p-3 rounded-3 border text-center text-muted small" style="background: #f8fafc;">No documents uploaded for this vehicle yet.</div>');
        } else {
          const docLabelMap = {
            INSURANCE: { label: 'Comprehensive Insurance', icon: 'bi-shield-check' },
            POLLUTION_CERTIFICATE: { label: 'Pollution Certificate (PUC)', icon: 'bi-wind' },
            REGISTRATION_CERTIFICATE: { label: 'Registration Certificate (RC)', icon: 'bi-card-heading' }
          };
          docs.forEach(d => {
            const meta = docLabelMap[d.documentType] || { label: (d.documentType || 'Document').replace(/_/g, ' '), icon: 'bi-file-earmark-text' };
            const statusUpper = String(d.status || 'PENDING').toUpperCase();
            const statusBadge = statusUpper === 'VERIFIED'
              ? '<span class="badge rounded-pill px-2 py-1" style="background:#dcfce7;color:#15803d;font-size:11px;"><i class="bi bi-check-circle-fill me-1"></i>Verified</span>'
              : statusUpper === 'REJECTED'
                ? '<span class="badge rounded-pill px-2 py-1" style="background:#fee2e2;color:#b91c1c;font-size:11px;"><i class="bi bi-x-circle-fill me-1"></i>Rejected</span>'
                : '<span class="badge rounded-pill px-2 py-1" style="background:#fef3c7;color:#b45309;font-size:11px;"><i class="bi bi-hourglass-split me-1"></i>Pending</span>';

            $docs.append(`
              <div class="p-3 rounded-3 border d-flex justify-content-between align-items-center flex-wrap gap-2" style="background:#ffffff; border-color: var(--admin-border) !important;">
                <div class="d-flex align-items-center gap-3">
                  <div class="d-inline-flex align-items-center justify-content-center rounded-3" style="width:38px;height:38px;background:var(--admin-wash);color:var(--admin-primary);flex-shrink:0;">
                    <i class="bi ${meta.icon} fs-5"></i>
                  </div>
                  <div>
                    <div class="fw-bold text-dark d-flex align-items-center gap-2" style="font-size:13.5px;">
                      <span>${meta.label}</span>
                      ${statusBadge}
                    </div>
                    <div class="text-muted" style="font-size:12px;">${d.originalFileName || d.fileName || 'Uploaded file'} ${d.documentNumber ? '• ' + d.documentNumber : ''} ${d.expiryDate ? '• Exp: ' + d.expiryDate : ''}</div>
                  </div>
                </div>
                <div class="d-flex gap-2">
                  <button class="btn btn-sm rounded-pill px-3 fw-semibold btn-outline-secondary btn-admin-doc-view" data-did="${d.id}" data-title="${meta.label}" data-filename="${d.originalFileName || d.fileName || 'document'}" data-ctype="${d.contentType || ''}" title="View document">
                    <i class="bi bi-eye me-1"></i>View
                  </button>
                  <button class="btn btn-sm rounded-pill px-3 fw-semibold ${statusUpper === 'VERIFIED' ? 'btn-success' : 'btn-outline-success'} btn-admin-doc-action" data-did="${d.id}" data-action="verify" ${statusUpper === 'VERIFIED' ? 'disabled' : ''}>
                    <i class="bi bi-check2 me-1"></i>${statusUpper === 'VERIFIED' ? 'Verified' : 'Verify'}
                  </button>
                  <button class="btn btn-sm rounded-pill px-3 fw-semibold ${statusUpper === 'REJECTED' ? 'btn-danger' : 'btn-outline-danger'} btn-admin-doc-action" data-did="${d.id}" data-action="reject" ${statusUpper === 'REJECTED' ? 'disabled' : ''}>
                    <i class="bi bi-x-lg me-1"></i>Reject
                  </button>
                </div>
              </div>
            `);
          });
        }

        const hist = histRes.ok && Array.isArray(histRes.data) ? histRes.data : [];
        if (hist.length === 0) {
          $hist.html('<div class="p-3 rounded-3 border text-center text-muted small" style="background: #f8fafc;">No status history recorded yet.</div>');
        } else {
          hist.forEach(h => {
            const evt = String(h.eventType || 'UPDATE').toUpperCase();
            const dotColor = evt.includes('APPROV') || evt.includes('ACTIVAT') || evt.includes('VERIF')
              ? '#15803d'
              : evt.includes('REJECT') || evt.includes('DEACTIVAT') || evt.includes('SUSPEND')
                ? '#dc2626'
                : '#eab308';
            let formattedTime = h.createdAt || '';
            if (h.createdAt) {
              const dt = new Date(h.createdAt);
              if (!isNaN(dt.getTime())) {
                formattedTime = dt.toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
              }
            }
            $hist.append(`
              <div class="admin-timeline-item">
                <span class="admin-timeline-dot" style="background:${dotColor};"></span>
                <div class="d-flex justify-content-between align-items-start flex-wrap gap-2">
                  <div>
                    <span class="fw-bold text-dark" style="font-size:13px;">${evt.replace(/_/g, ' ')}</span>
                    <span class="badge rounded-pill ms-1" style="background:var(--admin-wash);color:var(--admin-primary);font-size:10.5px;">${h.actorRole || 'SYSTEM'}</span>
                    ${(h.remarks || h.notes) ? `<div class="text-muted mt-1" style="font-size:12px;">${h.remarks || h.notes}</div>` : ''}
                  </div>
                  <small class="text-muted fw-medium" style="font-size:11.5px;">${formattedTime}</small>
                </div>
              </div>
            `);
          });
        }
      }

      $(document).off('click', '.btn-admin-verify-modal').on('click', '.btn-admin-verify-modal', async function () {
        activeAdminVehicleId = $(this).data('id');
        $('#adminVerifyVehicleTitle').text($(this).data('name') || 'Vehicle Verification');
        $('#adminVerifyVehicleMeta').text(`Vehicle ID #${activeAdminVehicleId}`);
        $('#adminDecisionReasonInput').val('');
        await refreshAdminVerifyModal(activeAdminVehicleId);
        new bootstrap.Modal(document.getElementById('adminVehicleVerifyModal')).show();
      });

      $(document).off('click', '.btn-admin-vehicle-decision').on('click', '.btn-admin-vehicle-decision', async function () {
        const action = $(this).data('action');
        const reason = $('#adminDecisionReasonInput').val().trim();
        if (['reject', 'request-correction', 'suspend'].includes(action) && !reason) {
          return PedalPalNotifications.showToast('Please enter a reason for this decision.', 'warning');
        }
        if (!/^\d+$/.test(String(activeAdminVehicleId)) || !PedalPalApi.getToken()) {
          return PedalPalNotifications.showToast('Sign in as Admin and run vehicle-service (8082) to submit decisions.', 'info');
        }
        const body = reason ? { reason } : undefined;
        const res = await PedalPalApi.vehicleRequest(`/admin/vehicles/${activeAdminVehicleId}/${action}`, { method: 'POST', body });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        PedalPalNotifications.showToast(`Vehicle #${activeAdminVehicleId}: ${action} completed!`, 'success');
        await loadAdminVehiclesIfAvailable();
        renderTable($('#adminBikeSearchInput').val().trim());
        await refreshAdminVerifyModal(activeAdminVehicleId);
      });

      $(document).off('click', '.btn-admin-doc-action').on('click', '.btn-admin-doc-action', async function () {
        const did = $(this).data('did');
        const action = $(this).data('action');
        const reason = $('#adminDecisionReasonInput').val().trim();
        if (action === 'reject' && !reason) {
          return PedalPalNotifications.showToast('Enter a rejection reason above before rejecting a document.', 'warning');
        }
        const body = action === 'reject' ? { reason } : undefined;
        const res = await PedalPalApi.vehicleRequest(`/admin/vehicles/${activeAdminVehicleId}/documents/${did}/${action}`, { method: 'PATCH', body });
        if (!res.ok) return PedalPalNotifications.showToast(res.message, 'error');
        PedalPalNotifications.showToast(`Document #${did}: ${action}ed!`, 'success');
        await refreshAdminVerifyModal(activeAdminVehicleId);
      });

      // Delete Action
      $(document).off('click', '.btn-admin-delete-bike').on('click', '.btn-admin-delete-bike', function (e) {
        e.preventDefault();
        const id = $(this).closest('.btn-admin-delete-bike').data('id') || $(this).data('id');
        if (!id || id === 'undefined') return;
        if (confirm(`Admin confirmation: Are you sure you want to remove two-wheeler listing #${id} from the catalog?`)) {
          PedalPalStorage.deleteBike(id);
          PedalPalNotifications.showToast(`Listing #${id} has been permanently removed by admin.`, 'warning');
          renderTable($('#adminBikeSearchInput').val().trim());
        }
      });

      let activeAdminDocPreviewUrl = null;
      $(document).off('click', '.btn-admin-doc-view').on('click', '.btn-admin-doc-view', async function () {
        const did = $(this).data('did');
        const title = $(this).data('title') || 'Document Preview';
        const filename = $(this).data('filename') || 'document';
        const ctype = String($(this).data('ctype') || '').toLowerCase();

        $('#adminDocPreviewTitle').text(title);
        $('#adminDocPreviewFilename').text(filename);
        $('#adminDocPreviewBody').html('<div class="py-5 text-muted"><div class="spinner-border text-success mb-2" role="status"></div><div>Loading document...</div></div>');

        const previewModal = bootstrap.Modal.getOrCreateInstance(document.getElementById('adminDocPreviewModal'));
        previewModal.show();

        try {
          const baseVehicleApi = (typeof PedalPalApi !== 'undefined' && PedalPalApi.VEHICLE_API_BASE)
            ? PedalPalApi.VEHICLE_API_BASE
            : 'http://localhost:8082/api';
          const token = typeof PedalPalApi !== 'undefined' ? PedalPalApi.getToken() : null;
          const resp = await fetch(`${baseVehicleApi}/admin/vehicles/${activeAdminVehicleId}/documents/${did}/file`, {
            headers: token ? { Authorization: `Bearer ${token}` } : {}
          });
          if (!resp.ok) throw new Error('Unable to load document file');
          const blob = await resp.blob();
          const mime = (blob.type || ctype || '').toLowerCase();
          if (activeAdminDocPreviewUrl) URL.revokeObjectURL(activeAdminDocPreviewUrl);
          activeAdminDocPreviewUrl = URL.createObjectURL(blob);

          $('#adminDocPreviewDownload').attr('href', activeAdminDocPreviewUrl).attr('download', filename);

          if (mime.includes('pdf') || filename.toLowerCase().endsWith('.pdf')) {
            $('#adminDocPreviewBody').html(`<iframe src="${activeAdminDocPreviewUrl}" class="w-100 rounded-3 border bg-white" style="height: 520px;" title="${title}"></iframe>`);
          } else {
            $('#adminDocPreviewBody').html(`<img src="${activeAdminDocPreviewUrl}" alt="${title}" class="img-fluid rounded-3 shadow-sm" style="max-height: 520px; object-fit: contain;">`);
          }
        } catch (err) {
          $('#adminDocPreviewBody').html('<div class="py-5 text-danger"><i class="bi bi-exclamation-circle fs-3 d-block mb-2"></i>Failed to load document preview.</div>');
        }
      });

      // View Vehicle Specs & RC Modal
      $(document).off('click', '.btn-view-bike-modal').on('click', '.btn-view-bike-modal', function (e) {
        e.preventDefault();
        const id = $(this).closest('.btn-view-bike-modal').data('id') || $(this).data('id');
        if (!id || id === 'undefined') return;
        const sourceList = (backendBikes && backendBikes.length > 0) ? backendBikes : PedalPalStorage.getBikes();
        const bike = sourceList.find(b => b.id == id);
        if (!bike) return;

        const imgPrefix = getImgPrefix();
        const imgSrc = (bike.image && (bike.image.startsWith('http') || bike.image.startsWith('data:') || bike.image.startsWith('blob:')))
          ? bike.image
          : (imgPrefix + (bike.image || 'images/bikes/honda-activa-6g-1.jpg'));
        $('#modalBikeTitle').text(bike.name);
        $('#modalBikePlate').text(bike.registrationNumber || 'MH-12-AK-4512');
        $('#modalBikeCategory').text(bike.category);
        $('#modalBikeFuel').text(bike.fuelType);
        $('#modalBikeRate').text(`₹${bike.pricePerDay}/day`);
        $('#modalBikeLocation').text(bike.location || 'Pune Hub');
        $('#modalBikeImage').attr('src', imgSrc);
        $('#modalBikeTrips').text(`${bike.totalTrips || 18} Trips`);
        $('#modalBikeRating').text(`★ ${bike.rating || 4.9} (${bike.reviewCount || 42} reviews)`);
        $('#modalBikeStatus').html(`
          <span class="admin-status-badge ${bike.isApproved ? 'status-active' : 'status-requested'}">
            ${bike.isApproved ? 'APPROVED & CATALOG LIVE' : 'PENDING ADMIN APPROVAL'}
          </span>
        `);

        const modalEl = document.getElementById('bikeInspectionModal');
        if (modalEl) {
          const bsModal = new bootstrap.Modal(modalEl);
          bsModal.show();
        }
      });
    },

    initBookings() {
      let currentStatusFilter = 'all';

      function updateBookingStats(bookings) {
        const total = bookings.length;
        const active = bookings.filter(b => {
          const s = (b.bookingStatus || '').toLowerCase();
          return s === 'ongoing' || s === 'active';
        }).length;
        const completed = bookings.filter(b => (b.bookingStatus || '').toLowerCase() === 'completed').length;
        const escrowSum = bookings
          .filter(b => {
            const s = (b.bookingStatus || '').toLowerCase();
            return s === 'ongoing' || s === 'active' || s === 'confirmed' || s === 'accepted';
          })
          .reduce((sum, b) => sum + (b.securityDeposit || 500), 0);

        $('#statBookingsTotal').text(total);
        $('#statBookingsActive').text(active);
        $('#statBookingsCompleted').text(completed);
        $('#statBookingsEscrow').text(`₹${escrowSum.toLocaleString('en-IN')}`);
      }

      function renderTable(searchTerm = '') {
        let bookings = [];
        const $tbody = $('#adminBookingsTbody');
        $tbody.empty();

        updateBookingStats(bookings);

        const filtered = bookings.filter(b => {
          // Status Filter
          if (currentStatusFilter !== 'all') {
            const s = (b.bookingStatus || '').toLowerCase();
            if (currentStatusFilter === 'active_ongoing') {
              if (s !== 'ongoing' && s !== 'active') return false;
            } else if (currentStatusFilter === 'cancelled_rejected') {
              if (s !== 'cancelled' && s !== 'rejected') return false;
            } else if (s !== currentStatusFilter.toLowerCase()) {
              return false;
            }
          }

          // Search term
          if (!searchTerm) return true;
          const q = searchTerm.toLowerCase();
          return (b.bookingReference || '').toLowerCase().includes(q) ||
                 (b.customerName || '').toLowerCase().includes(q) ||
                 (b.customerPhone || '').toLowerCase().includes(q) ||
                 (b.bikeName || '').toLowerCase().includes(q) ||
                 (b.ownerName || '').toLowerCase().includes(q) ||
                 (b.bookingStatus || '').toLowerCase().includes(q);
        });

        $('#bookingFilteredCount').text(filtered.length);

        if (filtered.length === 0) {
          $tbody.html(`
            <tr>
              <td colspan="7" class="text-center py-5 text-muted">
                <img src="../images/admin-empty-bookings.svg" alt="No booking records" width="130" height="90" class="d-block mx-auto mb-2">
                <div class="fw-bold text-dark">No booking records match your search or filter</div>
                <small>Try selecting "All Bookings" or clearing your search term.</small>
              </td>
            </tr>
          `);
          return;
        }

        filtered.forEach(b => {
          const s = (b.bookingStatus || 'Requested').toLowerCase();
          const pickupFormatted = (b.pickupDate || '').split('T')[0];
          const returnFormatted = (b.returnDate || '').split('T')[0];

          $tbody.append(`
            <tr id="admin-booking-row-${b.id}">
              <td>
                <div class="d-flex align-items-center gap-2">
                  <span class="badge" style="background-color: var(--admin-wash); color: var(--admin-primary); border: 1px solid var(--admin-wash-border); font-family: monospace; font-size: 12.8px; font-weight: 700; padding: 4px 8px;">
                    ${b.bookingReference}
                  </span>
                </div>
                <div class="text-muted small mt-1" style="font-size: 11.52px;">
                  <i class="bi bi-clock me-1"></i>${b.createdAt ? b.createdAt.split('T')[0] : pickupFormatted}
                </div>
              </td>
              <td>
                <div class="fw-bold text-dark" style="font-size: 13.76px;">${b.customerName || 'Customer'}</div>
                <div class="text-muted" style="font-size: 11.84px;">
                  <i class="bi bi-telephone me-1" style="color: var(--admin-accent);"></i>${b.customerPhone || 'N/A'}
                </div>
              </td>
              <td>
                <div class="fw-semibold text-dark" style="font-size: 13.44px;">${b.bikeName}</div>
                <div class="text-muted" style="font-size: 11.52px;">
                  Host: <span class="fw-medium text-dark">${b.ownerName || 'Pune Host'}</span>
                </div>
              </td>
              <td>
                <div class="text-dark fw-medium" style="font-size: 12.8px;">
                  <i class="bi bi-calendar-event me-1" style="color: var(--admin-accent);"></i>${pickupFormatted} &rarr; ${returnFormatted}
                </div>
                <div class="text-muted small" style="font-size: 11.52px;">
                  ${b.rentalDurationHours || 24} Hours Duration
                </div>
              </td>
              <td>
                <div class="fw-bold text-dark" style="font-size: 14.72px;">₹${(b.totalAmount || 0).toLocaleString('en-IN')}</div>
                <div class="text-muted" style="font-size: 11.2px;">
                  Deposit: ₹${b.securityDeposit || 500} Escrow
                </div>
              </td>
              <td>
                <span class="admin-status-badge status-${s}">
                  <span class="pulse-dot" style="width: 5px; height: 5px; border-radius: 50%; background: currentColor;"></span>
                  ${b.bookingStatus}
                </span>
              </td>
              <td class="text-end">
                <button class="btn btn-sm btn-admin-outline btn-admin-view-booking" data-id="${b.id}" style="font-size: 12.16px; height: 30px; padding: 2px 10px;" title="Audit contract and escrow deposit">
                  <i class="bi bi-eye me-1"></i>Audit Slip
                </button>
              </td>
            </tr>
          `);
        });
      }

      // Filter Handlers
      $('#adminBookingSearchInput').off('input').on('input', function () {
        renderTable($(this).val().trim());
      });

      $('.booking-status-filter-btn').off('click').on('click', function () {
        $('.booking-status-filter-btn').removeClass('active');
        $(this).addClass('active');
        currentStatusFilter = $(this).data('status');
        renderTable($('#adminBookingSearchInput').val().trim());
      });

      $('#adminBookingStatusDropdown').off('change').on('change', function () {
        currentStatusFilter = $(this).val();
        renderTable($('#adminBookingSearchInput').val().trim());
      });

      renderTable();

      // Scoped View Booking Audit Modal
      $(document).off('click', '.btn-admin-view-booking').on('click', '.btn-admin-view-booking', function (e) {
        e.preventDefault();
        const id = $(this).closest('.btn-admin-view-booking').data('id') || $(this).data('id');
        if (!id || id === 'undefined') return;

        const b = PedalPalStorage.getBookingById(id);
        if (!b) return;

        const s = (b.bookingStatus || 'Requested').toLowerCase();
        let escrowBadge = '<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle">Held in Escrow</span>';
        if (s === 'completed') {
          escrowBadge = '<span class="badge bg-success-subtle text-success border border-success-subtle">Refunded to Rider</span>';
        } else if (s === 'cancelled' || s === 'rejected') {
          escrowBadge = '<span class="badge bg-secondary-subtle text-secondary border">Reversed / Released</span>';
        }

        const platformShare = Math.round((b.rentAmount || 0) * 0.10);

        $('#adminModalBody').html(`
          <!-- Header Bar -->
          <div class="d-flex justify-content-between align-items-center mb-3 pb-3 border-bottom">
            <div>
              <span class="badge" style="background-color: var(--admin-wash); color: var(--admin-primary); border: 1px solid var(--admin-wash-border); font-family: monospace; font-size: 14.4px; font-weight: 700; padding: 4px 10px;">
                ${b.bookingReference}
              </span>
              <span class="admin-status-badge status-${s} ms-2">
                <span class="pulse-dot" style="width: 5px; height: 5px; border-radius: 50%; background: currentColor;"></span>
                ${b.bookingStatus}
              </span>
            </div>
            <div class="text-end text-muted small" style="font-size: 11.84px;">
              Contract Created: <span class="fw-bold text-dark">${b.createdAt ? b.createdAt.replace('T', ' ') : 'Pune Server'}</span>
            </div>
          </div>

          <!-- Parties Grid -->
          <div class="row g-2 mb-3">
            <div class="col-6">
              <div class="p-3 border rounded-3 bg-light h-100">
                <div class="text-muted d-block small mb-1" style="font-size: 11.52px; text-transform: uppercase; font-weight: 700; letter-spacing: 0.5px;">
                  <i class="bi bi-person me-1" style="color: var(--admin-primary);"></i>Rider Customer
                </div>
                <div class="fw-bold text-dark" style="font-size: 14.08px;">${b.customerName}</div>
                <div class="text-muted small" style="font-size: 12.16px;">Phone: <span class="fw-medium text-dark">${b.customerPhone}</span></div>
                <div class="text-muted small" style="font-size: 11.84px;">${b.customerEmail || 'rider@pedalpal.in'}</div>
                <div class="mt-2">
                  <span class="badge bg-success-subtle text-success border border-success-subtle" style="font-size: 10.88px;">
                    <i class="bi bi-shield-check me-1"></i>DL KYC Verified
                  </span>
                </div>
              </div>
            </div>
            <div class="col-6">
              <div class="p-3 border rounded-3 bg-light h-100">
                <div class="text-muted d-block small mb-1" style="font-size: 11.52px; text-transform: uppercase; font-weight: 700; letter-spacing: 0.5px;">
                  <i class="bi bi-shop me-1" style="color: var(--admin-accent);"></i>Host Workshop Partner
                </div>
                <div class="fw-bold text-dark" style="font-size: 14.08px;">${b.ownerName || 'Pune Fleet Host'}</div>
                <div class="text-muted small" style="font-size: 12.16px;">Phone: <span class="fw-medium text-dark">${b.ownerPhone || '9822012345'}</span></div>
                <div class="text-muted small" style="font-size: 11.84px;">Pune Region Hub</div>
                <div class="mt-2">
                  <span class="badge bg-primary-subtle text-primary border border-primary-subtle" style="font-size: 10.88px;">
                    <i class="bi bi-check2-circle me-1"></i>RTO Registered
                  </span>
                </div>
              </div>
            </div>
          </div>

          <!-- Vehicle & Window Details -->
          <div class="p-3 rounded-3 mb-3" style="background-color: var(--admin-wash); border: 1px solid var(--admin-wash-border);">
            <div class="d-flex justify-content-between align-items-center mb-1">
              <div>
                <span class="fw-bold text-dark" style="font-size: 14.08px;">${b.bikeName}</span>
                <span class="badge bg-light text-dark border ms-1" style="font-size: 11.2px;">${b.bikeCategory || 'Scooters'}</span>
              </div>
              <div class="fw-bold text-dark" style="font-size: 13.12px;">${b.rentalDurationHours || 24} Hours Window</div>
            </div>
            <div class="text-muted" style="font-size: 12.16px;">
              <i class="bi bi-calendar3 me-1" style="color: var(--admin-accent);"></i>
              Pickup: <span class="fw-semibold text-dark">${b.pickupDate ? b.pickupDate.replace('T', ' ') : 'N/A'}</span> &bull; 
              Return: <span class="fw-semibold text-dark">${b.returnDate ? b.returnDate.replace('T', ' ') : 'N/A'}</span>
            </div>
            <div class="text-muted mt-1" style="font-size: 12.16px;">
              <i class="bi bi-geo-alt me-1" style="color: var(--admin-accent);"></i>
              Mode: <span class="fw-semibold text-dark">${b.pickupType === 'doorstep' ? 'Doorstep Handover (' + (b.deliveryAddress || 'Pune City') + ')' : 'Self Pickup at Workshop Hub'}</span>
            </div>
          </div>

          <!-- Escrow Financial Settlement Table -->
          <div class="border rounded-3 p-3 bg-white">
            <div class="fw-bold text-dark mb-2" style="font-size: 13.12px; text-transform: uppercase; letter-spacing: 0.5px;">
              <i class="bi bi-cash-stack me-1" style="color: var(--admin-accent);"></i>Escrow &amp; Financial Breakdown
            </div>
            <div class="table-responsive">
              <table class="table table-sm table-borderless mb-0" style="font-size: 12.8px;">
                <tr>
                  <td class="text-muted">Vehicle Base Rental Tariff</td>
                  <td class="text-end fw-semibold text-dark">₹${b.rentAmount || 0}</td>
                </tr>
                <tr>
                  <td class="text-muted">Refundable Security Deposit</td>
                  <td class="text-end">
                    <span class="fw-semibold text-dark">₹${b.securityDeposit || 500}</span>
                    <span class="ms-1">${escrowBadge}</span>
                  </td>
                </tr>
                <tr>
                  <td class="text-muted">Doorstep Delivery / Logistics Fee</td>
                  <td class="text-end fw-semibold text-dark">₹${b.deliveryFee || 0}</td>
                </tr>
                <tr>
                  <td class="text-muted">GST &amp; Pune Municipal Taxes</td>
                  <td class="text-end fw-semibold text-dark">₹${b.taxes || 0}</td>
                </tr>
                <tr class="border-top">
                  <td class="fw-bold text-dark" style="font-size: 14.08px;">Gross Total Paid by Rider</td>
                  <td class="text-end fw-bold text-dark" style="font-size: 15.04px;">₹${(b.totalAmount || 0).toLocaleString('en-IN')}</td>
                </tr>
                <tr style="background-color: var(--admin-wash);">
                  <td class="text-muted small">Platform Margin (10% retained)</td>
                  <td class="text-end fw-semibold" style="color: var(--admin-primary); font-size: 12.48px;">₹${platformShare}</td>
                </tr>
                <tr>
                  <td class="text-muted small">Payment Channel</td>
                  <td class="text-end text-muted small">${b.paymentMethod || 'UPI Payment'} &bull; <span class="fw-bold text-success">${b.paymentStatus || 'Paid'}</span></td>
                </tr>
              </table>
            </div>
          </div>
        `);

        const modalEl = document.getElementById('adminBookingAuditModal');
        if (modalEl) {
          const bsModal = new bootstrap.Modal(modalEl);
          bsModal.show();
        }
      });
    },

    async initReports() {
      const imgPrefix = getImgPrefix();
      const $topBikesList = $('#topBikesReportList');

      // Financials remain ₹0 until Booking Service is connected
      const zeroMoney = '₹0';
      if ($('#reportGmv').length) $('#reportGmv').text(zeroMoney);
      if ($('#reportCommission').length) $('#reportCommission').text(zeroMoney);
      if ($('#reportDisbursed').length) $('#reportDisbursed').text(zeroMoney);
      if ($('#reportEscrow').length) $('#reportEscrow').text(zeroMoney);
      if ($('#reportSummaryGmv').length) $('#reportSummaryGmv').text(zeroMoney);
      if ($('#reportSummaryCommission').length) $('#reportSummaryCommission').text(zeroMoney);
      if ($('#reportSummaryDisbursed').length) $('#reportSummaryDisbursed').text(zeroMoney);
      if ($('#reportSummaryEscrow').length) $('#reportSummaryEscrow').text(zeroMoney);

      if ($topBikesList.length) {
        $topBikesList.html('<li class="list-group-item py-3 px-0 bg-transparent text-muted small">Loading live fleet from Vehicle Service...</li>');
        try {
          const res = await PedalPalApi.vehicleRequest('/admin/vehicles?page=0&size=10&sortBy=createdAt&direction=desc');
          const pageData = res && res.ok ? res.data : null;
          const summaryList = (pageData && Array.isArray(pageData.content)) ? pageData.content : [];
          const detailedBikes = await Promise.all(summaryList.slice(0, 5).map(async (v) => {
            try {
              const fullRes = await PedalPalApi.vehicleRequest(`/admin/vehicles/${v.id}`);
              return (fullRes && fullRes.ok && fullRes.data) ? fullRes.data : v;
            } catch (_) {
              return v;
            }
          }));

          $topBikesList.empty();
          if (detailedBikes.length === 0) {
            $topBikesList.html('<li class="list-group-item py-3 px-0 bg-transparent text-muted small">No registered vehicles found in Vehicle Service yet.</li>');
            return;
          }

          const rankBadges = ['🥇', '🥈', '🥉', '#4', '#5'];
          for (let index = 0; index < detailedBikes.length; index++) {
            const b = detailedBikes[index];
            const photos = Array.isArray(b.photos) ? b.photos : [];
            const primaryPhoto = photos.find(p => p.primaryPhoto) || photos[0];
            const dailyPrice = b.pricing && b.pricing.dailyPrice != null ? `₹${b.pricing.dailyPrice}/day` : '—';
            const imgId = `reportBikeImg_${b.id}`;
            $topBikesList.append(`
              <li class="list-group-item d-flex justify-content-between align-items-center py-3 px-0 border-bottom bg-transparent">
                <div class="d-flex align-items-center gap-3">
                  <span class="fw-bold" style="font-size: 17.6px; width: 28px; text-align: center;">${rankBadges[index] || '#' + (index + 1)}</span>
                  <img id="${imgId}" src="${imgPrefix}images/avatars/default-user.svg" alt="${b.name}" class="rounded border" width="48" height="34" style="object-fit: cover;">
                  <div>
                    <h6 class="fw-bold text-dark mb-0" style="font-size: 14.08px;">${b.name}</h6>
                    <small class="text-muted" style="font-size: 11.84px;">${b.category || 'TWO-WHEELER'} • <i class="bi bi-geo-alt" style="color: var(--admin-accent);"></i>${b.area || ''}, ${b.city || 'Pune'}</small>
                  </div>
                </div>
                <div class="text-end">
                  <span class="badge" style="background-color: var(--admin-wash); color: var(--admin-primary); border: 1px solid var(--admin-wash-border); font-size: 12.48px; font-weight: 700; padding: 4px 10px;">
                    0 Trips
                  </span>
                  <div class="text-muted small mt-1" style="font-size: 11.2px;">${dailyPrice}</div>
                </div>
              </li>
            `);
            if (primaryPhoto && primaryPhoto.id) {
              fetchAdminPhotoUrl(b.id, primaryPhoto.id).then((blobUrl) => {
                if (blobUrl) $(`#${imgId}`).attr('src', blobUrl);
              });
            }
          }
        } catch (err) {
          $topBikesList.html('<li class="list-group-item py-3 px-0 bg-transparent text-danger small">Could not load live fleet from Vehicle Service (port 8082).</li>');
        }
      }
    }
  };
})();

window.PedalPalAdmin = Admin;

$(document).ready(async function () {
  var $drawerBadge = $('#adminDrawerPendingBadge');
  if (!$drawerBadge.length) return;

  function setDrawerBadge(n) {
    var count = parseInt(n, 10) || 0;
    $drawerBadge.text(count);
    $drawerBadge.toggle(count > 0);
  }

  var existingEl = document.getElementById('adminPendingBadgeCount') || document.getElementById('statBikePending');
  if (existingEl) {
    setDrawerBadge($(existingEl).text().trim());
    if (typeof MutationObserver !== 'undefined') {
      new MutationObserver(function () {
        setDrawerBadge($(existingEl).text().trim());
      }).observe(existingEl, { childList: true, characterData: true, subtree: true });
    }
  }

  try {
    if (window.PedalPalApi && typeof PedalPalApi.getAllVehiclesAdmin === 'function') {
      var list = await PedalPalApi.getAllVehiclesAdmin();
      if (Array.isArray(list)) {
        var pending = list.filter(function (v) {
          var st = String(v.approvalStatus || '').toUpperCase();
          return st === 'PENDING' || v.isApproved === false;
        }).length;
        setDrawerBadge(pending);
        return;
      }
    }
    if (window.PedalPalStorage && typeof PedalPalStorage.getBikes === 'function') {
      var bikes = PedalPalStorage.getBikes() || [];
      var pendingLocal = bikes.filter(function (b) { return b.isApproved === false; }).length;
      setDrawerBadge(pendingLocal);
    }
  } catch (e) { /* silent fallback */ }
});
