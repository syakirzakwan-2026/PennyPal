// PennyPal web frontend. Talks to the Java backend via /api/* endpoints.
let currentUser = null;

const $ = (id) => document.getElementById(id);

// ---------- helpers ----------
async function api(endpoint, data) {
  const res = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data || {}),
  });
  const json = await res.json().catch(() => ({ error: "Bad server response." }));
  if (!res.ok) throw new Error(json.error || "Request failed.");
  return json;
}

function statusTag(status) {
  const s = status.toUpperCase();
  if (s.includes("OVERDUE")) return `<span class="tag overdue">${status}</span>`;
  if (s.includes("PAID")) return `<span class="tag paid">${status}</span>`;
  return `<span class="tag pending">${status}</span>`;
}

// ---------- auth ----------
$("btn-show-register").onclick = () => {
  $("login-form").classList.add("hidden");
  $("register-form").classList.remove("hidden");
  $("auth-message").textContent = "";
};
$("btn-show-login").onclick = () => {
  $("register-form").classList.add("hidden");
  $("login-form").classList.remove("hidden");
  $("auth-message").textContent = "";
};

$("login-password").addEventListener("keydown", (e) => {
  if (e.key === "Enter") $("btn-login").click();
});
$("login-email").addEventListener("keydown", (e) => {
  if (e.key === "Enter") $("btn-login").click();
});

$("btn-login").onclick = async () => {
  try {
    currentUser = await api("/api/login", {
      email: $("login-email").value,
      password: $("login-password").value,
    });
    enterApp();
  } catch (e) {
    $("auth-message").textContent = e.message;
  }
};

$("reg-language").addEventListener("keydown", (e) => {
  if (e.key === "Enter") $("btn-register").click();
});

$("btn-register").onclick = async () => {
  try {
    currentUser = await api("/api/register", {
      name: $("reg-name").value,
      username: $("reg-username").value,
      email: $("reg-email").value,
      password: $("reg-password").value,
      university: $("reg-university").value,
      city: $("reg-city").value,
      area: $("reg-area").value,
      currency: $("reg-currency").value,
      language: $("reg-language").value,
    });
    enterApp();
  } catch (e) {
    $("auth-message").textContent = e.message;
  }
};

$("btn-logout").onclick = () => {
  currentUser = null;
  $("app-screen").classList.add("hidden");
  $("auth-screen").classList.remove("hidden");
  $("login-password").value = "";
};

function enterApp() {
  $("auth-screen").classList.add("hidden");

  // branded splash: logo pops in, bar fills, then fades out into the app
  const splash = $("login-transition");
  splash.classList.remove("hidden", "fade-out");
  // force a reflow so the animation restarts on repeat logins
  void splash.offsetWidth;
  setTimeout(() => splash.classList.add("fade-out"), 1600);
  setTimeout(() => splash.classList.add("hidden"), 2050);

  $("app-screen").classList.remove("hidden");
  $("welcome-label").textContent = `Hi, ${currentUser.username || currentUser.name} (${currentUser.userId})`;
  // admins land on their System Overview; students on the AI Home page
  if (currentUser.role === "Admin") {
    $("admin-tab-btn").classList.remove("hidden");
    goTab("admin");
  } else {
    $("admin-tab-btn").classList.add("hidden");
    goTab("home");
  }
  if (!homeMessages.children.length) {
    addHomeMsg("bot", "Welcome back, " + currentUser.name + "! 👋 I can check who owes you, "
      + "explain how splitting works, or walk you through settling up. What would you like to do?");
  }
  refreshAll();
}

// ---------- tabs ----------
const QUOTES = [
  "A penny saved is a penny earned — and a penny split fairly is a friendship kept.",
  "Roommates who settle together, stay together.",
  "Track today, settle tomorrow, stress never.",
  "Shared bills shouldn't mean shared headaches.",
  "Every ringgit accounted for, every friend still smiling.",
  "The best budgets are built together.",
];

document.querySelectorAll(".tab").forEach((btn) => {
  btn.onclick = () => {
    document.querySelectorAll(".tab").forEach((b) => b.classList.remove("active"));
    btn.classList.add("active");
    document.querySelectorAll(".tab-page").forEach((p) => p.classList.add("hidden"));
    $(`tab-${btn.dataset.tab}`).classList.remove("hidden");
    // rotating quote on every page except Home (Home has the marketing section)
    const footer = $("quote-footer");
    if (btn.dataset.tab === "home") {
      footer.classList.add("hidden");
    } else {
      footer.classList.remove("hidden");
      footer.classList.add("tab-page"); // reuse the fade animation
      $("quote-text").textContent = QUOTES[Math.floor(Math.random() * QUOTES.length)];
    }
    refreshAll();
  };
});

