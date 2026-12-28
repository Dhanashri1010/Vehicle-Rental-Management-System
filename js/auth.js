/**
 * PedalPal Authentication & Session Controller (js/auth.js)
 * Connects frontend authentication to Spring Boot identity-service (/api/auth/*).
 */

const Auth = (function () {
  function toBackendRole(frontendRole) {
    if (frontendRole === 'owner') return 'OWNER';
    if (frontendRole === 'admin') return 'ADMIN';
    return 'RENTER';
  }

  function toFrontendRole(roles, preferredRole) {
    const roleList = Array.isArray(roles) ? roles : [];
    if (preferredRole === 'owner' && roleList.includes('OWNER')) return 'owner';
    if (preferredRole === 'customer' && roleList.includes('RENTER')) return 'customer';
    if (roleList.includes('ADMIN')) return 'admin';
    if (roleList.includes('OWNER')) return 'owner';
    return 'customer';
  }

  function mapBackendUser(userDto, preferredRole) {
    if (!userDto) return null;
    const frontendRole = toFrontendRole(userDto.roles, preferredRole);
    let savedAvatar = 'images/avatars/default-user.svg';
    try {
      const storedAv = userDto.id ? localStorage.getItem(`pedalpal_avatar_${userDto.id}`) : null;
      if (storedAv) savedAvatar = storedAv;
    } catch (e) {}
    return {
      id: userDto.id,
      name: userDto.fullName || 'PedalPal User',
      email: userDto.email || '',
      phone: userDto.mobile || '',
      role: frontendRole,
      roles: userDto.roles || [],
      accountStatus: userDto.accountStatus || 'ACTIVE',
      status: userDto.accountStatus === 'SUSPENDED' ? 'suspended' : 'active',
      emailVerified: !!userDto.emailVerified,
      mobileVerified: !!userDto.mobileVerified,
      avatar: savedAvatar
    };
  }

  function saveAuthSession(authResponse, preferredRole) {
    if (!authResponse || !authResponse.token || !authResponse.user) return null;
    PedalPalApi.setToken(authResponse.token);
    const mappedUser = mapBackendUser(authResponse.user, preferredRole);
    PedalPalStorage.setCurrentUser(mappedUser);
    return mappedUser;
  }

  return {
    getCurrentUser() {
      return PedalPalStorage.getCurrentUser();
    },

    getStoredToken() {
      if (typeof PedalPalApi !== 'undefined') return PedalPalApi.getToken();
      try {
        return localStorage.getItem('pedalpal_jwt_token') || null;
      } catch (e) {
        return null;
      }
    },

    isLoggedIn() {
      return !!this.getCurrentUser() && !!this.getStoredToken();
    },

    getUserRole() {
      const user = this.getCurrentUser();
      return user ? user.role : 'guest';
    },

    async login(identifier, password, preferredRole = 'customer') {
      if (!identifier || !identifier.trim()) {
        return { success: false, message: 'Please enter your registered email address or mobile number.' };
      }
      if (!password) {
        return { success: false, message: 'Please enter your account password.' };
      }

      const res = await PedalPalApi.request('/auth/login', {
        method: 'POST',
        body: { identifier: identifier.trim(), password }
      });

      if (!res.ok) {
        return { success: false, status: res.status, message: res.message };
      }

      const user = saveAuthSession(res.data, preferredRole);
      return { success: true, user };
    },

    async register(userData) {
      const email = (userData.email || '').trim().toLowerCase();
      const mobile = (userData.phone || userData.mobile || '').trim();
      const fullName = (userData.fullName || '').trim();
      const password = userData.password || '';

      if (!fullName) {
        return { success: false, message: 'Please enter your full legal name.' };
      }
      if (!email || !/^[A-Za-z][A-Za-z0-9._%+-]{2,}@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(email)) {
        return { success: false, message: 'Please enter a valid email address starting with letters (e.g. name@gmail.com).' };
      }
      if (!mobile || !/^[6-9]\d{9}$/.test(mobile)) {
        return { success: false, message: 'Please enter a valid 10-digit Indian mobile number.' };
      }

      const backendRole = toBackendRole(userData.role);
      const res = await PedalPalApi.request('/auth/register', {
        method: 'POST',
        body: {
          fullName,
          email,
          mobile,
          password,
          roles: [backendRole]
        }
      });

      if (!res.ok) {
        return { success: false, status: res.status, message: res.message };
      }

      return { success: true, user: mapBackendUser(res.data, userData.role) };
    },

    async sendVerificationOtp(identifier) {
      const res = await PedalPalApi.request('/auth/otp/send', {
        method: 'POST',
        body: { identifier: (identifier || '').trim() }
      });
      return res.ok
        ? { success: true, message: res.data?.message || 'OTP sent.' }
        : { success: false, message: res.message };
    },

    async verifyOtp(identifier, otp) {
      const res = await PedalPalApi.request('/auth/otp/verify', {
        method: 'POST',
        body: { identifier: (identifier || '').trim(), otp: (otp || '').trim() }
      });
      return res.ok
        ? { success: true, message: res.data?.message || 'Verified successfully.' }
        : { success: false, message: res.message };
    },

    async sendLoginOtp(identifier) {
      const res = await PedalPalApi.request('/auth/login/otp/send', {
        method: 'POST',
        body: { identifier: (identifier || '').trim() }
      });
      return res.ok
        ? { success: true, message: res.data?.message || 'Login OTP sent.' }
        : { success: false, message: res.message };
    },

    async loginWithOtp(identifier, otp, preferredRole = 'customer') {
      const res = await PedalPalApi.request('/auth/login/otp', {
        method: 'POST',
        body: { identifier: (identifier || '').trim(), otp: (otp || '').trim() }
      });
      if (!res.ok) {
        return { success: false, message: res.message };
      }
      const user = saveAuthSession(res.data, preferredRole);
      return { success: true, user };
    },

    async sendForgotPasswordOtp(identifier) {
      const res = await PedalPalApi.request('/auth/forgot-password/otp/send', {
        method: 'POST',
        body: { identifier: (identifier || '').trim() }
      });
      return res.ok
        ? { success: true, message: res.data?.message || 'Password reset OTP sent.' }
        : { success: false, message: res.message };
    },

    async resetPassword(email, otp, newPassword) {
      const res = await PedalPalApi.request('/auth/forgot-password/reset', {
        method: 'POST',
        body: {
          email: (email || '').trim().toLowerCase(),
          otp: (otp || '').trim(),
          newPassword
        }
      });
      return res.ok
        ? { success: true, message: res.data?.message || 'Password reset successfully.' }
        : { success: false, message: res.message };
    },

    async fetchProfile() {
      if (typeof PedalPalApi === 'undefined' || !this.getStoredToken()) {
        return { success: false, message: 'Not authenticated.' };
      }
      const res = await PedalPalApi.request('/users/me', { method: 'GET' });
      if (!res.ok) {
        return { success: false, message: res.message };
      }
      const cur = this.getCurrentUser() || {};
      const mapped = mapBackendUser(res.data, cur.role);
      const merged = Object.assign({}, cur, mapped, {
        avatar: cur.avatar || mapped.avatar
      });
      PedalPalStorage.setCurrentUser(merged);
      return { success: true, user: merged };
    },

    async updateProfile(fullName) {
      const cleanName = (fullName || '').trim();
      if (!cleanName || cleanName.length < 2 || !/^\p{L}+(?:\s+\p{L}+)*$/u.test(cleanName)) {
        return { success: false, message: 'Full name can contain only letters and spaces (2 to 100 characters).' };
      }
      const res = await PedalPalApi.request('/users/me', {
        method: 'PUT',
        body: { fullName: cleanName }
      });
      if (!res.ok) {
        return { success: false, message: res.message };
      }
      const cur = this.getCurrentUser() || {};
      const mapped = mapBackendUser(res.data, cur.role);
      const merged = Object.assign({}, cur, mapped, {
        avatar: cur.avatar || mapped.avatar
      });
      PedalPalStorage.setCurrentUser(merged);
      return { success: true, user: merged };
    },

    async changePassword(currentPassword, newPassword) {
      if (!currentPassword) {
        return { success: false, message: 'Current password is required.' };
      }
      if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9])[\x21-\x7E]{8,72}$/.test(newPassword || '')) {
        return { success: false, message: 'New password must be 8-72 chars with uppercase, lowercase, number, and special character.' };
      }
      const res = await PedalPalApi.request('/users/me/password', {
        method: 'PUT',
        body: { currentPassword, newPassword }
      });
      return res.ok
        ? { success: true, message: res.data?.message || 'Password changed successfully.' }
        : { success: false, message: res.message };
    },

    async updateAdminUserStatus(userId, accountStatus) {
      const allowed = ['PENDING_VERIFICATION', 'ACTIVE', 'SUSPENDED', 'BLOCKED'];
      if (!allowed.includes(accountStatus)) {
        return { success: false, message: 'Invalid account status.' };
      }
      if (typeof PedalPalApi === 'undefined' || !PedalPalApi.getToken()) {
        return { success: false, message: 'Admin authentication token is missing. Please sign in as Admin.' };
      }
      const res = await PedalPalApi.request(`/admin/users/${encodeURIComponent(userId)}/status`, {
        method: 'PATCH',
        body: { accountStatus }
      });
      return res.ok
        ? { success: true, user: res.data }
        : { success: false, message: res.message };
    },

    async switchPortalRole(targetFrontendRole) {
      const user = this.getCurrentUser();
      const token = this.getStoredToken();
      if (!user || !token || typeof PedalPalApi === 'undefined') {
        return { success: false, message: 'Please sign in first.' };
      }
      if (targetFrontendRole !== 'owner' && targetFrontendRole !== 'customer') {
        return { success: false, message: 'Unsupported portal role.' };
      }

      const targetBackendRole = toBackendRole(targetFrontendRole);
      const currentRoles = Array.isArray(user.roles) ? user.roles : [];

      if (!currentRoles.includes(targetBackendRole)) {
        const addRes = await PedalPalApi.request('/users/me/roles', {
          method: 'POST',
          body: { role: targetBackendRole }
        });
        if (!addRes.ok) {
          return { success: false, message: addRes.message || 'Could not activate role.' };
        }
        const refreshRes = await PedalPalApi.request('/users/me/refresh-token', { method: 'POST' });
        if (!refreshRes.ok || !refreshRes.data || !refreshRes.data.token) {
          return { success: false, message: 'Role activated, please sign in again to refresh session.' };
        }
        saveAuthSession(refreshRes.data, targetFrontendRole);
      } else {
        user.role = targetFrontendRole;
        PedalPalStorage.setCurrentUser(user);
      }

      const isPages = window.location.pathname.includes('/pages/');
      const prefix = isPages ? '' : 'pages/';
      window.location.href = targetFrontendRole === 'owner'
        ? prefix + 'owner-dashboard.html'
        : prefix + 'customer-dashboard.html';
      return { success: true };
    },

    logout() {
      const currentUser = this.getCurrentUser();
      const isAdminSession = window.location.pathname.includes('admin-') || (currentUser && currentUser.role === 'admin');
      if (typeof PedalPalApi !== 'undefined') {
        PedalPalApi.clearToken();
      } else {
        try { localStorage.removeItem('pedalpal_jwt_token'); } catch (e) {}
      }
      PedalPalStorage.setCurrentUser(null);
      const isPages = window.location.pathname.includes('/pages/');
      if (isAdminSession) {
        window.location.href = isPages ? 'admin-login.html' : 'pages/admin-login.html';
        return;
      }
      window.location.href = isPages ? '../index.html' : 'index.html';
    },

    requireAuth(allowedRoles = []) {
      const user = this.getCurrentUser();
      const hasToken = !!this.getStoredToken();
      const isPages = window.location.pathname.includes('/pages/');
      const prefix = isPages ? '' : 'pages/';

      if (!user || !hasToken) {
        const currentFile = window.location.pathname.split('/').pop() || 'index.html';
        const redirectParam = encodeURIComponent(currentFile + window.location.search);
        const loginPage = (allowedRoles.length === 1 && allowedRoles[0] === 'admin') ? 'admin-login.html' : 'login.html';
        window.location.href = `${prefix}${loginPage}?redirect=${redirectParam}`;
        return false;
      }

      if (allowedRoles.length > 0 && !allowedRoles.includes(user.role)) {
        alert(`Access Restricted: This section requires ${allowedRoles.join(' or ')} permission.`);
        if (user.role === 'owner') {
          window.location.href = prefix + 'owner-dashboard.html';
        } else if (user.role === 'admin') {
          window.location.href = prefix + 'admin-dashboard.html';
        } else {
          window.location.href = prefix + 'customer-dashboard.html';
        }
        return false;
      }

      return true;
    }
  };
})();

window.PedalPalAuth = Auth;
