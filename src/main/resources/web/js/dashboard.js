import { api } from './api.js';
import {
    SAMPLE_STATUSES,
    badge,
    buildFacilityMap,
    buildSampleMap,
    escapeHtml,
    facilityLabel,
    formatDateTime,
    renderEmpty,
    renderLoading,
    sampleStatusBadge,
    severityBadge,
    showToast
} from './utils.js';

export async function renderDashboard(container, _params = {}, navigate = () => {}) {
    renderLoading(container, 'Loading laboratory overview...');
    try {
        const [samples, facilities, alerts] = await Promise.all([
            api.listSamples(),
            api.listFacilities(),
            api.listAlerts()
        ]);

        const facilityMap = buildFacilityMap(facilities);
        const sampleMap = buildSampleMap(samples);

        const inStorage = samples.filter((s) => s.status === 'IN_STORAGE').length;
        const inTransit = samples.filter((s) => s.status === 'IN_TRANSIT').length;
        const flagged = samples.filter((s) => s.status === 'COMPROMISED' || s.status === 'QUARANTINED').length;
        const openAlerts = alerts.filter((a) => !a.resolved);

        const recentSamples = [...samples]
            .sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
            .slice(0, 5);
        const recentAlerts = alerts.slice(0, 5);

        const statusRows = SAMPLE_STATUSES.map((status) => {
            const count = samples.filter((s) => s.status === status).length;
            const pct = samples.length ? Math.round((count / samples.length) * 100) : 0;
            return `
                <div class="breakdown-row">
                    <div class="breakdown-meta">
                        <span>${sampleStatusBadge(status)}</span>
                        <span>${count} (${pct}%)</span>
                    </div>
                    <div class="bar-track"><div class="bar-fill" style="width:${pct}%"></div></div>
                </div>
            `;
        }).join('');

        container.innerHTML = `
            <section class="kpi-grid">
                <div class="kpi-card teal-accent">
                    <span class="kpi-label">Total Samples</span>
                    <span class="kpi-value">${samples.length}</span>
                </div>
                <div class="kpi-card">
                    <span class="kpi-label">In Storage</span>
                    <span class="kpi-value">${inStorage}</span>
                </div>
                <div class="kpi-card">
                    <span class="kpi-label">In Transit</span>
                    <span class="kpi-value">${inTransit}</span>
                </div>
                <div class="kpi-card alert-accent">
                    <span class="kpi-label">Compromised / Quarantined</span>
                    <span class="kpi-value">${flagged}</span>
                </div>
                <div class="kpi-card">
                    <span class="kpi-label">Facilities</span>
                    <span class="kpi-value">${facilities.length}</span>
                </div>
                <div class="kpi-card alert-accent">
                    <span class="kpi-label">Unresolved Alerts</span>
                    <span class="kpi-value">${openAlerts.length}</span>
                </div>
            </section>

            <section class="two-col">
                <div class="card">
                    <div class="card-header">
                        <h2 class="card-title">Sample Status Breakdown</h2>
                        <button class="btn btn-sm" type="button" id="dash-go-samples">Manage Samples</button>
                    </div>
                    <div class="breakdown-list">${statusRows}</div>
                </div>

                <div class="card">
                    <div class="card-header">
                        <h2 class="card-title">Recent Integrity Alerts</h2>
                        <button class="btn btn-sm" type="button" id="dash-go-alerts">View All Alerts</button>
                    </div>
                    ${recentAlerts.length ? `
                        <div class="table-wrap">
                            <table>
                                <thead>
                                    <tr><th>Sample</th><th>Type</th><th>Severity</th><th>State</th></tr>
                                </thead>
                                <tbody>
                                    ${recentAlerts.map((a) => {
                                        const sample = sampleMap.get(a.sampleId);
                                        return `
                                            <tr>
                                                <td>${escapeHtml(sample ? sample.sampleCode : `#${a.sampleId}`)}</td>
                                                <td>${escapeHtml(a.alertType)}</td>
                                                <td>${severityBadge(a.severity)}</td>
                                                <td>${a.resolved ? badge('RESOLVED', 'ok') : badge('OPEN', 'breach')}</td>
                                            </tr>
                                        `;
                                    }).join('')}
                                </tbody>
                            </table>
                        </div>
                    ` : renderEmpty('No integrity alerts recorded.')}
                </div>
            </section>

            <section class="card">
                <div class="card-header">
                    <h2 class="card-title">Recently Registered Samples</h2>
                    <button class="btn btn-sm btn-primary" type="button" id="dash-go-custody">Transfer Sample</button>
                </div>
                ${recentSamples.length ? `
                    <div class="table-wrap">
                        <table>
                            <thead>
                                <tr>
                                    <th>Code</th><th>Chemical Name</th><th>Hazard</th>
                                    <th>Current Facility</th><th>Status</th><th>Created</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${recentSamples.map((s) => `
                                    <tr>
                                        <td><strong>${escapeHtml(s.sampleCode)}</strong></td>
                                        <td>${escapeHtml(s.chemicalName)}</td>
                                        <td>${badge(s.hazardClass, 'neutral')}</td>
                                        <td>${escapeHtml(facilityLabel(facilityMap, s.currentFacilityId))}</td>
                                        <td>${sampleStatusBadge(s.status)}</td>
                                        <td>${formatDateTime(s.createdAt)}</td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                    </div>
                ` : renderEmpty('No chemical samples registered yet.')}
            </section>
        `;

        document.getElementById('dash-go-samples')?.addEventListener('click', () => navigate('samples'));
        document.getElementById('dash-go-alerts')?.addEventListener('click', () => navigate('alerts'));
        document.getElementById('dash-go-custody')?.addEventListener('click', () => navigate('custody'));
    } catch (err) {
        showToast(err.message, 'error');
        container.innerHTML = renderEmpty(`Unable to load dashboard: ${err.message}`);
    }
}
