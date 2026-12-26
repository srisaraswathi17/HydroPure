import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  onSnapshot,
  updateDoc,
  serverTimestamp
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

const STORAGE_KEY = "hydropure_admin_web_cfg";
const THEME_KEY = "hydropure_admin_theme";

const $ = (id) => document.getElementById(id);

function el(tag, attrs = {}, children = []) {
  const node = document.createElement(tag);
  for (const [key, val] of Object.entries(attrs)) {
    if (key === "className") node.className = val;
    else if (key === "text") node.textContent = val;
    else if (key.startsWith("on") && typeof val === "function") {
      node.addEventListener(key.slice(2).toLowerCase(), val);
    } else if (val !== undefined && val !== null) {
      node.setAttribute(key, String(val));
    }
  }
  for (const child of children) {
    if (child) node.appendChild(typeof child === "string" ? document.createTextNode(child) : child);
  }
  return node;
}

function formatInr(amount) {
  return "₹" + Number(amount || 0).toLocaleString("en-IN");
}

function showToast(msg) {
  const t = $("toast");
  t.textContent = msg;
  t.classList.remove("hidden");
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => t.classList.add("hidden"), 2600);
}

function copyText(text, label = "Copied!") {
  navigator.clipboard?.writeText(text)
    .then(() => showToast(label))
    .catch(() => showToast("Copy failed"));
}

// Theme toggle
const savedTheme = localStorage.getItem(THEME_KEY) || "light";
document.documentElement.setAttribute("data-theme", savedTheme);
$("theme-toggle").textContent = savedTheme === "dark" ? "☀️" : "🌙";
$("theme-toggle").addEventListener("click", () => {
  const next = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
  document.documentElement.setAttribute("data-theme", next);
  localStorage.setItem(THEME_KEY, next);
  $("theme-toggle").textContent = next === "dark" ? "☀️" : "🌙";
});

// Resolve Firebase config from config.js or browser localStorage
function loadConfig() {
  const base = window.HYDROPURE_CONFIG || {};
  let stored = {};
  try {
    stored = JSON.parse(localStorage.getItem(STORAGE_KEY) || "{}");
  } catch {
    stored = {};
  }
  return {
    apiKey: (base.apiKey || stored.apiKey || "").trim(),
    authDomain: (base.authDomain || stored.authDomain || "gen-lang-client-0690248993.firebaseapp.com").trim(),
    projectId: (base.projectId || stored.projectId || "gen-lang-client-0690248993").trim(),
    appId: (base.appId || stored.appId || "").trim(),
    databaseId: (base.databaseId || "ai-studio-android-aquapure-42d55681-2d60-4d0f-9f55-847a58bfbd26").trim(),
    adminEmail: (base.adminEmail || "srisaraswathi717@gmail.com").trim().toLowerCase()
  };
}

let state = {
  tab: "orders",
  search: "",
  orders: [],
  users: [],
  bookings: [],
  unsubs: []
};

function clearListeners() {
  state.unsubs.forEach((u) => {
    try { u(); } catch { /* noop */ }
  });
  state.unsubs = [];
}

function pillClassForOrder(status, orderType) {
  if (orderType === "DEALER_BULK") return "pill pill-indigo";
  if (status === "DELIVERED") return "pill pill-emerald";
  if (status === "CANCELLED") return "pill pill-coral";
  return "pill pill-amber";
}

function pillClassForDealer(status) {
  if (status === "APPROVED") return "pill pill-emerald";
  if (status === "PENDING") return "pill pill-amber";
  if (status === "REJECTED") return "pill pill-coral";
  return "pill pill-neutral";
}

function pillClassForBooking(status) {
  if (status === "COMPLETED") return "pill pill-emerald";
  if (status === "CANCELLED") return "pill pill-coral";
  if (status === "ASSIGNED") return "pill pill-indigo";
  return "pill pill-amber";
}

function sortByUpdatedDesc(list) {
  return [...list].sort((a, b) => {
    const ta = a.updatedAt?.toMillis ? a.updatedAt.toMillis() : 0;
    const tb = b.updatedAt?.toMillis ? b.updatedAt.toMillis() : 0;
    return tb - ta;
  });
}

