/**
 * PedalPal Wishlist Controller (js/wishlist.js)
 */

const Wishlist = (function () {
  function getPathPrefix() {
    return window.location.pathname.includes('/pages/') ? '' : 'pages/';
  }

  function getImgPrefix() {
    return window.location.pathname.includes('/pages/') ? '../' : '';
  }

  async function resolveWishlistBike(id) {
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
          category: v.category,
          location: [v.area, v.city].filter(Boolean).join(', ') || 'Pune',
          pricePerDay: v.pricing && v.pricing.dailyPrice != null ? v.pricing.dailyPrice : 349,
          rating: '4.9',
          image: photoUrl
        };
      }
    }
    return PedalPalStorage.getBikeById(id);
  }

  return {
    async renderWishlistGrid(containerId) {
      const $container = $(containerId);
      if (!$container.length) return;

      const wishlistIds = PedalPalStorage.getWishlist();
      const resolved = await Promise.all(wishlistIds.map(id => resolveWishlistBike(id)));
      const bikes = resolved.filter(b => b !== null);
      const prefix = getPathPrefix();
      const imgPrefix = getImgPrefix();

      $container.empty();

      if (bikes.length === 0) {
        $container.html(`
          <div class="col-12">
            <div class="empty-state-card my-5">
              <div class="empty-state-icon"><i class="bi bi-heart"></i></div>
              <h4 class="fw-bold">Your Wishlist is Empty</h4>
              <p class="text-muted">Save your favorite bikes and scooters while browsing so you can book them anytime.</p>
              <a href="${prefix}bikes.html" class="btn btn-pedal-primary"><i class="bi bi-bicycle"></i> Explore Bikes in Pune</a>
            </div>
          </div>
        `);
        return;
      }

      bikes.forEach(bike => {
        const cardHtml = `
          <div class="col-12 col-md-6 col-lg-4 mb-4" id="wishlist-item-${bike.id}">
            <div class="pedal-card bike-card h-100 d-flex flex-column bg-white border shadow-sm">
              <div class="bike-card-img-wrap position-relative bg-light rounded-top-4" style="height: 190px; overflow: hidden; display: flex; align-items: center; justify-content: center;">
                <span class="badge-catalog-pill position-absolute top-0 start-0 m-3" style="font-size: 0.68rem; z-index: 2;">
                  <span class="catalog-dot"></span> VERIFIED
                </span>
                <button type="button" class="btn btn-sm btn-light rounded-circle shadow-sm position-absolute top-0 end-0 m-3 btn-remove-wishlist" data-id="${bike.id}" title="Remove from wishlist" style="width: 34px; height: 34px; z-index: 2; color: #ef4444; border: 1px solid #fee2e2;">
                  <i class="bi bi-heart-fill"></i>
                </button>
                <img src="${(bike.image && (bike.image.startsWith('http') || bike.image.startsWith('data:'))) ? bike.image : (imgPrefix + bike.image)}" alt="${bike.name}" class="img-fluid p-3" style="max-height: 100%; object-fit: contain;" loading="lazy">
              </div>
              <div class="bike-card-body p-4 d-flex flex-column flex-grow-1 justify-content-between">
                <div>
                  <div class="d-flex justify-content-between align-items-center mb-2">
                    <span class="badge bg-light text-secondary border fw-bold px-2 py-1 rounded-pill small">${bike.category}</span>
                    <span class="text-warning fw-bold small"><i class="bi bi-star-fill text-warning me-1"></i>${bike.rating}</span>
                  </div>
                  <h5 class="fw-bold mb-1 text-dark">${bike.name}</h5>
                  <p class="text-muted small mb-3"><i class="bi bi-geo-alt text-teal me-1"></i>${bike.location}, Pune</p>

                  <div class="p-2 px-3 bg-light rounded-3 mb-3 d-flex justify-content-between align-items-baseline border">
                    <div>
                      <span class="fs-4 fw-bold text-teal">₹${bike.pricePerDay}</span>
                      <span class="text-muted small fw-bold">/ day</span>
                    </div>
                    <span class="text-success small fw-bold"><i class="bi bi-shield-check me-1"></i>₹${bike.securityDeposit || 500} dep.</span>
                  </div>
                </div>

                <div class="d-flex gap-2 pt-2 border-top">
                  <a href="${prefix}bike-details.html?id=${bike.id}" class="btn btn-sm btn-pedal-outline w-50 py-2">
                    <i class="bi bi-info-circle me-1"></i> Details
                  </a>
                  <a href="${prefix}booking.html?id=${bike.id}" class="btn btn-sm btn-pedal-accent w-50 py-2 ${!bike.isAvailable ? 'disabled' : ''}">
                    <i class="bi bi-calendar-check me-1"></i> Book Now
                  </a>
                </div>
              </div>
            </div>
          </div>
        `;
        $container.append(cardHtml);
      });
    }
  };
})();

window.PedalPalWishlist = Wishlist;
