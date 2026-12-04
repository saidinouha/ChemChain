import { api } from './api.js';
import {
    buildFacilityMap,
    buildSampleMap,
    escapeHtml,
    facilityLabel,
    formatDateTime,
    integrityBadge,
    renderEmpty,
    renderLoading,
    showToast
} from './utils.js';

export async function renderMonitoring(container, params = {}) {
    renderLoading(container, 'Loading integrity monitoring...');

    try {
        const [samples, facilities, readings] = await Promise.all([
            api.listSamples(),
            api.listFacilities(),
            api.listReadings()
        ]);
        const sampleMap = buildSampleMap(samples);
        const facilityMap = buildFacilityMap(facilities);

        if (!samples.length) {
            container.innerHTML = renderEmpty('Register a chemical sample before logging integrity readings.');
            return;
        }

        const initialSampleId = params.sampleId ? Number(params.sampleId) : samples[0].id;

        container.innerHTML = `
            <div class="split-layout">
                <section class="card">
                    <div class="card-header">
                        <h2 class="card-title">Submit Integrity Reading</h2>
                    </div>
                    <div id="reading-result-banner"></div>
                    <form id="reading-form">
                        <div class="form-grid">
                            <div class="form-field full">
                                <label for="rd-sample">Sample *</label>
                                <select id="rd-sample" required>
                                    ${samples.map((s) => `
                                        <option value="${s.id}" ${s.id === initialSampleId ? 'selected' : ''}>
                                            ${escapeHtml(s.sampleCode)} — ${escapeHtml(s.chemicalName)}
                                        </option>
                                    `).join('')}
                                </select>
                            </div>
                            <div class="form-field full">
                                <label for="rd-facility">Facility (optional — defaults to sample location)</label>
                                <select id="rd-facility">
                                    <option value="">Use sample's current facility</option>
                                    ${facilities.map((f) => `<option value="${f.id}">${escapeHtml(f.code)} — ${escapeHtml(f.name)}</option>`).join('')}
                                </select>
                            </div>
                            <div class="form-field full">
                                <label for="rd-sensor">Sensor / Inspector ID *</label>
                                <input id="rd-sensor" type="text" required maxlength="64" placeholder="SIM-TEMP-01">
                            </div>
                            <div class="form-field">
                                <label for="rd-temp">Temperature (C) *</label>
                                <input id="rd-temp" type="number" step="0.01" required value="20.00">
                            </div>
                            <div class="form-field">
                                <label for="rd-hum">Humidity (%) *</label>
                                <input id="rd-hum" type="number" step="0.01" min="0" max="100" required value="42.00">
                            </div>
                            <div class="form-field full">
                                <div class="checkbox-row">
                                    <input id="rd-seal" type="checkbox" checked>
                                    <label for="rd-seal" style="margin:0; font-weight:600;">Tamper-evident seal intact</label>
                                </div>
                            </div>
                        </div>
                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">Submit Reading</button>
                        </div>
                    </form>
                </section>

                <section class="card">
                    <div class="card-header">
                        <h2 class="card-title">Readings History</h2>
                        <select id="rd-filter-sample" style="width:auto; min-width: 200px;">
                            <option value="">All Samples</option>
                            ${samples.map((s) => `<option value="${s.id}">${escapeHtml(s.sampleCode)}</option>`).join('')}
                        </select>
                    </div>
                    <div id="readings-table-host"></div>
                </section>
            </div>
        `;

        let currentReadings = readings;
        const tableHost = document.getElementById('readings-table-host');
        const filterSelect = document.getElementById('rd-filter-sample');
        const resultBanner = document.getElementById('reading-result-banner');

        function drawTable() {
            const filterId = filterSelect.value ? Number(filterSelect.value) : null;
            const list = filterId
                ? currentReadings.filter((r) => r.sampleId === filterId)
                : currentReadings;

            if (!list.length) {
                tableHost.innerHTML = renderEmpty('No integrity readings found.');
                return;
            }
            tableHost.innerHTML = `
                <div class="table-wrap">
                    <table>
                        <thead>
                            <tr>
                                <th>Recorded</th><th>Sample</th><th>Facility</th><th>Sensor</th>
                                <th>Temp</th><th>Humidity</th><th>Seal</th><th>Status</th>
                            </tr>
                        </thead>
                        <tbody>
                            ${list.map((r) => {
                                const smp = sampleMap.get(r.sampleId);
                                return `
                                    <tr>
                                        <td>${formatDateTime(r.recordedAt)}</td>
                                        <td><strong>${escapeHtml(smp ? smp.sampleCode : `#${r.sampleId}`)}</strong></td>
                                        <td>${escapeHtml(facilityLabel(facilityMap, r.facilityId))}</td>
                                        <td>${escapeHtml(r.sensorId)}</td>
                                        <td>${escapeHtml(r.temperatureC)} C</td>
                                        <td>${escapeHtml(r.humidityPct)}%</td>
                                        <td>${r.sealIntact ? 'Intact' : 'Broken'}</td>
                                        <td>${integrityBadge(r.integrityStatus)}</td>
                                    </tr>
                                `;
                            }).join('')}
                        </tbody>
                    </table>
                </div>
            `;
        }

        filterSelect.addEventListener('change', drawTable);

        document.getElementById('reading-form').addEventListener('submit', async (e) => {
            e.preventDefault();
            const facVal = document.getElementById('rd-facility').value;
            const payload = {
                sampleId: Number(document.getElementById('rd-sample').value),
                facilityId: facVal ? Number(facVal) : null,
                sensorId: document.getElementById('rd-sensor').value.trim(),
                temperatureC: Number(document.getElementById('rd-temp').value),
                humidityPct: Number(document.getElementById('rd-hum').value),
                sealIntact: document.getElementById('rd-seal').checked
            };

            try {
                const created = await api.submitReading(payload);
                const sampleAlerts = await api.getSampleAlerts(created.sampleId);
                const openCount = sampleAlerts.filter((a) => !a.resolved).length;

                if (created.integrityStatus === 'BREACH') {
                    resultBanner.innerHTML = `
                        <div class="banner breach">
                            <strong>BREACH DETECTED</strong> — Reading #${created.id} violated sample limits.
                            Open alerts for this sample: <strong>${openCount}</strong>.
                        </div>
                    `;
                    showToast('Integrity breach detected! Alert generated.', 'error');
                } else {
                    resultBanner.innerHTML = `
                        <div class="banner ok">
                            <strong>OK</strong> — Reading #${created.id} is within acceptable limits.
                        </div>
                    `;
                    showToast('Integrity reading recorded (OK).', 'success');
                }

                currentReadings = await api.listReadings();
                drawTable();
            } catch (err) {
                showToast(err.message, 'error');
            }
        });

        drawTable();
    } catch (err) {
        showToast(err.message, 'error');
        container.innerHTML = renderEmpty(err.message);
    }
}
