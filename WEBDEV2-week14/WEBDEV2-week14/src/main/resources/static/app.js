const API_BASE = window.APP_CONFIG?.apiBase ?? "";

const state = {
    page: 0,
    size: 5,
    totalPages: 1,
    currentRows: [],
    statusFilter: "",
    editingAppointmentId: null,
    editingOwnerId: null
};

async function request(path, options = {}) {
    const response = await fetch(`${API_BASE}${path}`, options);
    const type = response.headers.get("content-type") || "";
    const body = response.status === 204
        ? null
        : type.includes("application/json")
            ? await response.json()
            : await response.text();

    if (!response.ok) {
        const message = typeof body === "object" && body !== null && body.message
            ? body.message
            : typeof body === "string" && body.trim() && !body.trim().startsWith("<")
                ? body
                : `Request failed (${response.status})`;
        const err = new Error(message);
        err.status = response.status;
        err.details = body;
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

function renderFieldErrors(listEl, err) {
    listEl.replaceChildren();
    const fieldErrors = err?.details?.errors;
    if (Array.isArray(fieldErrors) && fieldErrors.length > 0) {
        for (const fe of fieldErrors) {
            const li = document.createElement("li");
            li.textContent = `${fe.field}: ${fe.message}`;
            listEl.append(li);
        }
        listEl.classList.remove("hidden");
    } else {
        listEl.classList.add("hidden");
    }
}

function createCell(text) {
    const td = document.createElement("td");
    td.textContent = text ?? "";
    return td;
}

async function loadDropdownOptions() {
    const petSelect = document.querySelector("#appt-pet");
    const vetSelect = document.querySelector("#appt-vet");

    const selectedPet = petSelect.value;
    const selectedVet = vetSelect.value;

    const [pets, vets] = await Promise.all([request("/api/pets"), request("/api/vets")]);

    petSelect.replaceChildren();
    for (const pet of pets) {
        const opt = document.createElement("option");
        opt.value = String(pet.id);
        opt.textContent = `${pet.name} (${pet.species} - ${pet.microchipNumber})`;
        petSelect.append(opt);
    }
    if (selectedPet) petSelect.value = selectedPet;

    vetSelect.replaceChildren();
    for (const vet of vets) {
        const opt = document.createElement("option");
        opt.value = String(vet.id);
        opt.textContent = `${vet.fullName} (${vet.availableSlots} slots left)`;
        vetSelect.append(opt);
    }
    if (selectedVet) vetSelect.value = selectedVet;

    renderVetsTable(vets);
}

function renderVetsTable(vets) {
    const tbody = document.querySelector("#vets-body");
    const statusEl = document.querySelector("#vets-status");
    tbody.replaceChildren();
    for (const vet of vets) {
        const tr = document.createElement("tr");
        tr.append(
            createCell(String(vet.id)),
            createCell(vet.licenseNumber),
            createCell(vet.fullName),
            createCell(vet.specialization),
            createCell(String(vet.availableSlots))
        );
        tbody.append(tr);
    }
    setBanner(statusEl, vets.length ? "" : "No veterinarians found.", "info");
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

        const page = await request(`/api/appointments?${params.toString()}`);
        const rows = page.content;
        state.currentRows = rows;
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
            actionTd.className = "controls";

            const detailBtn = document.createElement("button");
            detailBtn.type = "button";
            detailBtn.className = "secondary";
            detailBtn.textContent = "Details";
            detailBtn.addEventListener("click", () => loadAppointmentDetail(item.id));

            const editBtn = document.createElement("button");
            editBtn.type = "button";
            editBtn.textContent = "Edit";
            editBtn.addEventListener("click", () => beginEditAppointment(item));

            const patchBtn = document.createElement("button");
            patchBtn.type = "button";
            patchBtn.className = "secondary";
            patchBtn.textContent = "Complete (PATCH)";
            patchBtn.disabled = item.status === "COMPLETED";
            patchBtn.addEventListener("click", () => quickCompleteAppointment(item.id));

            const delBtn = document.createElement("button");
            delBtn.type = "button";
            delBtn.className = "danger";
            delBtn.textContent = "Delete";
            delBtn.addEventListener("click", () => deleteAppointment(item));

            actionTd.append(detailBtn, editBtn, patchBtn, delBtn);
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
        const item = await request(`/api/appointments/${encodeURIComponent(id)}`);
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

function beginEditAppointment(item) {
    state.editingAppointmentId = item.id;
    document.querySelector("#appt-form-heading").textContent = `Edit Appointment #${item.id}`;
    document.querySelector("#appt-pet").value = String(item.petId);
    document.querySelector("#appt-vet").value = String(item.vetId);
    document.querySelector("#appt-date").value = item.appointmentDate;
    document.querySelector("#appt-reason").value = item.reason;
    document.querySelector("#appt-status").value = item.status;
    document.querySelector("#appt-submit-btn").textContent = "Save Full Update (PUT)";
    document.querySelector("#appt-standard-btn").classList.add("hidden");
    document.querySelector("#appt-cancel-btn").classList.remove("hidden");
}

function resetAppointmentForm() {
    state.editingAppointmentId = null;
    document.querySelector("#appointment-form").reset();
    document.querySelector("#appt-form-heading").textContent = "Schedule or Edit Appointment";
    document.querySelector("#appt-submit-btn").textContent = "Book Atomic Visit (POST /api/appointments/book)";
    document.querySelector("#appt-standard-btn").classList.remove("hidden");
    document.querySelector("#appt-cancel-btn").classList.add("hidden");
    document.querySelector("#appt-field-errors").classList.add("hidden");
}

async function submitAppointment(useAtomicBooking) {
    const statusEl = document.querySelector("#appt-form-status");
    const errList = document.querySelector("#appt-field-errors");
    const submitBtn = document.querySelector("#appt-submit-btn");
    const standardBtn = document.querySelector("#appt-standard-btn");

    const payload = {
        petId: Number(document.querySelector("#appt-pet").value),
        vetId: Number(document.querySelector("#appt-vet").value),
        appointmentDate: document.querySelector("#appt-date").value,
        reason: document.querySelector("#appt-reason").value,
        status: document.querySelector("#appt-status").value
    };

    submitBtn.disabled = true;
    standardBtn.disabled = true;
    errList.classList.add("hidden");
    setBanner(statusEl, "Saving appointment...", "info");

    try {
        if (state.editingAppointmentId) {
            const updated = await request(`/api/appointments/${state.editingAppointmentId}`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });
            setBanner(statusEl, `Updated appointment #${updated.id} via PUT.`, "success");
            resetAppointmentForm();
        } else {
            const path = useAtomicBooking ? "/api/appointments/book" : "/api/appointments";
            const created = await request(path, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });
            setBanner(
                statusEl,
                useAtomicBooking
                    ? `Atomically booked appointment #${created.id}, reserved vet slot, and incremented pet visit count.`
                    : `Created appointment #${created.id}.`,
                "success"
            );
            resetAppointmentForm();
        }
        await Promise.all([loadAppointments(), loadDropdownOptions()]);
    } catch (error) {
        setBanner(statusEl, error.message, "error");
        renderFieldErrors(errList, error);
    } finally {
        submitBtn.disabled = false;
        standardBtn.disabled = false;
    }
}

async function quickCompleteAppointment(id) {
    const statusEl = document.querySelector("#appointments-status");
    setBanner(statusEl, `Marking appointment #${id} COMPLETED...`, "info");
    try {
        await request(`/api/appointments/${id}`, {
            method: "PATCH",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ status: "COMPLETED" })
        });
        await loadAppointments();
        setBanner(statusEl, `Appointment #${id} patched to COMPLETED.`, "success");
    } catch (error) {
        setBanner(statusEl, error.message, "error");
    }
}

