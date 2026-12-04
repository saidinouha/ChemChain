import { api } from './api.js';
import {
    FACILITY_TYPES,
    badge,
    closeModal,
    confirmAction,
    escapeHtml,
    formatDateTime,
    openModal,
    renderEmpty,
    renderLoading,
    showToast
} from './utils.js';

export async function renderFacilities(container) {
    renderLoading(container, 'Loading facilities...');
    let allFacilities = [];

    async function loadAndRender(search = '') {
        try {
            allFacilities = await api.listFacilities();
            draw(search);
        } catch (err) {
            showToast(err.message, 'error');
            container.innerHTML = renderEmpty(err.message);
        }
    }

    function draw(search = '') {
        const q = search.trim().toLowerCase();
        const filtered = q
            ? allFacilities.filter((f) =>
                f.code.toLowerCase().includes(q)
                || f.name.toLowerCase().includes(q)
                || f.location.toLowerCase().includes(q))
            : allFacilities;

        container.innerHTML = `
            <div class="card">
                <div class="toolbar">
                    <div class="filter-group">
                        <input id="fac-search" type="text" placeholder="Search code, name, or location..." value="${escapeHtml(search)}" style="min-width: 260px;">
                    </div>
                    <button id="fac-add-btn" class="btn btn-primary" type="button">+ New Facility</button>
                </div>
            </div>

            <div class="card">
                <div class="card-header">
                    <h2 class="card-title">Registered Facilities (${filtered.length})</h2>
                </div>
                ${filtered.length ? `
                    <div class="table-wrap">
                        <table>
                            <thead>
                                <tr>
                                    <th>Code</th><th>Name</th><th>Type</th><th>Location</th>
                                    <th>Contact Email</th><th>Created</th><th>Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${filtered.map((f) => `
                                    <tr>
                                        <td><strong>${escapeHtml(f.code)}</strong></td>
                                        <td>${escapeHtml(f.name)}</td>
                                        <td>${badge(f.facilityType, 'info')}</td>
                                        <td>${escapeHtml(f.location)}</td>
                                        <td>${escapeHtml(f.contactEmail)}</td>
                                        <td>${formatDateTime(f.createdAt)}</td>
                                        <td class="actions-cell">
                                            <button class="btn btn-sm" type="button" data-edit-fac="${f.id}">Edit</button>
                                            <button class="btn btn-sm btn-danger" type="button" data-del-fac="${f.id}">Delete</button>
                                        </td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                    </div>
                ` : renderEmpty('No facilities match the current filter.')}
            </div>
        `;

        document.getElementById('fac-search').addEventListener('input', (e) => draw(e.target.value));
        document.getElementById('fac-add-btn').addEventListener('click', () => openFacilityForm(null));

        container.querySelectorAll('[data-edit-fac]').forEach((btn) => {
            btn.addEventListener('click', () => {
                const fac = allFacilities.find((f) => f.id === Number(btn.dataset.editFac));
                if (fac) openFacilityForm(fac);
            });
        });

        container.querySelectorAll('[data-del-fac]').forEach((btn) => {
            btn.addEventListener('click', async () => {
                const fac = allFacilities.find((f) => f.id === Number(btn.dataset.delFac));
                if (!fac) return;
                const ok = await confirmAction({
                    title: 'Delete Facility',
                    message: `Delete facility ${fac.code} (${fac.name})? Deletion is blocked if samples or custody history reference it.`,
                    confirmLabel: 'Delete',
                    danger: true
                });
                if (!ok) return;
                try {
                    await api.deleteFacility(fac.id);
                    showToast(`Facility ${fac.code} deleted.`, 'success');
                    await loadAndRender(document.getElementById('fac-search')?.value || '');
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    }

    function openFacilityForm(existing) {
        const isEdit = Boolean(existing);
        openModal({
            title: isEdit ? `Edit Facility ${existing.code}` : 'Create New Facility',
            bodyHtml: `
                <form id="fac-form">
                    <div class="form-grid">
                        <div class="form-field">
                            <label for="fac-code">Facility Code *</label>
                            <input id="fac-code" type="text" required maxlength="32" value="${escapeHtml(existing?.code || '')}" placeholder="FAC-LAB-01">
                        </div>
                        <div class="form-field">
                            <label for="fac-type">Facility Type *</label>
                            <select id="fac-type" required>
                                ${FACILITY_TYPES.map((t) => `<option value="${t}" ${existing?.facilityType === t ? 'selected' : ''}>${t}</option>`).join('')}
                            </select>
                        </div>
                        <div class="form-field full">
                            <label for="fac-name">Facility Name *</label>
                            <input id="fac-name" type="text" required maxlength="120" value="${escapeHtml(existing?.name || '')}">
                        </div>
                        <div class="form-field">
                            <label for="fac-location">Location *</label>
                            <input id="fac-location" type="text" required maxlength="200" value="${escapeHtml(existing?.location || '')}">
                        </div>
                        <div class="form-field">
                            <label for="fac-email">Contact Email *</label>
                            <input id="fac-email" type="email" required maxlength="120" value="${escapeHtml(existing?.contactEmail || '')}">
                        </div>
                    </div>
                    <div class="form-actions">
                        <button type="button" class="btn" id="fac-cancel">Cancel</button>
                        <button type="submit" class="btn btn-primary">${isEdit ? 'Save Changes' : 'Create Facility'}</button>
                    </div>
                </form>
            `,
            onMount: () => {
                document.getElementById('fac-cancel').onclick = closeModal;
                document.getElementById('fac-form').onsubmit = async (e) => {
                    e.preventDefault();
                    const payload = {
                        code: document.getElementById('fac-code').value.trim(),
                        name: document.getElementById('fac-name').value.trim(),
                        facilityType: document.getElementById('fac-type').value,
                        location: document.getElementById('fac-location').value.trim(),
                        contactEmail: document.getElementById('fac-email').value.trim()
                    };
                    try {
                        if (isEdit) {
                            await api.updateFacility(existing.id, payload);
                            showToast(`Facility ${payload.code} updated.`, 'success');
                        } else {
                            await api.createFacility(payload);
                            showToast(`Facility ${payload.code} created.`, 'success');
                        }
                        closeModal();
                        await loadAndRender();
                    } catch (err) {
                        showToast(err.message, 'error');
                    }
                };
            }
        });
    }

    await loadAndRender();
}
