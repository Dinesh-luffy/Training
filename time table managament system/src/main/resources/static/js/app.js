const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];
const DAY_LABELS = {
    MONDAY: 'Monday',
    TUESDAY: 'Tuesday',
    WEDNESDAY: 'Wednesday',
    THURSDAY: 'Thursday',
    FRIDAY: 'Friday',
    SATURDAY: 'Saturday'
};

const state = {
    view: 'timetable',
    mode: 'batch', // batch | teacher | room | all
    selectedEntityId: null,
    includeSaturday: false,
    batches: [],
    teachers: [],
    subjects: [],
    rooms: [],
    timeslots: [],
    allocations: [],
    entries: [],
    stats: null,
    draggedEntryId: null,
    activeResourceType: null,
    editingResourceId: null
};

// --- API Helper ---
async function api(url, options = {}) {
    const res = await fetch(url, {
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
        ...options
    });
    if (res.status === 204) return null;
    const text = await res.text();
    const data = text ? JSON.parse(text) : null;
    if (!res.ok) {
        const msg = data?.message || data?.error || `Request failed (${res.status})`;
        const err = new Error(msg);
        err.data = data;
        throw err;
    }
    return data;
}

// --- Toast Notifications ---
function toast(message, type = 'info') {
    const container = document.getElementById('toastContainer');
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => el.remove(), 4200);
}

// --- Initialization ---
document.addEventListener('DOMContentLoaded', async () => {
    initTheme();
    bindNavigation();
    bindTimetableControls();
    await loadAllData();
});

function initTheme() {
    const saved = localStorage.getItem('chrono_theme');
    if (saved === 'dark') {
        document.body.classList.add('dark');
        document.getElementById('themeLabel').textContent = 'Light Mode';
    }
    document.getElementById('themeToggle').addEventListener('click', () => {
        const isDark = document.body.classList.toggle('dark');
        localStorage.setItem('chrono_theme', isDark ? 'dark' : 'light');
        document.getElementById('themeLabel').textContent = isDark ? 'Light Mode' : 'Dark Mode';
    });
}

function bindNavigation() {
    const titles = {
        timetable: ['Weekly Timetable', 'Manage, drag & drop, and auto-schedule conflict-free classes'],
        analytics: ['Analytics & Workload', 'Monitor faculty teaching loads, room utilization, and allocation progress'],
        allocations: ['Course Allocations', 'Assign teachers and weekly hours to batch subjects for auto-scheduling'],
        batches: ['Batches & Cohorts', 'Manage student sections, departments, and cohort sizes'],
        teachers: ['Faculty & Trainers', 'Manage instructors, specializations, and weekly hour limits'],
        subjects: ['Subjects & Modules', 'Manage course codes, colors, and lab requirements'],
        rooms: ['Rooms & Labs', 'Manage lecture halls, computer labs, and capacities'],
        timeslots: ['Time Slots', 'Configure daily teaching periods and break schedules']
    };

    document.querySelectorAll('.nav-item').forEach(btn => {
        btn.addEventListener('click', () => {
            const view = btn.dataset.view;
            state.view = view;
            document.querySelectorAll('.nav-item').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');
            document.querySelectorAll('.view-section').forEach(s => s.classList.remove('active'));
            document.getElementById(`view-${view}`).classList.add('active');

            const [title, sub] = titles[view];
            document.getElementById('pageTitle').textContent = title;
            document.getElementById('pageSubtitle').textContent = sub;
            document.getElementById('topbarActions').classList.toggle('hidden', view !== 'timetable');
            document.getElementById('sidebar').classList.remove('open');

            if (view === 'analytics') renderAnalytics();
        });
    });

    document.getElementById('mobileMenuBtn').addEventListener('click', () => {
        document.getElementById('sidebar').classList.toggle('open');
    });
}