// ---------- dashboard ----------
async function loadDashboard() {
  const d = await api("/api/dashboard", { userId: currentUser.userId });

  // gate: user without any group sees a blurred page with a join prompt
  const noGroup = d.groups.length === 0;
  $("dashboard-gate").classList.toggle("hidden", !noGroup);
  $("dashboard-content").classList.toggle("blurred", noGroup);

  const gBody = $("groups-table").querySelector("tbody");
  gBody.innerHTML = d.groups.length
    ? d.groups
        .map(
          (g) =>
            `<tr><td>${g.id}</td><td>${g.name}</td>
             <td><button class="btn small" onclick="openGroup('${g.id}')">Open</button></td></tr>`
        )
        .join("")
    : `<tr><td colspan="3" class="muted">No groups yet.</td></tr>`;

  $("reminders-list").innerHTML = d.reminders.length
    ? d.reminders.map((r) => `<li>🔔 ${r.message}</li>`).join("")
    : `<li class="muted">No reminders.</li>`;

  const sBody = $("settlements-table").querySelector("tbody");
  sBody.innerHTML = d.settlements.length
    ? d.settlements
        .map(
          (s) =>
            `<tr><td>${s.id}</td><td>${s.rel}</td><td>MYR ${s.amount}</td>
             <td>${s.due}</td><td>${statusTag(s.status)}</td>
             <td><button class="btn small" onclick="goTab('settlements')">Pay</button></td></tr>`
        )
        .join("")
    : `<tr><td colspan="6" class="muted">No settlements.</td></tr>`;
}

function goTab(name) {
  document.querySelector(`.tab[data-tab="${name}"]`).click();
}

// ---------- group ----------
let currentGroup = null;

async function loadGroupSelect() {
  const d = await api("/api/dashboard", { userId: currentUser.userId });
  const sel = $("group-select");
  sel.innerHTML = d.groups.length
    ? d.groups.map((g) => `<option value="${g.id}">${g.name} (${g.id})</option>`).join("")
    : `<option value="">(no groups)</option>`;
  const ai = $("ai-group-select");
  ai.innerHTML = sel.innerHTML;
  const noGroup = d.groups.length === 0;
  $("group-gate").classList.toggle("hidden", !noGroup);
  $("group-content").classList.toggle("blurred", noGroup);
  if (d.groups.length && (!currentGroup || !d.groups.find((g) => g.id === currentGroup))) {
    currentGroup = d.groups[0].id;
  }
  if (currentGroup) {
    sel.value = currentGroup;
    ai.value = currentGroup;
  }
}

$("group-select").onchange = () => {
  currentGroup = $("group-select").value;
  loadGroup();
};

async function openGroup(groupId) {
  currentGroup = groupId;
  goTab("group");
}

async function loadGroup() {
  if (!currentGroup) return;
  let g;
  try {
    g = await api("/api/group", { groupId: currentGroup, userId: currentUser.userId });
  } catch (e) {
    $("members-label").textContent = e.message;
    return;
  }

  $("members-label").textContent =
    "Members: " + g.members.map((m) => `${m.name} (${m.id})`).join(", ");
  $("joincode-label").innerHTML =
    "Invite friends — share this join code: <b>" + g.joinCode + "</b>"
    + (g.hasPassword ? " <span class='muted'>(password required)</span>" : " <span class='muted'>(no password)</span>");

  const body = $("expenses-table").querySelector("tbody");
  body.innerHTML = g.expenses.length
    ? g.expenses
        .map(
          (e) =>
            `<tr><td>${e.id}</td><td>${e.desc}</td><td>MYR ${e.amount}</td>
             <td>${e.payer}</td><td>${e.date}</td>
             <td>${e.shares.map((s) => `${s.who}=${s.share}`).join(", ")}</td></tr>`
        )
        .join("")
    : `<tr><td colspan="6" class="muted">No expenses yet.</td></tr>`;

  // payer dropdown + participant checkboxes
  $("exp-payer").innerHTML = g.members
    .map((m) => `<option value="${m.id}">${m.name} (${m.id})</option>`)
    .join("");
  $("exp-participants").innerHTML = g.members
    .map(
      (m) =>
        `<label><input type="checkbox" value="${m.id}" checked>${m.name}</label>`
    )
    .join("");
}