function renderKPIs() {
  $("kpi-orders").textContent = String(state.orders.length);
  const rev = state.orders
    .filter((o) => o.status !== "CANCELLED")
    .reduce((sum, o) => sum + Number(o.totalInr || 0), 0);
  $("kpi-revenue").textContent = formatInr(rev);
  $("kpi-dealers").textContent = String(state.users.filter((u) => u.dealerStatus === "PENDING").length);
  $("kpi-bookings").textContent = String(
    state.bookings.filter((b) => b.status === "REQUESTED" || b.status === "ASSIGNED").length
  );
}

function matchesSearch(fields) {
  const q = state.search.trim().toLowerCase();
  if (!q) return true;
  return fields.some((f) => String(f || "").toLowerCase().includes(q));
}

function renderOrders(db) {
  const container = $("panel-orders");
  container.replaceChildren();
  const filtered = sortByUpdatedDesc(state.orders).filter((o) =>
    matchesSearch([o.id, o.customerName, o.customerEmail, o.itemsSummary, o.shippingAddress, o.orderType, o.status])
  );
  if (!filtered.length) {
    container.appendChild(el("div", { className: "card empty", text: "No matching orders yet. New orders from the Android app appear here instantly." }));
    return;
  }
  for (const o of filtered) {
    const nextMap = { PLACED: "CONFIRMED", CONFIRMED: "SHIPPED", SHIPPED: "DELIVERED" };
    const nextStatus = nextMap[o.status];
    const actions = el("div", { className: "actions" });
    if (nextStatus) {
      actions.appendChild(el("button", {
        className: "btn btn-primary",
        text: `Mark ${nextStatus}`,
        onClick: async () => {
          try {
            await updateDoc(doc(db, "orders", o.id), { status: nextStatus, updatedAt: serverTimestamp() });
            showToast(`Order marked ${nextStatus}`);
          } catch (e) {
            showToast(e.message || "Update failed");
          }
        }
      }));
    }
    if (o.status !== "CANCELLED" && o.status !== "DELIVERED") {
      actions.appendChild(el("button", {
        className: "btn btn-danger",
        text: "Cancel",
        onClick: async () => {
          try {
            await updateDoc(doc(db, "orders", o.id), { status: "CANCELLED", updatedAt: serverTimestamp() });
            showToast("Order cancelled");
          } catch (e) {
            showToast(e.message || "Cancel failed");
          }
        }
      }));
    }

    container.appendChild(el("article", { className: "card" }, [
      el("div", { className: "item-header" }, [
        el("div", {}, [
          el("h3", { className: "item-title", text: o.customerName || "Customer" }),
          el("div", { className: "item-id-row" }, [
            el("span", { className: "item-id mono", text: `ID: ${o.id}` }),
            el("button", {
              className: "copy-btn",
              text: "Copy",
              onClick: () => copyText(o.id, "Full Order ID copied!")
            })
          ])
        ]),
        el("span", { className: pillClassForOrder(o.status, o.orderType), text: o.orderType === "DEALER_BULK" ? `BULK · ${o.status}` : o.status })
      ]),
      el("p", { className: "meta", text: o.itemsSummary || "" }),
      el("p", { className: "meta", text: `📍 ${o.shippingAddress || ""}` }),
      el("p", { className: "amount mono", text: `${formatInr(o.totalInr)}  •  ${o.paymentMethod || ""}` }),
      actions
    ]));
  }
}

