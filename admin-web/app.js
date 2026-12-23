(() => {
  "use strict";
  const API_BASE = "https://biruk-taekwondo-api.biruktesfa8181.workers.dev";
  const $ = (id) => document.getElementById(id);
  const state = { token: sessionStorage.getItem("bw_token") || "", user: sessionStorage.getItem("bw_user") || "Staff member", role: sessionStorage.getItem("bw_role") || "STAFF", page: "overview", cache: {}, nextPageToken: null };

  function pickObject(root) {
    if (!root || typeof root !== "object") return {};
    if (root.student && typeof root.student === "object") return root.student;
    if (root.data?.student && typeof root.data.student === "object") return root.data.student;
    if (root.data && typeof root.data === "object") return root.data;
    if (root.session && typeof root.session === "object") return root.session;
    if (root.result && typeof root.result === "object") return root.result;
    return root;
  }
  function findToken(root) {
    const candidates = [root, root?.data, root?.session, root?.result, root?.user, root?.admin, root?.student, root?.data?.user, root?.data?.admin, root?.data?.student, root?.session?.user, root?.result?.user];
    for (const obj of candidates) {
      if (!obj || typeof obj !== "object") continue;
      for (const key of ["idToken","token","accessToken","access_token","firebaseToken","jwt","sessionToken"]) {
        if (typeof obj[key] === "string" && obj[key]) return obj[key];
      }
    }
    return "";
  }
  function findValue(root, keys, fallback = "") {
    const objects = [root, root?.data, root?.session, root?.result, root?.user, root?.admin, root?.student, root?.data?.user, root?.data?.admin, root?.data?.student, root?.session?.user, root?.result?.user];
    for (const obj of objects) for (const key of keys) if (obj && obj[key] != null && String(obj[key]).trim()) return String(obj[key]);
    return fallback;
  }
  async function request(path, options = {}) {
    const headers = { Accept: "application/json", ...(options.headers || {}) };
    if (state.token) headers.Authorization = "Bearer " + state.token;
    if (options.body && !headers["Content-Type"]) headers["Content-Type"] = "application/json";
    const response = await fetch(API_BASE + path, { ...options, headers });
    const raw = await response.text();
    let body = {};
    try { body = raw ? JSON.parse(raw) : {}; } catch { throw new Error("The server returned an invalid response. Please contact the administrator."); }
    if (!response.ok) throw new Error(body.error || body.message || ("Request failed (" + response.status + ")."));
    if (body.success === false) throw new Error(body.error || body.message || "The request was not completed.");
    return body;
  }
  function unwrapList(body, keys = []) {
    if (Array.isArray(body)) return body;
    const objects = [body, body?.data, body?.result, body?.data?.data];
    for (const obj of objects) {
      if (Array.isArray(obj)) return obj;
      for (const key of [...keys, "items","results","records","rows"]) if (Array.isArray(obj?.[key])) return obj[key];
    }
    return [];
  }
  function showNotice(message, isError = false) {
    const region=$("toastRegion");
    if(region){const el=document.createElement("div");el.className="toast"+(isError?" error":"");el.setAttribute("role",isError?"alert":"status");el.textContent=message;region.appendChild(el);window.setTimeout(()=>el.remove(),5200);}
    const banner=$("apiNotice");if(banner){banner.textContent=message;banner.classList.toggle("error",isError);banner.classList.remove("hidden");}
  }
  function clearNotice() { $("apiNotice")?.classList.add("hidden"); }
  function safe(value) { return value == null || value === "" ? "—" : String(value); }
  function statusPill(value) {
    const text = safe(value);
    const cls = text.toLowerCase().replace(/[^a-z]+/g, "-");
    return '<span class="pill ' + cls + '">' + text.replace(/[&<>"]/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c])) + "</span>";
  }
  function esc(value) { return safe(value).replace(/[&<>"]/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c])); }
  const ROLE_PAGES = {
    ADMIN: ["overview","students","register","payments","exams","reports","settings"],
    STAFF: ["overview","students","register","payments"],
    VIEWER: ["overview","students","payments","exams","reports"]
  };
  function canWrite(action) {
    if (state.role === "ADMIN") return true;
    if (state.role === "STAFF") return ["register","editStudent","addPayment"].includes(action);
    return false;
  }
  function applyRoleAccess() {
    const allowed = ROLE_PAGES[state.role] || [];
    document.querySelectorAll(".nav-item[data-page]").forEach(item => {
      item.classList.toggle("hidden", !allowed.includes(item.dataset.page));
      item.setAttribute("aria-hidden", allowed.includes(item.dataset.page) ? "false" : "true");
    });
    document.querySelectorAll(".quick-card[data-page]").forEach(item => item.classList.toggle("hidden", !allowed.includes(item.dataset.page)));
    if (!allowed.includes(state.page)) state.page = allowed[0] || "overview";
    return allowed;
  }
  function setUser() {
    $("userName").textContent = state.user;
    $("welcomeName").textContent = state.user.split(" ")[0] || "team";
    $("userRole").textContent = state.role.replaceAll("_", " ");
    $("profileMenuName").textContent = state.user; $("profileMenuRole").textContent = state.role;
    $("userAvatar").textContent = state.user.split(/\s+/).slice(0,2).map(x => x[0] || "").join("").toUpperCase() || "BW";
    $("todayLabel").textContent = new Intl.DateTimeFormat("en-ET", { dateStyle: "medium" }).format(new Date());
  }
  function enterApp() {
    $("loginView").classList.add("hidden");
    $("appView").classList.remove("hidden");
    setUser();
    const allowed = applyRoleAccess();
    if (allowed.includes("overview")) loadOverview(); else navigate(allowed[0] || "students");
  }
  function logout() {
    ["bw_token","bw_user","bw_role"].forEach(k => sessionStorage.removeItem(k));
    state.token = ""; state.user = "Staff member"; state.role = "STAFF";
    $("appView").classList.add("hidden");
    $("loginView").classList.remove("hidden");
    $("password").value = "";
  }
  $("loginForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = $("loginButton");
    const error = $("loginError");
    error.textContent = "";
    button.disabled = true; button.textContent = "Signing in…";
    try {
      const result = await request("/auth/login", { method: "POST", body: JSON.stringify({ email: $("email").value.trim(), password: $("password").value }) });
      const token = findToken(result);
      if (!token) throw new Error("Login response did not include an authentication token. Please contact the administrator.");
      const role = findValue(result, ["role"], "").trim().toUpperCase().replace(/[ -]+/g, "_");
      const user = findValue(result, ["displayName","name","fullName","full_name","email"], $("email").value.trim());
      if (!role) throw new Error("The server did not identify your account role. Sign-in is blocked for safety; ask the academy administrator to verify your staff account.");
      if (["STUDENT","PARENT","GUARDIAN"].includes(role)) throw new Error("This portal is for academy staff accounts only.");
      if (role === "UNKNOWN") throw new Error("Your account role is not recognized. Ask the academy administrator to update your staff permissions.");
      const portalRole = role === "ADMIN" ? "ADMIN" : (["COACH","REGISTRATION_OFFICER","STUDENT_ADMIN","STAFF"].includes(role) ? "STAFF" : (role === "VIEWER" ? "VIEWER" : ""));
      if (!portalRole || !ROLE_PAGES[portalRole]) throw new Error("Your account role is not enabled for this portal. Ask the academy administrator to assign Admin, Staff, or Viewer access in the backend.");
      state.token = token; state.role = portalRole; state.user = user;
      sessionStorage.setItem("bw_token", token);
      sessionStorage.setItem("bw_user", user);
      sessionStorage.setItem("bw_role", role);
      enterApp();
    } catch (err) { error.textContent = err.message || "Unable to sign in."; }
    finally { button.disabled = false; button.innerHTML = 'Sign in <span>→</span>'; }
  });
  $("logoutButton").addEventListener("click", logout);
  $("profileLogout")?.addEventListener("click",logout);
  $("profileMenuButton")?.addEventListener("click",()=>{const m=$("profileMenu");m.classList.toggle("hidden");$("profileMenuButton").setAttribute("aria-expanded",String(!m.classList.contains("hidden")));});
  document.addEventListener("click",e=>{if(!e.target.closest(".profile-wrap")){$("profileMenu")?.classList.add("hidden");$("profileMenuButton")?.setAttribute("aria-expanded","false");}});
  function applyTheme(theme){document.documentElement.dataset.theme=theme;localStorage.setItem("bw_theme",theme);$("themeToggle").textContent=theme==="dark"?"☼":"☾";}
  applyTheme(localStorage.getItem("bw_theme")||"dark");
  $("themeToggle")?.addEventListener("click",()=>applyTheme(document.documentElement.dataset.theme==="dark"?"light":"dark"));
  $("profileThemeAction")?.addEventListener("click",()=>applyTheme(document.documentElement.dataset.theme==="dark"?"light":"dark"));
  $("refreshButton").addEventListener("click", () => state.page === "overview" ? loadOverview() : loadPage(state.page));
  $("menuButton").addEventListener("click", () => $("sidebar").classList.toggle("menu-open"));
  document.addEventListener("click", event => {
    const button = event.target.closest("[data-page]");
    if (button) { if(button.dataset.page==="register"){if(!canWrite("register")){showNotice("Your role is read-only for registration.",true);return;}openStudentRegistration();return;} navigate(button.dataset.page); }
  });

  function navigate(page) {
    const allowed = ROLE_PAGES[state.role] || [];
    if (!allowed.includes(page)) { showNotice("Your account role does not have access to this section.", true); return; }
    state.page = page;
    document.querySelectorAll(".nav-item").forEach(btn => btn.classList.toggle("active", btn.dataset.page === page));
    const labels = {overview:"Dashboard",students:"Students",register:"Register",payments:"Payments",exams:"Belt Exams",reports:"Reports & Audit log",settings:"Settings"};
    $("currentPageLabel").textContent = labels[page] || "Overview";
    $("sidebar").classList.remove("menu-open");
    if (page === "register") {openStudentRegistration();state.page="students";return;}
    if (page === "settings") {renderSettings();return;}
    if (page === "overview") {
      $("pageContent").innerHTML = "<section class=\"welcome-row\"><div><p class=\"eyebrow\">BIRUK WORLD TAEKWONDO</p><h1>Good day, <span id=\"welcomeName\"></span>.</h1><p class=\"muted\">Academy performance at a glance.</p></div><button class=\"outline-btn\" id=\"refreshButton\">↻ &nbsp; Refresh data</button></section><div id=\"apiNotice\" class=\"notice hidden\" role=\"status\"></div><section class=\"metric-grid dashboard-metrics\"><article class=\"metric-card\"><span class=\"metric-label\">Total students</span><strong id=\"metricStudents\">—</strong><small>All registered students</small></article><article class=\"metric-card\"><span class=\"metric-label\">Active</span><strong id=\"metricActive\">—</strong><small>Currently active</small></article><article class=\"metric-card\"><span class=\"metric-label\">Paid this month</span><strong id=\"metricPaid\">—</strong><small>Unique students with verified payments</small></article><article class=\"metric-card\"><span class=\"metric-label\">Unpaid</span><strong id=\"metricUnpaid\">—</strong><small>Estimated active less paid</small></article><article class=\"metric-card\"><span class=\"metric-label\">Pending payments</span><strong id=\"metricPending\">—</strong><small>Awaiting verification</small></article><article class=\"metric-card\"><span class=\"metric-label\">Recent belt upgrades</span><strong id=\"metricUpgrades\">—</strong><small>Available belt history records</small></article></section><div class=\"dashboard-grid\"><section class=\"panel\"><div class=\"panel-heading\"><div><p class=\"eyebrow\">COLLECTIONS</p><h2>Monthly income</h2></div><span class=\"subtle\">Recent six months · verified payments</span></div><div id=\"incomeChart\" class=\"income-chart\"><div class=\"loading-line\"></div></div></section><section class=\"panel\" id=\"distributionPanel\"><div class=\"panel-heading\"><div><p class=\"eyebrow\">ACADEMY PROFILE</p><h2>Students per belt</h2></div><span class=\"subtle\">Live student statistics</span></div><div id=\"distributionContent\"><div class=\"loading-line\"></div></div></section></div><section class=\"panel\"><div class=\"panel-heading\"><div><p class=\"eyebrow\">PROGRESSION</p><h2>Recent belt upgrades</h2></div></div><div id=\"recentBeltUpgrades\" class=\"recent-list\"><div class=\"loading-line\"></div></div></section><section class=\"panel\"><div class=\"panel-heading\"><div><p class=\"eyebrow\">OPERATIONS</p><h2>Needs your attention</h2></div></div><div id=\"attentionList\" class=\"attention-list\"><div class=\"loading-line\"></div></div></section>";
      $("welcomeName").textContent = state.user.split(" ")[0] || "team";
      $("refreshButton").addEventListener("click", loadOverview);
      loadOverview();
    } else loadPage(page);
  }
  function renderSettings(){
    const root=$("pageContent");
    root.innerHTML='<div class="page-title"><div><h1>Settings</h1><p>Account preferences and academy data tools.</p></div></div><section class="panel settings-panel"><div class="settings-row"><div><strong>Appearance</strong><p class="subtle">Choose a comfortable portal theme.</p></div><button class="outline-btn" id="settingsTheme">Switch dark / light mode</button></div><div class="settings-row"><div><strong>Signed-in account</strong><p class="subtle">'+esc(state.user)+' · '+esc(state.role)+'</p></div><span class="pill active">Authenticated</span></div><div class="settings-row"><div><strong>Export available portal data</strong><p class="subtle">Downloads records currently loaded in this session. This is not a complete database backup.</p></div><button class="primary-btn compact" id="exportAllData">Export data (JSON)</button></div><div class="settings-row"><div><strong>Security controls</strong><p class="subtle">Payment verification, belt upgrades, and student deletion require server-side authorization and database policy enforcement.</p></div><span class="pill pending">Review required</span></div></section>';
    $("settingsTheme").addEventListener("click",()=>applyTheme(document.documentElement.dataset.theme==="dark"?"light":"dark"));
    $("exportAllData").addEventListener("click",exportAvailableData);
  }
  function exportAvailableData(){
    const payload={academy:"Biruk World Taekwondo",exportedAt:new Date().toISOString(),scope:"Only records fetched into this browser session; not a full database backup.",data:state.cache};
    const blob=new Blob([JSON.stringify(payload,null,2)],{type:"application/json"});const url=URL.createObjectURL(blob);const a=document.createElement("a");a.href=url;a.download="Biruk_World_Available_Data_"+new Date().toISOString().slice(0,10)+".json";a.click();URL.revokeObjectURL(url);
    showNotice("Available session data exported. This is not a full database backup.");
  }
  const pageConfig = {
    students:{title:"Student records",desc:"Search and review student profiles.",endpoint:"/students?limit=100",keys:["students","items"],columns:[["studentId","Student ID"],["student_id","Student ID"],["name","Name"],["full_name","Name"],["fullName","Name"],["gender","Gender"],["currentBelt","Belt"],["belt","Belt"],["paymentStatus","Payment Status"],["status","Status"]]},
    applications:{title:"Student applications",desc:"Review student self-registration requests.",endpoint:"/admin/student-applications",keys:["applications"],columns:[["fullName","Applicant"],["name","Applicant"],["phone","Phone"],["dateOfBirth","Date of birth"],["gender","Gender"],["status","Status"],["submittedAt","Submitted"]]},
    payments:{title:"Payment verification",desc:"Review submitted payment evidence.",endpoint:"/admin/payment-submissions",keys:["submissions","payments"],columns:[["studentId","Student ID"],["studentName","Student"],["beneficiary_student_id","Student ID"],["beneficiary_name","Student"],["amount","Amount (ETB)"],["bankReference","Reference"],["ethiopian_month","E.C. month"],["ethiopian_year","E.C. year"],["recipientName","Recipient name"],["recipient_name","Recipient name"],["recipientAccount","Recipient account"],["recipientAccountNumber","Recipient account"],["recipientBank","Recipient bank"],["recipientPhone","Recipient phone"],["senderName","Sender"],["paymentMethod","Method"],["transactionReference","Transaction reference"],["status","Status"],["submittedAt","Submitted"]]},
    attendance:{title:"Attendance",desc:"Training attendance records returned by the academy API.",endpoint:"/admin/attendance",keys:["attendance","records"],columns:[["studentId","Student ID"],["studentName","Student"],["sessionDate","Date"],["session_date","Date"],["sessionName","Session"],["status","Status"],["recordedBy","Recorded by"]]},
    exams:{title:"Belt Exams",desc:"Review recorded belt promotions and exam history.",endpoint:"/admin/exams",keys:["exams"],columns:[["title","Exam"],["category","Category"],["targetBelt","Target belt"],["startAt","Starts"],["closeAt","Closes"],["isPublished","Published"],["isClosed","Closed"]]},
    staff:{title:"Staff & coaches",desc:"Academy staff directory.",endpoint:"/admin/staff",keys:["staff","members"],columns:[["name","Name"],["email","Email"],["phone","Phone"],["role","Role"],["specialization","Specialization"],["is_active","Active"]]},
    schedule:{title:"Training schedule",desc:"Academy classes and coaching timetable.",endpoint:"/admin/schedule",keys:["schedule","items"],columns:[["day_of_week","Day"],["dayOfWeek","Day"],["time_range","Time"],["timeRange","Time"],["group_name","Group"],["groupName","Group"],["coach","Coach"],["location","Location"]]},
    reports:{title:"Audit log",desc:"Review administrative activity recorded by the academy API.",endpoint:"/admin/audit-logs",keys:["logs","auditLogs"],columns:[["created_at","Date"],["createdAt","Date"],["actor_email","Actor"],["actorEmail","Actor"],["action","Action"],["target_type","Record type"],["target_id","Record ID"]]}
  };
  async function loadPage(page) {
    const cfg = pageConfig[page];
    if (!cfg) return;
    $("pageContent").innerHTML = '<div class="page-title"><div><h1>'+cfg.title+'</h1><p>'+cfg.desc+'</p></div><div class="page-title-actions">'+(page === "students" && canWrite("register") ? '<button class="primary-btn compact" id="registerStudentButton" type="button">＋ Register student</button>' : '')+'<button class="outline-btn" id="pageRefresh">↻ Refresh</button></div></div>'+(page === "payments" ? '<section class="panel payment-accounts-panel"><div class="panel-heading"><div><p class="eyebrow">ACADEMY PAYMENT DESTINATIONS</p><h2>Recipient bank accounts</h2></div><span class="subtle">Active accounts from API</span></div><div id="paymentAccountsPanel"><div class="loading-line"></div></div></section>' : '')+'<div id="pageBody"><div class="loading-line"></div></div>';
    $("pageRefresh").addEventListener("click", () => loadPage(page));
    $("registerStudentButton")?.addEventListener("click",openStudentRegistration);
    try {
      state.nextPageToken = null;
      if(page==="exams"){
        let first=await request("/students?limit=100"),students=unwrapList(first,["students","items"]),token=first.nextPageToken||first.data?.nextPageToken||null,guard=0;
        while(token&&guard++<100){const next=await request("/students?limit=100&pageToken="+encodeURIComponent(token));students=students.concat(unwrapList(next,["students","items"]));token=next.nextPageToken||next.data?.nextPageToken||null;}
        state.cache.students=students;
        const history=students.flatMap(s=>(Array.isArray(s.beltHistory)?s.beltHistory:Array.isArray(s.belt_history)?s.belt_history:[]).map(h=>({...h,studentName:s.name||s.fullName||s.studentId,studentId:s.studentId||s.student_id}))).sort((a,b)=>String(b.date||b.examDate||b.createdAt||"").localeCompare(String(a.date||a.examDate||a.createdAt||"")));
        state.cache.beltExams=history;
        $("pageBody").innerHTML=history.length?'<div class="table-wrap"><table><thead><tr><th>Student ID</th><th>Student</th><th>Previous belt</th><th>New belt</th><th>Exam date</th><th>Examiner / approver</th></tr></thead><tbody>'+history.map(h=>'<tr><td>'+esc(h.studentId)+'</td><td>'+esc(h.studentName)+'</td><td>'+beltBadge(h.oldBelt||"")+'</td><td>'+beltBadge(h.newBelt||h.belt||"")+'</td><td>'+esc(h.date||h.examDate||h.createdAt||"—")+'</td><td>'+esc(h.examiner||h.approvedBy||h.approvedByEmail||"—")+'</td></tr>').join("")+'</tbody></table></div>':'<div class="panel empty-state">No belt promotion history is available yet. Exam scheduling and grading need a dedicated backend endpoint.</div>';
        return;
      }
      let body = await request(page === "students" ? "/students?limit=100" : cfg.endpoint);
      let rows = unwrapList(body, cfg.keys);
      if (page === "students") {
        let token = body.nextPageToken || body.data?.nextPageToken || null, safety = 0;
        while (token && safety++ < 100) {
          const next = await request("/students?limit=100&pageToken="+encodeURIComponent(token));
          rows = rows.concat(unwrapList(next, ["students","items"]));
          token = next.nextPageToken || next.data?.nextPageToken || null;
        }
        state.nextPageToken = token;
        try {
          const pb=await request("/admin/payment-submissions"),pr=unwrapList(pb,["submissions","payments"]); state.cache.payments=pr;
          const parts=new Intl.DateTimeFormat("en-US-u-ca-ethiopic",{year:"numeric",month:"numeric"}).formatToParts(new Date()),ey=Number(parts.find(p=>p.type==="year")?.value),em=Number(parts.find(p=>p.type==="month")?.value);
          rows.forEach(st=>{const id=String(st.studentId||st.student_id||"");const m=pr.filter(p=>String(p.studentId||p.student_id||"")===id&&Number(p.billingYear||p.ethiopianYear)===ey&&Number(p.billingMonth||p.ethiopianMonth)===em);st.paymentStatus=m.some(p=>["VERIFIED","PAID"].includes(String(p.status).toUpperCase()))?"PAID":m.some(p=>["PENDING","SUBMITTED"].includes(String(p.status).toUpperCase()))?"PENDING":m.some(p=>String(p.status).toUpperCase()==="REJECTED")?"REJECTED":"UNPAID";});
        } catch(err){console.warn("Payment status unavailable",err);}
      } else state.nextPageToken = null;
      state.cache[page] = rows;
      if (page === "payments") { renderPayments(rows); loadPaymentAccounts(); }
      else renderDataTable(cfg, rows);
      if (page === "applications") updateBadge(rows.filter(x => String(x.status || "PENDING").toUpperCase() === "PENDING").length);
    } catch (err) {
      $("pageBody").innerHTML = '<div class="page-error">'+esc(err.message)+'<p>Confirm that this route is deployed on the production Worker and that your staff role has permission.</p></div>';
    }
  }
  function updateBadge(count) {
    const badge = $("applicationBadge");
    badge.textContent = String(count);
    badge.classList.toggle("hidden", !count);
  }

  const PAYMENT_TABS=["ALL","PENDING","PAID","UNPAID","REJECTED"];
  function paymentStatus(row){const s=String(row.status||"").toUpperCase();return s==="VERIFIED"||s==="PAID"?"PAID":s==="REJECTED"?"REJECTED":s==="PENDING"||s==="SUBMITTED"?"PENDING":s||"UNPAID";}
  function paymentPill(s){const v=paymentStatus({status:s});return '<span class="payment-status status-'+v.toLowerCase()+'">'+v+'</span>';}
  function renderPayments(rows){
    const body=$("pageBody"),current=state.paymentTab||"ALL";
    const tabs=PAYMENT_TABS.map(t=>'<button type="button" class="filter-tab '+(current===t?"active":"")+'" data-payment-tab="'+t+'">'+(t==="ALL"?"All":t[0]+t.slice(1).toLowerCase())+'</button>').join("");
    const paid=rows.filter(x=>paymentStatus(x)==="PAID"),pending=rows.filter(x=>paymentStatus(x)==="PENDING");
    const now=new Date(),collected=paid.filter(x=>{const d=Date.parse(x.verifiedAt||x.reviewedAt||x.submittedAt||"");return Number.isFinite(d)&&new Date(d).getMonth()===now.getMonth()&&new Date(d).getFullYear()===now.getFullYear();}).reduce((n,x)=>n+Number(x.amountETB??x.amount??0),0);
    body.innerHTML='<div class="payment-summary-grid"><article class="panel"><span class="subtle">Collected this month</span><strong>'+collected.toLocaleString()+' ETB</strong></article><article class="panel"><span class="subtle">Pending verification</span><strong>'+pending.length+'</strong></article><article class="panel"><span class="subtle">Unpaid students</span><strong>—</strong><small>Requires complete active-student and billing-period reconciliation</small></article></div>'+
      '<div class="payment-toolbar"><div class="filter-tabs">'+tabs+'</div><div class="payment-filters"><input id="paymentSearch" type="search" placeholder="Search student, ID, reference"><label>From <input id="paymentFrom" type="date"></label><label>To <input id="paymentTo" type="date"></label><button class="primary-btn compact" id="addPaymentButton" type="button">＋ Add Payment</button></div></div><div id="paymentTable"></div>';
    if(state.role!=="ADMIN")$("addPaymentButton")?.classList.add("hidden");
    function apply(){
      const q=String($("paymentSearch").value||"").toLowerCase(),from=$("paymentFrom").value,to=$("paymentTo").value;
      const filtered=rows.filter(x=>{const s=paymentStatus(x),date=String(x.submittedAt||"").slice(0,10);if(current!=="ALL"&&s!==current)return false;if(q&&!([x.studentName,x.payerStudentName,x.studentId,x.bankReference,x.transactionReference,x.submissionId].some(v=>String(v||"").toLowerCase().includes(q))))return false;if(from&&date<from)return false;if(to&&date>to)return false;return true;});
      const cols=[["studentId","Student ID"],["studentName","Student"],["amount","Amount (ETB)"],["billingPeriod","Period"],["paymentMethod","Method"],["bankReference","Reference"],["submittedAt","Submitted"]],keys=cols.filter(([k])=>filtered.some(x=>x[k]!=null));
      $("paymentTable").innerHTML=filtered.length?'<div class="table-wrap"><table><thead><tr>'+keys.map(x=>"<th>"+x[1]+"</th>").join("")+"<th>Status</th><th>Actions</th></tr></thead><tbody>"+filtered.map(x=>{const id=x.submissionId||x.id,st=paymentStatus(x);return "<tr>"+keys.map(([k])=>"<td>"+esc(x[k]??"—")+"</td>").join("")+"<td>"+paymentPill(st)+"</td><td><div class=\"row-actions\"><button class=\"outline-btn\" data-payment-details=\""+esc(id)+"\">Open</button>"+(x.contentType?'<button class="outline-btn" data-evidence="'+esc(id)+'">Receipt</button>':"")+(st==="PENDING"?'<button class="outline-btn" data-review="payment" data-decision="approve" data-id="'+esc(id)+'">Verify</button><button class="outline-btn" data-review="payment" data-decision="reject" data-id="'+esc(id)+'">Reject</button>':"")+"</div></td></tr>";}).join("")+"</tbody></table></div>":'<div class="panel empty-state">No payments match these filters.</div>';
      if(state.role!=="ADMIN")$("paymentTable").querySelectorAll("[data-review]").forEach(b=>b.remove());
      $("paymentTable").querySelectorAll("[data-payment-details]").forEach(b=>b.addEventListener("click",()=>{const x=rows.find(r=>String(r.submissionId||r.id)===b.dataset.paymentDetails);if(x)showRecordDialog("Payment details",x);}));
      $("paymentTable").querySelectorAll("[data-evidence]").forEach(b=>b.addEventListener("click",()=>openPaymentEvidence(b.dataset.evidence)));
      $("paymentTable").querySelectorAll("[data-review]").forEach(b=>b.addEventListener("click",()=>reviewPayment(b)));
    }
    body.querySelectorAll("[data-payment-tab]").forEach(b=>b.addEventListener("click",()=>{state.paymentTab=b.dataset.paymentTab;renderPayments(rows);}));
    ["paymentSearch","paymentFrom","paymentTo"].forEach(id=>$(id).addEventListener("input",apply));$("addPaymentButton").addEventListener("click",openManualPayment);apply();
  }
  async function openPaymentEvidence(id){const w=window.open("about:blank","_blank");if(!w){showNotice("Allow pop-ups to view receipt evidence.",true);return;}try{const r=await fetch(API_BASE+"/admin/payment-submissions/"+encodeURIComponent(id)+"/evidence",{headers:{Authorization:"Bearer "+state.token}});if(!r.ok)throw new Error("Receipt unavailable ("+r.status+")");const blob=await r.blob();w.location.href=URL.createObjectURL(blob);}catch(e){w.close();showNotice(e.message,true);}}
  async function reviewPayment(button){if(state.role!=="ADMIN"){showNotice("Only an Admin can verify or reject payments.",true);return;}const id=button.dataset.id,decision=button.dataset.decision;let note="";if(decision==="reject"){note=window.prompt("Reason for rejecting this payment (required):");if(note===null)return;if(!note.trim()){showNotice("A rejection reason is required.",true);return;}}if(!window.confirm(decision==="approve"?"Verify this payment?":"Reject this payment?"))return;button.disabled=true;try{await request("/admin/payment-submissions/"+encodeURIComponent(id)+"/decision",{method:"POST",body:JSON.stringify({decision:decision==="approve"?"APPROVE":"REJECT",note})});showNotice(decision==="approve"?"Payment verified.":"Payment rejected.");const b=await request("/admin/payment-submissions"),list=unwrapList(b,["submissions","payments"]);state.cache.payments=list;renderPayments(list);}catch(e){showNotice(e.message,true);button.disabled=false;}}
  function openManualPayment(){if(state.role!=="ADMIN"){showNotice("Only an Admin can record manual payments with the current Worker.",true);return;}$("manualPaymentForm").reset();$("manualPaymentError").textContent="";$("manualPaymentDate").value=new Date().toISOString().slice(0,10);$("manualPaymentDialog").classList.remove("hidden");$("manualPaymentDialog").setAttribute("aria-hidden","false");}
  function closeManualPayment(){$("manualPaymentDialog")?.classList.add("hidden");$("manualPaymentDialog")?.setAttribute("aria-hidden","true");}
  $("manualPaymentClose")?.addEventListener("click",closeManualPayment);$("manualPaymentCancel")?.addEventListener("click",closeManualPayment);
  $("manualPaymentForm")?.addEventListener("submit",async e=>{e.preventDefault();const error=$("manualPaymentError"),btn=$("manualPaymentSave"),payload={studentId:$("manualStudentId").value.trim(),amountETB:Number($("manualAmount").value),billingYear:Number($("manualYear").value),billingMonth:Number($("manualMonth").value),paymentMethod:$("manualMethod").value,bankReference:$("manualReference").value.trim(),paymentDate:$("manualPaymentDate").value,notes:$("manualNotes").value.trim()};if(!/^\d{5}$/.test(payload.studentId)){error.textContent="Enter the five-digit student ID.";return;}if(!window.confirm("Record this as a manually verified payment? This action marks it PAID immediately."))return;btn.disabled=true;try{await request("/admin/payment-submissions/manual",{method:"POST",body:JSON.stringify(payload)});closeManualPayment();showNotice("Manual payment recorded and marked PAID.");const b=await request("/admin/payment-submissions"),list=unwrapList(b,["submissions","payments"]);state.cache.payments=list;renderPayments(list);}catch(err){error.textContent=err.message;}finally{btn.disabled=false;}});

  function renderStudentsTable(rows) {
    const body=$("pageBody");
    const filters=state.studentTable||(state.studentTable={q:"",payment:"ALL",belt:"ALL",status:"ALL",gender:"ALL",page:1,sort:"studentId",dir:1});
    const val=(r,...keys)=>{for(const k of keys)if(r?.[k]!=null&&r[k]!=="")return r[k];return "";};
    const idOf=r=>String(val(r,"studentId","student_id","id","uid"));
    const nameOf=r=>String(val(r,"name","fullName","full_name","displayName"));
    const phoneOf=r=>String(val(r,"phone","phoneNumber","phone_number","mobile"));
    const beltOf=r=>String(val(r,"currentBelt","belt","beltLevel")||"").toUpperCase();
    const statusOf=r=>String(val(r,"status","studentStatus")||"ACTIVE").toUpperCase();
    const genderOf=r=>String(val(r,"gender")||"").toUpperCase();
    const payOf=r=>paymentStatus({status:val(r,"paymentStatus","payment_status")||"UNPAID"});
    const unique=(xs)=>[...new Set(xs.map(x=>String(x||"").toUpperCase()).filter(Boolean))].sort();
    const belts=unique(rows.map(beltOf)),statuses=unique(rows.map(statusOf)),genders=unique(rows.map(genderOf));
    const options=(items,current,allLabel)=>'<option value="ALL">All '+allLabel+'</option>'+items.map(x=>'<option value="'+esc(x)+'" '+(current===x?'selected':'')+'>'+esc(x.charAt(0)+x.slice(1).toLowerCase())+'</option>').join("");
    const filtered=rows.filter(r=>{
      const q=filters.q.trim().toLowerCase();
      if(q&&![idOf(r),nameOf(r),phoneOf(r)].some(v=>v.toLowerCase().includes(q)))return false;
      if(filters.payment!=="ALL"&&payOf(r)!==filters.payment)return false;
      if(filters.belt!=="ALL"&&beltOf(r)!==filters.belt)return false;
      if(filters.status!=="ALL"&&statusOf(r)!==filters.status)return false;
      if(filters.gender!=="ALL"&&genderOf(r)!==filters.gender)return false;
      return true;
    });
    const sortValues={studentId:idOf,name:nameOf,phone:phoneOf,gender:genderOf,belt:beltOf,paymentStatus:payOf,status:statusOf};
    filtered.sort((a,b)=>{const x=String(sortValues[filters.sort]?.(a)??"").toLowerCase(),y=String(sortValues[filters.sort]?.(b)??"").toLowerCase();const nx=Number(x),ny=Number(y);const cmp=x!==""&&y!==""&&Number.isFinite(nx)&&Number.isFinite(ny)?nx-ny:x.localeCompare(y,undefined,{numeric:true,sensitivity:"base"});return cmp*filters.dir;});
    const perPage=20,totalPages=Math.max(1,Math.ceil(filtered.length/perPage));filters.page=Math.min(Math.max(1,filters.page),totalPages);
    const pageRows=filtered.slice((filters.page-1)*perPage,filters.page*perPage);
    const columns=[["studentId","Student ID"],["name","Name"],["phone","Phone"],["gender","Gender"],["belt","Belt"],["paymentStatus","Payment status"],["status","Status"]];
    const header=columns.map(([key,label])=>'<th><button type="button" class="sort-header" data-sort="'+key+'" aria-label="Sort by '+label+'">'+label+' '+(filters.sort===key?(filters.dir===1?"↑":"↓"):"↕")+'</button></th>').join("");
    body.innerHTML='<div class="table-tools student-filter-tools"><input id="localSearch" type="search" value="'+esc(filters.q)+'" placeholder="Search by ID, name, or phone" aria-label="Search students by ID, name, or phone"><select id="filterPayment" aria-label="Filter by payment status"><option value="ALL">All payment statuses</option>'+["PAID","UNPAID","PENDING"].map(x=>'<option value="'+x+'" '+(filters.payment===x?"selected":"")+'>'+x.charAt(0)+x.slice(1).toLowerCase()+'</option>').join("")+'</select><select id="filterBelt" aria-label="Filter by belt">'+options(belts,filters.belt,"belts")+'</select><select id="filterStatus" aria-label="Filter by student status">'+options(statuses,filters.status,"statuses")+'</select><select id="filterGender" aria-label="Filter by gender">'+options(genders,filters.gender,"genders")+'</select></div>'+
      '<div class="table-tools"><button class="outline-btn" id="exportStudents">Download student CSV</button><select id="studentPdfFilter" aria-label="PDF report filter"><option value="ALL">All students</option><option value="PAID">Paid only</option><option value="UNPAID">Unpaid only</option><option value="BELT">By belt</option></select><select id="studentPdfBelt" class="hidden" aria-label="Choose belt"><option>WHITE</option><option>YELLOW</option><option>ORANGE</option><option>GREEN</option><option>BLUE</option><option>BROWN</option><option>BLACK</option></select><button class="outline-btn" id="exportStudentsPdf">Download PDF report</button><span class="subtle">'+filtered.length+' matching · '+rows.length+' total</span></div>'+
      (pageRows.length?'<div class="table-wrap"><table><thead><tr>'+header+'<th>Actions</th></tr></thead><tbody>'+pageRows.map(r=>{const id=idOf(r);return '<tr><td>'+esc(id)+'</td><td>'+esc(nameOf(r))+'</td><td>'+esc(phoneOf(r))+'</td><td>'+esc(genderOf(r))+'</td><td>'+beltBadge(beltOf(r))+'</td><td>'+paymentPill(payOf(r))+'</td><td>'+statusPill(statusOf(r))+'</td><td><div class="row-actions"><button class="outline-btn" data-student-profile="'+esc(id)+'">Full profile</button><button class="outline-btn" data-student-edit="'+esc(id)+'">Edit</button></div></td></tr>';}).join("")+'</tbody></table></div>':'<div class="panel empty-state">No students match these search and filter settings.</div>')+
      '<div class="student-pagination"><span class="subtle">Page '+filters.page+' of '+totalPages+' · Showing '+(filtered.length?((filters.page-1)*perPage+1):0)+'–'+Math.min(filters.page*perPage,filtered.length)+' of '+filtered.length+'</span><div><button class="outline-btn" id="studentPrev" '+(filters.page===1?"disabled":"")+'>Previous</button><button class="outline-btn" id="studentNext" '+(filters.page===totalPages?"disabled":"")+'>Next</button></div></div>';
    if(!canWrite("editStudent"))body.querySelectorAll("[data-student-edit]").forEach(b=>b.remove());
    $("localSearch").addEventListener("input",e=>{filters.q=e.target.value;filters.page=1;renderStudentsTable(rows);const el=$("localSearch");el.focus();el.setSelectionRange(el.value.length,el.value.length);});
    [["filterPayment","payment"],["filterBelt","belt"],["filterStatus","status"],["filterGender","gender"]].forEach(([id,key])=>$(id).addEventListener("change",e=>{filters[key]=e.target.value;filters.page=1;renderStudentsTable(rows);}));
    body.querySelectorAll("[data-sort]").forEach(b=>b.addEventListener("click",()=>{const k=b.dataset.sort;if(filters.sort===k)filters.dir*=-1;else{filters.sort=k;filters.dir=1;}renderStudentsTable(rows);}));
    $("studentPrev").addEventListener("click",()=>{filters.page--;renderStudentsTable(rows);});
    $("studentNext").addEventListener("click",()=>{filters.page++;renderStudentsTable(rows);});
    body.querySelectorAll("[data-student-edit]").forEach(b=>b.addEventListener("click",async()=>{const id=b.dataset.studentEdit;b.disabled=true;try{openStudentEdit(pickObject(await request("/students/"+encodeURIComponent(id))));}catch(e){showNotice("Could not load student for editing: "+e.message,true);}finally{b.disabled=false;}}));
    body.querySelectorAll("[data-student-profile]").forEach(b=>b.addEventListener("click",async()=>{const id=b.dataset.studentProfile;b.disabled=true;try{openStudentProfile(pickObject(await request("/students/"+encodeURIComponent(id))));}catch(e){showNotice("Could not load student profile: "+e.message,true);}finally{b.disabled=false;}}));
    $("exportStudents")?.addEventListener("click",async e=>{const b=e.currentTarget;b.disabled=true;b.textContent="Preparing…";try{await exportStudentCsv(rows);}catch(err){showNotice("Student export failed: "+err.message,true);}finally{b.disabled=false;b.textContent="Download student CSV";}});
    $("studentPdfFilter")?.addEventListener("change",e=>$("studentPdfBelt").classList.toggle("hidden",e.target.value!=="BELT"));
    $("exportStudentsPdf")?.addEventListener("click",()=>exportStudentPdfReport(rows));
  }
  function renderDataTable(cfg, rows) {
    if (cfg.title === "Student records") { renderStudentsTable(rows); return; }
    const body = $("pageBody");
    if (!rows.length) { body.innerHTML = '<div class="panel empty-state">No records were returned by this endpoint.</div>'; return; }
    const keys = [];
    for (const [key,label] of cfg.columns) if (rows.some(row => row && Object.prototype.hasOwnProperty.call(row,key)) && !keys.some(x=>x.key===key)) keys.push({key,label});
    if (!keys.length) { body.innerHTML = '<div class="panel empty-state">Records were returned, but their field names do not match the current display mapping. No data has been discarded.</div>'; return; }
    const tools = cfg.title === "Student records" ? '<div class="table-tools"><input id="localSearch" type="search" placeholder="Filter loaded records…"><button class="outline-btn" id="exportStudents">Download student CSV</button><select id="studentPdfFilter" aria-label="PDF report filter"><option value="ALL">All students</option><option value="PAID">Paid only</option><option value="UNPAID">Unpaid only</option><option value="BELT">By belt</option></select><select id="studentPdfBelt" class="hidden" aria-label="Choose belt"><option>WHITE</option><option>YELLOW</option><option>ORANGE</option><option>GREEN</option><option>BLUE</option><option>BROWN</option><option>BLACK</option></select><button class="outline-btn" id="exportStudentsPdf">Download PDF report</button><span class="subtle">'+rows.length+' loaded</span></div>' : '<div class="table-tools"><span class="subtle">'+rows.length+' records returned</span></div>';
    const reviewType = cfg.title === "Student applications" ? "application" : cfg.title === "Payment verification" ? "payment" : "";
    const actionHeader = reviewType || cfg.title === "Student records" ? "<th>Actions</th>" : "";
    body.innerHTML = tools + '<div class="table-wrap"><table><thead><tr>'+keys.map(k=>'<th>'+esc(k.label)+'</th>').join("")+actionHeader+'</tr></thead><tbody>'+rows.map(row=>{
      const cells = keys.map(k=>'<td>'+((k.key==="status"||k.key==="is_active")?statusPill(row[k.key]):(k.key==="paymentStatus"?paymentPill(row[k.key]):((k.key==="currentBelt"||k.key==="belt")?beltBadge(row[k.key]):esc(row[k.key]))))+'</td>').join("");
      if (cfg.title === "Student records") {
        const studentId = row.studentId || row.student_id || row.id || row.uid;
        return "<tr>"+cells+'<td><div class="row-actions"><button class="outline-btn" data-student-profile="'+esc(studentId)+'">Full profile</button><button class="outline-btn" data-student-edit="'+esc(studentId)+'">Edit</button></div></td></tr>';
      }
      if (!reviewType) return "<tr>"+cells+"</tr>";
      const status = String(row.status || "PENDING").toUpperCase();
      const id = reviewType === "application" ? (row.applicationId || row.id) : (row.submissionId || row.id);
      const pending = status === "PENDING" || status === "SUBMITTED";
      const evidence = reviewType === "payment" && id ? '<button class="outline-btn" data-evidence="'+esc(id)+'">View evidence</button>' : "";
      const detail = reviewType === "payment" ? '<button class="outline-btn" data-payment-details="'+esc(id)+'">Details</button>' : "";
      const actions = pending && id ? '<td><div class="row-actions">'+detail+evidence+'<button class="outline-btn" data-review="'+reviewType+'" data-decision="approve" data-id="'+esc(id)+'">Approve</button><button class="outline-btn" data-review="'+reviewType+'" data-decision="reject" data-id="'+esc(id)+'">Reject</button></div></td>' : '<td><div class="row-actions">'+detail+evidence+'<span class="subtle">Reviewed</span></div></td>';
      return "<tr>"+cells+actions+"</tr>";
    }).join("")+'</tbody></table></div>'+(cfg.title === "Student records" && state.nextPageToken ? '<div class="table-tools"><button class="outline-btn" id="loadMoreStudents">Load more students</button><span class="subtle">'+rows.length+' loaded so far</span></div>' : (cfg.title === "Student records" ? '<div class="table-tools"><span class="subtle">'+rows.length+' records loaded · end of list</span></div>' : ""));
    body.querySelectorAll("[data-student-edit]").forEach(button => button.addEventListener("click", async () => {
      const id=button.dataset.studentEdit;
      if(!id||id==="undefined"){showNotice("Student ID is missing.",true);return;}
      button.disabled=true;
      try{const record=pickObject(await request("/students/"+encodeURIComponent(id)));openStudentEdit(record);}
      catch(error){showNotice("Could not load student for editing: "+error.message,true);}
      finally{button.disabled=false;}
    }));
    body.querySelectorAll("[data-student-profile]").forEach(button => button.addEventListener("click", async () => {
      const id = button.dataset.studentProfile;
      if (!id || id === "undefined") { showNotice("Student ID is missing for profile lookup.",true); return; }
      button.disabled = true;
      try { openStudentProfile(pickObject(await request("/students/"+encodeURIComponent(id)))); }
      catch (error) { showNotice("Could not load student profile: "+error.message,true); }
      finally { button.disabled = false; }
    }));
    body.querySelectorAll("[data-payment-details]").forEach(button => button.addEventListener("click", () => {
      const id = button.dataset.paymentDetails;
      const record = (state.cache.payments || []).find(x => String(x.submissionId || x.id) === String(id));
      if (record) showRecordDialog("Payment submission details",record);
      else showNotice("Payment details are not available in loaded records.",true);
    }));
    $("exportStudents")?.addEventListener("click",async event=>{const button=event.currentTarget;button.disabled=true;button.textContent="Preparing…";try{await exportStudentCsv(rows);}catch(error){showNotice("Student export failed: "+error.message,true);}finally{button.disabled=false;button.textContent="Download student CSV";}});
    $("studentPdfFilter")?.addEventListener("change",e=>$("studentPdfBelt").classList.toggle("hidden",e.target.value!=="BELT"));
    $("exportStudentsPdf")?.addEventListener("click",()=>exportStudentPdfReport(rows));
    body.querySelectorAll("[data-evidence]").forEach(button => button.addEventListener("click", async () => {
      const id = button.dataset.evidence;
      const preview = window.open("about:blank","_blank");
      if (!preview) { showNotice("Allow pop-ups to open payment evidence.",true); return; }
      button.disabled = true;
      try {
        const response = await fetch(API_BASE+"/admin/payment-submissions/"+encodeURIComponent(id)+"/evidence",{headers:{Authorization:"Bearer "+state.token}});
        if (!response.ok) {
          let message = "Unable to retrieve payment evidence ("+response.status+").";
          try { const data = await response.json(); message = data.error || message; } catch {}
          throw new Error(message);
        }
        const blob = await response.blob();
        const objectUrl = URL.createObjectURL(blob);
        preview.location.href = objectUrl;
        window.setTimeout(() => URL.revokeObjectURL(objectUrl),60000);
      } catch (error) {
        preview.close();
        showNotice(error.message || "Unable to open payment evidence.",true);
      } finally { button.disabled = false; }
    }));
    body.querySelectorAll("[data-review]").forEach(button => button.addEventListener("click", async () => {
      const kind = button.dataset.review, decision = button.dataset.decision, id = button.dataset.id;
      const approve = decision === "approve";
      const noun = kind === "application" ? "student application" : "payment submission";
      if (!approve && kind === "application") {
        const reason = window.prompt("Enter the reason for rejecting this application (optional):");
        if (reason === null) return;
        if (reason.length > 300) { showNotice("Rejection reason must be 300 characters or fewer.",true); return; }
        button.disabled = true;
        try {
          await request("/admin/student-applications/"+encodeURIComponent(id)+"/reject",{method:"POST",body:JSON.stringify({reason})});
          showNotice("Application rejected.");
          await loadPage(page);
        } catch (error) { showNotice(error.message || "The review action failed.",true); button.disabled = false; }
        return;
      }
      const note = !approve ? window.prompt("Enter the payment rejection note (optional):") : "";
      if (note === null) return;
      if (note.length > 300) { showNotice("Review note must be 300 characters or fewer.",true); return; }
      if (!window.confirm((approve ? "Approve this " : "Reject this ") + noun + "?")) return;
      const route = kind === "application" ? "/admin/student-applications/"+encodeURIComponent(id)+"/approve" : "/admin/payment-submissions/"+encodeURIComponent(id)+"/decision";
      const payload = kind === "application" ? undefined : JSON.stringify({decision:approve?"APPROVE":"REJECT",note});
      button.disabled = true;
      try {
        await request(route,{method:"POST",...(payload ? {body:payload} : {})});
        showNotice(kind === "application" ? "Application approved. A student ID was created." : (approve ? "Payment verified." : "Payment rejected."));
        await loadPage(page);
      } catch (error) {
        showNotice(error.message || "The review action failed.",true);
        button.disabled = false;
      }
    }));
    const loadMore = $("loadMoreStudents");
    if (loadMore) loadMore.addEventListener("click", async () => {
      loadMore.disabled = true; loadMore.textContent = "Loading…";
      try {
        const body = await request("/students?limit=100&pageToken="+encodeURIComponent(state.nextPageToken));
        const more = unwrapList(body,["students"]);
        state.nextPageToken = body.nextPageToken || null;
        state.cache.students = (state.cache.students || []).concat(more);
        renderDataTable(cfg,state.cache.students);
      } catch (error) {
        showNotice(error.message || "Could not load the next student page.",true);
        loadMore.disabled = false; loadMore.textContent = "Retry loading students";
      }
    });
    const search = $("localSearch");
    if (search) search.addEventListener("input", () => {
      const term = search.value.toLowerCase();
      body.querySelectorAll("tbody tr").forEach(tr => tr.classList.toggle("hidden", !tr.textContent.toLowerCase().includes(term)));
    });
  }
  const BELT_ORDER = ["WHITE","YELLOW","ORANGE","GREEN","BLUE","BROWN","BLACK"];
  const BELT_LABELS = {WHITE:"White",YELLOW:"Yellow",ORANGE:"Orange",GREEN:"Green",BLUE:"Blue",BROWN:"Brown",BLACK:"Black"};
  function beltBadge(value){const b=String(value||"").toUpperCase();return '<span class="belt-badge belt-'+esc(b.toLowerCase())+'">'+esc(BELT_LABELS[b]||value||"Unknown")+'</span>';}
  function openStudentProfile(student){
    const dialog=$("recordDialog"),heading=$("recordDialogTitle"),content=$("recordDialogContent");heading.textContent="Student full profile";
    const entries=Object.entries(student).filter(([key])=>key!=="beltHistory");
    const details='<dl class="record-details">'+entries.map(([key,value])=>'<div><dt>'+esc(key.replace(/([A-Z])/g," $1").replaceAll("_"," "))+"</dt><dd>"+esc(value??"—")+"</dd></div>").join("")+"</dl>";
    const history=Array.isArray(student.beltHistory)?student.beltHistory:[];
    const timeline=history.length?'<ol class="belt-timeline">'+history.slice().reverse().map(item=>'<li>'+beltBadge(item.oldBelt)+" → "+beltBadge(item.newBelt)+"<p>"+esc(item.date||"")+" · "+esc(item.approvedBy||"")+"</p><p>"+esc(item.notes||"")+"</p></li>").join("")+"</ol>":'<p class="subtle">No belt promotions recorded.</p>';
    content.innerHTML=details+'<section class="belt-history-section"><div class="panel-heading"><h3>Belt History</h3><div class="row-actions"><button class="outline-btn" id="downloadStudentProfilePdf" type="button">Download PDF</button><button class="primary-btn compact" id="upgradeBeltButton" type="button">Upgrade Belt</button></div></div>'+timeline+"</section>";
    $("upgradeBeltButton").addEventListener("click",()=>openBeltUpgrade(student));$("downloadStudentProfilePdf").addEventListener("click",()=>downloadStudentProfilePdf(student));dialog.classList.remove("hidden");dialog.setAttribute("aria-hidden","false");
  }
  function openBeltUpgrade(student){
    state.beltStudent=student;const current=String(student.currentBelt||"WHITE").toUpperCase();
    $("beltUpgradeStudent").textContent=(student.name||student.studentId)+" · Current belt: "+(BELT_LABELS[current]||current);
    $("beltUpgradeNew").innerHTML=BELT_ORDER.map(b=>'<option value="'+b+'">'+BELT_LABELS[b]+"</option>").join("");
    $("beltUpgradeNew").value=BELT_ORDER[Math.min(BELT_ORDER.indexOf(current)+1,BELT_ORDER.length-1)]||"YELLOW";
    $("beltUpgradeExamDate").value=new Date().toISOString().slice(0,10);$("beltUpgradeExaminer").value="";$("beltUpgradeNotes").value="";$("beltUpgradeOverride").checked=false;$("beltUpgradeError").textContent="";
    $("beltUpgradeDialog").classList.remove("hidden");$("beltUpgradeDialog").setAttribute("aria-hidden","false");
  }
  function closeBeltUpgrade(){$("beltUpgradeDialog")?.classList.add("hidden");$("beltUpgradeDialog")?.setAttribute("aria-hidden","true");}
  $("beltUpgradeClose")?.addEventListener("click",closeBeltUpgrade);$("beltUpgradeCancel")?.addEventListener("click",closeBeltUpgrade);
  $("beltUpgradeForm")?.addEventListener("submit",async event=>{
    event.preventDefault();const student=state.beltStudent,error=$("beltUpgradeError"),save=$("beltUpgradeSave");if(!student?.studentId){error.textContent="Student ID is missing.";return;}
    const oldBelt=String(student.currentBelt||"WHITE").toUpperCase(),newBelt=$("beltUpgradeNew").value,from=BELT_ORDER.indexOf(oldBelt),to=BELT_ORDER.indexOf(newBelt),override=$("beltUpgradeOverride").checked;
    if(from<0||to<0){error.textContent="Current or new belt is not in the configured belt order.";return;}if(to!==from+1&&!override){error.textContent="Skipping or downgrading requires override confirmation.";return;}
    const examDate=$("beltUpgradeExamDate").value,examinerName=$("beltUpgradeExaminer").value.trim(),notes=$("beltUpgradeNotes").value.trim();if(!examDate||!examinerName){error.textContent="Exam date and examiner name are required.";return;}
    if(!window.confirm("Confirm belt promotion for "+(student.name||student.studentId)+": "+oldBelt+" → "+newBelt+(override?" (OVERRIDE)":"")+"?"))return;
    save.disabled=true;save.textContent="Saving…";try{await request("/admin/student-belt-promotions/"+encodeURIComponent(student.studentId),{method:"POST",body:JSON.stringify({expectedCurrentBelt:oldBelt,nextBelt:newBelt,examDate,examinerName,notes,masterCoachApprovalConfirmed:override})});closeBeltUpgrade();closeRecordDialog();showNotice("Belt promotion saved.");const updated=pickObject(await request("/students/"+encodeURIComponent(student.studentId)));openStudentProfile(updated);await loadPage("students");}catch(err){error.textContent=err.message||"Belt promotion failed.";}finally{save.disabled=false;save.textContent="Confirm upgrade";}
  });
  let editingStudent = null;
  function openStudentEdit(student) {
    editingStudent = {...student};
    const modal=$("studentEditDialog");
    $("editStudentId").value=student.studentId||"";
    $("editStudentName").value=student.name||"";
    $("editStudentPhone").value=student.phone||"";
    $("editEmergencyContact").value=student.emergencyContact||"";
    $("editEmergencyPhone").value=student.emergencyPhone||"";
    $("editStudentGender").value=String(student.gender||"").toUpperCase();
    $("editStudentDob").value=String(student.dateOfBirth||"").slice(0,10);
    $("editStudentStatus").value=String(student.status||"ACTIVE").toUpperCase();
    $("editStudentNotes").value=student.notes||"";
    $("studentEditError").textContent="";
    modal.classList.remove("hidden");modal.setAttribute("aria-hidden","false");
    $("editStudentName").focus();
  }
  function closeStudentEdit(){const modal=$("studentEditDialog");modal?.classList.add("hidden");modal?.setAttribute("aria-hidden","true");editingStudent=null;}
  $("studentEditClose")?.addEventListener("click",closeStudentEdit);
  $("studentEditCancel")?.addEventListener("click",closeStudentEdit);
  $("studentEditDialog")?.addEventListener("click",event=>{if(event.target.id==="studentEditDialog")closeStudentEdit();});
  $("studentEditForm")?.addEventListener("submit",async event=>{
    event.preventDefault();
    const error=$("studentEditError"),save=$("studentEditSave");error.textContent="";
    if(!editingStudent?.studentId){error.textContent="Student ID is missing. Reload this profile.";return;}
    const next={name:$("editStudentName").value.trim(),phone:$("editStudentPhone").value.trim(),emergencyContact:$("editEmergencyContact").value.trim(),emergencyPhone:$("editEmergencyPhone").value.trim(),gender:$("editStudentGender").value,dateOfBirth:$("editStudentDob").value,status:$("editStudentStatus").value,notes:$("editStudentNotes").value.trim()};
    if(next.name.length<2||next.name.length>100){error.textContent="Name must contain 2–100 characters.";return;}
    if(!/^09\d{8}$/.test(next.phone)){error.textContent="Enter a phone number in 09XXXXXXXX format.";return;}
    if(next.emergencyPhone&&!/^09\\d{8}$/.test(next.emergencyPhone)){error.textContent="Emergency phone must use 09XXXXXXXX format.";return;}
    if(!["MALE","FEMALE","OTHER"].includes(next.gender)){error.textContent="Select a valid gender.";return;}
    if(!next.dateOfBirth||!/^\d{4}-\d{2}-\d{2}$/.test(next.dateOfBirth)||new Date(next.dateOfBirth+"T00:00:00")>new Date()){error.textContent="Enter a valid date of birth.";return;}
    if(!["ACTIVE","INACTIVE","SUSPENDED"].includes(next.status)){error.textContent="Select a valid status.";return;}
    if(next.notes.length>500||next.emergencyContact.length>500||next.emergencyPhone.length>20){error.textContent="One or more fields exceed the allowed length.";return;}
    const changes=Object.keys(next).filter(key=>String(editingStudent[key]??"")!==String(next[key]??""));
    if(!changes.length){showNotice("No changes to save.");closeStudentEdit();return;}
    const summary=changes.map(key=>key+": "+(editingStudent[key]??"—")+" → "+(next[key]||"—")).join("\\n");
    if(!window.confirm("Save these changes for student "+editingStudent.studentId+"?\\n\\n"+summary+"\\n\\nStudent ID cannot be changed."))return;
    save.disabled=true;save.textContent="Saving…";
    try{
      const result=await request("/students/"+encodeURIComponent(editingStudent.studentId),{method:"PATCH",body:JSON.stringify(next)});
      closeStudentEdit();showNotice("Student information updated successfully.");
      await loadPage("students");
    }catch(err){error.textContent=err.message||"Could not save student changes.";}
    finally{save.disabled=false;save.textContent="Save changes";}
  });
  function openStudentRegistration() {
    const modal = $("studentRegistrationDialog");
    if (!modal) { showNotice("Student registration form is unavailable. Refresh the portal.",true); return; }
    $("studentRegistrationForm").reset();
    $("studentBeltInput").value = "WHITE";
    $("studentRegistrationDateInput").value = new Intl.DateTimeFormat("en-GB",{day:"2-digit",month:"short",year:"numeric"}).format(new Date());
    $("studentRegistrationError").textContent = "";
    modal.classList.remove("hidden");
    modal.setAttribute("aria-hidden","false");
    $("studentNameInput").focus();
  }
  function closeStudentRegistration() {
    const modal = $("studentRegistrationDialog");
    modal?.classList.add("hidden");
    modal?.setAttribute("aria-hidden","true");
  }
  function validEthiopianPhone(value) {
    const compact = String(value || "").replace(/[\s()-]/g,"");
    return /^09\d{8}$/.test(compact);
  }
  async function findDuplicateStudentPhone(phone) {
    let pageToken = null, pages = 0;
    const normalized = String(phone || "").replace(/\D/g,"");
    do {
      const path = "/students?limit=100" + (pageToken ? "&pageToken="+encodeURIComponent(pageToken) : "");
      const result = await request(path);
      const students = unwrapList(result,["students"]);
      const match = students.find(student => String(student.phone || "").replace(/\D/g,"") === normalized);
      if (match) return match;
      pageToken = result.nextPageToken || result.data?.nextPageToken || null;
      pages++;
    } while (pageToken && pages < 100);
    if (pageToken) throw new Error("Could not complete duplicate-phone check. Please retry or ask support.");
    return null;
  }
  $("studentRegistrationClose")?.addEventListener("click",closeStudentRegistration);
  $("studentRegistrationCancel")?.addEventListener("click",closeStudentRegistration);
  $("studentRegistrationDialog")?.addEventListener("click",event=>{if(event.target.id==="studentRegistrationDialog")closeStudentRegistration();});
  $("studentRegistrationForm")?.addEventListener("submit",async event=>{
    event.preventDefault();
    const form=event.currentTarget, submit=$("studentRegistrationSubmit"), errorBox=$("studentRegistrationError");
    errorBox.textContent="";
    const name=$("studentNameInput").value.trim();
    const gender=$("studentGenderInput").value;
    const dateOfBirth=$("studentDobInput").value;
    const phone=$("studentPhoneInput").value.trim();
    const emergencyContact=$("studentEmergencyNameInput").value.trim();
    const emergencyPhone=$("studentEmergencyPhoneInput").value.trim();
    const currentBelt=$("studentBeltInput").value;
    const notes=$("studentNotesInput").value.trim();
    if(name.length<2||name.length>100){errorBox.textContent="Enter the student's full name (2–100 characters).";return;}
    if(!["MALE","FEMALE","OTHER"].includes(gender)){errorBox.textContent="Select a valid gender.";return;}
    if(!dateOfBirth||Number.isNaN(Date.parse(dateOfBirth))||new Date(dateOfBirth+"T00:00:00")>new Date()){errorBox.textContent="Enter a valid date of birth that is not in the future.";return;}
    if(!/^09\d{8}$/.test(phone)){errorBox.textContent="Enter an Ethiopian mobile number in 09XXXXXXXX format.";return;}
    if(!["WHITE","YELLOW","GREEN","BLUE","RED","BLACK"].includes(currentBelt)){errorBox.textContent="Select a valid starting belt.";return;}
    if(emergencyPhone&&!validEthiopianPhone(emergencyPhone)){errorBox.textContent="Enter a valid emergency phone number or leave it blank.";return;}
    if(emergencyContact.length>100||notes.length>1000){errorBox.textContent="Emergency contact name must be 100 characters or fewer and notes 1,000 characters or fewer.";return;}
    const payload={name,gender,dateOfBirth,phone,currentBelt,emergencyContact,emergencyPhone,notes};
    submit.disabled=true;submit.textContent="Checking phone…";
    try{
      const duplicate = await findDuplicateStudentPhone(phone);
      if (duplicate) throw new Error("This phone number is already registered to "+(duplicate.name || "a student")+" (ID "+(duplicate.studentId || "unknown")+"). Use a different phone number.");
      submit.textContent="Registering…";
      const result = await request("/students",{method:"POST",body:JSON.stringify(payload)});
      const created = result.student || result.data?.student || {};
      const studentId = result.studentId || created.studentId || "";
      closeStudentRegistration();
      showNotice("Student registered successfully"+(studentId ? " — Student ID: "+studentId : "")+".");
      await loadPage("students");
    }catch(error){
      errorBox.textContent=error.message||"Student registration failed. Please try again.";
    }finally{submit.disabled=false;submit.textContent="Register student";}
  });
  async function loadPaymentAccounts() {
    const body = $("paymentAccountsPanel");
    if (!body) return;
    body.innerHTML = '<div class="loading-line"></div>';
    try {
      const result = await request("/admin/payment-accounts");
      const accounts = Array.isArray(result.accounts) ? result.accounts : [];
      body.innerHTML = accounts.length ? '<div class="payment-account-grid">'+accounts.map(account=>'<article class="payment-account-card"><span class="eyebrow">'+esc(account.bankName || "Bank")+'</span><strong>'+esc(account.accountName || "Account holder")+'</strong><div class="account-number">'+esc(account.accountNumber || "—")+'</div></article>').join("")+'</div>' : '<p class="subtle">No active academy payment recipient accounts are configured.</p>';
    } catch (error) {
      body.innerHTML = '<p class="subtle">Payment recipient accounts could not be loaded: '+esc(error.message)+'</p>';
    }
  }
  function pdfDocument(){if(!window.jspdf?.jsPDF)throw new Error("PDF library is not ready.");return new window.jspdf.jsPDF({unit:"mm",format:"a4"});}
  function pdfHeader(doc,title){doc.setFillColor(11,18,32);doc.rect(0,0,210,29,"F");doc.setTextColor(242,184,75);doc.setFontSize(15);doc.text("BIRUK WORLD TAEKWONDO",14,12);doc.setTextColor(255,255,255);doc.setFontSize(10);doc.text(title,14,21);doc.setTextColor(30,38,52);}
  function pdfFooter(doc){for(let i=1;i<=doc.internal.getNumberOfPages();i++){doc.setPage(i);doc.setFontSize(8);doc.setTextColor(110,116,126);doc.text("Generated "+new Date().toLocaleString()+" · Biruk World Taekwondo",14,287);doc.text("Page "+i,196,287,{align:"right"});}}
  function safePdfName(s){return String(s||"Student").replace(/[^a-zA-Z0-9_-]+/g,"-").replace(/^-|-$/g,"").slice(0,45)||"Student";}
  function downloadStudentProfilePdf(student){try{const doc=pdfDocument();pdfHeader(doc,"STUDENT PROFILE");const fields=Object.entries(student).filter(([k,v])=>k!=="beltHistory"&&v!=null&&typeof v!=="object");doc.autoTable({startY:36,head:[["Student information","Details"]],body:fields.map(([k,v])=>[k.replace(/([A-Z])/g," $1"),String(v)]),theme:"grid",styles:{fontSize:8,cellPadding:2},headStyles:{fillColor:[24,35,58]}});let y=doc.lastAutoTable.finalY+7;const hist=Array.isArray(student.beltHistory)?student.beltHistory:[];doc.autoTable({startY:y,head:[["Belt history","Date","Approved by","Notes"]],body:hist.map(x=>[String(x.oldBelt||"")+" → "+String(x.newBelt||""),String(x.date||""),String(x.approvedBy||""),String(x.notes||"")]),theme:"grid",styles:{fontSize:8},headStyles:{fillColor:[24,35,58]}});y=doc.lastAutoTable.finalY+7;const pays=(state.cache.payments||[]).filter(x=>String(x.studentId||"")===String(student.studentId||""));doc.autoTable({startY:y,head:[["Payment period","Amount ETB","Method","Status","Submitted"]],body:pays.map(x=>[String(x.billingPeriod||""),String(x.amountETB??x.amount??""),String(x.paymentMethod||""),paymentStatus(x),String(x.submittedAt||"")]),theme:"grid",styles:{fontSize:8},headStyles:{fillColor:[24,35,58]}});pdfFooter(doc);doc.save("Student_"+safePdfName(student.studentId)+"_"+safePdfName(student.name)+".pdf");}catch(e){showNotice("PDF export failed: "+e.message,true);}}
  function exportStudentPdfReport(rows){try{const f=$("studentPdfFilter")?.value||"ALL",belt=$("studentPdfBelt")?.value||"WHITE";let list=rows.slice();if(f==="PAID"||f==="UNPAID")list=list.filter(x=>String(x.paymentStatus||"UNPAID").toUpperCase()===f);if(f==="BELT")list=list.filter(x=>String(x.currentBelt||x.belt||"").toUpperCase()===belt);const paid=list.filter(x=>String(x.paymentStatus||"").toUpperCase()==="PAID").length,unpaid=list.filter(x=>String(x.paymentStatus||"UNPAID").toUpperCase()==="UNPAID").length;const doc=pdfDocument();pdfHeader(doc,"STUDENT DIRECTORY REPORT");doc.setFontSize(10);doc.text("Total: "+list.length+"    Paid: "+paid+"    Unpaid: "+unpaid,14,38);doc.autoTable({startY:44,head:[["Student ID","Name","Gender","Belt","Payment status","Student status"]],body:list.map(x=>[String(x.studentId||x.student_id||""),String(x.name||x.fullName||x.full_name||""),String(x.gender||""),String(x.currentBelt||x.belt||""),String(x.paymentStatus||"UNPAID"),String(x.status||"")]),theme:"grid",styles:{fontSize:8,cellPadding:2},headStyles:{fillColor:[24,35,58]}});pdfFooter(doc);doc.save("Biruk_World_Student_Report.pdf");}catch(e){showNotice("PDF report failed: "+e.message,true);}}

  function showRecordDialog(title, record) {
    const dialog = $("recordDialog"), heading = $("recordDialogTitle"), content = $("recordDialogContent");
    if (!dialog || !heading || !content) { showNotice("Details panel is unavailable.",true); return; }
    heading.textContent = title;
    const entries = [];
    const normalize = value => {
      if (value && typeof value === "object" && !Array.isArray(value)) {
        if (Object.prototype.hasOwnProperty.call(value,"stringValue")) return value.stringValue;
        if (Object.prototype.hasOwnProperty.call(value,"integerValue")) return value.integerValue;
        if (Object.prototype.hasOwnProperty.call(value,"doubleValue")) return value.doubleValue;
        if (Object.prototype.hasOwnProperty.call(value,"booleanValue")) return value.booleanValue;
        if (Object.prototype.hasOwnProperty.call(value,"timestampValue")) return value.timestampValue;
        if (value.mapValue?.fields) return value.mapValue.fields;
        if (value.arrayValue?.values) return value.arrayValue.values;
      }
      return value;
    };
    const visit = (value,path,depth) => {
      value = normalize(value);
      if (value === undefined || value === null || depth > 3) return;
      if (Array.isArray(value)) { value.forEach((item,index)=>visit(item,path+" "+(index+1),depth+1)); return; }
      if (typeof value === "object") { Object.entries(value).forEach(([key,item])=>visit(item,path ? path+" · "+key : key,depth+1)); return; }
      entries.push([path,String(value)]);
    };
    visit(record,"",0);
    content.innerHTML = entries.length ? '<dl class="record-details">'+entries.map(([key,value])=>'<div><dt>'+esc(key.replace(/([A-Z])/g," $1").replaceAll("_"," "))+'</dt><dd>'+esc(value)+'</dd></div>').join("")+'</dl>' : '<p class="subtle">No detail fields were returned.</p>';
    dialog.classList.remove("hidden"); dialog.setAttribute("aria-hidden","false");
  }
  function closeRecordDialog() {
    $("recordDialog")?.classList.add("hidden"); $("recordDialog")?.setAttribute("aria-hidden","true");
  }
  async function exportStudentCsv(initialRows) {
    if (!initialRows.length) { showNotice("No student records are available to export.",true); return; }
    if (!window.confirm("Download the complete student directory? The file includes student phone numbers and emergency-contact details. Keep it private and share only with authorized academy staff.")) return;
    let rows = initialRows.slice(), token = state.nextPageToken, pages = 0;
    while (token && pages < 100) {
      const body = await request("/students?limit=100&pageToken="+encodeURIComponent(token));
      rows = rows.concat(unwrapList(body,["students"]));
      token = body.nextPageToken || null; pages++;
    }
    if (token) throw new Error("Export stopped after 10,000 records. Refine the export or contact support.");
    const preferred = ["studentId","name","phone","email","dateOfBirth","gender","currentBelt","beltRank","nextBelt","status","branch","coach","trainingDays","classTime","registrationDate","joinedAt","createdAt","guardianName","guardianPhone","emergencyContact","emergencyPhone","telegramLinked"];
    const keys = [...new Set(preferred.filter(key => rows.some(row => Object.prototype.hasOwnProperty.call(row,key))))];
    if (!keys.length) throw new Error("Student fields are not available for export.");
    const quote = value => '"' + String(value ?? "").replace(/"/g,'""') + '"';
    const csv = [keys.map(quote).join(","),...rows.map(row=>keys.map(key=>quote(row[key])).join(","))].join("\r\n");
    const blob = new Blob(["\uFEFF",csv],{type:"text/csv;charset=utf-8"});
    const url = URL.createObjectURL(blob), link = document.createElement("a");
    link.href = url; link.download = "biruk-world-students.csv"; document.body.appendChild(link); link.click(); link.remove();
    window.setTimeout(()=>URL.revokeObjectURL(url),30000);
    showNotice("Student CSV downloaded ("+rows.length+" records). Phone and emergency-contact fields are included because this is an administrator-only export.");
  }
  function renderDistribution(stats) {
    const target = $("distributionContent");
    if (!target) return;
    if (!stats || !stats.genderCounts || !stats.beltCounts) {
      target.innerHTML = '<p class="subtle">Student distribution is unavailable from the statistics endpoint.</p>';
      return;
    }
    const genderLabels = {MALE:"Male",FEMALE:"Female",OTHER:"Other",UNSPECIFIED:"Not recorded"};
    const beltLabels = ["WHITE","YELLOW","GREEN","BLUE","RED","BLACK","OTHER"];
    const gender = Object.entries(genderLabels).map(([key,label]) => ({label,value:Number(stats.genderCounts[key] || 0)}));
    const belts = beltLabels.map(key => ({label:key === "OTHER" ? "Other" : key.charAt(0)+key.slice(1).toLowerCase(),value:Number(stats.beltCounts[key] || 0)}));
    const maxGender = Math.max(1,...gender.map(x=>x.value));
    const maxBelt = Math.max(1,...belts.map(x=>x.value));
    const rows = (items,max) => items.map(item => '<div class="distribution-row"><span>'+esc(item.label)+'</span><div class="distribution-track" role="img" aria-label="'+esc(item.label)+': '+item.value+' students"><i style="width:'+Math.max(0,Math.min(100,item.value/max*100))+'%"></i></div><strong>'+item.value+'</strong></div>').join("");
    target.innerHTML = '<div class="distribution-grid"><div><h3>Gender</h3>'+rows(gender,maxGender)+'</div><div><h3>Belt level</h3>'+rows(belts,maxBelt)+'</div></div>';
  }
  function renderIncomeChart(rows){
    const target=$("incomeChart");if(!target)return;
    const months=[];for(let i=5;i>=0;i--){const d=new Date();d.setMonth(d.getMonth()-i);months.push({key:d.getFullYear()+"-"+String(d.getMonth()+1).padStart(2,"0"),label:d.toLocaleDateString("en",{month:"short"}),value:0});}
    rows.filter(x=>["PAID","VERIFIED"].includes(String(x.status||"").toUpperCase())).forEach(x=>{const raw=x.verifiedAt||x.verified_at||x.reviewedAt||x.reviewed_at;if(!raw)return;const d=new Date(raw);if(Number.isNaN(d.getTime()))return;const key=d.getFullYear()+"-"+String(d.getMonth()+1).padStart(2,"0"),m=months.find(y=>y.key===key);if(m)m.value+=Number(x.amount||0);});
    const max=Math.max(1,...months.map(x=>x.value));target.innerHTML=months.map(m=>'<div class="chart-bar"><div class="chart-bar-value">'+(m.value?Math.round(m.value).toLocaleString():"—")+'</div><div class="chart-bar-track"><i style="height:'+Math.max(3,m.value/max*100)+'%"></i></div><small>'+m.label+'</small></div>').join("");
  }
  function renderRecentBeltUpgrades(){
    const target=$("recentBeltUpgrades");if(!target)return;
    const rows=state.cache.students||[];const upgrades=rows.flatMap(s=>(Array.isArray(s.beltHistory)?s.beltHistory:[]).map(h=>({...h,studentName:s.name||s.fullName||s.studentId}))).sort((a,b)=>new Date(b.date||b.createdAt||0)-new Date(a.date||a.createdAt||0)).slice(0,5);
    target.innerHTML=upgrades.length?upgrades.map(x=>'<div class="recent-row"><strong>'+esc(x.studentName)+'</strong><span>'+esc(x.oldBelt||"")+' → '+esc(x.newBelt||x.belt||"")+'</span><small>'+esc(x.date||x.createdAt||"")+'</small></div>').join(""):'<div class="compact-empty">Belt history is not available from the dashboard API yet.</div>';
    const k=$("metricUpgrades");if(k)k.textContent=rows.length?String(rows.reduce((n,s)=>n+(Array.isArray(s.beltHistory)?s.beltHistory.length:0),0)):"—";
  }
  async function loadOverview() {
    clearNotice();
    ["metricStudents","metricActive","metricPaid","metricUnpaid","metricPending","metricUpgrades"].forEach(id=>{if($(id))$(id).textContent="…";});
    const jobs = [
      ["stats", "/admin/student-stats"],
      ["applications", "/admin/student-applications"],
      ["payments", "/admin/payment-submissions"]
    ];
    const results = await Promise.all(jobs.map(async ([key,path]) => {
      try {
        const body = await request(path);
        if (key === "stats") return {key,body};
        const keys = key === "applications" ? ["applications"] : ["submissions","payments"];
        const rows = unwrapList(body, keys);
        state.cache[key] = rows;
        return {key,rows};
      } catch (error) { return {key,error}; }
    }));
    const byKey = Object.fromEntries(results.map(x=>[x.key,x]));
    const stats = byKey.stats?.body;
    renderDistribution(stats);
    renderIncomeChart(byKey.payments?.rows||[]);
    renderRecentBeltUpgrades();
    $("metricStudents").textContent = stats && Number.isFinite(Number(stats.totalStudents)) ? String(stats.totalStudents) : "—";
    const activeNow=stats?.statusCounts && Number.isFinite(Number(stats.statusCounts.ACTIVE)) ? Number(stats.statusCounts.ACTIVE) : null;
    if($("metricActive"))$("metricActive").textContent = activeNow==null ? "—" : String(activeNow);
    const now=new Date(), ecParts=new Intl.DateTimeFormat("en-US-u-ca-ethiopic",{year:"numeric",month:"numeric"}).formatToParts(now),ecYear=Number(ecParts.find(p=>p.type==="year")?.value),ecMonth=Number(ecParts.find(p=>p.type==="month")?.value), paidThisMonth=(byKey.payments?.rows||[]).filter(x=>["PAID","VERIFIED"].includes(String(x.status||"").toUpperCase())&&Number(x.billingYear||x.ethiopianYear)===ecYear&&Number(x.billingMonth||x.ethiopianMonth)===ecMonth);
    const paidIds=new Set(paidThisMonth.map(x=>String(x.studentId||x.student_id||x.beneficiary_student_id||"")).filter(Boolean));
    if($("metricPaid"))$("metricPaid").textContent=byKey.payments?.rows?String(paidIds.size):"—";
    if($("metricUnpaid"))$("metricUnpaid").textContent=activeNow==null||!byKey.payments?.rows?"—":String(Math.max(0,activeNow-paidIds.size));
    if($("metricPending"))$("metricPending").textContent=byKey.payments?.rows?String(byKey.payments.rows.filter(x=>["PENDING","SUBMITTED"].includes(String(x.status||"").toUpperCase())).length):"—";
    if($("metricActive"))$("metricActive").textContent=activeNow==null?"—":String(activeNow);


    $("metricStudents").parentElement.querySelector("small").textContent = stats ? "Academy-wide total · server aggregate" : "Academy-wide total unavailable";

    updateBadge(byKey.applications?.rows ? byKey.applications.rows.filter(x=>String(x.status||"PENDING").toUpperCase()==="PENDING").length : 0);
    $("attentionList").innerHTML = [
      {key:"applications",label:"Applications to review",detail:"Student registration requests"},
      {key:"payments",label:"Receipts to verify",detail:"Submitted payment evidence"}
    ].map(item=>'<button class="attention-item" data-page="'+item.key+'"><span class="count">'+(byKey[item.key]?.rows ? (item.key==="applications" ? byKey[item.key].rows.filter(x=>String(x.status||"PENDING").toUpperCase()==="PENDING").length : byKey[item.key].rows.filter(x=>["PENDING","SUBMITTED"].includes(String(x.status||"").toUpperCase())).length) : "—")+'</span><span><strong>'+item.label+'</strong><small>'+item.detail+'</small></span></button>').join("");
    const failures = results.filter(x=>x.error);
    if (failures.length) showNotice("Some dashboard sections could not load ("+failures.map(x=>x.key).join(", ")+"). Missing values are not estimated.", true);
  }

  $("recordDialogClose")?.addEventListener("click",closeRecordDialog);
  $("recordDialog")?.addEventListener("click",event=>{if(event.target.id==="recordDialog")closeRecordDialog();});
  document.addEventListener("keydown",event=>{if(event.key==="Escape")closeRecordDialog();});
  if (state.token) enterApp();
})();