/**
 * Centralized Fetch API client pointing strictly to the API Gateway (port 8080).
 * Never fakes backend responses when the server is offline.
 */
window.Api = {
  async request(path, options = {}) {
    const baseUrl = window.SHOPSPHERE_CONFIG.API_BASE_URL;
    const token = window.Auth.getToken();

    const headers = {
      Accept: "application/json",
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(options.headers || {})
    };

    let response;
    try {
      response = await fetch(`${baseUrl}${path}`, {
        ...options,
        headers
      });
    } catch (networkErr) {
      const err = new Error(
        `Cannot reach ShopSphere API Gateway at ${baseUrl}. Make sure Eureka, API Gateway, and backend services are running.`
      );
      err.isNetworkError = true;
      throw err;
    }

    let payload = null;
    const text = await response.text();
    if (text) {
      try {
        payload = JSON.parse(text);
      } catch {
        payload = { message: text };
      }
    }

    if (response.status === 401 && !options.skipAuthRedirect) {
      if (window.Auth.getToken()) {
        window.Auth.clearSession();
      }
      const err = new Error((payload && payload.message) || "Session expired. Please login again.");
      err.status = 401;
      throw err;
    }

    if (!response.ok) {
      let message = (payload && payload.message) || `Request failed (${response.status})`;
      if (payload && payload.details && typeof payload.details === "object") {
        const firstDetails = Object.entries(payload.details)
          .map(([k, v]) => `${k}: ${v}`)
          .join("; ");
        if (firstDetails) message = `${message} (${firstDetails})`;
      }
      const err = new Error(message);
      err.status = response.status;
      err.payload = payload;
      throw err;
    }

    return payload;
  },

  get(path, opts) {
    return this.request(path, { ...opts, method: "GET" });
  },
  post(path, body, opts) {
    return this.request(path, { ...opts, method: "POST", body: JSON.stringify(body) });
  },
  put(path, body, opts) {
    return this.request(path, { ...opts, method: "PUT", body: body !== undefined ? JSON.stringify(body) : undefined });
  },
  patch(path, body, opts) {
    return this.request(path, { ...opts, method: "PATCH", body: body !== undefined ? JSON.stringify(body) : undefined });
  },
  delete(path, opts) {
    return this.request(path, { ...opts, method: "DELETE" });
  }
};