$("btn-add-expense").onclick = async () => {
  if (!currentGroup) return;
  const participants = [...$("exp-participants").querySelectorAll("input:checked")]
    .map((c) => c.value)
    .join(",");
  try {
    await api("/api/expense", {
      groupId: currentGroup,
      userId: currentUser.userId,
      description: $("exp-desc").value,
      amount: $("exp-amount").value,
      payerId: $("exp-payer").value,
      participants,
    });
    $("expense-message").textContent = "";
    $("expense-message").style.color = "var(--accent2)";
    $("expense-message").textContent = "Expense added and saved.";
    $("exp-desc").value = "";
    $("exp-amount").value = "";
    loadGroup();
    loadDashboard();
    setTimeout(() => ($("expense-message").textContent = ""), 4000);
  } catch (e) {
    $("expense-message").style.color = "var(--danger)";
    $("expense-message").textContent = e.message;
  }
};

$("btn-add-member").onclick = async () => {
  if (!currentGroup) return;
  const chosen = $("member-select").value;
  if (!chosen) {
    $("member-message").textContent = "No eligible students to add.";
    return;
  }
  try {
    await api("/api/member", { groupId: currentGroup, userId: chosen });
    $("member-message").textContent = "";
    loadGroup();
    loadDashboard();
  } catch (e) {
    $("member-message").textContent = e.message;
  }
};

// load registered non-member students into member-select
async function loadNonMembers() {
  const d = await api("/api/dashboard", { userId: currentUser.userId });
  $("member-select").innerHTML =
    `<option value="">— select student —</option>` +
    d.nonMembers.map((u) => `<option value="${u.id}">${u.name} (${u.id})</option>`).join("");
}

// ---------- settlements ----------
let selectedSettlement = null;

async function loadSettlements() {
  const d = await api("/api/dashboard", { userId: currentUser.userId });
  const body = $("pay-table").querySelector("tbody");
  body.innerHTML = d.settlements.length
    ? d.settlements
        .map(
          (s) =>
            `<tr class="selectable" data-id="${s.id}"><td>${s.id}</td><td>${s.rel}</td>
             <td>MYR ${s.amount}</td><td>${s.due}</td><td>${statusTag(s.status)}</td></tr>`
        )
        .join("")
    : `<tr><td colspan="5" class="muted">No settlements.</td></tr>`;

  body.querySelectorAll("tr.selectable").forEach((row) => {
    row.onclick = () => {
      body.querySelectorAll("tr").forEach((r) => r.classList.remove("selected"));
      row.classList.add("selected");
      selectedSettlement = row.dataset.id;
    };
  });

  // reliability is computed server-side in the dashboard payload
  $("reliability-label").textContent = d.reliability || "";
}

$("btn-pay").onclick = async () => {
  if (!selectedSettlement) {
    $("pay-message").textContent = "Select a settlement row first.";
    return;
  }
  try {
    // optional receipt attachment (read as base64, stored server-side)
    let receiptName = "";
    const fileInput = $("pay-receipt");
    if (fileInput.files.length) {
      const file = fileInput.files[0];
      if (file.size > 2 * 1024 * 1024) {
        $("pay-message").textContent = "Receipt must be under 2 MB.";
        return;
      }
      const b64 = await new Promise((resolve) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result.split(",")[1]);
        reader.readAsDataURL(file);
      });
      const up = await api("/api/receipt-upload", {
        settlementId: selectedSettlement,
        fileName: file.name,
        content: b64,
      });
      receiptName = up.receiptName;
    }
    await api("/api/pay", {
      settlementId: selectedSettlement,
      amount: $("pay-amount").value,
      receiptName,
    });
    $("pay-message").textContent = "";
    $("pay-amount").value = "";
    fileInput.value = "";
    loadSettlements();
    loadDashboard();
  } catch (e) {
    $("pay-message").textContent = e.message;
  }
};