function bindTimetableControls() {
    document.querySelectorAll('#viewModeControl .seg-btn').forEach(btn => {
        btn.addEventListener('click', () => {
            document.querySelectorAll('#viewModeControl .seg-btn').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');
            state.mode = btn.dataset.mode;
            populateFilterSelect();
            renderTimetableGrid();
        });
    });

    document.getElementById('filterEntitySelect').addEventListener('change', (e) => {
        state.selectedEntityId = e.target.value ? Number(e.target.value) : null;
        renderTimetableGrid();
    });

    document.getElementById('showSaturdayToggle').addEventListener('change', (e) => {
        state.includeSaturday = e.target.checked;
        renderTimetableGrid();
    });

    document.getElementById('addEntryBtn').addEventListener('click', () => openEntryModal());
    document.getElementById('printBtn').addEventListener('click', () => window.print());
    document.getElementById('exportCsvBtn').addEventListener('click', exportCurrentCsv);

    // Auto-generate modal
    document.getElementById('autoScheduleOpenBtn').addEventListener('click', () => {
        const sel = document.getElementById('autoBatchSelect');
        sel.innerHTML = `<option value="">All Batches (Full Campus)</option>` +
            state.batches.map(b => `<option value="${b.id}">${escapeHtml(b.name)} (${escapeHtml(b.department)})</option>`).join('');
        if (state.mode === 'batch' && state.selectedEntityId) {
            sel.value = String(state.selectedEntityId);
        }
        openModal('autoModal');
    });

    document.getElementById('runAutoScheduleBtn').addEventListener('click', async () => {
        const batchId = document.getElementById('autoBatchSelect').value;
        const clearExisting = document.getElementById('autoClearExisting').checked;
        const params = new URLSearchParams();
        if (batchId) params.set('batchId', batchId);
        params.set('clearExisting', String(clearExisting));

        try {
            const result = await api(`/api/timetable/auto-generate?${params.toString()}`, { method: 'POST' });
            closeModal('autoModal');
            await refreshTimetableAndStats();
            toast(result.message, result.unscheduledCount > 0 ? 'info' : 'success');
        } catch (err) {
            toast(err.message, 'error');
        }
    });

    // Entry modal form & live conflict checking
    ['entryDay', 'entrySlot', 'entryBatch', 'entrySubject', 'entryTeacher', 'entryRoom'].forEach(id => {
        document.getElementById(id).addEventListener('change', runLiveConflictCheck);
    });

    document.getElementById('entryForm').addEventListener('submit', saveEntryForm);
    document.getElementById('deleteEntryBtn').addEventListener('click', deleteCurrentEntry);
    document.getElementById('resourceForm').addEventListener('submit', saveResourceForm);
}

// --- Data Loading ---
async function loadAllData() {
    try {
        const [batches, teachers, subjects, rooms, timeslots, allocations, entries, stats] = await Promise.all([
            api('/api/batches'),
            api('/api/teachers'),
            api('/api/subjects'),
            api('/api/rooms'),
            api('/api/timeslots'),
            api('/api/allocations'),
            api('/api/timetable'),
            api('/api/timetable/stats')
        ]);
        state.batches = batches;
        state.teachers = teachers;
        state.subjects = subjects;
        state.rooms = rooms;
        state.timeslots = timeslots;
        state.allocations = allocations;
        state.entries = entries;
        state.stats = stats;

        populateFilterSelect();
        renderAllViews();
    } catch (err) {
        toast('Failed to load initial data: ' + err.message, 'error');
    }
}

async function refreshTimetableAndStats() {
    const [entries, stats] = await Promise.all([
        api('/api/timetable'),
        api('/api/timetable/stats')
    ]);
    state.entries = entries;
    state.stats = stats;
    renderQuickKpis();
    renderTimetableGrid();
    if (state.view === 'analytics') renderAnalytics();
}

function renderAllViews() {
    renderQuickKpis();
    renderTimetableGrid();
    renderMasterTables();
    if (state.view === 'analytics') renderAnalytics();
}

function populateFilterSelect() {
    const sel = document.getElementById('filterEntitySelect');
    if (state.mode === 'all') {
        sel.classList.add('hidden');
        state.selectedEntityId = null;
        return;
    }
    sel.classList.remove('hidden');

    let items = [];
    if (state.mode === 'batch') items = state.batches.map(b => ({ id: b.id, label: `${b.name} — ${b.department}` }));
    if (state.mode === 'teacher') items = state.teachers.map(t => ({ id: t.id, label: `${t.name} (${t.department})` }));
    if (state.mode === 'room') items = state.rooms.map(r => ({ id: r.id, label: `${r.name} (${r.roomType}, Cap ${r.capacity})` }));

    sel.innerHTML = items.map(i => `<option value="${i.id}">${escapeHtml(i.label)}</option>`).join('');
    if (items.length > 0) {
        const exists = items.some(i => i.id === state.selectedEntityId);
        state.selectedEntityId = exists ? state.selectedEntityId : items[0].id;
        sel.value = String(state.selectedEntityId);
    } else {
        state.selectedEntityId = null;
    }
}

