const API_BASE = window.APP_CONFIG?.apiBase ?? "";

const state = {
    page: 0,
    size: 5,
    totalPages: 1,
    statusFilter: ""
};

async function getJson(path) {
    const response = await fetch(`${API_BASE}${path}`);
    const contentType = response.headers.get("content-type") || "";
    const body = contentType.includes("application/json")
        ? await response.json()
        : await response.text();

    if (!response.ok) {
        const message = typeof body === "object" && body !== null && body.message
            ? body.message
            : `Request failed (${response.status})`;
        const err = new Error(message);
        err.status = response.status;
        throw err;
    }
    return body;
}

function setBanner(el, message, type = "info") {
    el.textContent = message;
    el.className = "status-banner";
    if (message) {
        el.classList.add("visible", type);
    }
}

function createCell(text) {
    const td = document.createElement("td");
    td.textContent = text ?? "";
    return td;
}

async function loadAppointments() {
    const statusEl = document.querySelector("#appointments-status");
    const tbody = document.querySelector("#appointments-body");
    const pageInfo = document.querySelector("#page-info");
    const prevBtn = document.querySelector("#prev-page-btn");
    const nextBtn = document.querySelector("#next-page-btn");

    tbody.replaceChildren();
    setBanner(statusEl, "Loading appointments...", "info");

    try {
        const params = new URLSearchParams({
            page: String(state.page),
            size: String(state.size),
            sort: "id",
            direction: "asc"
        });
        if (state.statusFilter) {
            params.set("status", state.statusFilter);
        }

        const page = await getJson(`/api/appointments?${params.toString()}`);
        const rows = page.content;
        if (!Array.isArray(rows)) {
            throw new Error("Unexpected paginated response: missing content array");
        }

        state.totalPages = Math.max(1, page.totalPages || 1);
        pageInfo.textContent = `Page ${(page.number ?? 0) + 1} of ${state.totalPages} (${page.totalElements ?? rows.length} total)`;
        prevBtn.disabled = state.page <= 0;
        nextBtn.disabled = state.page >= state.totalPages - 1;

        for (const item of rows) {
            const tr = document.createElement("tr");
            tr.append(
                createCell(String(item.id)),
                createCell(item.appointmentDate),
                createCell(item.petName),
                createCell(item.vetName),
                createCell(item.reason),
                createCell(item.status)
            );

            const actionTd = document.createElement("td");
            const btn = document.createElement("button");
            btn.type = "button";
            btn.textContent = "View Details";
            btn.addEventListener("click", () => loadAppointmentDetail(item.id));
            actionTd.append(btn);
            tr.append(actionTd);

            tbody.append(tr);
        }

        setBanner(statusEl, rows.length ? "" : "No appointments match the current filter.", "info");
    } catch (error) {
        setBanner(statusEl, error.message, "error");
    }
}

async function loadAppointmentDetail(id) {
    const statusEl = document.querySelector("#detail-status");
    const panel = document.querySelector("#detail-panel");

    panel.classList.add("hidden");
    setBanner(statusEl, `Loading appointment #${id}...`, "info");

    try {
        const item = await getJson(`/api/appointments/${encodeURIComponent(id)}`);
        document.querySelector("#detail-id").textContent = String(item.id);
        document.querySelector("#detail-date").textContent = item.appointmentDate;
        document.querySelector("#detail-pet").textContent = `${item.petName} (Pet #${item.petId})`;
        document.querySelector("#detail-vet").textContent = `${item.vetName} (Vet #${item.vetId})`;
        document.querySelector("#detail-reason").textContent = item.reason;
        document.querySelector("#detail-state").textContent = item.status;

        panel.classList.remove("hidden");
        setBanner(statusEl, "", "info");
    } catch (error) {
        setBanner(statusEl, error.message, "error");
    }
}

async function loadOwners() {
    const statusEl = document.querySelector("#owners-status");
    const tbody = document.querySelector("#owners-body");
    tbody.replaceChildren();
    setBanner(statusEl, "Loading owners...", "info");

    try {
        const owners = await getJson("/api/owners");
        for (const owner of owners) {
            const tr = document.createElement("tr");
            tr.append(
                createCell(String(owner.id)),
                createCell(owner.fullName),
                createCell(owner.email),
                createCell(owner.phone || "N/A")
            );
            tbody.append(tr);
        }
        setBanner(statusEl, owners.length ? "" : "No owners registered yet.", "info");
    } catch (error) {
        setBanner(statusEl, error.message, "error");
    }
}

async function loadVets() {
    const statusEl = document.querySelector("#vets-status");
    const tbody = document.querySelector("#vets-body");
    tbody.replaceChildren();
    setBanner(statusEl, "Loading veterinarians...", "info");

    try {
        const vets = await getJson("/api/vets");
        for (const vet of vets) {
            const tr = document.createElement("tr");
            tr.append(
                createCell(String(vet.id)),
                createCell(vet.licenseNumber),
                createCell(vet.fullName),
                createCell(vet.specialization)
            );
            tbody.append(tr);
        }
        setBanner(statusEl, vets.length ? "" : "No veterinarians registered yet.", "info");
    } catch (error) {
        setBanner(statusEl, error.message, "error");
    }
}

document.addEventListener("DOMContentLoaded", () => {
    document.querySelector("#status-filter").addEventListener("change", (event) => {
        state.statusFilter = event.target.value;
        state.page = 0;
        loadAppointments();
    });

    document.querySelector("#refresh-btn").addEventListener("click", () => {
        loadAppointments();
        loadOwners();
        loadVets();
    });

    document.querySelector("#prev-page-btn").addEventListener("click", () => {
        if (state.page > 0) {
            state.page -= 1;
            loadAppointments();
        }
    });

    document.querySelector("#next-page-btn").addEventListener("click", () => {
        if (state.page < state.totalPages - 1) {
            state.page += 1;
            loadAppointments();
        }
    });

    document.querySelector("#lookup-form").addEventListener("submit", (event) => {
        event.preventDefault();
        const idValue = document.querySelector("#lookup-id").value.trim();
        if (idValue) {
            loadAppointmentDetail(idValue);
        }
    });

    loadAppointments();
    loadOwners();
    loadVets();
});