// ---------- tools ----------
let selectedArea = null;
async function loadAreas() {
  const d = await api("/api/dashboard", { userId: currentUser.userId });
  const current = selectedArea || $("area-select").value;
  $("area-select").innerHTML = d.areas
    .map((a) => `<option>${a}</option>`)
    .join("");
  if (current && d.areas.includes(current)) {
    $("area-select").value = current;
  }
  selectedArea = $("area-select").value;
  if (selectedArea) loadLivingCost();
}

async function loadLivingCost() {
  const area = $("area-select").value;
  if (!area) return;
  try {
    const d = await api("/api/livingcost", { area });
    $("livingcost-result").innerHTML =
      `<table><thead><tr><th>Category</th><th>Amount</th><th>Type</th><th>Source</th><th>Updated</th></tr></thead><tbody>` +
      d.rows
        .map(
          (r) =>
            `<tr><td>${r.category}</td><td>MYR ${r.amount}</td><td>${r.type}</td>
             <td>${r.source}</td><td>${r.updated}</td></tr>`
        )
        .join("") +
      `</tbody></table><p class="muted">Estimated monthly total: MYR ${d.total}</p>`;
  } catch (e) {
    $("livingcost-result").innerHTML = `<p class="error">${e.message}</p>`;
  }
}

$("area-select").onchange = () => {
  selectedArea = $("area-select").value;
  loadLivingCost();
};

$("btn-convert").onclick = async () => {
  try {
    const d = await api("/api/convert", {
      amount: $("conv-amount").value,
      from: $("conv-from").value,
      to: $("conv-to").value,
    });
    $("convert-result").innerHTML = `✅ <b>${$("conv-amount").value} ${$("conv-from").value} = ${d.result} ${$("conv-to").value}</b><br><span class="muted">${d.meta}</span>`;
  } catch (e) {
    $("convert-result").innerHTML = `<span class="error">${e.message}</span>`;
  }
};

// ---------- AI ----------
$("btn-ai").onclick = async () => {
  const groupId = $("ai-group-select").value;
  if (!groupId) {
    $("ai-output").textContent = "No group available to analyse.";
    return;
  }
  $("ai-output").textContent = "Contacting AI service...";
  $("btn-ai").disabled = true;
  try {
    // gather the group's real totals first (server recomputes from records)
    const summary = await api("/api/ai", {
      groupId,
      userId: currentUser.userId,
      total: "0.00",
    });
    $("ai-output").textContent = summary.reply;
  } catch (e) {
    $("ai-output").textContent =
      "⚠️ " + e.message + "\nYour expense records and other features are still available.";
  } finally {
    $("btn-ai").disabled = false;
  }
};

// ---------- boot ----------
async function refreshAll() {
  if (!currentUser) return;
  try {
    await Promise.all([
      loadDashboard(),
      loadGroupSelect(),
      loadSettlements(),
      loadAreas(),
      loadNonMembers(),
      loadGroup(),
      loadProfile(),
      loadAnalytics(),
      loadTrips(),
      loadAdminOverview(),
    ]);
  } catch (e) {
    console.error(e);
  }
}

// ---------- FAQ chat widget ----------
const chatPanel = $("chat-panel");
const chatMessages = $("chat-messages");

$("chat-toggle").onclick = () => {
  chatPanel.classList.toggle("hidden");
  if (!chatPanel.classList.contains("hidden") && !chatMessages.children.length) {
    addChatMsg("bot", "Hi! 👋 I'm the PennyPal assistant. Ask me anything about adding expenses, "
      + "splitting bills, payments, reminders or the currency tools.");
  }
  $("chat-input").focus();
};
$("chat-close").onclick = () => chatPanel.classList.add("hidden");

function addChatMsg(who, text) {
  const div = document.createElement("div");
  div.className = "chat-msg " + who;
  div.textContent = text;
  chatMessages.appendChild(div);
  chatMessages.scrollTop = chatMessages.scrollHeight;
}

async function sendChat() {
  const text = $("chat-input").value.trim();
  if (!text) return;
  addChatMsg("user", text);
  $("chat-input").value = "";
  try {
    const d = await api("/api/chat", { message: text });
    addChatMsg("bot", d.reply);
  } catch (e) {
    addChatMsg("bot", "Sorry, I couldn't process that right now.");
  }
}
$("chat-send").onclick = sendChat;
$("chat-input").addEventListener("keydown", (e) => {
  if (e.key === "Enter") sendChat();
});

// ---------- click logo to return to dashboard ----------
$("brand-logo").onclick = () => {
  if (currentUser) goTab("dashboard");
};