// --- KPIs & Analytics ---
function renderQuickKpis() {
    if (!state.stats) return;
    const s = state.stats;
    document.getElementById('quickKpis').innerHTML = `
        <div class="kpi-card">
            <div class="kpi-label">Scheduled Sessions</div>
            <div class="kpi-value">${s.totalSessions}</div>
            <div class="kpi-sub">Across ${s.batchCount} active batches</div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Faculty Active</div>
            <div class="kpi-value">${s.teacherCount}</div>
            <div class="kpi-sub">${s.subjectCount} subjects configured</div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Rooms &amp; Labs</div>
            <div class="kpi-value">${s.roomCount}</div>
            <div class="kpi-sub">Avg Utilization: ${s.roomUtilizationPercent}%</div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Conflict Status</div>
            <div class="kpi-value" style="color: var(--success);">0 Conflicts</div>
            <div class="kpi-sub">Real-time guard enabled</div>
        </div>
    `;
}

function renderAnalytics() {
    if (!state.stats) return;
    const s = state.stats;
    document.getElementById('analyticsKpis').innerHTML = `
        <div class="kpi-card"><div class="kpi-label">Total Batches</div><div class="kpi-value">${s.batchCount}</div></div>
        <div class="kpi-card"><div class="kpi-label">Faculty Members</div><div class="kpi-value">${s.teacherCount}</div></div>
        <div class="kpi-card"><div class="kpi-label">Subjects</div><div class="kpi-value">${s.subjectCount}</div></div>
        <div class="kpi-card"><div class="kpi-label">Weekly Sessions</div><div class="kpi-value">${s.totalSessions}</div></div>
        <div class="kpi-card"><div class="kpi-label">Room Utilization</div><div class="kpi-value">${s.roomUtilizationPercent}%</div></div>
    `;

    const wlContainer = document.getElementById('teacherWorkloadList');
    wlContainer.innerHTML = s.teacherWorkloads.map(w => {
        const pct = Math.min(100, Math.round((w.assignedHours / Math.max(1, w.maxWeeklyHours)) * 100));
        const barColor = pct >= 95 ? 'var(--danger)' : pct >= 75 ? 'var(--warning)' : 'var(--primary)';
        return `
            <div class="workload-item">
                <div class="workload-head">
                    <span>${escapeHtml(w.name)} <span class="muted">(${escapeHtml(w.department)})</span></span>
                    <span>${w.assignedHours} / ${w.maxWeeklyHours} hrs</span>
                </div>
                <div class="progress-track">
                    <div class="progress-fill" style="width:${pct}%; background:${barColor};"></div>
                </div>
            </div>
        `;
    }).join('');

    const tbody = document.querySelector('#coverageTable tbody');
    tbody.innerHTML = state.allocations.map(a => {
        const scheduled = state.entries.filter(e => e.batch.id === a.batch.id && e.subject.id === a.subject.id).length;
        const done = scheduled >= a.hoursPerWeek;
        return `
            <tr>
                <td><strong>${escapeHtml(a.batch.name)}</strong></td>
                <td>${escapeHtml(a.subject.code)} — ${escapeHtml(a.subject.name)}</td>
                <td>${escapeHtml(a.teacher.name)}</td>
                <td><span class="badge ${done ? 'badge-success' : 'badge-warning'}">${scheduled} / ${a.hoursPerWeek} hrs</span></td>
            </tr>
        `;
    }).join('') || `<tr><td colspan="4" class="muted">No course allocations configured yet.</td></tr>`;
}

// --- Timetable Grid Rendering & Drag-and-Drop ---
function getFilteredEntries() {
    if (state.mode === 'all' || !state.selectedEntityId) return state.entries;
    if (state.mode === 'batch') return state.entries.filter(e => e.batch.id === state.selectedEntityId);
    if (state.mode === 'teacher') return state.entries.filter(e => e.teacher.id === state.selectedEntityId);
    if (state.mode === 'room') return state.entries.filter(e => e.room.id === state.selectedEntityId);
    return state.entries;
}

