/* ============================================================
  ZAMAN MARKET — app.js
   Shared logic: API base, auth/session, cart badge, toast, nav.
   ============================================================ */

const API_BASE = "http://localhost:8082/api";

/* ---------- Session helpers ---------- */
const Session = {
  // support legacy `lumina_*` keys by falling back when needed
  getToken: () => localStorage.getItem("zaman_token") || localStorage.getItem("lumina_token"),
  getUser: () => {
    const raw = localStorage.getItem("zaman_user") || localStorage.getItem("lumina_user");
    return raw ? JSON.parse(raw) : null;
  },
  save: (jwtResponse) => {
    // write both new and legacy keys to avoid breakage for existing sessions
    localStorage.setItem("zaman_token", jwtResponse.token);
    localStorage.setItem("lumina_token", jwtResponse.token);
    const userObj = JSON.stringify({
      userId: jwtResponse.userId,
      email: jwtResponse.email,
      firstName: jwtResponse.firstName,
      lastName: jwtResponse.lastName,
      roles: jwtResponse.roles
    });
    localStorage.setItem("zaman_user", userObj);
    localStorage.setItem("lumina_user", userObj);
  },
  clear: () => {
    localStorage.removeItem("zaman_token");
    localStorage.removeItem("zaman_user");
    localStorage.removeItem("lumina_token");
    localStorage.removeItem("lumina_user");
  },
  isLoggedIn: () => !!(localStorage.getItem("zaman_token") || localStorage.getItem("lumina_token"))
};

/* ---------- API wrapper ---------- */
async function api(path, options = {}) {
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  const token = Session.getToken();
  if (token) headers["Authorization"] = "Bearer " + token;

  const res = await fetch(API_BASE + path, { ...options, headers });

  if (res.status === 401) {
    Session.clear();
    if (!location.pathname.endsWith("login.html")) {
      window.location.href = "login.html";
    }
    throw new Error("Unauthorized");
  }

  const contentType = res.headers.get("content-type") || "";
  // read JSON when available, otherwise read text for debugging
  let data = null;
  if (contentType && contentType.toLowerCase().includes("application/json")) {
    try {
      data = await res.json();
    } catch (e) {
      // malformed JSON, fall back to raw text
      data = await res.text();
      console.error("Failed to parse JSON response:", data);
    }
  } else {
    // capture plain text/html response for debugging and return it as data
    const text = await res.text();
    if (text) console.error("API non-JSON response (status=" + res.status + "):", text);
    data = text;
  }

  if (!res.ok) {
    const msg = (data && (data.message || Object.values(data)[0])) || "Something went wrong";
    const err = new Error(msg);
    err.status = res.status;
    err.data = data;
    throw err;
  }
  return data;
}

/* ---------- Toast ---------- */
function showToast(message, isError = false) {
  let toast = document.querySelector(".toast");
  if (!toast) {
    toast = document.createElement("div");
    toast.className = "toast";
    document.body.appendChild(toast);
  }
  toast.textContent = message;
  toast.classList.toggle("error", isError);
  toast.classList.add("show");
  clearTimeout(toast._timer);
  toast._timer = setTimeout(() => toast.classList.remove("show"), 2800);
}

/* ---------- Currency formatting (BDT) ---------- */
function formatPrice(value) {
  if (value === null || value === undefined) return "0";
  return "৳" + Number(value).toLocaleString("en-IN", { maximumFractionDigits: 0 });
}

function effectivePrice(product) {
  return product.specialPrice != null ? product.specialPrice : product.price;
}

function hasAdminAccess(user = Session.getUser()) {
  const roles = (user?.roles || []).map((role) => String(role));
  return roles.includes("ROLE_ADMIN") || roles.includes("ROLE_SELLER");
}

function updateAdminNavLink() {
  const navLinks = document.querySelector(".nav-links");
  if (!navLinks) return;

  const existingAdminLinks = navLinks.querySelectorAll('a[href="admin.html"]');
  existingAdminLinks.forEach((link) => {
    const item = link.closest("li");
    if (item) item.style.display = "none";
  });

  let adminItem = navLinks.querySelector(".nav-admin-link");
  if (!adminItem) {
    adminItem = document.createElement("li");
    adminItem.className = "nav-admin-link";
    adminItem.innerHTML = '<a href="admin.html">Admin</a>';
    navLinks.appendChild(adminItem);
  }

  adminItem.style.display = hasAdminAccess() ? "block" : "none";
}

/* ---------- Nav auth state + cart badge ---------- */
async function refreshNavState() {
  const authArea = document.getElementById("navAuthArea");
  const cartBadge = document.getElementById("cartBadge");
  const user = Session.getUser();

  updateAdminNavLink();

  if (authArea) {
    if (user) {
      authArea.innerHTML = `
        <a href="profile.html" class="icon-btn" title="Profile" aria-label="Profile">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
        </a>
        <a href="orders.html" class="icon-btn" title="My Orders" aria-label="My Orders">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 7L12 3 4 7v10l8 4 8-4V7z"/><path d="M4 7l8 4 8-4M12 11v10"/></svg>
        </a>
        <button class="icon-btn" id="logoutBtn" title="Logout" aria-label="Logout">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 21H5a2 2 0 01-2-2V5a2 2 0 012-2h4"/><path d="M16 17l5-5-5-5M21 12H9"/></svg>
        </button>
      `;
      document.getElementById("logoutBtn").addEventListener("click", () => {
        Session.clear();
        showToast("লগআউট সম্পন্ন হয়েছে");
        setTimeout(() => (window.location.href = "index.html"), 600);
      });
    } else {
      authArea.innerHTML = `<a href="login.html" class="btn btn-outline btn-sm">Sign In</a>`;
    }
  }

  if (cartBadge) {
    if (user) {
      try {
        const cart = await api("/cart");
        const count = (cart.cartItems || []).reduce((sum, i) => sum + i.quantity, 0);
        cartBadge.textContent = count;
        cartBadge.style.display = count > 0 ? "flex" : "none";
      } catch (e) {
        cartBadge.style.display = "none";
      }
    } else {
      cartBadge.style.display = "none";
    }
  }
}

document.addEventListener("DOMContentLoaded", refreshNavState);