// ---------- profile ----------
async function loadProfile() {
  // reuse the dashboard payload's user info via a dedicated fetch
  const d = await api("/api/profile-view", { userId: currentUser.userId });
  $("prof-name").value = d.name || "";
  $("prof-university").value = d.university || "";
  $("prof-city").value = d.city || "";
  $("prof-area").value = d.area || "";
  $("prof-currency").value = d.currency || "MYR";
  $("prof-language").value = d.language || "EN";
  $("profile-id").textContent = "User ID: " + currentUser.userId;
  $("profile-role").textContent = "Role: " + currentUser.role;
  // my groups list
  const dash = await api("/api/dashboard", { userId: currentUser.userId });
  $("profile-groups").innerHTML = dash.groups.length
    ? dash.groups.map((g) => `<li>👥 <b>${g.name}</b> (${g.id})</li>`).join("")
    : `<li class="muted">Not in any group yet — join one from the Group tab.</li>`;
  $("profile-avatar").textContent = (d.name || "U").trim().charAt(0).toUpperCase();
}

$("btn-save-profile").onclick = async () => {
  try {
    const d = await api("/api/profile", {
      userId: currentUser.userId,
      name: $("prof-name").value,
      university: $("prof-university").value,
      city: $("prof-city").value,
      area: $("prof-area").value,
      currency: $("prof-currency").value,
      language: $("prof-language").value,
    });
    currentUser.name = d.name;
    $("welcome-label").textContent = `Hi, ${d.name} (${currentUser.userId})`;
    const msg = $("profile-message");
    msg.style.color = "var(--accent2)";
    msg.textContent = "Profile saved successfully.";
    setTimeout(() => (msg.textContent = ""), 4000);
  } catch (e) {
    const msg = $("profile-message");
    msg.style.color = "var(--danger)";
    msg.textContent = e.message;
  }
};

// ---------- home AI hero chat ----------
const homeMessages = $("home-chat-messages");

function addHomeMsg(who, text) {
  const div = document.createElement("div");
  div.className = "chat-msg " + who;
  div.textContent = text;
  homeMessages.appendChild(div);
  homeMessages.scrollTop = homeMessages.scrollHeight;
}

async function sendHomeChat(text) {
  const question = (text || $("home-chat-input").value).trim();
  if (!question) return;
  addHomeMsg("user", question);
  $("home-chat-input").value = "";
  try {
    // try a live account-aware answer first (Java FAQ bot handles the rest)
    const q = question.toLowerCase();
    let answered = false;
    if (currentUser && (q.includes("who owes") || q.includes("owes me") || q.includes("what do i owe") || q.includes("do i owe") || q.includes("balance"))) {
      const d = await api("/api/dashboard", { userId: currentUser.userId });
      const lines = [];
      const owedToMe = d.settlements.filter((s) => s.rel.startsWith("You owe") === false && !s.status.includes("PAID"));
      const iOwe = d.settlements.filter((s) => s.rel.startsWith("You owe") && !s.status.includes("PAID"));
      // aggregate by person for a clean summary
      function aggregate(list) {
        const byPerson = {};
        list.forEach((s) => {
          const person = s.rel.split(" — ")[0];
          const amt = parseFloat(s.amount);
          byPerson[person] = (byPerson[person] || 0) + amt;
        });
        return Object.entries(byPerson)
          .map(([person, total]) => "• " + person + " — MYR " + total.toFixed(2))
          .join("\n");
      }
      if (owedToMe.length) {
        lines.push("People who owe you in total:");
        lines.push(aggregate(owedToMe));
      }
      if (iOwe.length) {
        lines.push("You still owe in total:");
        lines.push(aggregate(iOwe));
      }
      if (!lines.length) {
        lines.push("Great news — nothing outstanding! Everyone is fully settled. 🎉");
      }
      addHomeMsg("bot", lines.join("\n"));
      answered = true;
    }
    if (!answered) {
      const d = await api("/api/chat", { message: question });
      addHomeMsg("bot", d.reply);
    }
  } catch (e) {
    addHomeMsg("bot", "Sorry, I couldn't answer that right now. Try the tabs above for your groups and settlements.");
  }
}

$("home-chat-send").onclick = () => sendHomeChat();
$("home-chat-input").addEventListener("keydown", (e) => {
  if (e.key === "Enter") sendHomeChat();
});
document.querySelectorAll(".chip").forEach((c) => {
  c.onclick = () => sendHomeChat(c.dataset.q);
});

