package com.example.cloud

import android.content.Context
import com.example.R

object SuperAdminWebExporter {

    fun buildHtml(context: Context): String {
        val databaseId = context.getString(R.string.firestore_database_id)
        val projectId = "gen-lang-client-0818289865"
        val authDomain = "$projectId.firebaseapp.com"
        val apiKey = resolveGoogleServicesApiKey(context)

        return """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>KIFAF SaaS — Super Admin Portal</title>
  <style>
    * { box-sizing: border-box; font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif; }
    body { margin: 0; background: #0D182A; color: #F8FAFC; min-height: 100vh; }
    .wrap { max-width: 1100px; margin: 0 auto; padding: 24px 16px; }
    .topbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; border-bottom: 1px solid #243656; padding-bottom: 16px; margin-bottom: 20px; }
    .brand h1 { margin: 0; font-size: 22px; color: #E2BE74; letter-spacing: .5px; }
    .brand p { margin: 4px 0 0; font-size: 13px; color: #94A3B8; }
    .btn { background: #C89F53; color: #0D182A; border: none; border-radius: 10px; padding: 10px 16px; font-weight: 700; cursor: pointer; font-size: 13px; }
    .btn.secondary { background: #1E293B; color: #E2E8F0; border: 1px solid #334155; }
    .btn.danger { background: #B91C1C; color: #fff; }
    .btn.ok { background: #047857; color: #fff; }
    .card { background: #13223B; border: 1px solid #243656; border-radius: 14px; padding: 18px; margin-bottom: 18px; }
    .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 12px; margin-bottom: 18px; }
    .stat { background: #162844; border: 1px solid #294066; border-radius: 12px; padding: 14px; }
    .stat .k { font-size: 12px; color: #94A3B8; }
    .stat .v { font-size: 24px; font-weight: 800; color: #E2BE74; margin-top: 4px; }
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 10px; }
    input, select, textarea { width: 100%; padding: 10px; border-radius: 8px; border: 1px solid #334155; background: #0B1524; color: #F8FAFC; font-size: 13px; }
    label { display: block; font-size: 11px; color: #94A3B8; margin-bottom: 4px; font-weight: 600; }
    table { width: 100%; border-collapse: collapse; margin-top: 12px; font-size: 13px; }
    th, td { text-align: left; padding: 10px 8px; border-bottom: 1px solid #243656; vertical-align: middle; }
    th { color: #E2BE74; font-size: 12px; }
    .pill { display: inline-block; padding: 3px 9px; border-radius: 999px; font-size: 11px; font-weight: 700; text-transform: uppercase; }
    .pill.active { background: #064E3B; color: #6EE7B7; }
    .pill.trial { background: #78350F; color: #FCD34D; }
    .pill.suspended { background: #7F1D1D; color: #FCA5A5; }
    .actions { display: flex; gap: 6px; flex-wrap: wrap; }
    .hidden { display: none; }
    .msg { padding: 10px 14px; border-radius: 10px; background: #1E293B; border: 1px solid #C89F53; margin-bottom: 14px; font-size: 13px; }
  </style>
</head>
<body>
  <div class="wrap">
    <div class="topbar">
      <div class="brand">
        <h1>KIFAF HAUTE COUTURE — Super Admin Portal</h1>
        <p>Multi-Company SaaS Licensing &amp; Subscription Control ($projectId)</p>
      </div>
      <div id="authControls">
        <button id="loginBtn" class="btn">Sign in with Google ($SUPER_ADMIN_EMAIL)</button>
        <button id="logoutBtn" class="btn secondary hidden">Sign Out</button>
      </div>
    </div>

    <div id="statusMsg" class="msg hidden"></div>

    <div id="lockedView" class="card">
      <h3>Super Admin Authentication Required</h3>
      <p>Sign in with your authorized Super Admin Google account (<strong>$SUPER_ADMIN_EMAIL</strong>) to create client companies, generate activation codes, extend plans, or suspend access remotely.</p>
      <p style="font-size:12px;color:#94A3B8;">Tip: Host this HTML file on Firebase Hosting or open over HTTPS/localhost with your Firebase project authorized domains.</p>
    </div>

    <div id="adminView" class="hidden">
      <div class="stats">
        <div class="stat"><div class="k">Total Companies</div><div class="v" id="stTotal">0</div></div>
        <div class="stat"><div class="k">Active</div><div class="v" id="stActive">0</div></div>
        <div class="stat"><div class="k">Trial</div><div class="v" id="stTrial">0</div></div>
        <div class="stat"><div class="k">Suspended</div><div class="v" id="stSuspended">0</div></div>
      </div>

      <div class="card">
        <h3 style="margin-top:0;color:#E2BE74;">Create / Add New Client Company</h3>
        <div class="grid">
          <div><label>Shop Name (English) *</label><input id="fName" placeholder="e.g. Al Noor Abaya" /></div>
          <div><label>Shop Name (Arabic)</label><input id="fNameAr" placeholder="النور للعبايات" /></div>
          <div><label>Company License Code *</label><input id="fCode" placeholder="e.g. ALNOOR-2026" /></div>
          <div><label>Owner Email</label><input id="fEmail" placeholder="owner@shop.com" /></div>
          <div><label>Phone</label><input id="fPhone" placeholder="+971..." /></div>
          <div><label>UAE TRN</label><input id="fTrn" placeholder="100..." /></div>
          <div><label>Address</label><input id="fAddr" placeholder="Dubai, UAE" /></div>
          <div>
            <label>Plan</label>
            <select id="fPlan">
              <option value="trial">Trial (7 Days)</option>
              <option value="monthly" selected>Monthly (30 Days)</option>
              <option value="yearly">Yearly (365 Days)</option>
              <option value="lifetime">Lifetime (No Expiry)</option>
            </select>
          </div>
          <div><label>Optional Google Sheet /exec URL</label><input id="fWebhook" placeholder="https://script.google.com/macros/s/.../exec" /></div>
        </div>
        <div style="margin-top:12px;">
          <button id="createBtn" class="btn">Create Company &amp; Generate License Key</button>
        </div>
      </div>

      <div class="card" style="overflow-x:auto;">
        <h3 style="margin-top:0;color:#E2BE74;">Managed Client Companies</h3>
        <table>
          <thead>
            <tr>
              <th>Shop Name</th>
              <th>License Code</th>
              <th>Plan</th>
              <th>Status</th>
              <th>Expires</th>
              <th>Users</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody id="companyRows"></tbody>
        </table>
      </div>
    </div>
  </div>

  <script type="module">
    import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js";
    import { getAuth, GoogleAuthProvider, signInWithPopup, signOut, onAuthStateChanged } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-auth.js";
    import { getFirestore, collection, doc, onSnapshot, writeBatch, serverTimestamp, deleteDoc } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

    const firebaseConfig = {
      apiKey: "$apiKey",
      authDomain: "$authDomain",
      projectId: "$projectId"
    };
    const DATABASE_ID = "$databaseId";
    const SUPER_ADMIN = "$SUPER_ADMIN_EMAIL";

    const app = initializeApp(firebaseConfig);
    const auth = getAuth(app);
    const db = getFirestore(app, DATABASE_ID);

    const statusMsg = document.getElementById("statusMsg");
    const lockedView = document.getElementById("lockedView");
    const adminView = document.getElementById("adminView");
    const loginBtn = document.getElementById("loginBtn");
    const logoutBtn = document.getElementById("logoutBtn");
    let unsub = null;

    function notify(txt) {
      statusMsg.textContent = txt;
      statusMsg.classList.remove("hidden");
    }

    loginBtn.onclick = async () => {
      try {
        await signInWithPopup(auth, new GoogleAuthProvider());
      } catch (e) { notify("Sign-in error: " + e.message); }
    };
    logoutBtn.onclick = () => signOut(auth);

    onAuthStateChanged(auth, (user) => {
      if (unsub) { unsub(); unsub = null; }
      if (!user || (user.email || "").toLowerCase() !== SUPER_ADMIN) {
        lockedView.classList.remove("hidden");
        adminView.classList.add("hidden");
        loginBtn.classList.remove("hidden");
        logoutBtn.classList.toggle("hidden", !user);
        if (user) notify("Signed in as " + user.email + " — Super Admin access requires " + SUPER_ADMIN);
        return;
      }
      lockedView.classList.add("hidden");
      adminView.classList.remove("hidden");
      loginBtn.classList.add("hidden");
      logoutBtn.classList.remove("hidden");
      statusMsg.classList.add("hidden");

      unsub = onSnapshot(collection(db, "companies"), (snap) => {
        const list = snap.docs.map(d => ({ id: d.id, ...d.data() }));
        document.getElementById("stTotal").textContent = list.length;
        document.getElementById("stActive").textContent = list.filter(c => c.status === "active").length;
        document.getElementById("stTrial").textContent = list.filter(c => c.status === "trial").length;
        document.getElementById("stSuspended").textContent = list.filter(c => c.status === "suspended").length;

        const tbody = document.getElementById("companyRows");
        tbody.textContent = "";
        list.forEach(c => {
          const expTxt = !c.expiresAtMillis ? "Lifetime" : new Date(c.expiresAtMillis).toLocaleDateString();
          const tr = document.createElement("tr");

          const tdShop = document.createElement("td");
          const strongName = document.createElement("strong");
          strongName.textContent = c.shopName || c.id || "";
          const br = document.createElement("br");
          const smallEmail = document.createElement("small");
          smallEmail.style.color = "#94A3B8";
          smallEmail.textContent = c.ownerEmail || "";
          tdShop.append(strongName, br, smallEmail);

          const tdCode = document.createElement("td");
          const codeEl = document.createElement("code");
          codeEl.textContent = c.companyCode || "";
          tdCode.appendChild(codeEl);

          const tdPlan = document.createElement("td");
          tdPlan.textContent = c.plan || "monthly";

          const tdStatus = document.createElement("td");
          const pill = document.createElement("span");
          const safeStatus = ["active", "trial", "suspended"].includes(c.status) ? c.status : "active";
          pill.className = "pill " + safeStatus;
          pill.textContent = safeStatus;
          tdStatus.appendChild(pill);

          const tdExp = document.createElement("td");
          tdExp.textContent = expTxt;

          const tdUsers = document.createElement("td");
          tdUsers.textContent = String((c.memberUids || []).length);

          const act = document.createElement("td");
          act.className = "actions";

          const toggleBtn = document.createElement("button");
          toggleBtn.className = c.status === "suspended" ? "btn ok" : "btn danger";
          toggleBtn.textContent = c.status === "suspended" ? "Activate" : "Suspend";
          toggleBtn.onclick = async () => {
            const nextStatus = c.status === "suspended" ? "active" : "suspended";
            const b = writeBatch(db);
            b.update(doc(db, "companies", c.id), { status: nextStatus, updatedAt: serverTimestamp() });
            b.update(doc(db, "companyActivations", c.companyCode), { status: nextStatus, updatedAt: serverTimestamp() });
            await b.commit();
            notify(c.shopName + " -> " + nextStatus);
          };

          const extBtn = document.createElement("button");
          extBtn.className = "btn secondary";
          extBtn.textContent = "+30d";
          extBtn.onclick = async () => {
            const base = Math.max(Date.now(), Number(c.expiresAtMillis || 0));
            const nextExp = base + 30 * 86400 * 1000;
            const b = writeBatch(db);
            b.update(doc(db, "companies", c.id), { status: "active", expiresAtMillis: nextExp, updatedAt: serverTimestamp() });
            b.update(doc(db, "companyActivations", c.companyCode), { status: "active", expiresAtMillis: nextExp, updatedAt: serverTimestamp() });
            await b.commit();
            notify("Extended " + c.shopName + " by 30 days");
          };

          const copyBtn = document.createElement("button");
          copyBtn.className = "btn secondary";
          copyBtn.textContent = "Copy Key";
          copyBtn.onclick = async () => {
            await navigator.clipboard.writeText("Shop: " + c.shopName + "\nCompany License Code: " + c.companyCode);
            notify("Copied license key for " + c.shopName);
          };

          act.append(toggleBtn, extBtn, copyBtn);
          if (c.companyCode !== "$DEFAULT_KIFAF_COMPANY_CODE") {
            const delBtn = document.createElement("button");
            delBtn.className = "btn danger";
            delBtn.textContent = "Delete";
            delBtn.onclick = async () => {
              if (!window.confirm("Delete " + (c.shopName || c.companyCode) + "?")) return;
              const b = writeBatch(db);
              b.delete(doc(db, "companies", c.id));
              if (c.companyCode) b.delete(doc(db, "companyActivations", c.companyCode));
              await b.commit();
              notify("Deleted " + (c.shopName || c.companyCode));
            };
            act.appendChild(delBtn);
          }

          tr.append(tdShop, tdCode, tdPlan, tdStatus, tdExp, tdUsers, act);
          tbody.appendChild(tr);
        });
      }, err => notify("Firestore error: " + err.message));
    });

    document.getElementById("createBtn").onclick = async () => {
      const user = auth.currentUser;
      if (!user) return;
      const shopName = document.getElementById("fName").value.trim();
      const code = document.getElementById("fCode").value.trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "");
      if (!shopName || code.length < 2) { notify("Enter Shop Name and valid License Code (letters/numbers/-)"); return; }
      const plan = document.getElementById("fPlan").value;
      const now = Date.now();
      const exp = plan === "lifetime" ? 0 : now + (plan === "yearly" ? 365 : plan === "trial" ? 7 : 30) * 86400 * 1000;
      const status = plan === "trial" ? "trial" : "active";
      const companyId = "company_" + code.toLowerCase() + "_" + String(now).slice(-4);

      const batch = writeBatch(db);
      batch.set(doc(db, "companies", companyId), {
        companyCode: code,
        shopName,
        shopNameAr: document.getElementById("fNameAr").value.trim(),
        trn: document.getElementById("fTrn").value.trim(),
        phone: document.getElementById("fPhone").value.trim(),
        address: document.getElementById("fAddr").value.trim(),
        ownerUid: user.uid,
        ownerEmail: document.getElementById("fEmail").value.trim(),
        memberUids: [user.uid],
        status,
        plan,
        expiresAtMillis: exp,
        webhookUrl: document.getElementById("fWebhook").value.trim(),
        nextOrderNumber: 1,
        notes: "Created from Super Admin Web Portal",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      batch.set(doc(db, "companyActivations", code), {
        companyId,
        companyCode: code,
        shopName,
        status,
        plan,
        expiresAtMillis: exp,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      notify("Created company " + shopName + " (" + code + ")");
      document.getElementById("fName").value = "";
      document.getElementById("fCode").value = "";
    };
  </script>
</body>
</html>"""
    }

    private fun resolveGoogleServicesApiKey(context: Context): String {
        val resId = context.resources.getIdentifier("google_api_key", "string", context.packageName)
        return if (resId != 0) runCatching { context.getString(resId) }.getOrDefault("") else ""
    }
}
