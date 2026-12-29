/**
 * Shopping Cart state manager (persists cart items in localStorage).
 * Final prices and stock availability are always re-verified with the real backend API.
 */
window.Cart = {
  KEY: "shopsphere_cart",

  getItems() {
    try {
      return JSON.parse(localStorage.getItem(this.KEY) || "[]");
    } catch {
      return [];
    }
  },

  save(items) {
    localStorage.setItem(this.KEY, JSON.stringify(items));
    window.dispatchEvent(new CustomEvent("cart:updated", { detail: { count: this.getCount() } }));
  },

  getCount() {
    return this.getItems().reduce((sum, item) => sum + (Number(item.quantity) || 0), 0);
  },

  getSubtotal() {
    return this.getItems().reduce(
      (sum, item) => sum + (Number(item.price) || 0) * (Number(item.quantity) || 0),
      0
    );
  },

  addItem(product, qty = 1) {
    const items = this.getItems();
    const existing = items.find((i) => Number(i.id) === Number(product.id));
    const maxStock = Number(product.quantity ?? 99);
    if (maxStock <= 0) {
      window.UI.toast("This product is currently out of stock.", "warning");
      return false;
    }

    if (existing) {
      const nextQty = Math.min(existing.quantity + qty, maxStock);
      existing.quantity = nextQty;
      existing.price = product.price;
      existing.stock = maxStock;
      existing.name = product.name;
      existing.imageUrl = product.imageUrl;
    } else {
      items.push({
        id: product.id,
        name: product.name,
        category: product.category,
        brand: product.brand || "",
        price: Number(product.price),
        imageUrl: product.imageUrl || "",
        quantity: Math.min(Math.max(1, qty), maxStock),
        stock: maxStock
      });
    }
    this.save(items);
    window.UI.toast(`Added "${product.name}" to cart.`, "success");
    return true;
  },

  updateQuantity(productId, quantity) {
    const items = this.getItems();
    const item = items.find((i) => Number(i.id) === Number(productId));
    if (!item) return;
    const safeQty = Math.max(1, Number(quantity) || 1);
    item.quantity = item.stock ? Math.min(safeQty, item.stock) : safeQty;
    this.save(items);
  },

  removeItem(productId) {
    const items = this.getItems().filter((i) => Number(i.id) !== Number(productId));
    this.save(items);
  },

  clear() {
    this.save([]);
  }
};