function renderTimetableGrid() {
    const visibleDays = state.includeSaturday ? DAYS : DAYS.slice(0, 5);
    const thead = document.getElementById('timetableHead');
    const tbody = document.getElementById('timetableBody');

    thead.innerHTML = `<tr><th>Time Slot</th>${visibleDays.map(d => `<th>${DAY_LABELS[d]}</th>`).join('')}</tr>`;

    if (state.timeslots.length === 0) {
        tbody.innerHTML = `<tr><td colspan="${visibleDays.length + 1}" class="muted" style="text-align:center;padding:30px;">No time slots configured. Add time slots in Master Data.</td></tr>`;
        return;
    }

    const filtered = getFilteredEntries();
    tbody.innerHTML = '';

    state.timeslots.forEach(slot => {
        const tr = document.createElement('tr');
        if (slot.break) {
            tr.className = 'break-row';
            tr.innerHTML = `<td class="slot-time-cell"><div class="slot-label">${escapeHtml(slot.label)}</div></td>
                            <td colspan="${visibleDays.length}">Break / Recess Interval</td>`;
            tbody.appendChild(tr);
            return;
        }

        const timeTd = document.createElement('td');
        timeTd.className = 'slot-time-cell';
        timeTd.innerHTML = `<div class="slot-label">${escapeHtml(slot.label)}</div><div class="slot-order">Period ${slot.slotOrder}</div>`;
        tr.appendChild(timeTd);

        visibleDays.forEach(day => {
            const td = document.createElement('td');
            td.className = 'grid-cell';
            td.dataset.day = day;
            td.dataset.slotId = String(slot.id);

            td.addEventListener('dragover', (e) => {
                e.preventDefault();
                td.classList.add('drag-over');
            });
            td.addEventListener('dragleave', () => td.classList.remove('drag-over'));
            td.addEventListener('drop', async (e) => {
                e.preventDefault();
                td.classList.remove('drag-over');
                if (!state.draggedEntryId) return;
                await handleMoveEntry(state.draggedEntryId, day, slot.id);
            });

            const cellEntries = filtered.filter(e => e.dayOfWeek === day && e.timeSlot.id === slot.id);
            const stack = document.createElement('div');
            stack.className = 'cell-stack';

            if (cellEntries.length === 0) {
                const addBtn = document.createElement('button');
                addBtn.className = 'add-slot-btn';
                addBtn.title = 'Schedule class here';
                addBtn.textContent = '+';
                addBtn.addEventListener('click', () => openEntryModal({ day, slotId: slot.id }));
                stack.appendChild(addBtn);
            } else {
                cellEntries.forEach(entry => stack.appendChild(createSessionCard(entry)));
                if (state.mode === 'all') {
                    const miniBtn = document.createElement('button');
                    miniBtn.className = 'mini-add-btn';
                    miniBtn.textContent = '+ Add';
                    miniBtn.addEventListener('click', () => openEntryModal({ day, slotId: slot.id }));
                    stack.appendChild(miniBtn);
                }
            }

            td.appendChild(stack);
            tr.appendChild(td);
        });

        tbody.appendChild(tr);
    });
}

function createSessionCard(entry) {
    const card = document.createElement('div');
    card.className = 'session-card';
    card.draggable = true;
    card.style.setProperty('--card-color', entry.subject.color || '#4f46e5');

    card.innerHTML = `
        <div class="session-top">
            <span class="subject-code">${escapeHtml(entry.subject.code)}</span>
            <span class="room-pill">${escapeHtml(entry.room.name)}</span>
        </div>
        <div class="session-title">${escapeHtml(entry.subject.name)}</div>
        <div class="session-meta">
            <span>${escapeHtml(entry.teacher.name)}</span>
            <span>Batch: <strong>${escapeHtml(entry.batch.name)}</strong></span>
        </div>
    `;

    card.addEventListener('dragstart', () => {
        state.draggedEntryId = entry.id;
        card.classList.add('dragging');
    });
    card.addEventListener('dragend', () => {
        state.draggedEntryId = null;
        card.classList.remove('dragging');
    });
    card.addEventListener('click', () => openEntryModal({ entry }));
    return card;
}

async function handleMoveEntry(entryId, targetDay, targetSlotId) {
    const current = state.entries.find(e => e.id === entryId);
    if (current && current.dayOfWeek === targetDay && current.timeSlot.id === targetSlotId) return;

    try {
        await api(`/api/timetable/${entryId}/move`, {
            method: 'PATCH',
            body: JSON.stringify({ dayOfWeek: targetDay, timeSlotId: targetSlotId })
        });
        await refreshTimetableAndStats();
        toast('Session moved successfully', 'success');
    } catch (err) {
        toast(err.message, 'error');
    }
}