function renderDealers(db) {
  const container = $("panel-dealers");
  container.replaceChildren();
  const filtered = sortByUpdatedDesc(state.users).filter((u) =>
    matchesSearch([u.id, u.displayName, u.businessName, u.email, u.gstNumber, u.dealerStatus, u.role])
  );
  if (!filtered.length) {
    container.appendChild(el("div", { className: "card empty", text: "No user or dealer records found yet." }));
    return;
  }
  for (const u of filtered) {
    const actions = el("div", { className: "actions" });
    if (u.dealerStatus === "PENDING" || u.dealerStatus === "REJECTED") {
      actions.appendChild(el("button", {
        className: "btn btn-emerald",
        text: "Approve Dealer",
        onClick: async () => {
          try {
            await updateDoc(doc(db, "users", u.id), {
              role: "DEALER",
              dealerStatus: "APPROVED",
              updatedAt: serverTimestamp()
            });
            showToast("Dealer approved — wholesale prices unlocked!");
          } catch (e) {
            showToast(e.message || "Approval failed");
          }
        }
      }));
    }
    if (u.dealerStatus === "PENDING" || u.dealerStatus === "APPROVED") {
      actions.appendChild(el("button", {
        className: "btn btn-danger",
        text: u.dealerStatus === "APPROVED" ? "Revoke" : "Reject",
        onClick: async () => {
          try {
            await updateDoc(doc(db, "users", u.id), {
              role: "CUSTOMER",
              dealerStatus: "REJECTED",
              updatedAt: serverTimestamp()
            });
            showToast("Dealer status updated to REJECTED");
          } catch (e) {
            showToast(e.message || "Update failed");
          }
        }
      }));
    }

    container.appendChild(el("article", { className: "card" }, [
      el("div", { className: "item-header" }, [
        el("div", {}, [
          el("h3", { className: "item-title", text: u.businessName || u.displayName || "Account" }),
          el("p", { className: "meta", text: u.email || "" })
        ]),
        el("span", { className: pillClassForDealer(u.dealerStatus), text: u.dealerStatus || "NONE" })
      ]),
      el("p", { className: "meta mono", text: `Role: ${u.role || "CUSTOMER"}  •  UID: ${u.id}` }),
      u.gstNumber ? el("p", { className: "meta", text: `GST: ${u.gstNumber}  •  Phone: ${u.phone || "-"}` }) : null,
      actions
    ]));
  }
}

function renderService(db) {
  const container = $("panel-service");
  container.replaceChildren();
  const filtered = sortByUpdatedDesc(state.bookings).filter((b) =>
    matchesSearch([b.id, b.customerName, b.phone, b.address, b.serviceType, b.purifierModel, b.status])
  );
  if (!filtered.length) {
    container.appendChild(el("div", { className: "card empty", text: "No service bookings yet." }));
    return;
  }
  for (const b of filtered) {
    const noteInput = el("input", {
      type: "text",
      placeholder: "Technician note...",
      value: b.technicianNote || ""
    });
    const actions = el("div", { className: "actions" });
    if (b.status === "REQUESTED") {
      actions.appendChild(el("button", {
        className: "btn btn-primary",
        text: "Assign",
        onClick: async () => {
          try {
            await updateDoc(doc(db, "service_bookings", b.id), {
              status: "ASSIGNED",
              technicianNote: noteInput.value.trim() || "Technician assigned",
              updatedAt: serverTimestamp()
            });
            showToast("Service ticket assigned");
          } catch (e) {
            showToast(e.message || "Update failed");
          }
        }
      }));
    }
    if (b.status !== "COMPLETED" && b.status !== "CANCELLED") {
      actions.appendChild(el("button", {
        className: "btn btn-emerald",
        text: "Complete",
        onClick: async () => {
          try {
            await updateDoc(doc(db, "service_bookings", b.id), {
              status: "COMPLETED",
              technicianNote: noteInput.value.trim() || "Service completed",
              updatedAt: serverTimestamp()
            });
            showToast("Service marked completed");
          } catch (e) {
            showToast(e.message || "Update failed");
          }
        }
      }));
    }

    container.appendChild(el("article", { className: "card" }, [
      el("div", { className: "item-header" }, [
        el("div", {}, [
          el("h3", { className: "item-title", text: `${b.serviceType || "SERVICE"} • ${b.customerName || ""}` }),
          el("p", { className: "meta", text: `${b.purifierModel || ""}  •  ${b.preferredDate || ""} (${b.preferredSlot || ""})` })
        ]),
        el("span", { className: pillClassForBooking(b.status), text: b.status || "REQUESTED" })
      ]),
      el("p", { className: "meta", text: `📞 ${b.phone || ""}  •  📍 ${b.address || ""}` }),
      b.notes ? el("p", { className: "meta", text: `Customer note: ${b.notes}` }) : null,
      el("div", { className: "note-row" }, [noteInput]),
      actions
    ]));
  }
}

