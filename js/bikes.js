/**
 * PedalPal Bike Catalog & Details Controller (js/bikes.js)
 * Manages bike card rendering, search, multi-attribute filtering,
 * sorting, and dynamic bike detail loading.
 */

const Bikes = (function () {
  let carouselTimer = null;

  function getPathPrefix() {
    return window.location.pathname.includes('/pages/') ? '' : 'pages/';
  }

  function getImgPrefix() {
    return window.location.pathname.includes('/pages/') ? '../' : '';
  }

  function goToSlide($carousel, targetIndex) {
    const $slides = $carousel.find('.bike-carousel-slide');
    const $dots = $carousel.find('.bike-carousel-dot');
    const total = $slides.length;
    if (total <= 1) return;

    let nextIndex = targetIndex;
    if (nextIndex >= total) nextIndex = 0;
    if (nextIndex < 0) nextIndex = total - 1;

    $slides.removeClass('active').eq(nextIndex).addClass('active');
    $dots.removeClass('active').eq(nextIndex).addClass('active');
  }

  function startAutoCarousels() {
    if (carouselTimer) clearInterval(carouselTimer);

    // Auto rotate every 4 seconds (4000ms)
    carouselTimer = setInterval(function () {
      $('.bike-card-carousel').each(function () {
        const $carousel = $(this);
        // Pause auto-rotation when user is hovering over the card
        if ($carousel.closest('.bike-card').is(':hover')) return;

        const $slides = $carousel.find('.bike-carousel-slide');
        if ($slides.length <= 1) return;

        const currentIndex = $slides.filter('.active').data('index') || 0;
        goToSlide($carousel, currentIndex + 1);
      });
    }, 4000);
  }

  function initCarouselEvents() {
    // Arrow navigation clicks (< and >)
    $(document).off('click', '.bike-carousel-nav').on('click', '.bike-carousel-nav', function (e) {
      e.preventDefault();
      e.stopPropagation();
      const $btn = $(this);
      const $carousel = $btn.closest('.bike-card-carousel');
      const dir = $btn.data('dir');
      const currentIndex = $carousel.find('.bike-carousel-slide.active').data('index') || 0;
      const nextIndex = dir === 'next' ? currentIndex + 1 : currentIndex - 1;
      goToSlide($carousel, nextIndex);
    });

    // Dot navigation clicks
    $(document).off('click', '.bike-carousel-dot').on('click', '.bike-carousel-dot', function (e) {
      e.preventDefault();
      e.stopPropagation();
      const $dot = $(this);
      const $carousel = $dot.closest('.bike-card-carousel');
      const targetIndex = parseInt($dot.data('index'), 10);
      goToSlide($carousel, targetIndex);
    });
  }

  function renderBikeCard(bike) {
    const isSaved = PedalPalStorage.isInWishlist(bike.id);
    const prefix = getPathPrefix();
    const imgPrefix = getImgPrefix();

    const evBadge = bike.fuelType === 'Electric'
      ? `<span class="bike-spec-pill" style="background:#ecfdf5; color:#065f46;"><i class="bi bi-lightning-charge-fill text-success"></i> ${bike.mileageOrRange}</span>`
      : `<span class="bike-spec-pill"><i class="bi bi-fuel-pump-fill text-warning"></i> ${bike.mileageOrRange}</span>`;

    const availBadge = bike.isAvailable
      ? `<span class="badge-status-pill available"><span class="pulse-dot-sm"></span> Available</span>`
      : `<span class="badge-status-pill booked">Reserved</span>`;

    // Multi-angle images
    const bikeImages = Array.isArray(bike.images) && bike.images.length > 0
      ? bike.images
      : (Array.isArray(bike.additionalImages) && bike.additionalImages.length > 0
          ? bike.additionalImages
          : [bike.image]);

    function resolveImg(img) {
      if (!img) return '';
      if (img.startsWith('data:') || img.startsWith('http://') || img.startsWith('https://')) {
        return img;
      }
      return imgPrefix + img;
    }

    // Slides
    const slidesHtml = bikeImages.map((img, idx) => `
      <div class="bike-carousel-slide ${idx === 0 ? 'active' : ''}" data-index="${idx}">
        <img src="${resolveImg(img)}" alt="${bike.name} - View ${idx + 1}" loading="lazy">
      </div>
    `).join('');

    // Dots
    const dotsHtml = bikeImages.length > 1 ? `
      <div class="bike-carousel-dots">
        ${bikeImages.map((_, idx) => `
          <button type="button" class="bike-carousel-dot ${idx === 0 ? 'active' : ''}" data-index="${idx}" aria-label="Angle ${idx + 1}"></button>
        `).join('')}
      </div>
    ` : '';

    // Arrows
    const navButtonsHtml = bikeImages.length > 1 ? `
      <button type="button" class="bike-carousel-nav prev" data-dir="prev" aria-label="Previous Angle">
        <i class="bi bi-chevron-left"></i>
      </button>
      <button type="button" class="bike-carousel-nav next" data-dir="next" aria-label="Next Angle">
        <i class="bi bi-chevron-right"></i>
      </button>
    ` : '';

    const categoryIcon = bike.category.toLowerCase().includes('scooter') ? 'bi-scooter' : 'bi-bicycle';
    const categoryLabel = bike.category.toLowerCase().includes('scooter') ? 'Scooter' : 'Bike';

    return `
      <div class="col-12 col-md-6 col-lg-4 mb-4">
        <div class="pedal-card bike-card h-100 d-flex flex-column">
          <!-- Motoshare Style Multi-Angle Carousel -->
          <div class="bike-card-img-wrap bike-card-carousel" data-bike-id="${bike.id}">
            <div class="bike-carousel-slides">
              ${slidesHtml}
            </div>

            <!-- Top Left: Catalog Badge -->
            <div class="bike-card-badge-top-left">
              <span class="badge-catalog-pill">
                <span class="catalog-dot"></span> ${bike.category}
              </span>
            </div>

            <!-- Top Right: Availability & Wishlist -->
            <div style="position: absolute; top: 10px; right: 10px; z-index: 5; display: flex; align-items: center; gap: 6px;">
              ${availBadge}
              <button type="button" class="bike-card-wishlist-btn position-static ${isSaved ? 'active' : ''}" data-id="${bike.id}" title="${isSaved ? 'Remove from wishlist' : 'Save to wishlist'}">
                <i class="bi ${isSaved ? 'bi-heart-fill' : 'bi-heart'}"></i>
              </button>
            </div>

            <!-- Bottom Left: Category Pill -->
            <div class="bike-card-badge-bottom-left">
              <span class="badge-vehicle-pill">
                <i class="bi ${categoryIcon}"></i> ${categoryLabel}
              </span>
            </div>

            <!-- Navigation Arrows (< and >) -->
            ${navButtonsHtml}

            <!-- Bottom Center Dots -->
            ${dotsHtml}
          </div>

          <div class="bike-card-body d-flex flex-column flex-grow-1 p-3">
            <div class="mb-3">
              <div class="d-flex justify-content-between align-items-center mb-1">
                <span class="text-muted small fw-semibold"><i class="bi bi-geo-alt text-teal me-1"></i>${bike.location}</span>
                <span class="text-warning small fw-bold"><i class="bi bi-star-fill"></i> ${bike.rating}</span>
              </div>

              <h4 class="bike-card-title text-truncate mb-2" title="${bike.name}">${bike.name}</h4>

              <div class="d-flex align-items-baseline justify-content-between">
                <div>
                  <span class="price-val">₹${bike.pricePerDay}</span>
                  <span class="text-muted small fw-bold">/ day</span>
                </div>
                ${evBadge}
              </div>
            </div>

            <div class="mt-auto pt-2 border-top">
              <div class="d-flex gap-2">
                <a href="${prefix}bike-details.html?id=${bike.id}" class="btn btn-sm btn-pedal-outline w-50 py-2" style="font-size: 13.6px;">
                  <i class="bi bi-info-circle"></i> Details
                </a>
                <a href="${prefix}booking.html?id=${bike.id}" class="btn btn-sm w-50 py-2 rounded-pill fw-semibold ${!bike.isAvailable ? 'disabled' : ''}" style="font-size: 13.6px; background-color: #1e293b; color: #ffffff; border: 1px solid #1e293b;">
                  <i class="bi bi-calendar-check me-1"></i> Book Now
                </a>
              </div>

              <button type="button" class="btn btn-sm btn-light border w-100 text-muted mt-2 py-1 btn-add-compare" data-id="${bike.id}" style="font-size: 12.8px;">
                <i class="bi bi-arrow-left-right me-1"></i> Add to Compare
              </button>
            </div>
          </div>
        </div>
      </div>
    `;
  }

  function mapCategoryToBackend(cat) {
    if (!cat || cat === 'all') return undefined;
    const map = {
      'Scooters': 'SCOOTER',
      'Petrol Scooters': 'SCOOTER',
      'Motorcycles': 'MOTORCYCLE',
      'Electric Scooters': 'ELECTRIC_SCOOTER',
      'Electric Bikes': 'ELECTRIC_BIKE'
    };
    return map[cat] || cat.toUpperCase().replace(/\s+/g, '_');
  }

  function mapBackendSummaryToCard(v) {
    const imgUrl = v.primaryPhotoUrl
      ? `http://localhost:8082${v.primaryPhotoUrl}`
      : 'images/bikes/honda-activa-6g.svg';
    return {
      id: v.id,
      name: v.name || `${v.brand || ''} ${v.model || ''}`.trim(),
      category: v.category,
      fuelType: v.fuelType === 'ELECTRIC' ? 'Electric' : (v.fuelType || 'Petrol'),
      transmission: v.transmission || 'Automatic',
      location: [v.area, v.city].filter(Boolean).join(', ') || 'Pune',
      pricePerHour: v.hourlyPrice != null ? v.hourlyPrice : 45,
      pricePerDay: v.dailyPrice != null ? v.dailyPrice : 349,
      securityDeposit: v.securityDeposit != null ? v.securityDeposit : 500,
      mileageOrRange: v.estimatedRangeKm ? `${v.estimatedRangeKm} km range` : 'Pune Verified',
      image: imgUrl,
      images: [imgUrl],
      rating: '4.9',
      reviewCount: 0,
      totalTrips: 0,
      isAvailable: true,
      isApproved: !!v.verifiedBadge
    };
  }

  return {
    async renderGrid(containerId, filters = {}, sortOption = 'default') {
      const $container = $(containerId);
      if (!$container.length) return;

      const currentUser = (typeof PedalPalAuth !== 'undefined' && PedalPalAuth.getCurrentUser)
        ? PedalPalAuth.getCurrentUser()
        : null;
      const isCustomerLoggedIn = !!(
        currentUser &&
        currentUser.role === 'customer' &&
        typeof PedalPalApi !== 'undefined' &&
        PedalPalApi.getToken()
      );

      let backendBikes = null;

      if (typeof PedalPalApi !== 'undefined' && PedalPalApi.vehicleRequest) {
        const params = new URLSearchParams({ size: '50' });
        if (filters.location && filters.location !== 'all') params.append('area', filters.location);
        const mappedCat = mapCategoryToBackend(filters.category);
        if (mappedCat) params.append('category', mappedCat);
        if (filters.fuel && filters.fuel !== 'all') params.append('fuelType', String(filters.fuel).toUpperCase());
        if (filters.transmission && filters.transmission !== 'all') params.append('transmission', String(filters.transmission).toUpperCase());
        if (filters.maxPrice) params.append('maxDailyPrice', String(filters.maxPrice));
        if (filters.minRangeKm) params.append('minRangeKm', String(filters.minRangeKm));
        if (sortOption === 'price_asc') {
          params.append('sortBy', 'dailyPrice');
          params.append('direction', 'asc');
        } else if (sortOption === 'price_desc') {
          params.append('sortBy', 'dailyPrice');
          params.append('direction', 'desc');
        }

        const res = await PedalPalApi.vehicleRequest(`/vehicles?${params.toString()}`);
        if (res.ok && res.data && Array.isArray(res.data.content)) {
          backendBikes = await Promise.all(
            res.data.content.map(async (summary) => {
              const card = mapBackendSummaryToCard(summary);
              const detRes = await PedalPalApi.vehicleRequest(`/vehicles/${summary.id}`);
              if (detRes.ok && detRes.data && Array.isArray(detRes.data.photos) && detRes.data.photos.length > 0) {
                const allUrls = detRes.data.photos.map(
                  p => `http://localhost:8082/api/vehicles/${summary.id}/photos/${p.id}/file`
                );
                card.images = allUrls;
                card.image = allUrls[0];
              }
              return card;
            })
          );
          if (filters.search) {
            const q = filters.search.toLowerCase();
            backendBikes = backendBikes.filter(b =>
              b.name.toLowerCase().includes(q) ||
              (b.location && b.location.toLowerCase().includes(q))
            );
          }
        }
      }

      let bikes = [];
      if (isCustomerLoggedIn) {
        bikes = backendBikes || [];
      } else {
        const demoBikes = PedalPalStorage.getBikes(filters);
        bikes = (backendBikes && backendBikes.length > 0)
          ? [...backendBikes, ...demoBikes]
          : demoBikes;

        // Sorting
        if (sortOption === 'price_asc') {
          bikes.sort((a, b) => a.pricePerDay - b.pricePerDay);
        } else if (sortOption === 'price_desc') {
          bikes.sort((a, b) => b.pricePerDay - a.pricePerDay);
        } else if (sortOption === 'rating') {
          bikes.sort((a, b) => b.rating - a.rating);
        } else if (sortOption === 'trips') {
          bikes.sort((a, b) => b.totalTrips - a.totalTrips);
        }
      }

      $container.empty();

      if (bikes.length === 0) {
        $container.html(`
          <div class="col-12">
            <div class="empty-state-card">
              <div class="empty-state-icon"><i class="bi bi-bicycle"></i></div>
              <h4 class="fw-bold">No Bikes Match Your Filters</h4>
              <p class="text-muted">Try clearing some filter options or choosing a different location in Pune.</p>
              <button class="btn btn-pedal-primary" id="btnResetFilters">
                <i class="bi bi-arrow-counterclockwise"></i> Reset All Filters
              </button>
            </div>
          </div>
        `);
        return;
      }

      bikes.forEach(bike => {
        $container.append(renderBikeCard(bike));
      });

      // Initialize Motoshare-style carousel controls & 2s auto-sliding
      initCarouselEvents();
      startAutoCarousels();

      // Update count text if element exists
      const $countEl = $('#bikeResultsCount');
      if ($countEl.length) {
        $countEl.text(`${bikes.length} bikes available in Pune`);
      }
    },

    async loadBikeDetails(bikeId) {
      let bike = null;
      const isNumericId = /^\d+$/.test(String(bikeId || ''));

      if (isNumericId && typeof PedalPalApi !== 'undefined' && PedalPalApi.vehicleRequest) {
        const res = await PedalPalApi.vehicleRequest(`/vehicles/${bikeId}`);
        if (res.ok && res.data) {
          const v = res.data;
          const photoUrls = Array.isArray(v.photos) && v.photos.length
            ? v.photos.map(p => `http://localhost:8082/api/vehicles/${v.id}/photos/${p.id}/file`)
            : ['images/bikes/honda-activa-6g.svg'];
          bike = {
            id: v.id,
            ownerId: v.ownerId,
            ownerName: v.ownerName || '',
            pickupAddress: v.pickupAddress || '',
            deliveryAvailable: !!(v.pricing && v.pricing.deliveryAvailable),
            name: v.name || `${v.brand || ''} ${v.model || ''}`.trim(),
            brand: v.brand || '',
            model: v.variant ? `${v.model || ''} (${v.variant})`.trim() : (v.model || ''),
            category: v.category,
            fuelType: v.fuelType === 'ELECTRIC' ? 'Electric' : (v.fuelType || 'Petrol'),
            transmission: v.transmission || 'Automatic',
            manufacturingYear: v.manufacturingYear,
            colour: v.colour || '--',
            engineCapacityCc: v.engineCapacityCc,
            evSpecification: v.evSpecification || null,
            rentalRules: v.rentalRules || null,
            registrationNumber: v.registrationNumber || 'MH12 Verified',
            seatingCapacity: v.seatingCapacity || 2,
            mileageOrRange: v.evSpecification && v.evSpecification.estimatedRangeKm
              ? `${v.evSpecification.estimatedRangeKm} km range`
              : (v.mileageKmpl ? `${v.mileageKmpl} km/l` : 'Pune Verified'),
            location: [v.area, v.city].filter(Boolean).join(', ') || 'Pune',
            description: v.description || 'Verified two-wheeler ready for ride in Pune.',
            features: Array.isArray(v.features) && v.features.length ? v.features : ['Verified Host Vehicle'],
            pricePerHour: v.pricing && v.pricing.hourlyPrice != null ? v.pricing.hourlyPrice : 45,
            pricePerDay: v.pricing && v.pricing.dailyPrice != null ? v.pricing.dailyPrice : 349,
            pricePerWeek: v.pricing && v.pricing.weeklyPrice != null ? v.pricing.weeklyPrice : 2099,
            securityDeposit: v.pricing && v.pricing.securityDeposit != null ? v.pricing.securityDeposit : 500,
            includedKmPerDay: v.pricing && v.pricing.includedKmPerDay != null ? v.pricing.includedKmPerDay : null,
            extraKmCharge: v.pricing && v.pricing.extraKmCharge != null ? v.pricing.extraKmCharge : null,
            cancellationPolicy: v.pricing && v.pricing.cancellationPolicy ? v.pricing.cancellationPolicy : 'MODERATE',
            image: photoUrls[0],
            images: photoUrls,
            rating: '4.9',
            reviewCount: 0,
            isAvailable: true
          };
        }
      }

      if (!bike) {
        bike = PedalPalStorage.getBikeById(bikeId);
      }

      // Wire Live Availability Checker
      $(document).off('click', '#btnCheckAvailability').on('click', '#btnCheckAvailability', async function () {
        const startVal = $('#availStartTime').val();
        const endVal = $('#availEndTime').val();
        const $out = $('#availCheckResult');
        if (!startVal || !endVal) {
          $out.html('<span class="text-warning">Select both pickup and return date/time.</span>');
          return;
        }
        if (!isNumericId || typeof PedalPalApi === 'undefined' || !PedalPalApi.vehicleRequest) {
          $out.html('<span class="text-info">Live availability check works for vehicles loaded from vehicle-service (8082).</span>');
          return;
        }
        const qs = new URLSearchParams({
          startTime: new Date(startVal).toISOString(),
          endTime: new Date(endVal).toISOString()
        });
        const r = await PedalPalApi.vehicleRequest(`/vehicles/${bikeId}/availability?${qs.toString()}`);
        if (!r.ok || !r.data) {
          $out.html(`<span class="text-danger">${r.message || 'Could not check availability.'}</span>`);
          return;
        }
        if (r.data.available) {
          $out.html('<span class="text-success"><i class="bi bi-check-circle-fill me-1"></i>Available for your selected dates!</span>');
        } else {
          $out.html(`<span class="text-danger"><i class="bi bi-x-circle-fill me-1"></i>Unavailable: ${r.data.reason || 'Blocked or under maintenance'}</span>`);
        }
      });

      if (!bike) {
        $('#bikeDetailsContent').html(`
          <div class="empty-state-card my-5">
            <div class="empty-state-icon"><i class="bi bi-exclamation-triangle"></i></div>
            <h4 class="fw-bold">Bike Not Found</h4>
            <p class="text-muted">The requested vehicle listing could not be found or has been removed.</p>
            <a href="bikes.html" class="btn btn-pedal-primary"><i class="bi bi-arrow-left"></i> Back to Explore Bikes</a>
          </div>
        `);
        return;
      }

      const imgPrefix = getImgPrefix();
      const prefix = getPathPrefix();
      const storedOwner = !isNumericId ? PedalPalStorage.getUserById(bike.ownerId) : null;
      const owner = storedOwner || {
        name: bike.ownerName || `Pune Host Partner (${bike.location || 'Pune'})`,
        badge: 'Identity, RC & Insurance Verified',
        phone: bike.pickupAddress
          ? `Pickup: ${bike.pickupAddress}${bike.deliveryAvailable ? ' • Delivery Available' : ''}`
          : 'Contact shared upon booking'
      };
      const reviews = isNumericId ? [] : PedalPalStorage.getReviews(bike.id);

      // Populate details page DOM elements
      $('#detailBikeName').text(bike.name);
      $('#detailBikeNameHeading').text(bike.name);
      $('#detailBikeCategory').text(bike.category);
      $('#detailBikeRating').html(`★ ${bike.rating} <span class="text-muted">(${bike.reviewCount} customer reviews)</span>`);
      $('#detailBikeLocation').html(`<i class="bi bi-geo-alt text-teal me-1"></i>${bike.location}`);
      const mainImgSrc = (bike.image && (bike.image.startsWith('data:') || bike.image.startsWith('http')))
        ? bike.image
        : imgPrefix + bike.image;
      $('#detailMainImage').attr('src', mainImgSrc).attr('alt', bike.name);

      // Multi-Angle Interactive Thumbnails
      const $thumbnails = $('#detailThumbnails');
      if ($thumbnails.length) {
        $thumbnails.empty();
        const bikeImages = Array.isArray(bike.images) && bike.images.length > 0
          ? bike.images
          : (Array.isArray(bike.additionalImages) && bike.additionalImages.length > 0 ? bike.additionalImages : [bike.image]);

        bikeImages.forEach((img, idx) => {
          const tSrc = (img && (img.startsWith('data:') || img.startsWith('http')))
            ? img
            : imgPrefix + img;
          $thumbnails.append(`
            <img src="${tSrc}" 
                 class="detail-thumb-img ${idx === 0 ? 'border-teal' : 'border-light'}" 
                 data-src="${tSrc}" 
                 alt="${bike.name} view ${idx + 1}"
                 style="width: 80px; height: 55px; object-fit: cover; border-radius: 8px; border: 2px solid ${idx === 0 ? 'var(--primary-teal)' : '#e2e8f0'}; cursor: pointer; transition: transform 0.2s ease;">
          `);
        });

        $thumbnails.find('.detail-thumb-img').on('click', function () {
          const newSrc = $(this).data('src');
          $('#detailMainImage').attr('src', newSrc);
          $thumbnails.find('.detail-thumb-img').css('border-color', '#e2e8f0');
          $(this).css('border-color', 'var(--primary-teal)');
        });
      }

      // Specs
      $('#specBrand').text(bike.brand || '--');
      $('#specModel').text(bike.model || '--');
      $('#specRegNumber').text(bike.registrationNumber || '--');
      $('#specFuel').text(bike.fuelType || '--');
      $('#specTransmission').text(bike.transmission || '--');
      $('#specYear').text(bike.manufacturingYear || '--');
      $('#specMileage').text(bike.mileageOrRange || '--');
      $('#specSeating').text(`${bike.seatingCapacity || 2} Persons`);
      $('#specColour').text(bike.colour || '--');

      if (bike.evSpecification && bike.evSpecification.batteryCapacityKwh) {
        $('#specPowerLabel').text('Battery Capacity');
        $('#specPowerValue').text(`${bike.evSpecification.batteryCapacityKwh} kWh`);
      } else {
        $('#specPowerLabel').text('Engine Capacity');
        $('#specPowerValue').text(bike.engineCapacityCc ? `${bike.engineCapacityCc} cc` : '--');
      }

      $('#specIncludedKm').text(
        bike.includedKmPerDay
          ? `${bike.includedKmPerDay} km/day${bike.extraKmCharge != null ? ` (₹${bike.extraKmCharge}/km extra)` : ''}`
          : 'Unlimited / Standard'
      );
      $('#specCancellation').text(bike.cancellationPolicy || 'MODERATE');

      // Prices
      $('#detailPriceDay').text(`₹${bike.pricePerDay}`);
      $('#detailPriceHour').text(`₹${bike.pricePerHour}`);
      $('#detailPriceWeek').text(`₹${bike.pricePerWeek}`);
      $('#detailDeposit').text(`₹${bike.securityDeposit}`);

      // Description & Features
      $('#detailDescription').text(bike.description);
      const $featuresList = $('#detailFeaturesList');
      $featuresList.empty();
      if (bike.features) {
        bike.features.forEach(f => {
          $featuresList.append(
            `<span class="badge rounded-pill px-3 py-2 fw-semibold" style="background: rgba(13, 148, 136, 0.1); color: #0f766e; border: 1px solid rgba(13, 148, 136, 0.25); font-size: 13.6px;">
              <i class="bi bi-check-circle-fill text-success me-1"></i>${f}
            </span>`
          );
        });
      }

      // Rental Rules
      const $rules = $('#detailRulesContainer').empty();
      const rules = bike.rentalRules;
      if (rules) {
        const ruleItems = [
          { label: 'Helmet', val: rules.helmetIncluded ? `Included (${rules.helmetCount || 1})` : 'Bring your own' },
          { label: 'Min Rider Age', val: rules.minimumRenterAge ? `${rules.minimumRenterAge}+ Years` : '18+ Years' },
          { label: 'Required Licence', val: rules.requiredLicenceCategory ? rules.requiredLicenceCategory.replace(/_/g, ' ') : 'Valid Indian DL' }
        ];
        ruleItems.forEach(item => {
          $rules.append(`
            <div class="col-12 col-md-4">
              <div class="p-3 rounded-3 bg-light border h-100">
                <small class="text-muted d-block mb-1">${item.label}</small>
                <strong class="text-dark small">${item.val}</strong>
              </div>
            </div>
          `);
        });
      } else {
        $rules.html('<div class="col-12 small text-muted">Standard Pune two-wheeler rental terms &amp; valid Driving Licence required.</div>');
      }

      // Owner Info (fetch safe public host profile from identity-service when numeric ownerId exists)
      $('#detailOwnerName').text(owner.name);
      $('#detailOwnerBadge').text(owner.badge || 'Verified Owner');
      $('#detailOwnerPhone').text(owner.phone && /^\d/.test(owner.phone) ? `+91 ${owner.phone}` : (owner.phone || 'Contact shared upon booking'));

      if (isNumericId && bike.ownerId && typeof PedalPalApi !== 'undefined' && PedalPalApi.request) {
        PedalPalApi.request(`/users/hosts/${encodeURIComponent(bike.ownerId)}`).then(hostRes => {
          if (hostRes.ok && hostRes.data && hostRes.data.fullName) {
            const h = hostRes.data;
            $('#detailOwnerName').text(h.fullName);
            const yr = h.memberSince ? new Date(h.memberSince).getFullYear() : '';
            const badgeText = h.verified
              ? `Identity & RC Verified${yr ? ' • Host since ' + yr : ''}`
              : `Registered Pune Host${yr ? ' • Since ' + yr : ''}`;
            $('#detailOwnerBadge').html(`<i class="bi bi-patch-check-fill me-1"></i>${badgeText}`);
            $('#detailOwnerPhone').text(`Hub: ${bike.location || 'Pune'} • Contact shared upon booking`);
          }
        });
      }

      // Action buttons
      $('#detailBookBtn').attr('href', `${prefix}booking.html?id=${bike.id}`);
      if (!bike.isAvailable) {
        $('#detailBookBtn').addClass('disabled').text('Currently Booked');
      }

      $('#detailCompareBtn').attr('data-id', bike.id);
      $('#detailWishlistBtn').attr('data-id', bike.id);

      // Render Reviews
      const $revContainer = $('#detailReviewsContainer');
      $revContainer.empty();
      if (reviews.length === 0) {
        $revContainer.html(`
          <div class="text-center py-4 px-3 rounded-4 border" style="background: linear-gradient(135deg, #f8fafc 0%, #f0fdfa 100%); border-color: #e2e8f0 !important;">
            <svg width="112" height="88" viewBox="0 0 112 88" fill="none" xmlns="http://www.w3.org/2000/svg" class="mb-2" aria-hidden="true">
              <ellipse cx="56" cy="46" rx="44" ry="32" fill="#CCFBF1" fill-opacity="0.45"/>
              <rect x="24" y="20" width="64" height="44" rx="10" fill="#FFFFFF" stroke="#0D9488" stroke-width="2.2"/>
              <path d="M40 64L34 74L48 64" fill="#FFFFFF" stroke="#0D9488" stroke-width="2.2" stroke-linejoin="round"/>
              <path d="M56 31L58.7 36.5L64.8 37.4L60.4 41.7L61.4 47.7L56 44.8L50.6 47.7L51.6 41.7L47.2 37.4L53.3 36.5L56 31Z" fill="#FDE047" stroke="#D97706" stroke-width="1.6" stroke-linejoin="round"/>
              <circle cx="88" cy="24" r="4" fill="#99F6E4"/>
              <circle cx="22" cy="60" r="3" fill="#FDE68A"/>
            </svg>
            <h6 class="fw-bold text-dark mb-1">No Reviews Yet</h6>
            <p class="text-muted small mb-0">Be the first rider to book and share your experience!</p>
          </div>
        `);
      } else {
        reviews.forEach(r => {
          $revContainer.append(`
            <div class="p-3 bg-light rounded-4 mb-3 border">
              <div class="d-flex justify-content-between align-items-center mb-1">
                <span class="fw-bold text-dark">${r.customerName}</span>
                <span class="text-warning">★ ${r.rating}/5</span>
              </div>
              <small class="text-muted d-block mb-2">${r.date}</small>
              <p class="mb-0 text-secondary fs-6">${r.comment}</p>
            </div>
          `);
        });
      }

      // Similar bikes in same category
      const similar = isNumericId ? [] : PedalPalStorage.getBikes({ category: bike.category }).filter(b => b.id !== bike.id).slice(0, 3);
      const $similarContainer = $('#similarBikesGrid');
      $similarContainer.empty();
      if (similar.length === 0) {
        $similarContainer.closest('section').addClass('d-none');
      } else {
        $similarContainer.closest('section').removeClass('d-none');
        similar.forEach(b => {
          $similarContainer.append(renderBikeCard(b));
        });
      }
    }
  };
})();

window.PedalPalBikes = Bikes;