// --- Entry Modal (Add / Edit + Live Conflict Check) ---
function openEntryModal({ day = 'MONDAY', slotId = null, entry = null } = {}) {
    document.getElementById('entryId').value = entry ? entry.id : '';
    document.getElementById('entryModalTitle').textContent = entry ? 'Edit Scheduled Session' : 'Schedule Class Session';
    document.getElementById('deleteEntryBtn').classList.toggle('hidden', !entry);

    const daySel = document.getElementById('entryDay');
    daySel.innerHTML = DAYS.map(d => `<option value="${d}">${DAY_LABELS[d]}</option>`).join('');
    daySel.value = entry ? entry.dayOfWeek : day;

    const nonBreakSlots = state.timeslots.filter(s => !s.break);
    const slotSel = document.getElementById('entrySlot');
    slotSel.innerHTML = nonBreakSlots.map(s => `<option value="${s.id}">${escapeHtml(s.label)} (P${s.slotOrder})</option>`).join('');
    if (entry) slotSel.value = String(entry.timeSlot.id);
    else if (slotId) slotSel.value = String(slotId);

    const batchSel = document.getElementById('entryBatch');
    batchSel.innerHTML = state.batches.map(b => `<option value="${b.id}">${escapeHtml(b.name)} (${b.studentCount} students)</option>`).join('');
    if (entry) batchSel.value = String(entry.batch.id);
    else if (state.mode === 'batch' && state.selectedEntityId) batchSel.value = String(state.selectedEntityId);

    const subjSel = document.getElementById('entrySubject');
    subjSel.innerHTML = state.subjects.map(s => `<option value="${s.id}">${escapeHtml(s.code)} — ${escapeHtml(s.name)}</option>`).join('');
    if (entry) subjSel.value = String(entry.subject.id);

    const teachSel = document.getElementById('entryTeacher');
    teachSel.innerHTML = state.teachers.map(t => `<option value="${t.id}">${escapeHtml(t.name)}</option>`).join('');
    if (entry) teachSel.value = String(entry.teacher.id);
    else if (state.mode === 'teacher' && state.selectedEntityId) teachSel.value = String(state.selectedEntityId);

    const roomSel = document.getElementById('entryRoom');
    roomSel.innerHTML = state.rooms.map(r => `<option value="${r.id}">${escapeHtml(r.name)} (${r.roomType}, Cap ${r.capacity})</option>`).join('');
    if (entry) roomSel.value = String(entry.room.id);
    else if (state.mode === 'room' && state.selectedEntityId) roomSel.value = String(state.selectedEntityId);

    document.getElementById('entryNotes').value = entry?.notes || '';
    openModal('entryModal');
    runLiveConflictCheck();
}

function getEntryFormPayload() {
    return {
        dayOfWeek: document.getElementById('entryDay').value,
        timeSlotId: Number(document.getElementById('entrySlot').value),
        batchId: Number(document.getElementById('entryBatch').value),
        subjectId: Number(document.getElementById('entrySubject').value),
        teacherId: Number(document.getElementById('entryTeacher').value),
        roomId: Number(document.getElementById('entryRoom').value),
        notes: document.getElementById('entryNotes').value.trim()
    };
}

async function runLiveConflictCheck() {
    const banner = document.getElementById('conflictBanner');
    const payload = getEntryFormPayload();
    if (!payload.timeSlotId || !payload.batchId || !payload.subjectId || !payload.teacherId || !payload.roomId) {
        banner.classList.add('hidden');
        return;
    }

    const entryId = document.getElementById('entryId').value;
    const url = entryId ? `/api/timetable/check-conflicts?excludeId=${entryId}` : '/api/timetable/check-conflicts';

    try {
        const res = await api(url, { method: 'POST', body: JSON.stringify(payload) });
        banner.classList.remove('hidden', 'ok', 'warn', 'err');
        if (!res.valid) {
            banner.classList.add('err');
            banner.innerHTML = `<strong>Conflict detected:</strong><br>${res.conflicts.map(escapeHtml).join('<br>')}`;
        } else if (res.warnings.length > 0) {
            banner.classList.add('warn');
            banner.innerHTML = `<strong>No hard conflicts, with warnings:</strong><br>${res.warnings.map(escapeHtml).join('<br>')}`;
        } else {
            banner.classList.add('ok');
            banner.textContent = 'Slot available — zero teacher, room, or batch conflicts.';
        }
    } catch {
        banner.classList.add('hidden');
    }
}