// ---------- spending analytics ----------
const CHART_COLORS = ["#2563eb", "#22c58b", "#f59e0b", "#e0245e", "#7c3aed", "#0ea5e9", "#94a3b8"];

async function loadAnalytics() {
  const d = await api("/api/analytics", { userId: currentUser.userId });

  // category table
  const tbody = $("category-table").querySelector("tbody");
  tbody.innerHTML = d.categories
    .map(
      (c, i) =>
        `<tr><td><span class="chart-color-dot" style="background:${CHART_COLORS[i % CHART_COLORS.length]}"></span>${c.name}</td>
         <td>MYR ${c.total}</td></tr>`
    )
    .join("");
  $("analytics-total").textContent = "Total across your groups: MYR " + d.grandTotal;

  drawPieChart(d.categories.map((c) => c.cents), d.categories.map((c) => c.name));
  drawTrendChart(d.months);
}

function drawPieChart(values, labels) {
  const canvas = $("pie-chart");
  const ctx = canvas.getContext("2d");
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  const total = values.reduce((a, b) => a + b, 0);
  if (total === 0) {
    ctx.fillStyle = "#5b6f8f";
    ctx.font = "14px sans-serif";
    ctx.textAlign = "center";
    ctx.fillText("No expenses recorded yet.", canvas.width / 2, canvas.height / 2);
    return;
  }
  const cx = canvas.width / 2, cy = canvas.height / 2, r = Math.min(cx, cy) - 10;
  let start = -Math.PI / 2;
  values.forEach((v, i) => {
    const slice = (v / total) * Math.PI * 2;
    ctx.beginPath();
    ctx.moveTo(cx, cy);
    ctx.arc(cx, cy, r, start, start + slice);
    ctx.closePath();
    ctx.fillStyle = CHART_COLORS[i % CHART_COLORS.length];
    ctx.fill();
    start += slice;
  });
  // white ring center -> donut look
  ctx.beginPath();
  ctx.arc(cx, cy, r * 0.55, 0, Math.PI * 2);
  ctx.fillStyle = "#ffffff";
  ctx.fill();
  ctx.fillStyle = "#14263f";
  ctx.font = "bold 16px sans-serif";
  ctx.textAlign = "center";
  ctx.fillText("MYR " + (total / 100).toFixed(2), cx, cy + 4);
}

function drawTrendChart(months) {
  const canvas = $("trend-chart");
  const ctx = canvas.getContext("2d");
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  const max = Math.max(...months.map((m) => m.cents), 1);
  const pad = 40, w = canvas.width - pad * 2, h = canvas.height - pad * 2;
  const barArea = w / months.length;
  // axis
  ctx.strokeStyle = "#c9d9f2";
  ctx.beginPath();
  ctx.moveTo(pad, canvas.height - pad);
  ctx.lineTo(canvas.width - pad, canvas.height - pad);
  ctx.stroke();
  months.forEach((m, i) => {
    const barH = (m.cents / max) * (h - 10);
    const x = pad + barArea * i + barArea * 0.2;
    const y = canvas.height - pad - barH;
    const grad = ctx.createLinearGradient(0, y, 0, canvas.height - pad);
    grad.addColorStop(0, "#2563eb");
    grad.addColorStop(1, "#7c3aed");
    ctx.fillStyle = grad;
    ctx.fillRect(x, y, barArea * 0.6, barH);
    // value label
    ctx.fillStyle = "#14263f";
    ctx.font = "11px sans-serif";
    ctx.textAlign = "center";
    if (m.cents > 0) ctx.fillText("RM" + (m.cents / 100).toFixed(0), x + (barArea * 0.6) / 2, y - 5);
    // month label
    ctx.fillStyle = "#5b6f8f";
    ctx.fillText(m.label, x + (barArea * 0.6) / 2, canvas.height - pad + 16);
  });
}

