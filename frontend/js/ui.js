/**
 * Shared UI chrome: Navbar, Category Strip, Footer, Toasts, Product Card builder, Skeletons.
 */
window.UI = {
  renderChrome(activePage = "") {
    const header = document.getElementById("app-header");
    const footer = document.getElementById("app-footer");
    const user = window.Auth.getUser();
    const cartCount = window.Cart.getCount();

    if (header) {
      header.innerHTML = `
        <div class="announcement-bar">
          Free shipping on orders above <strong>₹999</strong> • Powered by Java Spring Boot Microservices
        </div>
        <nav class="navbar">
          <div class="container nav-inner">
            <a href="index.html" class="brand">
              <span class="brand-mark">S</span>
              <span>ShopSphere</span>
            </a>

            <form class="nav-search" id="global-search-form">
              <input type="search" id="global-search-input" placeholder="Search headphones, watches, sneakers..." />
              <button type="submit" aria-label="Search">
                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
                  <circle cx="11" cy="11" r="8"></circle><path d="m21 21-4.35-4.35"></path>
                </svg>
              </button>
            </form>

            <div class="nav-links" id="nav-links">
              <a href="index.html" class="nav-link ${activePage === "home" ? "active" : ""}">Home</a>
              <a href="products.html" class="nav-link ${activePage === "products" ? "active" : ""}">Shop</a>
              ${
                user
                  ? `<a href="dashboard.html" class="nav-link ${activePage === "dashboard" ? "active" : ""}">My Account</a>`
                  : ""
              }
              ${
                user && user.role === "ADMIN"
                  ? `<a href="admin.html" class="nav-link ${activePage === "admin" ? "active" : ""}">Admin</a>`
                  : ""
              }
            </div>

            <div class="nav-actions">
              <a href="cart.html" class="icon-btn" aria-label="Shopping Cart">
                <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <circle cx="9" cy="21" r="1"></circle><circle cx="20" cy="21" r="1"></circle>
                  <path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"></path>
                </svg>
                <span>Cart</span>
                <span class="cart-badge" id="nav-cart-badge">${cartCount}</span>
              </a>
              ${
                user
                  ? `<button type="button" class="icon-btn" id="nav-logout-btn" title="${escapeHtml(user.email)}">Logout</button>`
                  : `<a href="login.html" class="btn btn-primary btn-sm">Sign In</a>`
              }
              <button type="button" class="mobile-toggle" id="mobile-menu-toggle" aria-label="Menu">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
                  <path d="M3 6h18M3 12h18M3 18h18"></path>
                </svg>
              </button>
            </div>
          </div>
          <div class="category-strip">
            <div class="container category-strip-inner">
              <a href="products.html" class="cat-pill">All Products</a>
              <a href="products.html?category=Electronics" class="cat-pill">Electronics</a>
              <a href="products.html?category=Fashion" class="cat-pill">Fashion</a>
              <a href="products.html?category=Home%20%26%20Living" class="cat-pill">Home &amp; Living</a>
              <a href="products.html?category=Sports%20%26%20Fitness" class="cat-pill">Sports &amp; Fitness</a>
              <a href="products.html?category=Beauty%20%26%20Care" class="cat-pill">Beauty &amp; Care</a>
              <a href="products.html?category=Books" class="cat-pill">Books</a>
            </div>
          </div>
        </nav>
      `;

      const form = document.getElementById("global-search-form");
      if (form) {
        form.addEventListener("submit", (e) => {
          e.preventDefault();
          const q = document.getElementById("global-search-input").value.trim();
          window.location.href = `products.html${q ? `?search=${encodeURIComponent(q)}` : ""}`;
        });
      }

      const logoutBtn = document.getElementById("nav-logout-btn");
      if (logoutBtn) {
        logoutBtn.addEventListener("click", () => window.Auth.logout("index.html"));
      }

      const mobileToggle = document.getElementById("mobile-menu-toggle");
      const navLinks = document.getElementById("nav-links");
      if (mobileToggle && navLinks) {
        mobileToggle.addEventListener("click", () => navLinks.classList.toggle("mobile-open"));
      }

      window.addEventListener("cart:updated", (e) => {
        const badge = document.getElementById("nav-cart-badge");
        if (badge) badge.textContent = e.detail.count;
      });
    }

    if (footer) {
      footer.innerHTML = `
        <footer class="footer">
          <div class="container">
            <div class="footer-grid">
              <div>
                <a href="index.html" class="brand" style="color:#fff;margin-bottom:0.85rem;">
                  <span class="brand-mark">S</span>
                  <span>ShopSphere</span>
                </a>
                <p style="font-size:0.9rem;color:#94a3b8;max-width:300px;">
                  Smart Shopping. Seamless Experience. Built on Java 21, Spring Boot 3, Spring Cloud Gateway,
                  Eureka Discovery, OpenFeign, and independent MySQL 8 databases.
                </p>
              </div>
              <div>
                <h4>Shop</h4>
                <ul>
                  <li><a href="products.html">All Products</a></li>
                  <li><a href="products.html?category=Electronics">Electronics</a></li>
                  <li><a href="products.html?category=Fashion">Fashion</a></li>
                  <li><a href="products.html?category=Home%20%26%20Living">Home &amp; Living</a></li>
                </ul>
              </div>
              <div>
                <h4>Account</h4>
                <ul>
                  <li><a href="login.html">Sign In / Register</a></li>
                  <li><a href="cart.html">Shopping Cart</a></li>
                  <li><a href="dashboard.html">My Orders</a></li>
                  <li><a href="admin.html">Admin Console</a></li>
                </ul>
              </div>
              <div>
                <h4>Architecture</h4>
                <ul>
                  <li><a href="http://localhost:8761" target="_blank" rel="noopener">Eureka Dashboard (8761)</a></li>
                  <li><a href="http://localhost:8080/swagger-ui.html" target="_blank" rel="noopener">Gateway Swagger UI (8080)</a></li>
                  <li><a href="http://localhost:8080/actuator/health" target="_blank" rel="noopener">Health Monitor</a></li>
                </ul>
              </div>
            </div>
            <div class="footer-bottom">
              <span>© ${new Date().getFullYear()} ShopSphere. Educational Microservices Project.</span>
              <span>Simulated Payments Only — Never enter real card or UPI credentials.</span>
            </div>
          </div>
        </footer>
      `;
    }

    if (!document.getElementById("toast-container")) {
      const container = document.createElement("div");
      container.id = "toast-container";
      container.className = "toast-container";
      document.body.appendChild(container);
    }
  },

  toast(message, type = "info") {
    let container = document.getElementById("toast-container");
    if (!container) {
      container = document.createElement("div");
      container.id = "toast-container";
      container.className = "toast-container";
      document.body.appendChild(container);
    }
    const el = document.createElement("div");
    el.className = `toast ${type}`;
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => {
      el.style.opacity = "0";
      el.style.transform = "translateX(20px)";
      el.style.transition = "0.2s ease";
      setTimeout(() => el.remove(), 220);
    }, 3200);
  },

  productCardHtml(product) {
    const qty = Number(product.quantity ?? 0);
    let stockBadge = `<span class="stock-pill stock-in">In Stock</span>`;
    if (!product.active || qty <= 0) {
      stockBadge = `<span class="stock-pill stock-out">Out of Stock</span>`;
    } else if (qty <= window.SHOPSPHERE_CONFIG.LOW_STOCK_THRESHOLD) {
      stockBadge = `<span class="stock-pill stock-low">Only ${qty} left</span>`;
    }

    const fallback = window.SHOPSPHERE_CONFIG.FALLBACK_IMAGE;
    const imgUrl = window.productImageUrl(product.imageUrl);
    const safeName = escapeHtml(product.name);
    const safeCategory = escapeHtml(product.category || "");
    const safeBrand = escapeHtml(product.brand || "ShopSphere");
    const disabled = !product.active || qty <= 0 ? "disabled" : "";
    const jsonAttr = encodeURIComponent(JSON.stringify(product));

    return `
      <article class="product-card">
        <a href="product-details.html?id=${product.id}" class="product-media">
          <img src="${escapeHtml(imgUrl)}" alt="${safeName}" loading="lazy"
               onerror="this.onerror=null;this.src='${fallback}';" />
          <span class="product-badge">${safeCategory}</span>
          ${stockBadge}
        </a>
        <div class="product-body">
          <div class="product-meta">
            <span>${safeBrand}</span>
            <span>#${product.id}</span>
          </div>
          <a href="product-details.html?id=${product.id}" class="product-title">${safeName}</a>
          <div class="product-price">${formatCurrency(product.price)}</div>
          <div class="product-actions">
            <button type="button" class="btn btn-primary btn-sm" ${disabled}
                    onclick="Cart.addItem(JSON.parse(decodeURIComponent('${jsonAttr}')), 1)">
              ${disabled ? "Unavailable" : "Add to Cart"}
            </button>
            <a href="product-details.html?id=${product.id}" class="btn btn-secondary btn-sm">View</a>
          </div>
        </div>
      </article>
    `;
  },

  skeletonCards(count = 4) {
    return Array.from({ length: count })
      .map(
        () => `
      <div class="product-card">
        <div class="skeleton" style="aspect-ratio:4/3;"></div>
        <div class="product-body">
          <div class="skeleton" style="height:12px;width:45%;margin-bottom:0.6rem;"></div>
          <div class="skeleton" style="height:18px;width:90%;margin-bottom:0.5rem;"></div>
          <div class="skeleton" style="height:22px;width:40%;margin-bottom:0.9rem;"></div>
          <div class="skeleton" style="height:36px;width:100%;"></div>
        </div>
      </div>`
      )
      .join("");
  },

  statusBadge(status) {
    const s = String(status || "UNKNOWN").toUpperCase();
    const cls =
      {
        PAID: "badge-paid",
        SUCCESS: "badge-success",
        DELIVERED: "badge-delivered",
        CONFIRMED: "badge-confirmed",
        SHIPPED: "badge-shipped",
        PENDING: "badge-pending",
        INITIATED: "badge-initiated",
        REFUNDED: "badge-refunded",
        FAILED: "badge-failed",
        CANCELLED: "badge-cancelled",
        ADMIN: "badge-admin",
        CUSTOMER: "badge-customer"
      }[s] || "badge-initiated";
    return `<span class="badge ${cls}">${escapeHtml(s)}</span>`;
  }
};
