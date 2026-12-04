import { api } from './api.js';
import {
    TRANSFER_ACTIONS,
    buildFacilityMap,
    escapeHtml,
    facilityLabel,
    formatDateTime,
    renderEmpty,
    renderLoading,
    sampleStatusBadge,
    showToast
} from './utils.js';

export async function renderCustody(container, params = {}) {
    renderLoading(container, 'Loading custody tracking...');

    try {
        const [samples, facilities] = await Promise.all([
            api.listSamples(),
            api.listFacilities()
        ]);
        const facilityMap = buildFacilityMap(facilities);

        if (!samples.length) {
            container.innerHTML = renderEmpty('Register a chemical sample before recording custody transfers.');
            return;
        }

        let selectedSampleId = params.sampleId ? Number(params.sampleId) : samples[0].id;
        if (!samples.some((s) => s.id === selectedSampleId)) {
            selectedSampleId = samples[0].id;
        }

        container.innerHTML = `
            <div class="split-layout">
                <section class="card">
                    <div class="card-header">
                        <h2 class="card-title">Transfer Sample</h2>
                    </div>
                    <form id="transfer-form">
                        <div class="form-grid">
                            <div class="form-field full">
                                <label for="tr-sample">Sample *</label>
                                <select id="tr-sample" required>
                                    ${samples.map((s) => `
                                        <option value="${s.id}" ${s.id === selectedSampleId ? 'selected' : ''}>
                                            ${escapeHtml(s.sampleCode)} — ${escapeHtml(s.chemicalName)} (${escapeHtml(s.status)})
                                        </option>
                                    `).join('')}
                                </select>
                            </div>
                            <div class="form-field full">
                                <label>Current Location</label>
                                <div id="tr-current-loc" class="detail-item" style="font-weight:600;"></div>
                            </div>
                            <div class="form-field full">
                                <label for="tr-dest">Destination Facility *</label>
                                <select id="tr-dest" required></select>
                            </div>
                            <div class="form-field">
                                <label for="tr-action">Action Type *</label>
                                <select id="tr-action" required>
                                    ${TRANSFER_ACTIONS.map((a) => `<option value="${a}">${a}</option>`).join('')}
                                </select>
                            </div>
                            <div class="form-field">
                                <label for="tr-seal">Seal Number *</label>
                                <input id="tr-seal" type="text" required maxlength="64" placeholder="SEAL-2001">
                            </div>
                            <div class="form-field full">
                                <label for="tr-handler">Handler Name *</label>
                                <input id="tr-handler" type="text" required maxlength="100" placeholder="Courier or Lab Technician">
                            </div>
                            <div class="form-field full">
                                <div class="checkbox-row">
                                    <input id="tr-seal-intact" type="checkbox" checked>
                                    <label for="tr-seal-intact" style="margin:0; font-weight:600;">Tamper-evident seal is intact</label>
                                </div>
                            </div>
                            <div class="form-field full">
                                <label for="tr-notes">Transfer Notes</label>
                                <textarea id="tr-notes" rows="2" maxlength="500" placeholder="Optional handover observations"></textarea>
                            </div>
                        </div>
                        <div class="form-actions">
                            <button id="tr-submit-btn" type="submit" class="btn btn-primary">Confirm Transfer</button>
                        </div>
                    </form>
                </section>

                <section class="card">
                    <div class="card-header">
                        <h2 class="card-title" id="custody-history-title">Custody Timeline</h2>
                        <span id="custody-sample-status"></span>
                    </div>
                    <div id="custody-timeline-host"></div>
                </section>
            </div>
        `;

        const sampleSelect = document.getElementById('tr-sample');
        const destSelect = document.getElementById('tr-dest');
        const currentLocEl = document.getElementById('tr-current-loc');
        const timelineHost = document.getElementById('custody-timeline-host');
        const statusHost = document.getElementById('custody-sample-status');

        async function refreshSelectedSample(id) {
            const [sample, history] = await Promise.all([
                api.getSample(id),
                api.getCustodyHistory(id)
            ]);

            currentLocEl.textContent = facilityLabel(facilityMap, sample.currentFacilityId);
            statusHost.innerHTML = sampleStatusBadge(sample.status);

            const otherFacilities = facilities.filter((f) => f.id !== sample.currentFacilityId);
            destSelect.innerHTML = otherFacilities.length
                ? otherFacilities.map((f) => `<option value="${f.id}">${escapeHtml(f.code)} — ${escapeHtml(f.name)}</option>`).join('')
                : '<option value="">No other facilities available</option>';
            document.getElementById('tr-submit-btn').disabled = !otherFacilities.length || sample.status === 'DISPOSED';

            if (!history.length) {
                timelineHost.innerHTML = renderEmpty('No custody events recorded for this sample.');
                return;
            }
            timelineHost.innerHTML = `
                <div class="timeline">
                    ${history.map((ev) => `
                        <div class="timeline-item">
                            <div class="timeline-head">
                                <strong>${escapeHtml(ev.actionType)}</strong>
                                <span style="font-size:12px; color:var(--text-secondary);">${formatDateTime(ev.eventTimestamp)}</span>
                            </div>
                            <div style="margin-bottom:4px;">
                                ${ev.fromFacilityId
                                    ? `${escapeHtml(facilityLabel(facilityMap, ev.fromFacilityId))} &rarr; `
                                    : 'Initial Intake &rarr; '}
                                <strong>${escapeHtml(facilityLabel(facilityMap, ev.toFacilityId))}</strong>
                            </div>
                            <div style="font-size:12px; color:var(--text-secondary);">
                                Handler: ${escapeHtml(ev.handlerName)} &middot;
                                Seal: <code>${escapeHtml(ev.sealNumber)}</code> (${ev.sealIntact ? 'Intact' : 'Broken'})
                                ${ev.notes ? `<div style="margin-top:4px;">${escapeHtml(ev.notes)}</div>` : ''}
                            </div>
                        </div>
                    `).join('')}
                </div>
            `;
        }

        sampleSelect.addEventListener('change', () => {
            selectedSampleId = Number(sampleSelect.value);
            refreshSelectedSample(selectedSampleId).catch((err) => showToast(err.message, 'error'));
        });

        document.getElementById('transfer-form').addEventListener('submit', async (e) => {
            e.preventDefault();
            const payload = {
                sampleId: Number(sampleSelect.value),
                toFacilityId: Number(destSelect.value),
                actionType: document.getElementById('tr-action').value,
                handlerName: document.getElementById('tr-handler').value.trim(),
                sealNumber: document.getElementById('tr-seal').value.trim(),
                sealIntact: document.getElementById('tr-seal-intact').checked,
                notes: document.getElementById('tr-notes').value.trim() || null
            };
            try {
                await api.transferSample(payload);
                showToast('Sample transfer recorded successfully.', 'success');
                document.getElementById('tr-notes').value = '';
                await refreshSelectedSample(payload.sampleId);
            } catch (err) {
                showToast(err.message, 'error');
            }
        });

        await refreshSelectedSample(selectedSampleId);
    } catch (err) {
        showToast(err.message, 'error');
        container.innerHTML = renderEmpty(err.message);
    }
}