// ---------- trip mode ----------
async function loadTrips() {
  const d = await api("/api/trips", { userId: currentUser.userId });
  const container = $("trips-container");
  container.innerHTML = d.trips.length
    ? d.trips
        .map(
          (t) => `
    <div class="card trip-card">
      <h3>🧳 ${t.name} (${t.id})</h3>
      <div class="trip-stats">
        <div class="trip-stat"><div class="v">MYR ${t.budget}</div><div class="l">Trip budget</div></div>
        <div class="trip-stat"><div class="v">MYR ${t.spent}</div><div class="l">Total expenses</div></div>
        <div class="trip-stat"><div class="v">MYR ${t.remaining}</div><div class="l">Remaining budget</div></div>
        <div class="trip-stat"><div class="v">MYR ${t.contributed}</div><div class="l">Fund collected</div></div>
        <div class="trip-stat"><div class="v">MYR ${t.fundRemaining}</div><div class="l">Fund left vs spending</div></div>
      </div>
      <div class="progress-outer"><div class="progress-inner" style="width:${Math.min(100, (parseFloat(t.spent) / parseFloat(t.budget)) * 100)}%"></div></div>
      <p class="muted">My contribution: MYR ${t.myContribution}</p>
      <h3 style="margin-top:14px">Members &amp; contributions</h3>
      <table><thead><tr><th>Member</th><th>Contribution</th></tr></thead>
        <tbody>${t.members.map((m) => `<tr><td>${m.name}</td><td>MYR ${m.contribution}</td></tr>`).join("")}</tbody></table>
      <div class="form-row" style="margin-top:8px">
        <select id="trip-member-select-${t.id}" class="trip-member-select"></select>
        <button class="btn small" onclick="tripAddMember('${t.id}')">Add member</button>
        <input id="trip-contrib-${t.id}" placeholder="Contribute RM e.g. 200.00">
        <button class="btn small" onclick="tripContribute('${t.id}')">Add contribution</button>
      </div>
      <h3 style="margin-top:14px">Trip expense history</h3>
      <table><thead><tr><th>Description</th><th>Amount</th><th>Paid by</th><th>Date</th></tr></thead>
        <tbody>${t.expenses.map((e) => `<tr><td>${e.desc}</td><td>MYR ${e.amount}</td><td>${e.payer}</td><td>${e.date}</td></tr>`).join("") || '<tr><td colspan="4" class="muted">No trip expenses yet.</td></tr>'}</tbody></table>
      <div class="form-row" style="margin-top:8px">
        <input id="trip-exp-desc-${t.id}" placeholder="Expense description">
        <input id="trip-exp-amount-${t.id}" placeholder="Amount e.g. 150.00">
        <button class="btn primary small" onclick="tripAddExpense('${t.id}')">Add trip expense</button>
      </div>
      <p id="trip-msg-${t.id}" class="error"></p>
    </div>`
        )
        .join("")
    : `<div class="card"><p class="muted">No trips yet — create one above!</p></div>`;

  // non-member student options for each trip
  const dashboard = await api("/api/dashboard", { userId: currentUser.userId });
  d.trips.forEach((t) => {
    const sel = $("trip-member-select-" + t.id);
    if (sel) {
      sel.innerHTML =
        `<option value="">— select student —</option>` +
        dashboard.nonMembers.map((u) => `<option value="${u.id}">${u.name} (${u.id})</option>`).join("");
    }
  });
}

async function tripAddMember(tripId) {
  const userId = $("trip-member-select-" + tripId).value;
  if (!userId) return;
  try {
    await api("/api/trip-add-member", { tripId, userId });
    loadTrips();
  } catch (e) {
    $("trip-msg-" + tripId).textContent = e.message;
  }
}

async function tripContribute(tripId) {
  const amount = $("trip-contrib-" + tripId).value;
  try {
    await api("/api/trip-contribute", { tripId, userId: currentUser.userId, amount });
    loadTrips();
  } catch (e) {
    $("trip-msg-" + tripId).textContent = e.message;
  }
}

async function tripAddExpense(tripId) {
  const description = $("trip-exp-desc-" + tripId).value;
  const amount = $("trip-exp-amount-" + tripId).value;
  try {
    await api("/api/trip-expense", { tripId, userId: currentUser.userId, description, amount });
    loadTrips();
  } catch (e) {
    $("trip-msg-" + tripId).textContent = e.message;
  }
}

$("btn-create-trip").onclick = async () => {
  try {
    await api("/api/trip-create", {
      userId: currentUser.userId,
      name: $("trip-name").value,
      budget: $("trip-budget").value,
    });
    $("trip-create-message").textContent = "";
    $("trip-name").value = "";
    $("trip-budget").value = "";
    loadTrips();
  } catch (e) {
    $("trip-create-message").textContent = e.message;
  }
};