function renderAll(db) {
  renderKPIs();
  renderOrders(db);
  renderDealers(db);
  renderService(db);
}

function startLiveListeners(db) {
  clearListeners();
  $("sync-error").classList.add("hidden");
  const handleErr = (err) => {
    const box = $("sync-error");
    box.textContent = `Firestore sync error: ${err.message}`;
    box.classList.remove("hidden");
  };

  state.unsubs.push(
    onSnapshot(collection(db, "orders"), (snap) => {
      state.orders = snap.docs.map((d) => ({ id: d.id, ...d.data({ serverTimestamps: "estimate" }) }));
      renderAll(db);
    }, handleErr),
    onSnapshot(collection(db, "users"), (snap) => {
      state.users = snap.docs.map((d) => ({ id: d.id, ...d.data({ serverTimestamps: "estimate" }) }));
      renderAll(db);
    }, handleErr),
    onSnapshot(collection(db, "service_bookings"), (snap) => {
      state.bookings = snap.docs.map((d) => ({ id: d.id, ...d.data({ serverTimestamps: "estimate" }) }));
      renderAll(db);
    }, handleErr)
  );
}

// Tab switching & search
document.querySelectorAll(".tab").forEach((btn) => {
  btn.addEventListener("click", () => {
    const tab = btn.dataset.tab;
    state.tab = tab;
    document.querySelectorAll(".tab").forEach((b) => {
      const active = b.dataset.tab === tab;
      b.classList.toggle("active", active);
      b.setAttribute("aria-selected", String(active));
    });
    $("panel-orders").classList.toggle("hidden", tab !== "orders");
    $("panel-dealers").classList.toggle("hidden", tab !== "dealers");
    $("panel-service").classList.toggle("hidden", tab !== "service");
  });
});

$("search-input").addEventListener("input", (e) => {
  state.search = e.target.value || "";
  if (window.__hpDb) renderAll(window.__hpDb);
});

// Boot
function boot() {
  const cfg = loadConfig();
  if (!cfg.apiKey || !cfg.appId) {
    $("setup-card").classList.remove("hidden");
    $("config-form").addEventListener("submit", (e) => {
      e.preventDefault();
      localStorage.setItem(STORAGE_KEY, JSON.stringify({
        apiKey: $("cfg-api-key").value.trim(),
        authDomain: $("cfg-auth-domain").value.trim(),
        appId: $("cfg-app-id").value.trim(),
        projectId: cfg.projectId
      }));
      location.reload();
    });
    return;
  }

  const app = initializeApp({
    apiKey: cfg.apiKey,
    authDomain: cfg.authDomain,
    projectId: cfg.projectId,
    appId: cfg.appId
  });
  const auth = getAuth(app);
  const db = getFirestore(app, cfg.databaseId);
  window.__hpDb = db;
  const provider = new GoogleAuthProvider();

  $("sign-in-btn").addEventListener("click", async () => {
    $("auth-error").classList.add("hidden");
    try {
      await signInWithPopup(auth, provider);
    } catch (e) {
      $("auth-error").textContent = e.message || "Google Sign-In failed.";
      $("auth-error").classList.remove("hidden");
    }
  });

  $("sign-out-btn").addEventListener("click", async () => {
    clearListeners();
    await signOut(auth);
  });

  onAuthStateChanged(auth, async (user) => {
    if (!user) {
      clearListeners();
      $("auth-card").classList.remove("hidden");
      $("dashboard").classList.add("hidden");
      $("live-pill").classList.add("hidden");
      $("sign-out-btn").classList.add("hidden");
      return;
    }

    if ((user.email || "").toLowerCase() !== cfg.adminEmail) {
      await signOut(auth);
      $("auth-error").textContent = `Access denied for ${user.email}. Please sign in with ${cfg.adminEmail}.`;
      $("auth-error").classList.remove("hidden");
      return;
    }

    $("auth-card").classList.add("hidden");
    $("dashboard").classList.remove("hidden");
    $("live-pill").classList.remove("hidden");
    $("sign-out-btn").classList.remove("hidden");
    startLiveListeners(db);
  });
}

boot();