async function deleteAppointment(item) {
    if (!window.confirm(`Delete appointment #${item.id} for ${item.petName} on ${item.appointmentDate}?`)) {
        return;
    }
    const statusEl = document.querySelector("#appointments-status");
    try {
        await request(`/api/appointments/${item.id}`, { method: "DELETE" });
        if (state.currentRows.length === 1 && state.page > 0) {
            state.page -= 1;
        }
        if (state.editingAppointmentId === item.id) {
            resetAppointmentForm();
        }
        await loadAppointments();
        setBanner(statusEl, `Deleted appointment #${item.id}.`, "success");
    } catch (error) {
        setBanner(statusEl, error.message, "error");
    }
}

async function loadOwners() {
    const statusEl = document.querySelector("#owners-status");
    const tbody = document.querySelector("#owners-body");
    tbody.replaceChildren();

    try {
        const owners = await request("/api/owners");
        for (const owner of owners) {
            const tr = document.createElement("tr");
            tr.append(
                createCell(String(owner.id)),
                createCell(owner.fullName),
                createCell(owner.email),
                createCell(owner.phone || "N/A")
            );
            const actionTd = document.createElement("td");
            actionTd.className = "controls";

            const editBtn = document.createElement("button");
            editBtn.type = "button";
            editBtn.textContent = "Edit";
            editBtn.addEventListener("click", () => beginEditOwner(owner));

            const delBtn = document.createElement("button");
            delBtn.type = "button";
            delBtn.className = "danger";
            delBtn.textContent = "Delete";
            delBtn.addEventListener("click", () => deleteOwner(owner));

            actionTd.append(editBtn, delBtn);
            tr.append(actionTd);
            tbody.append(tr);
        }
    } catch (error) {
        setBanner(statusEl, error.message, "error");
    }
}

