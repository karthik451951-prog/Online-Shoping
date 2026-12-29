/**
 * ShopSphere Frontend Configuration
 * ALL backend API requests MUST go through the Spring Cloud API Gateway (port 8080).
 */
window.SHOPSPHERE_CONFIG = {
  API_BASE_URL: "http://localhost:8080",
  CURRENCY_SYMBOL: "₹",
  LOW_STOCK_THRESHOLD: 10,
  FALLBACK_IMAGE:
    "data:image/svg+xml;charset=UTF-8," +
    encodeURIComponent(
      `<svg xmlns="http://www.w3.org/2000/svg" width="800" height="600" viewBox="0 0 800 600">
        <defs>
          <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#e0e7ff"/>
            <stop offset="100%" stop-color="#ccfbf1"/>
          </linearGradient>
        </defs>
        <rect width="800" height="600" fill="url(#g)"/>
        <g fill="#4f46e5" opacity="0.75" transform="translate(340,220)">
          <rect x="10" y="30" width="100" height="80" rx="12" fill="none" stroke="#4f46e5" stroke-width="6"/>
          <path d="M35 30 V18 A25 25 0 0 1 85 18 V30" fill="none" stroke="#4f46e5" stroke-width="6"/>
        </g>
        <text x="400" y="385" text-anchor="middle" font-family="Inter,Arial,sans-serif" font-size="26" font-weight="700" fill="#1e293b">ShopSphere Product</text>
      </svg>`
    )
};

window.formatCurrency = function (amount) {
  const num = Number(amount || 0);
  return `${window.SHOPSPHERE_CONFIG.CURRENCY_SYMBOL}${num.toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })}`;
};

window.formatDate = function (isoString) {
  if (!isoString) return "—";
  const d = new Date(isoString);
  if (Number.isNaN(d.getTime())) return isoString;
  return d.toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit"
  });
};

window.escapeHtml = function (str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
};

window.productImageUrl = function (url) {
  return url && url.trim() ? url.trim() : window.SHOPSPHERE_CONFIG.FALLBACK_IMAGE;
};
