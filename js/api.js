/**
 * PedalPal Spring Boot API Client (js/api.js)
 * Central HTTP wrapper for communicating with Spring Boot microservices.
 */

const PedalPalApi = (function () {
  const IDENTITY_BASE_URL = '/api';
  const VEHICLE_BASE_URL = 'http://localhost:8082/api';
  const TOKEN_KEY = 'pedalpal_jwt_token';

  function getToken() {
    try {
      return localStorage.getItem(TOKEN_KEY) || null;
    } catch (e) {
      return null;
    }
  }

  function setToken(token) {
    try {
      if (!token) {
        localStorage.removeItem(TOKEN_KEY);
      } else {
        localStorage.setItem(TOKEN_KEY, token);
      }
    } catch (e) {
      console.error('Error saving JWT token:', e);
    }
  }

  function clearToken() {
    setToken(null);
  }

  function handleUnauthorized(status, path, hadToken) {
    if (status !== 401 || !hadToken || (path && path.startsWith('/auth/'))) {
      return;
    }
    clearToken();
    try { localStorage.removeItem('pedalpal_current_user'); } catch (e) {}
    const pathname = window.location.pathname || '';
    const isPages = pathname.includes('/pages/');
    const isAdminPage = pathname.includes('admin-');
    if (isAdminPage) {
      window.location.replace(isPages ? 'admin-login.html' : 'pages/admin-login.html');
    } else if (!pathname.endsWith('login.html')) {
      window.location.replace(isPages ? 'login.html' : 'pages/login.html');
    }
  }

  async function request(path, options = {}) {
    const baseUrl = options.baseUrl || IDENTITY_BASE_URL;
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    const token = getToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    try {
      const response = await fetch(`${baseUrl}${path}`, {
        method: options.method || 'GET',
        headers,
        body: options.body ? JSON.stringify(options.body) : undefined
      });

      let data = null;
      const text = await response.text();
      if (text) {
        try {
          data = JSON.parse(text);
        } catch (e) {
          data = { message: text };
        }
      }

      if (!response.ok) {
        handleUnauthorized(response.status, path, !!token);
        let errMsg = (data && data.message) ? data.message : `Request failed (${response.status})`;
        if (data && data.errors && typeof data.errors === 'object') {
          const firstErr = Object.values(data.errors)[0];
          if (firstErr) errMsg = firstErr;
        }
        return { ok: false, status: response.status, data, message: errMsg };
      }

      return { ok: true, status: response.status, data };
    } catch (err) {
      const serverLabel = baseUrl.includes('8082')
        ? 'vehicle-service (http://localhost:8082)'
        : 'authentication server (http://localhost:8081)';
      return {
        ok: false,
        status: 0,
        data: null,
        message: `Cannot reach ${serverLabel}. Make sure the service is running and CORS is enabled.`
      };
    }
  }

  async function vehicleRequest(path, options = {}) {
    return request(path, Object.assign({}, options, { baseUrl: VEHICLE_BASE_URL }));
  }

  async function vehicleUpload(path, formData, method = 'POST') {
    const headers = {};
    const token = getToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    try {
      const response = await fetch(`${VEHICLE_BASE_URL}${path}`, {
        method,
        headers,
        body: formData
      });

      let data = null;
      const text = await response.text();
      if (text) {
        try {
          data = JSON.parse(text);
        } catch (e) {
          data = { message: text };
        }
      }

      if (!response.ok) {
        handleUnauthorized(response.status, path, !!token);
        let errMsg = (data && data.message) ? data.message : `Upload failed (${response.status})`;
        if (data && data.errors && typeof data.errors === 'object') {
          const firstErr = Object.values(data.errors)[0];
          if (firstErr) errMsg = firstErr;
        }
        return { ok: false, status: response.status, data, message: errMsg };
      }

      return { ok: true, status: response.status, data };
    } catch (err) {
      return {
        ok: false,
        status: 0,
        data: null,
        message: 'Cannot reach vehicle-service (http://localhost:8082). Make sure the service is running and CORS is enabled.'
      };
    }
  }

  return {
    IDENTITY_BASE_URL,
    VEHICLE_BASE_URL,
    getToken,
    setToken,
    clearToken,
    request,
    vehicleRequest,
    vehicleUpload
  };
})();

window.PedalPalApi = PedalPalApi;
