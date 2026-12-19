/**
 * PedalPal Central Data Storage Layer (js/storage.js)
 * Clean localStorage abstraction simulating backend database tables:
 * bikes, users, bookings, reviews, notifications, wishlist, compare.
 */

const Storage = (function () {
  const KEYS = {
    BIKES: 'pedalpal_bikes',
    USERS: 'pedalpal_users',
    CURRENT_USER: 'pedalpal_current_user',
    BOOKINGS: 'pedalpal_bookings',
    REVIEWS: 'pedalpal_reviews',
    NOTIFICATIONS: 'pedalpal_notifications',
    WISHLIST: 'pedalpal_wishlist',
    COMPARE: 'pedalpal_compare'
  };

  function getLocal(key, defaultVal = null) {
    try {
      const data = localStorage.getItem(key);
      return data ? JSON.parse(data) : defaultVal;
    } catch (e) {
      console.warn(`Error reading ${key}:`, e);
      return defaultVal;
    }
  }

  function setLocal(key, val) {
    try {
      localStorage.setItem(key, JSON.stringify(val));
      return true;
    } catch (e) {
      console.error(`Error saving ${key}:`, e);
      return false;
    }
  }

  async function fetchJson(path) {
    try {
      // Adjust path for pages vs root
      const prefix = window.location.pathname.includes('/pages/') ? '../' : '';
      const res = await fetch(prefix + path);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      return await res.json();
    } catch (err) {
      console.warn(`Fetch failed for ${path} (likely file:// protocol):`, err);
      return null;
    }
  }

  return {
    async init() {
      // 1. Load BIKES
      let bikes = getLocal(KEYS.BIKES);
      if (!bikes || bikes.length === 0 || (bikes[0] && (!bikes[0].images || bikes[0].image.endsWith('.svg')))) {
        bikes = await fetchJson('data/bikes.json');
        if (!bikes || bikes.length === 0) {
          bikes = [
            {
              id: "bk-01",
              ownerId: "usr-o01",
              name: "Honda Activa 6G",
              brand: "Honda",
              model: "Activa 6G Standard",
              category: "Scooters",
              fuelType: "Petrol",
              transmission: "Automatic",
              manufacturingYear: 2023,
              mileageOrRange: "45 km/l",
              seatingCapacity: 2,
              location: "Kothrud, Pune",
              pincode: "411038",
              description: "Pune's most trusted scooter. Smooth engine, excellent city handling and great luggage storage. Ideal for college students, office workers and daily market errands.",
              features: ["Sanitized Helmet Included", "Mobile Mount with Charger", "Spacious Underseat Boot", "Doorstep Delivery"],
              image: "images/bikes/honda-activa-6g-1.jpg",
              images: [
                "images/bikes/honda-activa-6g-1.jpg",
                "images/bikes/honda-activa-6g-2.jpg",
                "images/bikes/honda-activa-6g-3.jpg"
              ],
              pricePerHour: 40,
              pricePerDay: 299,
              pricePerWeek: 1799,
              pricePerMonth: 5499,
              securityDeposit: 500,
              rating: 4.9,
              reviewCount: 94,
              totalTrips: 142,
              isAvailable: true,
              isApproved: true,
              registrationNumber: "MH-12-AK-4512"
            },
            {
              id: "bk-02",
              ownerId: "usr-o02",
              name: "Royal Enfield Classic 350",
              brand: "Royal Enfield",
              model: "Classic 350 Reborn",
              category: "Motorcycles",
              fuelType: "Petrol",
              transmission: "Manual",
              manufacturingYear: 2023,
              mileageOrRange: "35 km/l",
              seatingCapacity: 2,
              location: "Deccan Gymkhana, Pune",
              pincode: "411004",
              description: "The definitive highway cruiser with the signature Royal Enfield thump. Serviced regularly, smooth J-series engine, and comfortable dual touring seats for long getaways.",
              features: ["2 Premium Helmets Included", "Pillion Backrest", "Crash Guard & Sump Guard", "Mobile Holder with Fast USB", "Pune Highway Assist"],
              image: "images/bikes/re-classic-350-1.jpg",
              images: [
                "images/bikes/re-classic-350-1.jpg",
                "images/bikes/re-classic-350-2.jpg",
                "images/bikes/re-classic-350-3.jpg"
              ],
              pricePerHour: 90,
              pricePerDay: 699,
              pricePerWeek: 4199,
              pricePerMonth: 12999,
              securityDeposit: 1500,
              rating: 4.9,
              reviewCount: 128,
              totalTrips: 180,
              isAvailable: true,
              isApproved: true,
              registrationNumber: "MH-12-CR-8921"
            },
            {
              id: "bk-03",
              ownerId: "usr-o05",
              name: "Ather 450X Gen 3",
              brand: "Ather",
              model: "450X Pro",
              category: "Electric Scooters",
              fuelType: "Electric",
              transmission: "Automatic",
              manufacturingYear: 2024,
              mileageOrRange: "105 km true range",
              seatingCapacity: 2,
              location: "Baner, Pune",
              pincode: "411045",
              description: "Hyper-smart electric scooter with zero petrol cost, lightning warp pickup, integrated Google Maps touchscreen, and super quiet glide across Baner and Pashan roads.",
              features: ["Zero Petrol Cost", "Touchscreen Google Maps", "Portable Fast Charger", "Reverse Mode", "Sanitized Helmet"],
              image: "images/bikes/ather-450x-1.jpg",
              images: [
                "images/bikes/ather-450x-1.jpg",
                "images/bikes/ather-450x-2.jpg",
                "images/bikes/ather-450x-3.jpg"
              ],
              pricePerHour: 55,
              pricePerDay: 399,
              pricePerWeek: 2399,
              pricePerMonth: 6999,
              securityDeposit: 800,
              rating: 4.9,
              reviewCount: 78,
              totalTrips: 110,
              isAvailable: true,
              isApproved: true,
              registrationNumber: "MH-12-EV-1045"
            },
            {
              id: "bk-04",
              ownerId: "usr-o06",
              name: "Ola S1 Pro Gen 2",
              brand: "Ola",
              model: "S1 Pro",
              category: "Electric Scooters",
              fuelType: "Electric",
              transmission: "Automatic",
              manufacturingYear: 2023,
              mileageOrRange: "135 km true range",
              seatingCapacity: 2,
              location: "Hinjewadi, Pune",
              pincode: "411057",
              description: "High-speed electric scooter boasting top speed of 120 km/h, Bluetooth party speakers, hill hold assist, and plenty of boot space for IT gear and laptop bags.",
              features: ["Built-in Bluetooth Speakers", "Keyless Digital Passcode", "Cruise Control", "Free Home Charger", "1 Clean Helmet"],
              image: "images/bikes/ola-s1-1.jpg",
              images: [
                "images/bikes/ola-s1-1.jpg",
                "images/bikes/ola-s1-2.jpg",
                "images/bikes/ola-s1-3.jpg"
              ],
              pricePerHour: 50,
              pricePerDay: 369,
              pricePerWeek: 2199,
              pricePerMonth: 6499,
              securityDeposit: 700,
              rating: 4.8,
              reviewCount: 65,
              totalTrips: 92,
              isAvailable: true,
              isApproved: true,
              registrationNumber: "MH-14-EV-7832"
            },
            {
              id: "bk-05",
              ownerId: "usr-o03",
              name: "Bajaj Pulsar 150 Neon",
              brand: "Bajaj",
              model: "Pulsar 150",
              category: "Motorcycles",
              fuelType: "Petrol",
              transmission: "Manual",
              manufacturingYear: 2022,
              mileageOrRange: "48 km/l",
              seatingCapacity: 2,
              location: "Kothrud, Pune",
              pincode: "411038",
              description: "Iconic commuter sports bike with muscular styling, reliable DTS-i engine, front disc brake and comfortable clip-on handlebars.",
              features: ["Front Disc Brake with ABS", "Tubeless Tyres", "Clean Visor Helmet", "Crash Guard"],
              image: "images/bikes/pulsar-150-1.jpg",
              images: [
                "images/bikes/pulsar-150-1.jpg",
                "images/bikes/pulsar-150-2.jpg",
                "images/bikes/pulsar-150-3.jpg"
              ],
              pricePerHour: 45,
              pricePerDay: 349,
              pricePerWeek: 2099,
              pricePerMonth: 6199,
              securityDeposit: 600,
              rating: 4.7,
              reviewCount: 82,
              totalTrips: 115,
              isAvailable: true,
              isApproved: true,
              registrationNumber: "MH-12-BP-3390"
            },
            {
              id: "bk-06",
              ownerId: "usr-o04",
              name: "TVS Jupiter 125",
              brand: "TVS",
              model: "Jupiter 125 Disc",
              category: "Scooters",
              fuelType: "Petrol",
              transmission: "Automatic",
              manufacturingYear: 2023,
              mileageOrRange: "50 km/l",
              seatingCapacity: 2,
              location: "Wakad, Pune",
              pincode: "411057",
              description: "Largest-in-class 33-litre under-seat storage that holds two full helmets. External fuel filling at front and plush comfortable seat.",
              features: ["External Front Fuel Fill", "Dual Helmet Boot Space", "Metal Body Durability", "Mobile Charging Socket"],
              image: "images/bikes/tvs-jupiter-1.jpg",
              images: [
                "images/bikes/tvs-jupiter-1.jpg",
                "images/bikes/tvs-jupiter-2.jpg",
                "images/bikes/tvs-jupiter-3.jpg"
              ],
              pricePerHour: 38,
              pricePerDay: 289,
              pricePerWeek: 1749,
              pricePerMonth: 5299,
              securityDeposit: 500,
              rating: 4.8,
              reviewCount: 56,
              totalTrips: 88,
              isAvailable: true,
              isApproved: true,
              registrationNumber: "MH-14-TJ-6621"
            },
            {
              id: "bk-07",
              ownerId: "usr-o07",
              name: "Yamaha FZS 25",
              brand: "Yamaha",
              model: "FZS 25",
              category: "Motorcycles",
              fuelType: "Petrol",
              transmission: "Manual",
              manufacturingYear: 2023,
              mileageOrRange: "40 km/l",
              seatingCapacity: 2,
              location: "Viman Nagar, Pune",
              pincode: "411014",
              description: "Powerful 249cc streetfighter with dual-channel ABS, LED projector headlamp with day running lights, knuckle guards, and wide road stance.",
              features: ["Dual Channel ABS", "LED Projector Headlamp", "Brush Guards / Knuckle Protectors", "Free Helmet Included"],
              image: "images/bikes/yamaha-fzs-1.jpg",
              images: [
                "images/bikes/yamaha-fzs-1.jpg",
                "images/bikes/yamaha-fzs-2.jpg",
                "images/bikes/yamaha-fzs-3.jpg"
              ],
              pricePerHour: 60,
              pricePerDay: 449,
              pricePerWeek: 2699,
              pricePerMonth: 7999,
              securityDeposit: 800,
              rating: 4.8,
              reviewCount: 61,
              totalTrips: 79,
              isAvailable: true,
              isApproved: true,
              registrationNumber: "MH-12-YF-4410"
            },
            {
              id: "bk-08",
              ownerId: "usr-o08",
              name: "Revolt RV400",
              brand: "Revolt",
              model: "RV400 Premium",
              category: "Electric Bikes",
              fuelType: "Electric",
              transmission: "Automatic",
              manufacturingYear: 2024,
              mileageOrRange: "120 km eco range",
              seatingCapacity: 2,
              location: "Hadapsar, Pune",
              pincode: "411028",
              description: "India's first AI-enabled electric motorcycle. Features customizable simulated exhaust sounds, smartphone geo-fencing, and swappable lithium battery pack.",
              features: ["Simulated Sound Speaker", "Push Button Start", "Removable Lithium Battery", "Mobile App Connectivity"],
              image: "images/bikes/revolt-rv400-1.png",
              images: [
                "images/bikes/revolt-rv400-1.png",
                "images/bikes/revolt-rv400-2.png",
                "images/bikes/revolt-rv400-3.jpg"
              ],
              pricePerHour: 55,
              pricePerDay: 399,
              pricePerWeek: 2399,
              pricePerMonth: 6999,
              securityDeposit: 800,
              rating: 4.7,
              reviewCount: 44,
              totalTrips: 58,
              isAvailable: true,
              isApproved: true,
              registrationNumber: "MH-12-RV-9012"
            }
          ];
        }
        setLocal(KEYS.BIKES, bikes);
      }

      // 2. Load USERS (display directory only; no hardcoded demo passwords)
      let users = getLocal(KEYS.USERS);
      if (!users || users.length === 0) {
        users = await fetchJson('data/users.json') || [];
        users.forEach(u => { delete u.password; });
        setLocal(KEYS.USERS, users);
      } else {
        let usersMigrated = false;
        users.forEach(u => {
          if (u.password) {
            delete u.password;
            usersMigrated = true;
          }
          if (u.avatar && (u.avatar.endsWith('user-rahul.jpg') || u.avatar.endsWith('user-suresh.jpg') || u.avatar.endsWith('user-priya.jpg') || u.avatar.endsWith('user-rahul.svg') || u.avatar.endsWith('user-suresh.svg'))) {
            u.avatar = 'images/avatars/default-user.svg';
            usersMigrated = true;
          }
        });
        if (usersMigrated) setLocal(KEYS.USERS, users);
      }

      // 4. BOOKINGS
      let bookings = getLocal(KEYS.BOOKINGS);
      if (!bookings) {
        bookings = await fetchJson('data/bookings.json') || [];
        setLocal(KEYS.BOOKINGS, bookings);
      } else if (Array.isArray(bookings) && bookings.length > 0) {
        let bookingsMigrated = false;
        bookings.forEach(b => {
          if (!b.bikeImage || b.bikeImage.endsWith('.svg')) {
            const matchedBike = bikes.find(bk => bk.id === b.bikeId);
            if (matchedBike && matchedBike.image) {
              b.bikeImage = matchedBike.image;
              bookingsMigrated = true;
            }
          }
        });
        if (bookingsMigrated) setLocal(KEYS.BOOKINGS, bookings);
      }

      // 5. REVIEWS
      let reviews = getLocal(KEYS.REVIEWS);
      if (!reviews) {
        reviews = await fetchJson('data/reviews.json') || [];
        setLocal(KEYS.REVIEWS, reviews);
      }

      // 6. NOTIFICATIONS
      let notifications = getLocal(KEYS.NOTIFICATIONS);
      if (!notifications) {
        notifications = await fetchJson('data/notifications.json') || [];
        setLocal(KEYS.NOTIFICATIONS, notifications);
      }

      // 7. WISHLIST & COMPARE defaults (start empty; no hardcoded wishlist bikes)
      if (!getLocal(KEYS.WISHLIST)) setLocal(KEYS.WISHLIST, []);
      if (!getLocal(KEYS.COMPARE)) setLocal(KEYS.COMPARE, []);

      console.log('PedalPal Storage ready. Total bikes:', bikes.length, 'Total bookings:', bookings.length);
      return true;
    },

    // BIKES API
    getBikes(filters = {}) {
      let list = getLocal(KEYS.BIKES, []);
      if (!filters) return list;

      return list.filter(bike => {
        // Only approved bikes shown to customer
        if (filters.onlyApproved && !bike.isApproved) return false;

        // Search query (keyword)
        if (filters.search && filters.search.trim()) {
          const q = filters.search.toLowerCase().trim();
          const matchName = bike.name.toLowerCase().includes(q);
          const matchBrand = bike.brand.toLowerCase().includes(q);
          const matchLoc = bike.location.toLowerCase().includes(q);
          const matchCat = bike.category.toLowerCase().includes(q);
          if (!matchName && !matchBrand && !matchLoc && !matchCat) return false;
        }

        // Category filter
        if (filters.category && filters.category !== 'all') {
          if (bike.category !== filters.category) return false;
        }

        // Fuel Type
        if (filters.fuel && filters.fuel !== 'all') {
          if (bike.fuelType.toLowerCase() !== filters.fuel.toLowerCase()) return false;
        }

        // Transmission
        if (filters.transmission && filters.transmission !== 'all') {
          if (bike.transmission.toLowerCase() !== filters.transmission.toLowerCase()) return false;
        }

        // Location / Pune Area
        if (filters.location && filters.location !== 'all' && filters.location.trim()) {
          const loc = filters.location.toLowerCase().trim();
          if (!bike.location.toLowerCase().includes(loc)) return false;
        }

        // Price Max Filter
        if (filters.maxPrice) {
          if (bike.pricePerDay > Number(filters.maxPrice)) return false;
        }

        // Availability
        if (filters.availability && filters.availability !== 'all') {
          const mustBeAvail = filters.availability === 'available';
          if (bike.isAvailable !== mustBeAvail) return false;
        }

        // Owner ID filter
        if (filters.ownerId) {
          if (bike.ownerId !== filters.ownerId) return false;
        }

        return true;
      });
    },

    getBikeById(id) {
      const list = getLocal(KEYS.BIKES, []);
      return list.find(b => b.id === id) || null;
    },

    saveBike(bikeData) {
      console.info('[Pending Spring Boot Vehicle Service] saveBike skipped in frontend-only mode.');
      return null;
    },

    deleteBike(id) {
      console.info('[Pending Spring Boot Vehicle Service] deleteBike skipped in frontend-only mode.');
      return false;
    },

    toggleBikeAvailability(id) {
      console.info('[Pending Spring Boot Vehicle Service] toggleBikeAvailability skipped in frontend-only mode.');
      return null;
    },

    toggleBikeApproval(id) {
      if (!id || id === 'undefined') return false;
      const list = getLocal(KEYS.BIKES, []);
      const bike = list.find(b => b.id === id);
      if (bike) {
        bike.isApproved = !bike.isApproved;
        setLocal(KEYS.BIKES, list);
        return bike.isApproved;
      }
      return false;
    },

    // USERS & AUTH API
    getUsers() {
      return getLocal(KEYS.USERS, []);
    },

    getUserById(id) {
      const users = this.getUsers();
      return users.find(u => u.id === id) || null;
    },

    getCurrentUser() {
      let cur = getLocal(KEYS.CURRENT_USER, null);
      if (cur && cur.avatar) {
        if (cur.avatar.endsWith('user-rahul.svg') || cur.avatar.endsWith('user-suresh.svg') || cur.avatar.endsWith('user-rahul.jpg') || cur.avatar.endsWith('user-suresh.jpg') || cur.avatar.endsWith('user-priya.jpg')) {
          cur.avatar = 'images/avatars/default-user.svg';
        }
      }
      return cur;
    },

    setCurrentUser(user) {
      if (!user) {
        localStorage.removeItem(KEYS.CURRENT_USER);
      } else {
        setLocal(KEYS.CURRENT_USER, user);
      }
      window.dispatchEvent(new CustomEvent('pedalpal_user_changed', { detail: user }));
      return user;
    },

    saveUser(userData) {
      const users = this.getUsers();
      const idx = users.findIndex(u => u.id === userData.id);
      if (idx >= 0) {
        users[idx] = { ...users[idx], ...userData };
      } else {
        userData.id = userData.id || 'usr-' + Date.now().toString().slice(-4);
        users.push(userData);
      }
      setLocal(KEYS.USERS, users);
      // If current user updated
      const cur = this.getCurrentUser();
      if (cur && cur.id === userData.id) {
        this.setCurrentUser(users[idx >= 0 ? idx : users.length - 1]);
      }
      return userData;
    },

    toggleUserStatus(id) {
      const users = this.getUsers();
      const user = users.find(u => u.id === id);
      if (user) {
        user.status = user.status === 'active' ? 'suspended' : 'active';
        setLocal(KEYS.USERS, users);
        return user.status;
      }
      return null;
    },

    toggleOwnerVerification(id) {
      const users = this.getUsers();
      const user = users.find(u => u.id === id && u.role === 'owner');
      if (user) {
        user.isVerified = !user.isVerified;
        user.badge = user.isVerified ? "Verified Owner" : "Pending Verification";
        setLocal(KEYS.USERS, users);
        return user.isVerified;
      }
      return null;
    },

    // BOOKINGS API
    getBookings(filter = {}) {
      let list = getLocal(KEYS.BOOKINGS, []);
      if (filter.customerId) {
        list = list.filter(b => b.customerId === filter.customerId);
      }
      if (filter.ownerId) {
        list = list.filter(b => b.ownerId === filter.ownerId);
      }
      if (filter.status && filter.status !== 'all') {
        list = list.filter(b => b.bookingStatus.toLowerCase() === filter.status.toLowerCase());
      }
      if (filter.bikeId) {
        list = list.filter(b => b.bikeId === filter.bikeId);
      }
      return list;
    },

    getBookingById(id) {
      const list = getLocal(KEYS.BOOKINGS, []);
      return list.find(b => b.id === id || b.bookingReference === id) || null;
    },

    /**
     * Temporal Collision Detection:
     * Checks if the requested booking dates overlap with an already confirmed/active booking for the same bike.
     */
    checkBookingCollision(bikeId, pickupDateStr, returnDateStr, excludeBookingId = null) {
      const bookings = this.getBookings({ bikeId });
      const newStart = new Date(pickupDateStr).getTime();
      const newEnd = new Date(returnDateStr).getTime();

      // Only active/confirmed states block the vehicle
      const blockingStatuses = ['Requested', 'Accepted', 'Confirmed', 'Ongoing'];

      for (const b of bookings) {
        if (excludeBookingId && b.id === excludeBookingId) continue;
        if (!blockingStatuses.includes(b.bookingStatus)) continue;

        const existStart = new Date(b.pickupDate).getTime();
        const existEnd = new Date(b.returnDate).getTime();

        // Overlap condition: (newStart < existEnd) and (newEnd > existStart)
        if (newStart < existEnd && newEnd > existStart) {
          return {
            hasCollision: true,
            conflictingBooking: b,
            message: `This bike is already booked from ${b.pickupDate.replace('T', ' ')} to ${b.returnDate.replace('T', ' ')}.`
          };
        }
      }

      return { hasCollision: false };
    },

    createBooking(bookingData) {
      console.info('[Pending Spring Boot Booking Service] createBooking skipped in frontend-only mode.');
      return null;
    },

    updateBookingStatus(id, newStatus) {
      console.info('[Pending Spring Boot Booking Service] updateBookingStatus skipped in frontend-only mode.');
      return null;
    },

    // WISHLIST API (scoped per logged-in user)
    getWishlist() {
      const user = this.getCurrentUser();
      const key = user && user.id ? `${KEYS.WISHLIST}_${user.id}` : KEYS.WISHLIST;
      return getLocal(key, []);
    },

    toggleWishlist(bikeId) {
      const user = this.getCurrentUser();
      const key = user && user.id ? `${KEYS.WISHLIST}_${user.id}` : KEYS.WISHLIST;
      let list = this.getWishlist();
      const idx = list.indexOf(bikeId);
      let isSaved = false;
      if (idx >= 0) {
        list.splice(idx, 1);
        isSaved = false;
      } else {
        list.push(bikeId);
        isSaved = true;
      }
      setLocal(key, list);
      return isSaved;
    },

    isInWishlist(bikeId) {
      return this.getWishlist().includes(bikeId);
    },

    // COMPARE API (Max 3 bikes)
    getCompareList() {
      return getLocal(KEYS.COMPARE, []);
    },

    addToCompare(bikeId) {
      let list = this.getCompareList();
      if (list.includes(bikeId)) return { success: true, count: list.length };
      if (list.length >= 3) {
        return { success: false, message: "You can compare up to 3 bikes at a time. Remove one first." };
      }
      list.push(bikeId);
      setLocal(KEYS.COMPARE, list);
      return { success: true, count: list.length };
    },

    removeFromCompare(bikeId) {
      let list = this.getCompareList();
      list = list.filter(id => id !== bikeId);
      setLocal(KEYS.COMPARE, list);
      return list;
    },

    clearCompareList() {
      setLocal(KEYS.COMPARE, []);
      return [];
    },

    // REVIEWS API
    getReviews(bikeId = null) {
      let list = getLocal(KEYS.REVIEWS, []);
      if (bikeId) {
        list = list.filter(r => r.bikeId === bikeId);
      }
      return list;
    },

    addReview(review) {
      console.info('[Pending Spring Boot Review Service] addReview skipped in frontend-only mode.');
      return null;
    },

    // NOTIFICATIONS API
    getNotifications(userId = null) {
      let list = getLocal(KEYS.NOTIFICATIONS, []);
      if (userId) {
        list = list.filter(n => !n.userId || n.userId === userId);
      }
      return list;
    },

    getUnreadNotifCount(userId = null) {
      const notifs = this.getNotifications(userId);
      return notifs.filter(n => !n.read).length;
    },

    markAllNotificationsRead(userId = null) {
      const list = getLocal(KEYS.NOTIFICATIONS, []);
      list.forEach(n => {
        if (!userId || n.userId === userId) {
          n.read = true;
        }
      });
      setLocal(KEYS.NOTIFICATIONS, list);
      return true;
    },

    markAllNotifsRead(userId = null) {
      return this.markAllNotificationsRead(userId);
    },

    addNotification(notif) {
      const list = getLocal(KEYS.NOTIFICATIONS, []);
      const newNotif = {
        id: 'notif-' + Date.now(),
        time: 'Just now',
        read: false,
        type: 'info',
        icon: 'bi-bell-fill',
        ...notif
      };
      list.unshift(newNotif);
      setLocal(KEYS.NOTIFICATIONS, list);
      return newNotif;
    },

    // RESET DEMO DATA
    async resetDemoData() {
      localStorage.removeItem(KEYS.BIKES);
      localStorage.removeItem(KEYS.USERS);
      localStorage.removeItem(KEYS.CURRENT_USER);
      localStorage.removeItem(KEYS.BOOKINGS);
      localStorage.removeItem(KEYS.REVIEWS);
      localStorage.removeItem(KEYS.NOTIFICATIONS);
      localStorage.removeItem(KEYS.WISHLIST);
      localStorage.removeItem(KEYS.COMPARE);
      await this.init();
      return true;
    }
  };
})();

window.PedalPalStorage = Storage;