// ---------- create group from the no-group gate ----------
$("btn-gate-create-group").onclick = async () => {
  const name = $("gate-group-name").value.trim();
  if (!name) {
    $("gate-group-message").textContent = "Enter a group name first.";
    return;
  }
  try {
    const d = await api("/api/group-create", {
      userId: currentUser.userId,
      name,
      password: $("gate-group-password").value,
    });
    $("gate-group-message").style.color = "var(--accent2)";
    $("gate-group-message").textContent =
      "Group created! Share this join code with your housemates: " + d.joinCode;
    refreshAll();
    setTimeout(() => goTab("dashboard"), 2500);
  } catch (e) {
    $("gate-group-message").textContent = e.message;
  }
};

$("btn-gate-join").onclick = async () => {
  try {
    await api("/api/group-join", {
      userId: currentUser.userId,
      joinCode: $("gate-join-code").value,
      password: $("gate-join-password").value,
    });
    $("gate-join-message").textContent = "";
    refreshAll();
    goTab("dashboard");
  } catch (e) {
    $("gate-join-message").textContent = e.message;
  }
};


// ---------- admin overview ----------
async function loadAdminOverview() {
  if (currentUser.role !== "Admin") return;
  try {
    const d = await api("/api/admin-overview", { userId: currentUser.userId });
    $("admin-stats").innerHTML = [
      ["Students", d.students], ["Admins", d.admins], ["Groups", d.groups],
      ["Expenses", d.expenses], ["Total expenses", "MYR " + d.totalExpense],
      ["Settlements", d.settlements], ["Pending", d.pending], ["Paid", d.paid],
      ["Outstanding", "MYR " + d.outstanding], ["Reminders", d.reminders], ["Trips", d.trips],
    ].map(([label, v]) => `<div class="trip-stat"><div class="v">${v}</div><div class="l">${label}</div></div>`).join("");
    $("admin-users").querySelector("tbody").innerHTML = d.users
      .map((u) => `<tr><td>${u.id}</td><td>${u.name}</td><td>${u.role}</td></tr>`).join("");
    $("admin-areas").textContent = d.areas.join(", ");
    $("admin-rates").innerHTML = d.rates.length
      ? d.rates.map((r) => `${r.pair} = ${r.rate} (updated ${r.updated})`).join("<br>")
      : "No stored rates.";
  } catch (e) {
    $("admin-stats").innerHTML = `<p class="error">${e.message}</p>`;
  }
}


// ---------- admin: reference data management ----------
async function adminAction(endpoint, payload, msgId) {
  try {
    await api(endpoint, { userId: currentUser.userId, ...payload });
    const msg = $(msgId);
    msg.style.color = "var(--accent2)";
    msg.textContent = "Done.";
    loadAdminOverview();
    setTimeout(() => (msg.textContent = ""), 3000);
  } catch (e) {
    const msg = $(msgId);
    msg.style.color = "var(--danger)";
    msg.textContent = e.message;
  }
}

$("btn-admin-area-save").onclick = () => adminAction("/api/admin-area-save", {
  area: $("admin-area").value, category: $("admin-category").value.toUpperCase(),
  amount: $("admin-amount").value, currency: $("admin-currency").value.toUpperCase(),
  university: $("admin-university").value, city: $("admin-city").value,
  source: $("admin-source").value,
}, "admin-area-message");

$("btn-admin-area-delete").onclick = () => adminAction("/api/admin-area-delete", {
  area: $("admin-area").value,
}, "admin-area-message");

$("btn-admin-rate-save").onclick = () => adminAction("/api/admin-rate-save", {
  from: $("admin-rate-from").value.toUpperCase(), to: $("admin-rate-to").value.toUpperCase(),
  rate: $("admin-rate-value").value,
}, "admin-rate-message");

$("btn-admin-rate-delete").onclick = () => adminAction("/api/admin-rate-delete", {
  from: $("admin-rate-from").value.toUpperCase(), to: $("admin-rate-to").value.toUpperCase(),
}, "admin-rate-message");

$("btn-admin-user-delete").onclick = () => adminAction("/api/admin-user-delete", {
  targetUserId: $("admin-delete-user").value.trim(),
}, "admin-manage-message");

$("btn-admin-group-delete").onclick = () => adminAction("/api/admin-group-delete", {
  groupId: $("admin-delete-group").value.trim(),
}, "admin-manage-message");
