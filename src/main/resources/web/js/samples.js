import { api } from './api.js';
import {
    HAZARD_CLASSES,
    SAMPLE_STATUSES,
    SAMPLE_UNITS,
    badge,
    buildFacilityMap,
    closeModal,
    confirmAction,
    escapeHtml,
    facilityLabel,
    formatDateTime,
    integrityBadge,
    openModal,
    renderEmpty,
    renderLoading,
    sampleStatusBadge,
    severityBadge,
    showToast
} from './utils.js';

export async function renderSamples(container, _params = {}, navigate = () => {}) {
    renderLoading(container, 'Loading chemical samples...');
    let facilities = [];
    let facilityMap = new Map();
    const filters = { q: '', status: '', hazardClass: '', facilityId: '' };

    async function load() {
        try {
            const [facList, sampleList] = await Promise.all([
                api.listFacilities(),
                api.listSamples(filters)
            ]);
            facilities = facList;
            facilityMap = buildFacilityMap(facilities);
            draw(sampleList);
        } catch (err) {
            showToast(err.message, 'error');
            container.innerHTML = renderEmpty(err.message);
        }
    }

    function draw(samples) {
        container.innerHTML = `
            <div class="card">
                <div class="toolbar">
                    <div class="filter-group">
                        <input id="smp-search" type="text" placeholder="Search code, chemical, CAS..." value="${escapeHtml(filters.q)}" style="min-width: 210px;">
                        <select id="smp-status">
                            <option value="">All Statuses</option>
                            ${SAMPLE_STATUSES.map((s) => `<option value="${s}" ${filters.status === s ? 'selected' : ''}>${s}</option>`).join('')}
                        </select>
                        <select id="smp-hazard">
                            <option value="">All Hazards</option>
                            ${HAZARD_CLASSES.map((h) => `<option value="${h}" ${filters.hazardClass === h ? 'selected' : ''}>${h}</option>`).join('')}
                        </select>
                        <select id="smp-facility">
                            <option value="">All Facilities</option>
                            ${facilities.map((f) => `<option value="${f.id}" ${String(filters.facilityId) === String(f.id) ? 'selected' : ''}>${escapeHtml(f.code)}</option>`).join('')}
                        </select>
                        <button id="smp-apply-btn" class="btn" type="button">Filter</button>
                    </div>
                    <button id="smp-add-btn" class="btn btn-primary" type="button">+ Register Sample</button>
                </div>
            </div>

            <div class="card">
                <div class="card-header">
                    <h2 class="card-title">Chemical Samples (${samples.length})</h2>
                </div>
                ${samples.length ? `
                    <div class="table-wrap">
                        <table>
                            <thead>
                                <tr>
                                    <th>Sample Code</th><th>Chemical</th><th>CAS</th><th>Hazard</th>
                                    <th>Qty</th><th>Limits (C / %RH)</th><th>Facility</th><th>Status</th><th>Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${samples.map((s) => `
                                    <tr>
                                        <td><strong>${escapeHtml(s.sampleCode)}</strong></td>
                                        <td>${escapeHtml(s.chemicalName)}</td>
                                        <td>${escapeHtml(s.casNumber)}</td>
                                        <td>${badge(s.hazardClass, 'neutral')}</td>
                                        <td>${escapeHtml(s.quantity)} ${escapeHtml(s.unit)}</td>
                                        <td>${escapeHtml(s.minTempC)}..${escapeHtml(s.maxTempC)} / &le;${escapeHtml(s.maxHumidityPct)}%</td>
                                        <td>${escapeHtml(facilityLabel(facilityMap, s.currentFacilityId))}</td>
                                        <td>${sampleStatusBadge(s.status)}</td>
                                        <td class="actions-cell">
                                            <button class="btn btn-sm" type="button" data-view-smp="${s.id}">Details</button>
                                            <button class="btn btn-sm" type="button" data-edit-smp="${s.id}">Edit</button>
                                            <button class="btn btn-sm btn-danger" type="button" data-del-smp="${s.id}">Delete</button>
                                        </td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                    </div>
                ` : renderEmpty('No chemical samples match your filters.')}
            </div>
        `;

        const applyFilters = () => {
            filters.q = document.getElementById('smp-search').value.trim();
            filters.status = document.getElementById('smp-status').value;
            filters.hazardClass = document.getElementById('smp-hazard').value;
            filters.facilityId = document.getElementById('smp-facility').value;
            load();
        };

        document.getElementById('smp-apply-btn').addEventListener('click', applyFilters);
        document.getElementById('smp-search').addEventListener('keydown', (e) => {
            if (e.key === 'Enter') applyFilters();
        });
        document.getElementById('smp-add-btn').addEventListener('click', () => openSampleForm(null));

        container.querySelectorAll('[data-view-smp]').forEach((btn) => {
            btn.addEventListener('click', () => openSampleDetail(Number(btn.dataset.viewSmp)));
        });
        container.querySelectorAll('[data-edit-smp]').forEach((btn) => {
            btn.addEventListener('click', () => {
                const sample = samples.find((s) => s.id === Number(btn.dataset.editSmp));
                if (sample) openSampleForm(sample);
            });
        });
        container.querySelectorAll('[data-del-smp]').forEach((btn) => {
            btn.addEventListener('click', async () => {
                const sample = samples.find((s) => s.id === Number(btn.dataset.delSmp));
                if (!sample) return;
                const ok = await confirmAction({
                    title: 'Delete Chemical Sample',
                    message: `Delete sample ${sample.sampleCode}? Samples with custody, reading, or alert history cannot be deleted.`,
                    confirmLabel: 'Delete',
                    danger: true
                });
                if (!ok) return;
                try {
                    await api.deleteSample(sample.id);
                    showToast(`Sample ${sample.sampleCode} deleted.`, 'success');
                    await load();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    }

    function openSampleForm(existing) {
        const isEdit = Boolean(existing);
        openModal({
            title: isEdit ? `Edit Sample ${existing.sampleCode}` : 'Register Chemical Sample',
            wide: true,
            bodyHtml: `
                <form id="smp-form">
                    <div class="form-grid">
                        <div class="form-field">
                            <label for="f-code">Sample Code *</label>
                            <input id="f-code" type="text" required maxlength="40" value="${escapeHtml(existing?.sampleCode || '')}" placeholder="CHM-2026-0010">
                        </div>
                        <div class="form-field">
                            <label for="f-name">Chemical Name *</label>
                            <input id="f-name" type="text" required maxlength="150" value="${escapeHtml(existing?.chemicalName || '')}">
                        </div>
                        <div class="form-field">
                            <label for="f-cas">CAS Number *</label>
                            <input id="f-cas" type="text" required pattern="\\d{2,7}-\\d{2}-\\d" value="${escapeHtml(existing?.casNumber || '')}" placeholder="67-64-1">
                        </div>
                        <div class="form-field">
                            <label for="f-batch">Batch Number *</label>
                            <input id="f-batch" type="text" required maxlength="64" value="${escapeHtml(existing?.batchNumber || '')}" placeholder="BATCH-01">
                        </div>
                        <div class="form-field">
                            <label for="f-hazard">Hazard Class *</label>
                            <select id="f-hazard" required>
                                ${HAZARD_CLASSES.map((h) => `<option value="${h}" ${existing?.hazardClass === h ? 'selected' : ''}>${h}</option>`).join('')}
                            </select>
                        </div>
                        <div class="form-field">
                            <label for="f-fac">Current Facility *</label>
                            <select id="f-fac" required>
                                ${facilities.map((f) => `<option value="${f.id}" ${existing?.currentFacilityId === f.id ? 'selected' : ''}>${escapeHtml(f.code)} — ${escapeHtml(f.name)}</option>`).join('')}
                            </select>
                        </div>
                        <div class="form-field">
                            <label for="f-qty">Quantity *</label>
                            <input id="f-qty" type="number" step="0.01" min="0.01" required value="${escapeHtml(existing?.quantity ?? '100.00')}">
                        </div>
                        <div class="form-field">
                            <label for="f-unit">Unit *</label>
                            <select id="f-unit" required>
                                ${SAMPLE_UNITS.map((u) => `<option value="${u}" ${existing?.unit === u ? 'selected' : ''}>${u}</option>`).join('')}
                            </select>
                        </div>
                        <div class="form-field">
                            <label for="f-min-t">Min Temp (C) *</label>
                            <input id="f-min-t" type="number" step="0.01" required value="${escapeHtml(existing?.minTempC ?? '2.00')}">
                        </div>
                        <div class="form-field">
                            <label for="f-max-t">Max Temp (C) *</label>
                            <input id="f-max-t" type="number" step="0.01" required value="${escapeHtml(existing?.maxTempC ?? '25.00')}">
                        </div>
                        <div class="form-field">
                            <label for="f-hum">Max Humidity (%) *</label>
                            <input id="f-hum" type="number" step="0.01" min="0" max="100" required value="${escapeHtml(existing?.maxHumidityPct ?? '50.00')}">
                        </div>
                        ${isEdit ? `
                            <div class="form-field">
                                <label for="f-status">Status *</label>
                                <select id="f-status">
                                    ${SAMPLE_STATUSES.map((st) => `<option value="${st}" ${existing.status === st ? 'selected' : ''}>${st}</option>`).join('')}
                                </select>
                            </div>
                        ` : `
                            <div class="form-field">
                                <label for="f-handler">Initial Handler Name (for custody log)</label>
                                <input id="f-handler" type="text" maxlength="100" placeholder="Dr. Alice Moreau">
                            </div>
                            <div class="form-field">
                                <label for="f-seal">Initial Seal Number (for custody log)</label>
                                <input id="f-seal" type="text" maxlength="64" placeholder="SEAL-1001">
                            </div>
                            <div class="form-field full">
                                <label for="f-notes">Registration Notes</label>
                                <input id="f-notes" type="text" maxlength="500" placeholder="Initial laboratory intake">
                            </div>
                        `}
                    </div>
                    <div class="form-actions">
                        <button type="button" class="btn" id="smp-cancel">Cancel</button>
                        <button type="submit" class="btn btn-primary">${isEdit ? 'Save Sample' : 'Register Sample'}</button>
                    </div>
                </form>
            `,
            onMount: () => {
                document.getElementById('smp-cancel').onclick = closeModal;
                document.getElementById('smp-form').onsubmit = async (e) => {
                    e.preventDefault();
                    const minT = Number(document.getElementById('f-min-t').value);
                    const maxT = Number(document.getElementById('f-max-t').value);
                    if (minT > maxT) {
                        showToast('Minimum temperature cannot exceed maximum temperature.', 'error');
                        return;
                    }
                    const payload = {
                        sampleCode: document.getElementById('f-code').value.trim(),
                        chemicalName: document.getElementById('f-name').value.trim(),
                        casNumber: document.getElementById('f-cas').value.trim(),
                        batchNumber: document.getElementById('f-batch').value.trim(),
                        hazardClass: document.getElementById('f-hazard').value,
                        quantity: Number(document.getElementById('f-qty').value),
                        unit: document.getElementById('f-unit').value,
                        minTempC: minT,
                        maxTempC: maxT,
                        maxHumidityPct: Number(document.getElementById('f-hum').value),
                        currentFacilityId: Number(document.getElementById('f-fac').value)
                    };
                    if (isEdit) {
                        payload.status = document.getElementById('f-status').value;
                    } else {
                        const handler = document.getElementById('f-handler').value.trim();
                        const seal = document.getElementById('f-seal').value.trim();
                        const notes = document.getElementById('f-notes').value.trim();
                        if (handler) payload.handlerName = handler;
                        if (seal) payload.sealNumber = seal;
                        if (notes) payload.notes = notes;
                    }

                    try {
                        if (isEdit) {
                            await api.updateSample(existing.id, payload);
                            showToast(`Sample ${payload.sampleCode} updated.`, 'success');
                        } else {
                            await api.createSample(payload);
                            showToast(`Sample ${payload.sampleCode} created.`, 'success');
                        }
                        closeModal();
                        await load();
                    } catch (err) {
                        showToast(err.message, 'error');
                    }
                };
            }
        });
    }

    async function openSampleDetail(sampleId) {
        openModal({
            title: 'Loading Sample Details...',
            wide: true,
            bodyHtml: `<div class="loading-state">Loading traceability dossier...</div>`
        });
        try {
            const [sample, custody, readings, alerts] = await Promise.all([
                api.getSample(sampleId),
                api.getCustodyHistory(sampleId),
                api.getSampleReadings(sampleId),
                api.getSampleAlerts(sampleId)
            ]);

            const body = document.getElementById('modal-body');
            if (!body) return;
            document.querySelector('.modal-header h3').textContent = `${sample.sampleCode} — ${sample.chemicalName}`;
            body.innerHTML = `
                <div class="detail-grid">
                    <div class="detail-item"><div class="detail-label">Status</div><div class="detail-val">${sampleStatusBadge(sample.status)}</div></div>
                    <div class="detail-item"><div class="detail-label">CAS / Batch</div><div class="detail-val">${escapeHtml(sample.casNumber)} / ${escapeHtml(sample.batchNumber)}</div></div>
                    <div class="detail-item"><div class="detail-label">Hazard</div><div class="detail-val">${badge(sample.hazardClass, 'neutral')}</div></div>
                    <div class="detail-item"><div class="detail-label">Quantity</div><div class="detail-val">${escapeHtml(sample.quantity)} ${escapeHtml(sample.unit)}</div></div>
                    <div class="detail-item"><div class="detail-label">Limits</div><div class="detail-val">${escapeHtml(sample.minTempC)}..${escapeHtml(sample.maxTempC)} C | &le;${escapeHtml(sample.maxHumidityPct)}%</div></div>
                    <div class="detail-item"><div class="detail-label">Current Facility</div><div class="detail-val">${escapeHtml(facilityLabel(facilityMap, sample.currentFacilityId))}</div></div>
                </div>

                <div style="display:flex; gap:8px; flex-wrap:wrap; margin-bottom:14px;">
                    <button type="button" class="btn btn-primary btn-sm" id="det-xml-btn">View XML Manifest</button>
                    <button type="button" class="btn btn-sm" id="det-custody-btn">Transfer Sample</button>
                    <button type="button" class="btn btn-sm" id="det-reading-btn">Log Reading</button>
                </div>

                <h4 style="margin-bottom:8px;">Custody History (${custody.length})</h4>
                ${custody.length ? `
                    <div class="timeline" style="margin-bottom:16px;">
                        ${custody.map((c) => `
                            <div class="timeline-item">
                                <div class="timeline-head">
                                    <strong>${escapeHtml(c.actionType)}</strong>
                                    <span>${formatDateTime(c.eventTimestamp)}</span>
                                </div>
                                <div>${c.fromFacilityId ? escapeHtml(facilityLabel(facilityMap, c.fromFacilityId)) + ' → ' : ''}${escapeHtml(facilityLabel(facilityMap, c.toFacilityId))}</div>
                                <div style="font-size:12px; color:var(--text-secondary);">
                                    Handler: ${escapeHtml(c.handlerName)} | Seal: ${escapeHtml(c.sealNumber)} (${c.sealIntact ? 'Intact' : 'Broken'})
                                    ${c.notes ? ` | ${escapeHtml(c.notes)}` : ''}
                                </div>
                            </div>
                        `).join('')}
                    </div>
                ` : '<p style="color:var(--text-secondary); margin-bottom:14px;">No custody events recorded.</p>'}

                <h4 style="margin-bottom:8px;">Integrity Readings (${readings.length})</h4>
                ${readings.length ? `
                    <div class="table-wrap" style="margin-bottom:16px;">
                        <table>
                            <thead><tr><th>Time</th><th>Sensor</th><th>Temp</th><th>Humidity</th><th>Seal</th><th>Status</th></tr></thead>
                            <tbody>
                                ${readings.map((r) => `
                                    <tr>
                                        <td>${formatDateTime(r.recordedAt)}</td>
                                        <td>${escapeHtml(r.sensorId)}</td>
                                        <td>${escapeHtml(r.temperatureC)} C</td>
                                        <td>${escapeHtml(r.humidityPct)}%</td>
                                        <td>${r.sealIntact ? 'Intact' : 'Broken'}</td>
                                        <td>${integrityBadge(r.integrityStatus)}</td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                    </div>
                ` : '<p style="color:var(--text-secondary); margin-bottom:14px;">No readings recorded.</p>'}

                <h4 style="margin-bottom:8px;">Integrity Alerts (${alerts.length})</h4>
                ${alerts.length ? `
                    <div class="table-wrap">
                        <table>
                            <thead><tr><th>Type</th><th>Severity</th><th>Message</th><th>State</th></tr></thead>
                            <tbody>
                                ${alerts.map((a) => `
                                    <tr>
                                        <td>${escapeHtml(a.alertType)}</td>
                                        <td>${severityBadge(a.severity)}</td>
                                        <td>${escapeHtml(a.message)}</td>
                                        <td>${a.resolved ? badge('RESOLVED', 'ok') : badge('OPEN', 'breach')}</td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                    </div>
                ` : '<p style="color:var(--text-secondary);">No alerts for this sample.</p>'}
            `;

            document.getElementById('det-xml-btn').onclick = () => {
                closeModal();
                navigate('xml', { sampleId: sample.id });
            };
            document.getElementById('det-custody-btn').onclick = () => {
                closeModal();
                navigate('custody', { sampleId: sample.id });
            };
            document.getElementById('det-reading-btn').onclick = () => {
                closeModal();
                navigate('monitoring', { sampleId: sample.id });
            };
        } catch (err) {
            closeModal();
            showToast(err.message, 'error');
        }
    }

    await load();
}
