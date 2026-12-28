/**
 * PedalPal Bike Comparison Controller (js/comparison.js)
 * Compares up to 3 bikes side-by-side with clear differentiation.
 */

const Comparison = (function () {
  function getPathPrefix() {
    return window.location.pathname.includes('/pages/') ? '' : 'pages/';
  }

  function getImgPrefix() {
    return window.location.pathname.includes('/pages/') ? '../' : '';
  }

  async function resolveCompareBike(id) {
    if (/^\d+$/.test(String(id || '')) && typeof PedalPalApi !== 'undefined' && PedalPalApi.vehicleRequest) {
      const res = await PedalPalApi.vehicleRequest(`/vehicles/${id}`);
      if (res.ok && res.data) {
        const v = res.data;
        const photos = Array.isArray(v.photos) ? v.photos : [];
        const primary = photos.find(p => p.primaryPhoto) || photos[0];
        const photoUrl = (primary && primary.id)
          ? `http://localhost:8082/api/vehicles/${v.id}/photos/${primary.id}/file`
          : 'images/bikes/honda-activa-6g-1.jpg';
        return {
          id: v.id,
          name: v.name || `${v.brand || ''} ${v.model || ''}`.trim(),
          brand: v.brand || '',
          model: v.model || '',
          seatingCapacity: v.seatingCapacity || 2,
          category: v.category,
          fuelType: v.fuelType === 'ELECTRIC' ? 'Electric' : (v.fuelType || 'Petrol'),
          transmission: v.transmission || 'Automatic',
          mileageOrRange: v.evSpecification && v.evSpecification.estimatedRangeKm
            ? `${v.evSpecification.estimatedRangeKm} km range`
            : (v.mileageKmpl ? `${v.mileageKmpl} km/l` : 'Pune Verified'),
          location: [v.area, v.city].filter(Boolean).join(', ') || 'Pune',
          pricePerHour: v.pricing && v.pricing.hourlyPrice != null ? v.pricing.hourlyPrice : 45,
          pricePerDay: v.pricing && v.pricing.dailyPrice != null ? v.pricing.dailyPrice : 349,
          pricePerWeek: v.pricing && v.pricing.weeklyPrice != null ? v.pricing.weeklyPrice : 2099,
          securityDeposit: v.pricing && v.pricing.securityDeposit != null ? v.pricing.securityDeposit : 500,
          rating: '4.9',
          reviewCount: 0,
          features: Array.isArray(v.features) ? v.features : [],
          image: photoUrl
        };
      }
    }
    return PedalPalStorage.getBikeById(id);
  }

  return {
    async renderComparisonMatrix(containerId) {
      const $container = $(containerId);
      if (!$container.length) return;

      const compareIds = PedalPalStorage.getCompareList();
      const resolved = await Promise.all(compareIds.map(id => resolveCompareBike(id)));
      const bikes = resolved.filter(b => b !== null);
      const prefix = getPathPrefix();
      const imgPrefix = getImgPrefix();

      if (bikes.length === 0) {
        $container.html(`
          <div class="empty-state-card my-5 text-center p-5">
            <div class="empty-state-icon mx-auto mb-3"><i class="bi bi-arrow-left-right"></i></div>
            <h4 class="fw-bold mb-2">No Two-Wheelers Selected for Comparison</h4>
            <p class="text-muted mb-4" style="max-width: 540px; margin: 0 auto;">Browse our verified Pune two-wheelers and tap "Add to Compare" on any 2 or 3 vehicles to inspect pricing, mileage, and specs side-by-side.</p>
            <div class="d-flex justify-content-center gap-2 flex-wrap">
              <a href="${prefix}bikes.html" class="btn btn-pedal-accent px-4 py-2">
                <i class="bi bi-search me-1"></i> Explore Bikes Catalog
              </a>
            </div>
          </div>
        `);
        return;
      }

      const maxWrapWidth = 'width: 100%;';
      const colWidthStyle = bikes.length === 1
        ? 'width: calc(100% - 200px);'
        : bikes.length === 2
          ? 'width: calc(50% - 100px);'
          : 'width: calc(33.333% - 67px);';

      let headerCols = '';
      let catFuelCols = '';
      let transCols = '';
      let rangeCols = '';
      let seatCols = '';
      let ratingCols = '';
      let locCols = '';

      bikes.forEach(bike => {
        headerCols += `
          <th class="compare-bike-col-head" style="${colWidthStyle}">
            <div class="compare-bike-summary-card">
              <button class="btn btn-sm rounded-circle btn-remove-compare" data-id="${bike.id}" title="Remove from comparison">
                <i class="bi bi-x"></i>
              </button>
              <div class="compare-bike-thumb-box">
                <img src="${(bike.image && (bike.image.startsWith('http') || bike.image.startsWith('data:'))) ? bike.image : (imgPrefix + bike.image)}" alt="${bike.name}" class="compare-bike-thumb-img">
              </div>
              <div class="fw-bold text-dark fs-6 text-truncate mb-0" title="${bike.name}">${bike.name}</div>
              <div class="text-muted small text-truncate mb-2">${bike.brand} ${bike.model}</div>
              
              <div class="compare-price-pill-row mb-2">
                <span class="fs-5 fw-bold text-terracotta">₹${bike.pricePerDay}</span>
                <span class="text-muted small fw-normal">/day</span>
                <span class="badge bg-success-subtle text-success ms-1 small fw-semibold">₹${bike.securityDeposit || 500} dep.</span>
              </div>

              <a href="${prefix}booking.html?id=${bike.id}" class="btn btn-sm btn-pedal-accent w-100 fw-bold py-1 ${!bike.isAvailable ? 'disabled' : ''}">
                <i class="bi bi-calendar-check me-1"></i> Book Now
              </a>
            </div>
          </th>
        `;

        catFuelCols += `
          <td class="text-center">
            <span class="badge bg-light text-secondary border me-1">${bike.category}</span>
            <span class="badge ${bike.fuelType === 'Electric' ? 'bg-success-subtle text-success border border-success-subtle' : 'bg-warning-subtle text-warning-emphasis border border-warning-subtle'}">${bike.fuelType}</span>
          </td>
        `;

        transCols += `<td class="text-center fw-medium text-dark">${bike.transmission}</td>`;
        rangeCols += `<td class="text-center fw-bold text-dark">${bike.mileageOrRange}</td>`;
        seatCols += `<td class="text-center text-dark">${bike.seatingCapacity} Persons <span class="badge bg-light text-muted border small ms-1">Helmet Free</span></td>`;
        ratingCols += `<td class="text-center text-warning fw-bold">★ ${bike.rating} <span class="text-muted small fw-normal">(${bike.reviewCount || 40} reviews)</span></td>`;
        locCols += `<td class="text-center text-secondary small"><i class="bi bi-geo-alt text-terracotta me-1"></i>${bike.location}</td>`;
      });

      let mobileBikeCards = '';
      const mobileSpecRows = [
        { label: 'Vehicle Class', values: [] },
        { label: 'Transmission', values: [] },
        { label: 'Mileage / Range', values: [] },
        { label: 'Seating & Safety', values: [] },
        { label: 'Rider Rating', values: [] },
        { label: 'Pickup Area', values: [] }
      ];

      bikes.forEach(bike => {
        const bikeImg = (bike.image && (bike.image.startsWith('http') || bike.image.startsWith('data:'))) ? bike.image : (imgPrefix + bike.image);
        const fuelBadgeClass = bike.fuelType === 'Electric'
          ? 'bg-success-subtle text-success border border-success-subtle'
          : 'bg-warning-subtle text-warning-emphasis border border-warning-subtle';

        mobileBikeCards += `
          <div class="mobile-compare-bike-card">
            <button type="button" class="btn btn-sm rounded-circle btn-remove-compare mobile-compare-remove" data-id="${bike.id}" title="Remove from comparison">
              <i class="bi bi-x"></i>
            </button>
            <div class="mobile-compare-bike-thumb">
              <img src="${bikeImg}" alt="${bike.name}">
            </div>
            <div class="mobile-compare-bike-info">
              <div class="fw-bold text-dark mobile-compare-bike-title" title="${bike.name}">${bike.name}</div>
              <div class="text-muted mobile-compare-bike-sub">${bike.brand} ${bike.model}</div>
              <div class="d-flex align-items-center flex-wrap gap-2 mt-1 mb-2">
                <span class="fw-bold text-terracotta mobile-compare-price">₹${bike.pricePerDay}<small class="text-muted fw-normal">/day</small></span>
                <span class="badge bg-success-subtle text-success mobile-compare-dep">₹${bike.securityDeposit || 500} dep.</span>
              </div>
              <a href="${prefix}booking.html?id=${bike.id}" class="btn btn-sm btn-pedal-accent fw-bold px-3 py-1 rounded-pill ${!bike.isAvailable ? 'disabled' : ''}">
                <i class="bi bi-calendar-check me-1"></i> Book Now
              </a>
            </div>
          </div>
        `;

        mobileSpecRows[0].values.push({
          name: bike.name,
          html: `<span class="badge bg-light text-secondary border">${bike.category}</span><span class="badge ${fuelBadgeClass}">${bike.fuelType}</span>`
        });
        mobileSpecRows[1].values.push({ name: bike.name, html: `<span class="fw-semibold text-dark">${bike.transmission}</span>` });
        mobileSpecRows[2].values.push({ name: bike.name, html: `<span class="fw-bold text-dark">${bike.mileageOrRange}</span>` });
        mobileSpecRows[3].values.push({
          name: bike.name,
          html: `<span class="text-dark">${bike.seatingCapacity} Persons</span><span class="badge bg-light text-muted border mt-1">Helmet Free</span>`
        });
        mobileSpecRows[4].values.push({
          name: bike.name,
          html: `<span class="text-warning fw-bold">★ ${bike.rating}</span> <span class="text-muted">(${bike.reviewCount || 40})</span>`
        });
        mobileSpecRows[5].values.push({
          name: bike.name,
          html: `<span class="text-secondary"><i class="bi bi-geo-alt text-terracotta me-1"></i>${bike.location}</span>`
        });
      });

      const mobileSpecsHtml = mobileSpecRows.map(row => `
        <div class="mobile-compare-spec-card">
          <div class="mobile-compare-spec-head">${row.label}</div>
          <div class="mobile-compare-spec-grid cols-${bikes.length}">
            ${row.values.map(v => `
              <div class="mobile-compare-spec-cell">
                <div class="mobile-compare-cell-bike text-truncate" title="${v.name}">${v.name}</div>
                <div class="mobile-compare-cell-val">${v.html}</div>
              </div>
            `).join('')}
          </div>
        </div>
      `).join('');

      const tableHtml = `
        <div style="${maxWrapWidth} margin: 0 auto;">
          <!-- Desktop / Tablet Side-by-Side Table -->
          <div class="d-none d-md-block table-responsive bg-white rounded-4 border p-2 p-md-3 mb-3 compare-table-wrap">
            <table class="table table-bordered align-middle compare-matrix-table mb-0">
              <thead>
                <tr>
                  <th class="compare-label-col">
                    <div class="text-muted small fw-bold text-uppercase mb-1">Comparison</div>
                    <div class="fw-bold text-dark fs-6">${bikes.length} Vehicles</div>
                    <span class="badge bg-light text-secondary border mt-1 small">Side-by-Side</span>
                  </th>
                  ${headerCols}
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td class="compare-label-col">Vehicle Class</td>
                  ${catFuelCols}
                </tr>
                <tr>
                  <td class="compare-label-col">Transmission</td>
                  ${transCols}
                </tr>
                <tr>
                  <td class="compare-label-col">Mileage / Range</td>
                  ${rangeCols}
                </tr>
                <tr>
                  <td class="compare-label-col">Seating &amp; Safety</td>
                  ${seatCols}
                </tr>
                <tr>
                  <td class="compare-label-col">Rider Rating</td>
                  ${ratingCols}
                </tr>
                <tr>
                  <td class="compare-label-col">Pickup Area</td>
                  ${locCols}
                </tr>
              </tbody>
            </table>
          </div>

          <!-- Mobile Spec-by-Spec Compare View -->
          <div class="d-md-none mobile-compare-view mb-3">
            <div class="mobile-compare-bikes mb-3">
              ${mobileBikeCards}
            </div>
            <div class="mobile-compare-specs">
              ${mobileSpecsHtml}
            </div>
          </div>

          <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 px-1 mobile-compare-actions">
            <button type="button" class="btn btn-sm btn-outline-danger" id="btnClearCompare">
              <i class="bi bi-trash me-1"></i> Clear Comparison List
            </button>
            <a href="${prefix}bikes.html" class="btn btn-sm btn-pedal-outline">
              <i class="bi bi-plus-circle me-1"></i> Add Another Bike (Max 3)
            </a>
          </div>
        </div>
      `;

      $container.html(tableHtml);

      $('#btnClearCompare').off('click').on('click', function () {
        PedalPalStorage.clearCompareList();
        PedalPalComparison.renderComparisonMatrix(containerId);
        if (window.PedalPalNotifications) {
          PedalPalNotifications.showToast('Comparison cleared.', 'info');
        }
      });
    }
  };
})();

window.PedalPalComparison = Comparison;