function beginEditOwner(owner) {
    state.editingOwnerId = owner.id;
    document.querySelector("#owner-name").value = owner.fullName;
    document.querySelector("#owner-email").value = owner.email;
    document.querySelector("#owner-phone").value = owner.phone || "";
    document.querySelector("#owner-submit-btn").textContent = `Save Owner #${owner.id} (PUT)`;
    document.querySelector("#owner-cancel-btn").classList.remove("hidden");
}

function resetOwnerForm() {
    state.editingOwnerId = null;
    document.querySelector("#owner-form").reset();
    document.querySelector("#owner-submit-btn").textContent = "Create Owner";
    document.querySelector("#owner-cancel-btn").classList.add("hidden");
    document.querySelector("#owner-field-errors").classList.add("hidden");
}

async function submitOwnerForm(event) {
    event.preventDefault();
    const statusEl = document.querySelector("#owners-status");
    const errList = document.querySelector("#owner-field-errors");
    const submitBtn = document.querySelector("#owner-submit-btn");

    const payload = {
        fullName: document.querySelector("#owner-name").value,
        email: document.querySelector("#owner-email").value,
        phone: document.querySelector("#owner-phone").value
    };

    submitBtn.disabled = true;
    errList.classList.add("hidden");
    setBanner(statusEl, "Saving owner...", "info");

    try {
        if (state.editingOwnerId) {
            const updated = await request(`/api/owners/${state.editingOwnerId}`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });
            setBanner(statusEl, `Updated owner #${updated.id}.`, "success");
        } else {
            const created = await request("/api/owners", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });
            setBanner(statusEl, `Created owner #${created.id}.`, "success");
        }
        resetOwnerForm();
        await loadOwners();
    } catch (error) {
        setBanner(statusEl, error.message, "error");
        renderFieldErrors(errList, error);
    } finally {
        submitBtn.disabled = false;
    }
}

async function deleteOwner(owner) {
    if (!window.confirm(`Delete owner #${owner.id} (${owner.fullName})?`)) {
        return;
    }
    const statusEl = document.querySelector("#owners-status");
    try {
        await request(`/api/owners/${owner.id}`, { method: "DELETE" });
        if (state.editingOwnerId === owner.id) {
            resetOwnerForm();
        }
        await loadOwners();
        setBanner(statusEl, `Deleted owner #${owner.id}.`, "success");
    } catch (error) {
        setBanner(statusEl, error.message, "error");
    }
}

document.addEventListener("DOMContentLoaded", async () => {
    document.querySelector("#appointment-form").addEventListener("submit", (event) => {
        event.preventDefault();
        submitAppointment(true);
    });
    document.querySelector("#appt-standard-btn").addEventListener("click", () => submitAppointment(false));
    document.querySelector("#appt-cancel-btn").addEventListener("click", resetAppointmentForm);

    document.querySelector("#owner-form").addEventListener("submit", submitOwnerForm);
    document.querySelector("#owner-cancel-btn").addEventListener("click", resetOwnerForm);

    document.querySelector("#status-filter").addEventListener("change", (event) => {
        state.statusFilter = event.target.value;
        state.page = 0;
        loadAppointments();
    });

    document.querySelector("#refresh-btn").addEventListener("click", async () => {
        await Promise.all([loadAppointments(), loadOwners(), loadDropdownOptions()]);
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

    try {
        await Promise.all([loadDropdownOptions(), loadAppointments(), loadOwners()]);
    } catch (error) {
        setBanner(document.querySelector("#appointments-status"), error.message, "error");
    }
});
