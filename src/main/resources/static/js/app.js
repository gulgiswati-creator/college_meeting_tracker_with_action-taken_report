(() => {
    "use strict";

    let currentUser = null;
    let currentMeetingsCache = [];
    let currentAgendasCache = [];
    let currentAtrData = null;

    // ==================== UTILITIES ====================
    function esc(value) {
        if (value === null || value === undefined) return "";
        return String(value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function fmtDate(dateStr) {
        if (!dateStr) return "-";
        const parts = String(dateStr).split("-");
        if (parts.length !== 3) return dateStr;
        return `${parts[2]}-${parts[1]}-${parts[0]}`;
    }

    function fmtTime(timeStr) {
        if (!timeStr) return "-";
        const [hRaw, mRaw] = String(timeStr).split(":");
        const h = parseInt(hRaw, 10);
        if (Number.isNaN(h)) return timeStr;
        const ampm = h >= 12 ? "PM" : "AM";
        const h12 = h % 12 || 12;
        return `${String(h12).padStart(2, "0")}:${(mRaw || "00").slice(0, 2)} ${ampm}`;
    }

    function initials(name) {
        if (!name) return "U";
        const cleaned = name.replace(/^Dr\.\s*/i, "").trim();
        const parts = cleaned.split(/\s+/).filter(Boolean);
        return ((parts[0]?.[0] || "") + (parts[1]?.[0] || "")).toUpperCase() || "U";
    }

    function showAlert(message, type = "info") {
        const el = document.getElementById("globalAlert");
        if (!el) return;
        el.className = `alert-banner alert-${type} show`;
        el.textContent = message;
        if (type === "success") {
            clearTimeout(el._timer);
            el._timer = setTimeout(() => el.classList.remove("show"), 4500);
        }
    }

    function clearAlert() {
        const el = document.getElementById("globalAlert");
        if (el) {
            el.className = "alert-banner";
            el.textContent = "";
        }
    }

    async function api(url, options = {}) {
        const config = {
            credentials: "same-origin",
            ...options,
            headers: {
                "Accept": "application/json",
                ...(options.body ? { "Content-Type": "application/json" } : {}),
                ...(options.headers || {})
            }
        };
        const response = await fetch(url, config);
        const contentType = response.headers.get("content-type") || "";
        const data = contentType.includes("application/json") ? await response.json() : null;

        if (!response.ok) {
            if (response.status === 401 && document.body.dataset.page !== "login") {
                window.location.href = "/index.html";
            }
            const msg = data?.message || data?.error || `Request failed (${response.status})`;
            const err = new Error(msg);
            err.status = response.status;
            throw err;
        }
        return data;
    }

    function getQueryParam(key) {
        return new URLSearchParams(window.location.search).get(key);
    }

    function redirectForRole(role) {
        if (role === "FACULTY") {
            window.location.href = "/workspace.html#actionTrackingSection";
        } else {
            window.location.href = "/dashboard.html";
        }
    }

    // ==================== SHELL (SIDEBAR & TOPBAR) ====================
    const PAGE_META = {
        dashboard: { title: "Dashboard" },
        meetings: { title: "Meetings" },
        workspace: { title: "Agenda & Action Tracking" },
        mom: { title: "Minutes of Meeting (MoM)" },
        atr: { title: "Action Taken Report (ATR)" }
    };

    function renderShell(activePage) {
        const sidebar = document.getElementById("appSidebar");
        const topbar = document.getElementById("appTopbar");
        const meta = PAGE_META[activePage] || { title: "College Meeting Tracker with Action-Taken Report" };

        const navItems = [
            { id: "dashboard", href: "/dashboard.html", icon: "&#9638;", label: "Dashboard" },
            { id: "meetings", href: "/meetings.html", icon: "&#9635;", label: "Meetings" },
            { id: "workspace", href: "/workspace.html", icon: "&#9998;", label: "Agenda & Action Tracking" },
            { id: "mom", href: "/mom.html", icon: "&#9776;", label: "MoM" },
            { id: "atr", href: "/atr.html", icon: "&#9636;", label: "ATR" }
        ];

        const roleLabel = currentUser.role === "PRINCIPAL" || currentUser.role === "SECRETARY"
            ? `${currentUser.role} (View Only)`
            : currentUser.role;

        sidebar.innerHTML = `
            <a class="sidebar-brand" href="/dashboard.html">
                <div class="brand-text">
                    <b style="font-size:14px;">College Meeting Tracker</b>
                </div>
            </a>
            <nav>
                ${navItems.map(item => `
                    <a class="nav-link ${item.id === activePage ? "active" : ""}" href="${item.href}">
                        <span class="nav-icon">${item.icon}</span>
                        <span class="nav-label">${item.label}</span>
                    </a>
                `).join("")}
            </nav>
            <div class="sidebar-footer">
                <div class="role-pill-side">
                    <b>${esc(currentUser.name)}</b>
                    <span>${esc(roleLabel)}</span>
                </div>
                <button type="button" id="logoutBtn" class="logout-btn">
                    <span class="nav-icon">&#10148;</span>
                    <span class="nav-label">Logout</span>
                </button>
            </div>
        `;

        topbar.innerHTML = `
            <div class="topbar-title">
                <h1>${esc(meta.title)}</h1>
            </div>
            <div class="topbar-user">
                <div class="user-avatar">${esc(initials(currentUser.name))}</div>
                <div class="user-meta">
                    <b>${esc(currentUser.name)}</b>
                    <small>${esc(currentUser.role)}</small>
                </div>
            </div>
        `;

        document.getElementById("logoutBtn").addEventListener("click", async () => {
            try {
                await api("/api/auth/logout", { method: "POST" });
            } catch (_) {
                // ignore logout network hiccup
            }
            window.location.href = "/index.html";
        });
    }

    // ==================== LOGIN PAGE ====================
    function initLoginPage() {
        const form = document.getElementById("loginForm");
        const emailInput = document.getElementById("email");
        const passwordInput = document.getElementById("password");
        const toggleBtn = document.getElementById("togglePasswordBtn");
        const errorBox = document.getElementById("loginError");
        const submitBtn = document.getElementById("loginSubmitBtn");

        fetch("/api/auth/me", { credentials: "same-origin" })
            .then(r => (r.ok ? r.json() : null))
            .then(user => {
                if (user && user.role) redirectForRole(user.role);
            })
            .catch(() => {});

        toggleBtn.addEventListener("click", () => {
            const isHidden = passwordInput.type === "password";
            passwordInput.type = isHidden ? "text" : "password";
            toggleBtn.textContent = isHidden ? "Hide" : "Show";
            toggleBtn.setAttribute("aria-label", isHidden ? "Hide password" : "Show password");
        });

        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            errorBox.classList.remove("show");
            errorBox.textContent = "";

            const email = emailInput.value.trim();
            const password = passwordInput.value;

            if (!email || !password) {
                errorBox.textContent = "Please enter both email address and password.";
                errorBox.classList.add("show");
                return;
            }

            submitBtn.disabled = true;
            submitBtn.textContent = "Signing in...";

            try {
                const user = await api("/api/auth/login", {
                    method: "POST",
                    body: JSON.stringify({ email, password })
                });
                redirectForRole(user.role);
            } catch (err) {
                errorBox.textContent = err.message || "Invalid email or password.";
                errorBox.classList.add("show");
            } finally {
                submitBtn.disabled = false;
                submitBtn.textContent = "Sign In";
            }
        });
    }

    // ==================== DASHBOARD PAGE ====================
    async function initDashboardPage() {
        const welcomeHeading = document.getElementById("welcomeHeading");
        const quickActions = document.getElementById("dashboardQuickActions");

        welcomeHeading.textContent = `Welcome, ${currentUser.name}`;

        if (currentUser.role === "HOD") {
            quickActions.innerHTML = `
                <a href="/meetings.html" class="btn btn-secondary btn-sm">+ Manage Meetings</a>
                <a href="/workspace.html" class="btn btn-accent btn-sm">Agenda &amp; Action Tracking</a>
                <a href="/atr.html" class="btn btn-secondary btn-sm">Generate ATR</a>
            `;
        } else if (currentUser.role === "FACULTY") {
            quickActions.innerHTML = `
                <a href="/workspace.html#actionTrackingSection" class="btn btn-accent btn-sm">My Assigned Tasks</a>
                <a href="/mom.html" class="btn btn-secondary btn-sm">View MoM</a>
                <a href="/atr.html" class="btn btn-secondary btn-sm">View ATR</a>
            `;
        } else {
            quickActions.innerHTML = `
                <a href="/meetings.html" class="btn btn-secondary btn-sm">View Meetings</a>
                <a href="/mom.html" class="btn btn-secondary btn-sm">View MoM</a>
                <a href="/atr.html" class="btn btn-accent btn-sm">View ATR</a>
            `;
        }

        try {
            const summary = await api("/api/dashboard/summary");
            document.getElementById("statMeetings").textContent = summary.totalMeetings;
            document.getElementById("statAgendas").textContent = summary.totalAgendaItems;
            document.getElementById("statTasks").textContent = summary.totalAssignedTasks;
            document.getElementById("statPending").textContent = summary.pendingTasks;
            document.getElementById("statCompleted").textContent = summary.completedTasks;

            const pct = summary.totalAssignedTasks > 0
                ? Math.round((summary.completedTasks / summary.totalAssignedTasks) * 100)
                : 0;
            document.getElementById("completionPct").textContent = `${pct}%`;
            document.getElementById("completionBar").style.width = `${pct}%`;

            const tbody = document.getElementById("recentMeetingsBody");
            if (!summary.recentMeetings || summary.recentMeetings.length === 0) {
                tbody.innerHTML = `<tr><td colspan="7" class="empty-state">No meetings yet.</td></tr>`;
                return;
            }

            tbody.innerHTML = summary.recentMeetings.map(m => `
                <tr>
                    <td><b>${esc(m.meetingTitle)}</b></td>
                    <td>${esc(m.meetingType)}</td>
                    <td>${esc(m.department)}</td>
                    <td>${esc(fmtDate(m.meetingDate))}<br><small style="color:var(--text-muted);">${esc(fmtTime(m.meetingTime))}</small></td>
                    <td>${esc(m.venue)}</td>
                    <td>${m.agendaCount} agenda(s) / ${m.assignedTaskCount} task(s)</td>
                    <td>
                        <div class="row-actions">
                            <a href="/workspace.html?meetingId=${m.meetingId}" class="btn btn-secondary btn-sm">Open Workspace</a>
                            <a href="/atr.html?meetingId=${m.meetingId}" class="btn btn-secondary btn-sm">ATR</a>
                        </div>
                    </td>
                </tr>
            `).join("");
        } catch (err) {
            showAlert(err.message, "error");
        }
    }

    // ==================== MEETINGS PAGE ====================
    function initMeetingsPage() {
        const isHod = currentUser.role === "HOD";
        const newBtn = document.getElementById("newMeetingBtn");
        const modal = document.getElementById("meetingModal");
        const form = document.getElementById("meetingForm");
        const agendaLinesEl = document.getElementById("meetingAgendaLines");
        const addAgendaLineBtn = document.getElementById("addMeetingAgendaLineBtn");

        const searchEl = document.getElementById("filterSearch");
        const deptEl = document.getElementById("filterDepartment");
        const typeEl = document.getElementById("filterType");
        const dateEl = document.getElementById("filterDate");
        const clearBtn = document.getElementById("clearMeetingFiltersBtn");

        if (isHod) {
            newBtn.style.display = "inline-flex";
        }

        function addAgendaInputRow(value = "") {
            const row = document.createElement("div");
            row.className = "agenda-line-row";
            row.innerHTML = `
                <input type="text" class="meeting-agenda-input" placeholder="Enter agenda line..." value="${esc(value)}">
                <button type="button" class="btn btn-danger btn-sm remove-agenda-line-btn" aria-label="Remove agenda">&times;</button>
            `;
            row.querySelector(".remove-agenda-line-btn").addEventListener("click", () => row.remove());
            agendaLinesEl.appendChild(row);
        }

        async function openModal(meeting = null) {
            document.getElementById("meetingIdInput").value = meeting ? meeting.meetingId : "";
            document.getElementById("meetingModalTitle").textContent = meeting ? "Edit Meeting" : "Create Meeting";
            document.getElementById("meetingTitleInput").value = meeting ? meeting.meetingTitle : "";
            document.getElementById("meetingTypeInput").value = meeting ? meeting.meetingType : "";
            document.getElementById("meetingDeptInput").value = meeting ? meeting.department : "CSE(AI&ML)";
            document.getElementById("meetingDateInput").value = meeting ? meeting.meetingDate : "";
            document.getElementById("meetingTimeInput").value = meeting ? String(meeting.meetingTime).slice(0, 5) : "";
            document.getElementById("meetingVenueInput").value = meeting ? meeting.venue : "";

            agendaLinesEl.innerHTML = "";
            if (!meeting) {
                addAgendaInputRow("");
            } else {
                try {
                    const existingAgendas = await api(`/api/agendas/meeting/${meeting.meetingId}`);
                    if (existingAgendas.length) {
                        const existingBox = document.createElement("div");
                        existingBox.style.cssText = "font-size:12px;color:var(--text-secondary);background:var(--surface-alt);border:1px solid var(--border-light);border-radius:8px;padding:8px 10px;margin-bottom:4px;";
                        existingBox.innerHTML = `<b>Saved agendas:</b> ${existingAgendas.map(a => esc(a.agendaTitle)).join(", ")}`;
                        agendaLinesEl.appendChild(existingBox);
                    }
                } catch (_) {
                    // ignore preview fetch failure
                }
                addAgendaInputRow("");
            }

            modal.classList.add("show");
            modal.setAttribute("aria-hidden", "false");
        }

        function closeModal() {
            modal.classList.remove("show");
            modal.setAttribute("aria-hidden", "true");
        }

        addAgendaLineBtn.addEventListener("click", () => addAgendaInputRow(""));

        async function loadMeetings() {
            const params = new URLSearchParams();
            if (searchEl.value.trim()) params.set("search", searchEl.value.trim());
            if (deptEl.value) params.set("department", deptEl.value);
            if (typeEl.value) params.set("meetingType", typeEl.value);
            if (dateEl.value) params.set("meetingDate", dateEl.value);

            try {
                const meetings = await api(`/api/meetings${params.toString() ? `?${params}` : ""}`);
                currentMeetingsCache = meetings;
                const tbody = document.getElementById("meetingsTableBody");

                if (!meetings.length) {
                    tbody.innerHTML = `<tr><td colspan="7" class="empty-state">No meetings match your criteria.</td></tr>`;
                    return;
                }

                tbody.innerHTML = meetings.map(m => `
                    <tr>
                        <td><b>${esc(m.meetingTitle)}</b></td>
                        <td>${esc(m.meetingType)}</td>
                        <td>${esc(m.department)}</td>
                        <td>${esc(fmtDate(m.meetingDate))}<br><small style="color:var(--text-muted);">${esc(fmtTime(m.meetingTime))}</small></td>
                        <td>${esc(m.venue)}</td>
                        <td>${m.agendaCount} agenda(s)<br><small style="color:var(--text-muted);">${m.assignedTaskCount} assigned</small></td>
                        <td>
                            <div class="row-actions">
                                <a href="/workspace.html?meetingId=${m.meetingId}" class="btn btn-primary btn-sm">View</a>
                                <a href="/mom.html?meetingId=${m.meetingId}" class="btn btn-secondary btn-sm">MoM</a>
                                <a href="/atr.html?meetingId=${m.meetingId}" class="btn btn-secondary btn-sm">ATR</a>
                                ${isHod ? `
                                    <button type="button" class="btn btn-secondary btn-sm edit-meeting-btn" data-id="${m.meetingId}">Edit</button>
                                    <button type="button" class="btn btn-danger btn-sm delete-meeting-btn" data-id="${m.meetingId}">Delete</button>
                                ` : ""}
                            </div>
                        </td>
                    </tr>
                `).join("");

                if (isHod) {
                    tbody.querySelectorAll(".edit-meeting-btn").forEach(btn => {
                        btn.addEventListener("click", () => {
                            const found = currentMeetingsCache.find(x => String(x.meetingId) === btn.dataset.id);
                            if (found) openModal(found);
                        });
                    });
                    tbody.querySelectorAll(".delete-meeting-btn").forEach(btn => {
                        btn.addEventListener("click", async () => {
                            const found = currentMeetingsCache.find(x => String(x.meetingId) === btn.dataset.id);
                            if (!found) return;
                            if (!confirm(`Delete meeting "${found.meetingTitle}" along with its agendas and assigned tasks?`)) {
                                return;
                            }
                            try {
                                await api(`/api/meetings/${found.meetingId}`, { method: "DELETE" });
                                showAlert("Meeting deleted successfully.", "success");
                                loadMeetings();
                            } catch (err) {
                                showAlert(err.message, "error");
                            }
                        });
                    });
                }
            } catch (err) {
                showAlert(err.message, "error");
            }
        }

        newBtn.addEventListener("click", () => openModal(null));
        document.getElementById("closeMeetingModalBtn").addEventListener("click", closeModal);
        document.getElementById("cancelMeetingModalBtn").addEventListener("click", closeModal);
        modal.addEventListener("click", (e) => {
            if (e.target === modal) closeModal();
        });

        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            clearAlert();
            const id = document.getElementById("meetingIdInput").value;
            const agendas = Array.from(agendaLinesEl.querySelectorAll(".meeting-agenda-input"))
                .map(inp => inp.value.trim())
                .filter(Boolean);

            const payload = {
                meetingTitle: document.getElementById("meetingTitleInput").value.trim(),
                meetingType: document.getElementById("meetingTypeInput").value,
                department: document.getElementById("meetingDeptInput").value,
                meetingDate: document.getElementById("meetingDateInput").value,
                meetingTime: document.getElementById("meetingTimeInput").value,
                venue: document.getElementById("meetingVenueInput").value.trim(),
                agendas
            };

            const saveBtn = document.getElementById("saveMeetingBtn");
            saveBtn.disabled = true;
            try {
                if (id) {
                    await api(`/api/meetings/${id}`, { method: "PUT", body: JSON.stringify(payload) });
                    showAlert("Meeting updated successfully.", "success");
                } else {
                    const created = await api("/api/meetings", { method: "POST", body: JSON.stringify(payload) });
                    showAlert(`Meeting created${agendas.length ? ` with ${agendas.length} agenda item(s) saved automatically` : ""}.`, "success");
                    closeModal();
                    window.location.href = `/workspace.html?meetingId=${created.meetingId}`;
                    return;
                }
                closeModal();
                await loadMeetings();
            } catch (err) {
                showAlert(err.message, "error");
            } finally {
                saveBtn.disabled = false;
            }
        });

        let searchTimer = null;
        searchEl.addEventListener("input", () => {
            clearTimeout(searchTimer);
            searchTimer = setTimeout(loadMeetings, 220);
        });
        [deptEl, typeEl, dateEl].forEach(el => el.addEventListener("change", loadMeetings));
        clearBtn.addEventListener("click", () => {
            searchEl.value = "";
            deptEl.value = "";
            typeEl.value = "";
            dateEl.value = "";
            loadMeetings();
        });

        loadMeetings();
    }

    // ==================== COMBINED AGENDA & ACTION TRACKING PAGE ====================
    async function initWorkspacePage() {
        const isHod = currentUser.role === "HOD";
        const isFaculty = currentUser.role === "FACULTY";
        const selectEl = document.getElementById("workspaceMeetingSelect");
        const detailsBox = document.getElementById("meetingDetailsBox");
        const agendaListPanel = document.getElementById("agendaListPanel");
        const agendaEditorBox = document.getElementById("agendaEditorBox");
        const openNewAgendaBtn = document.getElementById("openNewAgendaBtn");
        const wsMomLink = document.getElementById("wsMomLink");
        const wsAtrLink = document.getElementById("wsAtrLink");
        const agendaForm = document.getElementById("agendaForm");
        const cancelEditBtn = document.getElementById("cancelAgendaEditBtn");

        const actionScopeSelect = document.getElementById("actionScopeSelect");
        const facultyFilterWrap = document.getElementById("actionFacultyFilterWrap");
        const facultyFilter = document.getElementById("actionFilterFaculty");
        const actionFilterText = document.getElementById("actionFilterText");
        const clearActionBtn = document.getElementById("clearActionFiltersBtn");

        if (isFaculty) {
            facultyFilterWrap.style.display = "none";
        }

        let currentMeetingObj = null;

        function openAgendaEditor(agenda = null) {
            if (!isHod) return;
            if (agenda) {
                document.getElementById("agendaIdInput").value = agenda.agendaId;
                document.getElementById("agendaTitleInput").value = agenda.agendaTitle || "";
                document.getElementById("agendaDiscussionInput").value = agenda.discussion || "";
                document.getElementById("agendaActionPlannedInput").value = agenda.actionPlanned || "";
                document.getElementById("agendaInChargeInput").value = agenda.inChargeId || "";
                document.getElementById("agendaFormHeading").textContent = "Edit Agenda";
                document.getElementById("saveAgendaBtn").textContent = "Update Agenda";
            } else {
                agendaForm.reset();
                document.getElementById("agendaIdInput").value = "";
                const meetingAgenda = (currentMeetingObj && currentMeetingObj.defaultAgenda)
                    || (currentAgendasCache.length > 0 ? currentAgendasCache[0].agendaTitle : "");
                document.getElementById("agendaTitleInput").value = meetingAgenda || "";
                document.getElementById("agendaFormHeading").textContent = "Add Agenda";
                document.getElementById("saveAgendaBtn").textContent = "Save Agenda";
            }
            agendaEditorBox.style.display = "block";
            if (document.getElementById("agendaTitleInput").value) {
                document.getElementById("agendaDiscussionInput").focus();
            } else {
                document.getElementById("agendaTitleInput").focus();
            }
        }

        function closeAgendaEditor() {
            agendaForm.reset();
            document.getElementById("agendaIdInput").value = "";
            agendaEditorBox.style.display = "none";
        }

        if (isHod && openNewAgendaBtn) {
            openNewAgendaBtn.addEventListener("click", () => openAgendaEditor(null));
        }

        try {
            const [meetings, assignable] = await Promise.all([
                api("/api/meetings"),
                api("/api/users/assignable")
            ]);
            currentMeetingsCache = meetings;
            selectEl.innerHTML = `<option value="">Select a meeting...</option>` +
                meetings.map(m => `<option value="${m.meetingId}">${esc(m.meetingTitle)} (${esc(fmtDate(m.meetingDate))} - ${esc(m.department)})</option>`).join("");

            if (isHod) {
                const inChargeSelect = document.getElementById("agendaInChargeInput");
                inChargeSelect.innerHTML = `<option value="">Select faculty / HOD...</option>` +
                    assignable.map(u => `<option value="${u.userId}">${esc(u.name)} (${esc(u.role)})</option>`).join("");
            }

            if (!isFaculty) {
                facultyFilter.innerHTML = `<option value="">All Assigned Users</option>` +
                    assignable.map(u => `<option value="${u.userId}">${esc(u.name)} (${esc(u.role)})</option>`).join("");
            }
        } catch (err) {
            showAlert(err.message, "error");
        }

        async function loadActionsSection() {
            const selectedMeetingId = selectEl.value;
            const scope = actionScopeSelect.value;
            const params = new URLSearchParams();
            if (scope === "selected" && selectedMeetingId) {
                params.set("meetingId", selectedMeetingId);
            }
            if (!isFaculty && facultyFilter.value) {
                params.set("facultyId", facultyFilter.value);
            }
            if (actionFilterText.value.trim()) {
                params.set("status", actionFilterText.value.trim());
            }

            try {
                const items = await api(`/api/actions${params.toString() ? `?${params}` : ""}`);
                const tbody = document.getElementById("actionsTableBody");

                if (!items.length) {
                    tbody.innerHTML = `<tr><td colspan="6" class="empty-state">No action items.</td></tr>`;
                    return;
                }

                tbody.innerHTML = items.map(item => {
                    const editable = isHod || (isFaculty && item.assignedToId === currentUser.userId);
                    return `
                        <tr>
                            <td>
                                <b>${esc(item.meetingTitle)}</b>
                                <br><small style="color:var(--text-muted);">${esc(fmtDate(item.meetingDate))}</small>
                            </td>
                            <td><b>${esc(item.agendaTitle)}</b></td>
                            <td class="text-pre">${esc(item.taskDescription || "—")}</td>
                            <td class="text-pre">${esc(item.actionPlanned || "—")}</td>
                            <td>${esc(item.assignedToName)}</td>
                            <td>
                                ${editable ? `
                                    <div class="status-editor" data-action-id="${item.actionId}">
                                        <textarea class="row-final-status" rows="2" placeholder="Enter final status...">${esc(item.finalStatus)}</textarea>
                                        <button type="button" class="btn btn-success btn-sm save-status-btn">Save Status</button>
                                    </div>
                                ` : `
                                    <div class="text-pre" style="font-size:12.5px;">${item.finalStatus ? esc(item.finalStatus) : "—"}</div>
                                `}
                            </td>
                        </tr>
                    `;
                }).join("");

                tbody.querySelectorAll(".status-editor").forEach(editor => {
                    const input = editor.querySelector(".row-final-status");
                    const saveBtn = editor.querySelector(".save-status-btn");

                    saveBtn.addEventListener("click", async () => {
                        clearAlert();
                        saveBtn.disabled = true;
                        saveBtn.textContent = "Saving...";
                        try {
                            const actionId = editor.dataset.actionId;
                            await api(`/api/actions/${actionId}/status`, {
                                method: "PUT",
                                body: JSON.stringify({
                                    finalStatus: input.value.trim()
                                })
                            });
                            showAlert("Final status saved.", "success");
                            await loadActionsSection();
                        } catch (err) {
                            showAlert(err.message, "error");
                            saveBtn.disabled = false;
                            saveBtn.textContent = "Save Status";
                        }
                    });
                });
            } catch (err) {
                showAlert(err.message, "error");
            }
        }

        async function loadWorkspace(meetingId) {
            if (!meetingId) {
                currentMeetingObj = null;
                detailsBox.style.display = "none";
                agendaListPanel.style.display = "none";
                closeAgendaEditor();
                if (openNewAgendaBtn) openNewAgendaBtn.style.display = "none";
                wsMomLink.style.display = "none";
                wsAtrLink.style.display = "none";
                await loadActionsSection();
                return;
            }

            try {
                const [meeting, agendas] = await Promise.all([
                    api(`/api/meetings/${meetingId}`),
                    api(`/api/agendas/meeting/${meetingId}`)
                ]);
                currentMeetingObj = meeting;
                currentAgendasCache = agendas;

                document.getElementById("wsTitle").textContent = meeting.meetingTitle;
                document.getElementById("wsType").textContent = meeting.meetingType;
                document.getElementById("wsDept").textContent = meeting.department;
                document.getElementById("wsDate").textContent = fmtDate(meeting.meetingDate);
                document.getElementById("wsTime").textContent = fmtTime(meeting.meetingTime);
                document.getElementById("wsVenue").textContent = meeting.venue;

                detailsBox.style.display = "grid";
                agendaListPanel.style.display = "block";
                wsMomLink.href = `/mom.html?meetingId=${meetingId}`;
                wsAtrLink.href = `/atr.html?meetingId=${meetingId}`;
                wsMomLink.style.display = "inline-flex";
                wsAtrLink.style.display = "inline-flex";

                if (isHod && openNewAgendaBtn) {
                    openNewAgendaBtn.style.display = "inline-flex";
                }

                const tbody = document.getElementById("agendaTableBody");
                if (!agendas.length) {
                    tbody.innerHTML = `<tr><td colspan="6" class="empty-state">No agenda items.</td></tr>`;
                } else {
                    tbody.innerHTML = agendas.map((a, idx) => `
                        <tr>
                            <td><b>${idx + 1}</b></td>
                            <td><b>${esc(a.agendaTitle)}</b></td>
                            <td class="text-pre">${a.discussion ? esc(a.discussion) : '<span style="color:var(--text-muted);">—</span>'}</td>
                            <td class="text-pre">${a.actionPlanned ? esc(a.actionPlanned) : '<span style="color:var(--text-muted);">—</span>'}</td>
                            <td>${a.inChargeName ? `${esc(a.inChargeName)}<br><small style="color:var(--text-muted);">${esc(a.inChargeRole)}</small>` : '<span style="color:var(--text-muted);">—</span>'}</td>
                            <td>
                                <div style="display:flex;flex-direction:column;gap:6px;align-items:flex-start;">
                                    ${a.taskAssigned
                                        ? `<span class="badge badge-assigned">&#10003; Assigned</span>`
                                        : (isHod ? `<button type="button" class="btn btn-accent btn-sm assign-task-btn" data-id="${a.agendaId}">Assign Task</button>` : `<span style="color:var(--text-muted);font-size:12px;">Not assigned</span>`)
                                    }
                                    ${isHod ? `
                                        <div class="row-actions" style="margin-top:2px;">
                                            <button type="button" class="btn btn-secondary btn-sm edit-agenda-btn" data-id="${a.agendaId}">Edit</button>
                                            <button type="button" class="btn btn-danger btn-sm delete-agenda-btn" data-id="${a.agendaId}">Delete</button>
                                        </div>
                                    ` : ""}
                                </div>
                            </td>
                        </tr>
                    `).join("");

                    if (isHod) {
                        tbody.querySelectorAll(".assign-task-btn").forEach(btn => {
                            btn.addEventListener("click", async () => {
                                clearAlert();
                                btn.disabled = true;
                                btn.textContent = "Assigning...";
                                try {
                                    const task = await api(`/api/actions/assign/${btn.dataset.id}`, { method: "POST" });
                                    showAlert(`Task assigned to ${task.assignedToName}.`, "success");
                                    await loadWorkspace(meetingId);
                                } catch (err) {
                                    showAlert(err.message, "error");
                                    btn.disabled = false;
                                    btn.textContent = "Assign Task";
                                }
                            });
                        });

                        tbody.querySelectorAll(".edit-agenda-btn").forEach(btn => {
                            btn.addEventListener("click", () => {
                                const found = currentAgendasCache.find(x => String(x.agendaId) === btn.dataset.id);
                                if (found) openAgendaEditor(found);
                            });
                        });

                        tbody.querySelectorAll(".delete-agenda-btn").forEach(btn => {
                            btn.addEventListener("click", async () => {
                                const found = currentAgendasCache.find(x => String(x.agendaId) === btn.dataset.id);
                                if (!found) return;
                                if (!confirm(`Delete agenda "${found.agendaTitle}"?`)) {
                                    return;
                                }
                                try {
                                    await api(`/api/agendas/${found.agendaId}`, { method: "DELETE" });
                                    showAlert("Agenda deleted.", "success");
                                    closeAgendaEditor();
                                    await loadWorkspace(meetingId);
                                } catch (err) {
                                    showAlert(err.message, "error");
                                }
                            });
                        });
                    }
                }

                await loadActionsSection();
            } catch (err) {
                showAlert(err.message, "error");
            }
        }

        selectEl.addEventListener("change", () => {
            closeAgendaEditor();
            const meetingId = selectEl.value;
            const newUrl = meetingId ? `/workspace.html?meetingId=${meetingId}` : "/workspace.html";
            window.history.replaceState({}, "", newUrl);
            loadWorkspace(meetingId);
        });

        cancelEditBtn.addEventListener("click", closeAgendaEditor);

        agendaForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            clearAlert();
            const meetingId = selectEl.value;
            if (!meetingId) {
                showAlert("Please select a meeting first.", "error");
                return;
            }
            const agendaId = document.getElementById("agendaIdInput").value;
            const inChargeRaw = document.getElementById("agendaInChargeInput").value;
            const payload = {
                meetingId: Number(meetingId),
                agendaTitle: document.getElementById("agendaTitleInput").value.trim(),
                discussion: document.getElementById("agendaDiscussionInput").value.trim(),
                actionPlanned: document.getElementById("agendaActionPlannedInput").value.trim(),
                inChargeId: inChargeRaw ? Number(inChargeRaw) : null
            };

            const saveBtn = document.getElementById("saveAgendaBtn");
            saveBtn.disabled = true;
            try {
                if (agendaId) {
                    await api(`/api/agendas/${agendaId}`, { method: "PUT", body: JSON.stringify(payload) });
                    showAlert("Agenda updated.", "success");
                } else {
                    await api("/api/agendas", { method: "POST", body: JSON.stringify(payload) });
                    showAlert("Agenda saved.", "success");
                }
                closeAgendaEditor();
                await loadWorkspace(meetingId);
            } catch (err) {
                showAlert(err.message, "error");
            } finally {
                saveBtn.disabled = false;
            }
        });

        [actionScopeSelect, facultyFilter].forEach(el => el.addEventListener("change", loadActionsSection));
        let txtTimer = null;
        actionFilterText.addEventListener("input", () => {
            clearTimeout(txtTimer);
            txtTimer = setTimeout(loadActionsSection, 220);
        });
        clearActionBtn.addEventListener("click", () => {
            actionScopeSelect.value = selectEl.value ? "selected" : "all";
            facultyFilter.value = "";
            actionFilterText.value = "";
            loadActionsSection();
        });

        const initialMeetingId = getQueryParam("meetingId") || (currentMeetingsCache[0] ? String(currentMeetingsCache[0].meetingId) : "");
        if (initialMeetingId) {
            selectEl.value = initialMeetingId;
            await loadWorkspace(initialMeetingId);
        } else {
            actionScopeSelect.value = "all";
            await loadActionsSection();
        }
    }

    // ==================== MINUTES OF MEETING (MoM) PAGE (AUTO-GENERATED, NO PDF / NO LOGO) ====================
    async function initMomPage() {
        const selectEl = document.getElementById("momMeetingSelect");
        const container = document.getElementById("momReportContainer");

        try {
            const meetings = await api("/api/meetings");
            selectEl.innerHTML = `<option value="">Select meeting...</option>` +
                meetings.map(m => `<option value="${m.meetingId}">${esc(m.meetingTitle)} (${esc(fmtDate(m.meetingDate))})</option>`).join("");

            const initialId = getQueryParam("meetingId") || (meetings[0] ? String(meetings[0].meetingId) : "");
            if (initialId) {
                selectEl.value = initialId;
                await loadMom(initialId);
            }
        } catch (err) {
            showAlert(err.message, "error");
        }

        async function loadMom(meetingId) {
            if (!meetingId) {
                container.innerHTML = `<div class="empty-state">Select a meeting above to view the automatically generated Minutes of Meeting.</div>`;
                return;
            }
            try {
                const mom = await api(`/api/reports/mom/${meetingId}`);
                container.innerHTML = buildMomHtml(mom);
            } catch (err) {
                showAlert(err.message, "error");
            }
        }

        selectEl.addEventListener("change", () => {
            const id = selectEl.value;
            window.history.replaceState({}, "", id ? `/mom.html?meetingId=${id}` : "/mom.html");
            loadMom(id);
        });
    }

    function buildMomHtml(mom) {
        const discussionItemsHtml = mom.items.length
            ? `<ol class="mom-list">${mom.items.map(item => `
                <li style="margin-bottom:10px;">
                    <b>${esc(item.agendaTitle)}</b>
                    <div class="text-pre" style="margin-top:3px;font-size:13px;line-height:1.55;">${item.discussion ? esc(item.discussion) : "No discussion entered yet."}</div>
                </li>
            `).join("")}</ol>`
            : `<p style="font-size:13px;margin:6px 0;">No discussions recorded for this meeting yet.</p>`;

        const decisionsHtml = mom.decisionsTaken.length
            ? `<ol class="mom-list">${mom.decisionsTaken.map(d => `<li style="margin-bottom:6px;font-size:13px;line-height:1.55;">${esc(d)}</li>`).join("")}</ol>`
            : `<p style="font-size:13px;margin:6px 0;">No key decisions recorded yet.</p>`;

        return `
            <div class="report-sheet" style="border:0;padding:8px 4px;">
                <div class="mom-section-title" style="margin-top:0;">Discussion Summary</div>
                ${discussionItemsHtml}

                <div class="mom-section-title">Key Decisions of Discussion Summary</div>
                ${decisionsHtml}

                <div class="mom-section-title">Meeting Summary</div>
                <p style="font-size:13px;margin:6px 0;line-height:1.6;">${esc(mom.meetingSummary)}</p>
            </div>
        `;
    }

    // ==================== ACTION TAKEN REPORT (ATR) PAGE ====================
    async function initAtrPage() {
        const selectEl = document.getElementById("atrMeetingSelect");
        const printBtn = document.getElementById("printAtrBtn");
        const container = document.getElementById("atrReportContainer");

        try {
            const meetings = await api("/api/meetings");
            selectEl.innerHTML = `<option value="">Select meeting...</option>` +
                meetings.map(m => `<option value="${m.meetingId}">${esc(m.meetingTitle)} (${esc(fmtDate(m.meetingDate))})</option>`).join("");

            const initialId = getQueryParam("meetingId") || (meetings[0] ? String(meetings[0].meetingId) : "");
            if (initialId) {
                selectEl.value = initialId;
                await loadAtr(initialId);
            }
        } catch (err) {
            showAlert(err.message, "error");
        }

        async function loadAtr(meetingId) {
            if (!meetingId) {
                currentAtrData = null;
                printBtn.disabled = true;
                container.innerHTML = `<div class="empty-state">Select a meeting above to generate the Action Taken Report.</div>`;
                return;
            }
            try {
                const atr = await api(`/api/reports/atr/${meetingId}`);
                currentAtrData = atr;
                printBtn.disabled = false;
                container.innerHTML = buildAtrHtml(atr);
            } catch (err) {
                currentAtrData = null;
                printBtn.disabled = true;
                showAlert(err.message, "error");
            }
        }

        selectEl.addEventListener("change", () => {
            const id = selectEl.value;
            window.history.replaceState({}, "", id ? `/atr.html?meetingId=${id}` : "/atr.html");
            loadAtr(id);
        });

        printBtn.addEventListener("click", () => {
            if (!currentAtrData) {
                showAlert("Please wait for the ATR report to finish loading before printing.", "error");
                return;
            }
            openPrintWindow(`ATR - ${currentAtrData.meetingTitle}`, buildAtrHtml(currentAtrData));
        });
    }

    function buildAtrHtml(atr) {
        const rows = atr.rows.length
            ? atr.rows.map(r => `
                <tr>
                    <td>${r.serialNo}</td>
                    <td>${esc(r.agendaTitle)}</td>
                    <td>${esc(r.discussion)}</td>
                    <td>${esc(r.actionPlanned)}${r.inChargeName ? `<div class="incharge-block"><b>In-Charge:</b> ${esc(r.inChargeName)}</div>` : ""}</td>
                    <td>${esc(r.finalStatus)}</td>
                </tr>
            `).join("")
            : `<tr><td colspan="5" style="text-align:center;padding:18px;">No agenda items have been recorded for this meeting yet.</td></tr>`;

        return `
            <div class="report-sheet">
                <div class="report-header">
                    <p class="line-1">${esc(atr.societyHeading)}</p>
                    <p class="line-2">${esc(atr.trustLine)}</p>
                    <p class="line-3">${esc(atr.collegeName)}</p>
                    <p class="line-4">${esc(atr.departmentHeading)}</p>
                    <p class="report-title-line">${esc(atr.reportHeading)}</p>
                    <p class="report-date-line">Date: ${esc(fmtDate(atr.meetingDate))}</p>
                </div>

                <table class="atr-table">
                    <thead>
                        <tr>
                            <th>#</th>
                            <th>Agenda / Ref.</th>
                            <th>Discussion</th>
                            <th>Action Planned &amp; In-Charge</th>
                            <th>Final Status</th>
                        </tr>
                    </thead>
                    <tbody>${rows}</tbody>
                </table>
            </div>
        `;
    }

    // ==================== DEDICATED A4 LANDSCAPE PRINT WINDOW (ATR) ====================
    function openPrintWindow(title, bodyHtml) {
        const printWin = window.open("", "_blank", "width=1200,height=800");
        if (!printWin) {
            window.print();
            return;
        }
        printWin.document.open();
        printWin.document.write(`<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>${esc(title)}</title>
    <style>
        @page {
            size: A4 landscape;
            margin: 10mm;
        }
        * { box-sizing: border-box; }
        body {
            margin: 0;
            padding: 8px;
            font-family: "Segoe UI", Arial, sans-serif;
            color: #000000;
            background: #ffffff;
            -webkit-print-color-adjust: exact;
            print-color-adjust: exact;
        }
        .report-sheet { width: 100%; padding: 0; margin: 0; border: 0; }
        .report-header {
            text-align: center;
            border-bottom: 2px solid #000000;
            padding-bottom: 10px;
            margin-bottom: 12px;
        }
        .report-header p { margin: 2px 0; }
        .line-1 { font-size: 11pt; font-weight: 700; }
        .line-2 { font-size: 9.5pt; font-weight: 600; }
        .line-3 { font-size: 13pt; font-weight: 800; }
        .line-4 { font-size: 10.5pt; font-weight: 700; }
        .report-title-line { font-size: 11pt; font-weight: 800; text-decoration: underline; margin-top: 6px !important; }
        .report-date-line { font-size: 10pt; font-weight: 600; }
        table {
            width: 100%;
            border-collapse: collapse;
            table-layout: fixed;
            font-size: 9.5pt;
        }
        thead { display: table-header-group; }
        tr { break-inside: avoid; page-break-inside: avoid; }
        th, td {
            border: 1px solid #000000;
            padding: 7px 6px;
            vertical-align: top;
            white-space: pre-wrap;
            word-wrap: break-word;
            overflow-wrap: anywhere;
            line-height: 1.4;
        }
        th { background: #f0f0f0; text-align: center; font-weight: 700; }
        .atr-table th:nth-child(1), .atr-table td:nth-child(1) { width: 5%; text-align: center; font-weight: 700; }
        .atr-table th:nth-child(2), .atr-table td:nth-child(2) { width: 19%; font-weight: 600; }
        .atr-table th:nth-child(3), .atr-table td:nth-child(3) { width: 28%; }
        .atr-table th:nth-child(4), .atr-table td:nth-child(4) { width: 29%; }
        .atr-table th:nth-child(5), .atr-table td:nth-child(5) { width: 19%; }
        .incharge-block {
            margin-top: 6px;
            padding-top: 4px;
            border-top: 1px dashed #666666;
            font-size: 9pt;
        }
    </style>
</head>
<body>
    ${bodyHtml}
    <script>
        window.addEventListener("load", function () {
            setTimeout(function () {
                window.focus();
                window.print();
            }, 250);
        });
    </script>
</body>
</html>`);
        printWin.document.close();
    }

    // ==================== BOOTSTRAP ====================
    document.addEventListener("DOMContentLoaded", async () => {
        const page = document.body.dataset.page;
        if (page === "login") {
            initLoginPage();
            return;
        }

        try {
            currentUser = await api("/api/auth/me");
        } catch (_) {
            window.location.href = "/index.html";
            return;
        }

        renderShell(page);

        if (page === "dashboard") await initDashboardPage();
        else if (page === "meetings") initMeetingsPage();
        else if (page === "workspace") await initWorkspacePage();
        else if (page === "mom") await initMomPage();
        else if (page === "atr") await initAtrPage();
    });
})();