async function saveEntryForm(e) {
    e.preventDefault();
    const id = document.getElementById('entryId').value;
    const payload = getEntryFormPayload();

    try {
        if (id) {
            await api(`/api/timetable/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            toast('Session updated', 'success');
        } else {
            await api('/api/timetable', { method: 'POST', body: JSON.stringify(payload) });
            toast('Session scheduled', 'success');
        }
        closeModal('entryModal');
        await refreshTimetableAndStats();
    } catch (err) {
        toast(err.message, 'error');
    }
}

async function deleteCurrentEntry() {
    const id = document.getElementById('entryId').value;
    if (!id) return;
    try {
        await api(`/api/timetable/${id}`, { method: 'DELETE' });
        closeModal('entryModal');
        await refreshTimetableAndStats();
        toast('Session removed', 'info');
    } catch (err) {
        toast(err.message, 'error');
    }
}

function exportCurrentCsv() {
    const params = new URLSearchParams();
    if (state.mode === 'batch' && state.selectedEntityId) params.set('batchId', state.selectedEntityId);
    if (state.mode === 'teacher' && state.selectedEntityId) params.set('teacherId', state.selectedEntityId);
    if (state.mode === 'room' && state.selectedEntityId) params.set('roomId', state.selectedEntityId);
    window.location.href = `/api/timetable/export/csv?${params.toString()}`;
}

// --- Master Data Tables & CRUD ---
function renderMasterTables() {
    document.querySelector('#batchesTable tbody').innerHTML = state.batches.map(b => `
        <tr>
            <td><strong>${escapeHtml(b.name)}</strong></td>
            <td>${escapeHtml(b.department)}</td>
            <td>${escapeHtml(b.semester || '-')}</td>
            <td>${b.studentCount}</td>
            <td>
                <button class="btn btn-secondary btn-sm" onclick="openResourceModal('batch', ${b.id})">Edit</button>
                <button class="btn btn-danger btn-sm" onclick="deleteResource('batches', ${b.id})">Delete</button>
            </td>
        </tr>
    `).join('');

    document.querySelector('#teachersTable tbody').innerHTML = state.teachers.map(t => `
        <tr>
            <td><strong>${escapeHtml(t.name)}</strong></td>
            <td>${escapeHtml(t.email)}</td>
            <td>${escapeHtml(t.department)}</td>
            <td>${escapeHtml(t.specialization || '-')}</td>
            <td>${t.maxWeeklyHours} hrs</td>
            <td>
                <button class="btn btn-secondary btn-sm" onclick="openResourceModal('teacher', ${t.id})">Edit</button>
                <button class="btn btn-danger btn-sm" onclick="deleteResource('teachers', ${t.id})">Delete</button>
            </td>
        </tr>
    `).join('');

    document.querySelector('#subjectsTable tbody').innerHTML = state.subjects.map(s => `
        <tr>
            <td><span class="color-dot" style="background:${escapeHtml(s.color)}"></span></td>
            <td><strong>${escapeHtml(s.code)}</strong></td>
            <td>${escapeHtml(s.name)}</td>
            <td>${escapeHtml(s.department)}</td>
            <td>${s.weeklyHours} hrs</td>
            <td><span class="badge ${s.requiresLab ? 'badge-purple' : 'badge-info'}">${s.requiresLab ? 'Lab Required' : 'Theory'}</span></td>
            <td>
                <button class="btn btn-secondary btn-sm" onclick="openResourceModal('subject', ${s.id})">Edit</button>
                <button class="btn btn-danger btn-sm" onclick="deleteResource('subjects', ${s.id})">Delete</button>
            </td>
        </tr>
    `).join('');

    document.querySelector('#roomsTable tbody').innerHTML = state.rooms.map(r => `
        <tr>
            <td><strong>${escapeHtml(r.name)}</strong></td>
            <td>${escapeHtml(r.building || '-')}</td>
            <td>${r.capacity} seats</td>
            <td><span class="badge badge-info">${escapeHtml(r.roomType)}</span></td>
            <td>
                <button class="btn btn-secondary btn-sm" onclick="openResourceModal('room', ${r.id})">Edit</button>
                <button class="btn btn-danger btn-sm" onclick="deleteResource('rooms', ${r.id})">Delete</button>
            </td>
        </tr>
    `).join('');

    document.querySelector('#timeslotsTable tbody').innerHTML = state.timeslots.map(ts => `
        <tr>
            <td>${ts.slotOrder}</td>
            <td><strong>${escapeHtml(ts.label)}</strong></td>
            <td>${escapeHtml(ts.startTime)}</td>
            <td>${escapeHtml(ts.endTime)}</td>
            <td><span class="badge ${ts.break ? 'badge-warning' : 'badge-success'}">${ts.break ? 'Break' : 'Teaching'}</span></td>
            <td>
                <button class="btn btn-secondary btn-sm" onclick="openResourceModal('timeslot', ${ts.id})">Edit</button>
                <button class="btn btn-danger btn-sm" onclick="deleteResource('timeslots', ${ts.id})">Delete</button>
            </td>
        </tr>
    `).join('');

    document.querySelector('#allocationsTable tbody').innerHTML = state.allocations.map(a => `
        <tr>
            <td><strong>${escapeHtml(a.batch.name)}</strong></td>
            <td>${escapeHtml(a.subject.code)} — ${escapeHtml(a.subject.name)}</td>
            <td>${escapeHtml(a.teacher.name)}</td>
            <td>${a.hoursPerWeek} hrs/wk</td>
            <td>
                <button class="btn btn-danger btn-sm" onclick="deleteResource('allocations', ${a.id})">Remove</button>
            </td>
        </tr>
    `).join('');
}

function openResourceModal(type, id = null) {
    state.activeResourceType = type;
    state.editingResourceId = id;
    const fields = document.getElementById('resourceFormFields');
    const title = document.getElementById('resourceModalTitle');

    if (type === 'batch') {
        const item = id ? state.batches.find(x => x.id === id) : {};
        title.textContent = id ? 'Edit Batch' : 'Add Batch';
        fields.innerHTML = `
            <div class="form-field"><label>Batch Name</label><input id="f_name" class="form-input" required value="${escapeHtml(item.name || '')}" placeholder="e.g. CS-Sem4-B"></div>
            <div class="form-field"><label>Department / Program</label><input id="f_department" class="form-input" required value="${escapeHtml(item.department || '')}" placeholder="e.g. Computer Science"></div>
            <div class="form-field"><label>Semester / Cohort</label><input id="f_semester" class="form-input" value="${escapeHtml(item.semester || '')}" placeholder="e.g. Semester 4"></div>
            <div class="form-field"><label>Student Count</label><input id="f_studentCount" type="number" min="1" class="form-input" required value="${item.studentCount || 35}"></div>
        `;
    } else if (type === 'teacher') {
        const item = id ? state.teachers.find(x => x.id === id) : {};
        title.textContent = id ? 'Edit Teacher' : 'Add Teacher';
        fields.innerHTML = `
            <div class="form-field"><label>Full Name</label><input id="f_name" class="form-input" required value="${escapeHtml(item.name || '')}"></div>
            <div class="form-field"><label>Email</label><input id="f_email" type="email" class="form-input" required value="${escapeHtml(item.email || '')}"></div>
            <div class="form-field"><label>Department</label><input id="f_department" class="form-input" required value="${escapeHtml(item.department || '')}"></div>
            <div class="form-field"><label>Specialization</label><input id="f_specialization" class="form-input" value="${escapeHtml(item.specialization || '')}"></div>
            <div class="form-field"><label>Max Weekly Hours</label><input id="f_maxWeeklyHours" type="number" min="1" class="form-input" required value="${item.maxWeeklyHours || 18}"></div>
        `;
    } else if (type === 'subject') {
        const item = id ? state.subjects.find(x => x.id === id) : {};
        title.textContent = id ? 'Edit Subject' : 'Add Subject';
        fields.innerHTML = `
            <div class="form-field"><label>Subject Code</label><input id="f_code" class="form-input" required value="${escapeHtml(item.code || '')}" placeholder="e.g. CS401"></div>
            <div class="form-field"><label>Subject Name</label><input id="f_name" class="form-input" required value="${escapeHtml(item.name || '')}"></div>
            <div class="form-field"><label>Department</label><input id="f_department" class="form-input" required value="${escapeHtml(item.department || '')}"></div>
            <div class="form-grid-2">
                <div class="form-field"><label>Weekly Hours</label><input id="f_weeklyHours" type="number" min="1" class="form-input" required value="${item.weeklyHours || 3}"></div>
                <div class="form-field"><label>Card Color</label><input id="f_color" type="color" class="form-input" style="height:40px;padding:3px;" value="${escapeHtml(item.color || '#4f46e5')}"></div>
            </div>
            <label class="checkbox-row"><input id="f_requiresLab" type="checkbox" ${item.requiresLab ? 'checked' : ''}><span>Requires Computer / Science Lab</span></label>
        `;
    } else if (type === 'room') {
        const item = id ? state.rooms.find(x => x.id === id) : {};
        title.textContent = id ? 'Edit Room' : 'Add Room';
        fields.innerHTML = `
            <div class="form-field"><label>Room Name</label><input id="f_name" class="form-input" required value="${escapeHtml(item.name || '')}"></div>
            <div class="form-field"><label>Building</label><input id="f_building" class="form-input" value="${escapeHtml(item.building || '')}"></div>
            <div class="form-grid-2">
                <div class="form-field"><label>Capacity</label><input id="f_capacity" type="number" min="1" class="form-input" required value="${item.capacity || 40}"></div>
                <div class="form-field"><label>Type</label>
                    <select id="f_roomType" class="form-select">
                        <option value="LECTURE" ${item.roomType === 'LECTURE' ? 'selected' : ''}>LECTURE</option>
                        <option value="LAB" ${item.roomType === 'LAB' ? 'selected' : ''}>LAB</option>
                        <option value="SEMINAR" ${item.roomType === 'SEMINAR' ? 'selected' : ''}>SEMINAR</option>
                    </select>
                </div>
            </div>
        `;
    } else if (type === 'timeslot') {
        const item = id ? state.timeslots.find(x => x.id === id) : {};
        title.textContent = id ? 'Edit Time Slot' : 'Add Time Slot';
        fields.innerHTML = `
            <div class="form-grid-2">
                <div class="form-field"><label>Order</label><input id="f_slotOrder" type="number" min="1" class="form-input" required value="${item.slotOrder || (state.timeslots.length + 1)}"></div>
                <div class="form-field"><label>Label</label><input id="f_label" class="form-input" required value="${escapeHtml(item.label || '')}" placeholder="16:00 - 17:00"></div>
            </div>
            <div class="form-grid-2">
                <div class="form-field"><label>Start Time</label><input id="f_startTime" type="time" class="form-input" required value="${(item.startTime || '16:00').slice(0,5)}"></div>
                <div class="form-field"><label>End Time</label><input id="f_endTime" type="time" class="form-input" required value="${(item.endTime || '17:00').slice(0,5)}"></div>
            </div>
            <label class="checkbox-row"><input id="f_isBreak" type="checkbox" ${item.break ? 'checked' : ''}><span>Mark as Break / Recess</span></label>
        `;
    } else if (type === 'allocation') {
        title.textContent = 'Add Course Allocation';
        fields.innerHTML = `
            <div class="form-field"><label>Batch</label><select id="f_batchId" class="form-select">${state.batches.map(b => `<option value="${b.id}">${escapeHtml(b.name)}</option>`).join('')}</select></div>
            <div class="form-field"><label>Subject</label><select id="f_subjectId" class="form-select">${state.subjects.map(s => `<option value="${s.id}">${escapeHtml(s.code)} — ${escapeHtml(s.name)}</option>`).join('')}</select></div>
            <div class="form-field"><label>Teacher</label><select id="f_teacherId" class="form-select">${state.teachers.map(t => `<option value="${t.id}">${escapeHtml(t.name)}</option>`).join('')}</select></div>
            <div class="form-field"><label>Hours Per Week</label><input id="f_hoursPerWeek" type="number" min="1" class="form-input" required value="3"></div>
        `;
    }
    openModal('resourceModal');
}

async function saveResourceForm(e) {
    e.preventDefault();
    const t = state.activeResourceType;
    const id = state.editingResourceId;
    let endpoint = '';
    let body = {};

    if (t === 'batch') {
        endpoint = '/api/batches';
        body = {
            name: val('f_name'),
            department: val('f_department'),
            semester: val('f_semester'),
            studentCount: Number(val('f_studentCount'))
        };
    } else if (t === 'teacher') {
        endpoint = '/api/teachers';
        body = {
            name: val('f_name'),
            email: val('f_email'),
            department: val('f_department'),
            specialization: val('f_specialization'),
            maxWeeklyHours: Number(val('f_maxWeeklyHours'))
        };
    } else if (t === 'subject') {
        endpoint = '/api/subjects';
        body = {
            code: val('f_code'),
            name: val('f_name'),
            department: val('f_department'),
            weeklyHours: Number(val('f_weeklyHours')),
            color: val('f_color'),
            requiresLab: document.getElementById('f_requiresLab').checked
        };
    } else if (t === 'room') {
        endpoint = '/api/rooms';
        body = {
            name: val('f_name'),
            building: val('f_building'),
            capacity: Number(val('f_capacity')),
            roomType: val('f_roomType')
        };
    } else if (t === 'timeslot') {
        endpoint = '/api/timeslots';
        body = {
            slotOrder: Number(val('f_slotOrder')),
            label: val('f_label'),
            startTime: val('f_startTime') + ':00',
            endTime: val('f_endTime') + ':00',
            break: document.getElementById('f_isBreak').checked
        };
    } else if (t === 'allocation') {
        endpoint = '/api/allocations';
        body = {
            batchId: Number(val('f_batchId')),
            subjectId: Number(val('f_subjectId')),
            teacherId: Number(val('f_teacherId')),
            hoursPerWeek: Number(val('f_hoursPerWeek'))
        };
    }

    try {
        const url = id ? `${endpoint}/${id}` : endpoint;
        const method = id ? 'PUT' : 'POST';
        await api(url, { method, body: JSON.stringify(body) });
        closeModal('resourceModal');
        await loadAllData();
        toast('Saved successfully', 'success');
    } catch (err) {
        toast(err.message, 'error');
    }
}

async function deleteResource(endpoint, id) {
    if (!confirm('Delete this item? Related scheduled sessions may also be removed.')) return;
    try {
        await api(`/api/${endpoint}/${id}`, { method: 'DELETE' });
        await loadAllData();
        toast('Deleted successfully', 'info');
    } catch (err) {
        toast(err.message, 'error');
    }
}

// --- Utilities ---
function val(id) { return document.getElementById(id).value.trim(); }
function openModal(id) { document.getElementById(id).classList.add('open'); }
function closeModal(id) { document.getElementById(id).classList.remove('open'); }
function escapeHtml(str) {
    return String(str ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}
