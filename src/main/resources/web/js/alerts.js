import { api } from './api.js';
import {
    ALERT_SEVERITIES,
    ALERT_TYPES,
    badge,
    buildSampleMap,
    closeModal,
    escapeHtml,
    formatDateTime,
    openModal,
    renderEmpty,
    renderLoading,
    severityBadge,
    showToast
} from './utils.js';

export async function renderAlerts(container) {
    renderLoading(container, 'Loading integrity alerts...');
    const filters = { severity: '', alertType: '', resolved: '' };
    let sampleMap = new Map();

    async function load() {
        try {
            const [samples, alerts] = await Promise.all([
                api.listSamples(),
                api.listAlerts(filters)
            ]);
            sampleMap = buildSampleMap(samples);
            draw(alerts);
        } catch (err) {
            showToast(err.message, 'error');
            container.innerHTML = renderEmpty(err.message);
        }
    }

    function draw(alerts) {
        container.innerHTML = `
            <div class="card">
                <div class="toolbar">
                    <div class="filter-group">
                        <select id="al-severity">
                            <option value="">All Severities</option>
                            ${ALERT_SEVERITIES.map((s) => `<option value="${s}" ${filters.severity === s ? 'selected' : ''}>${s}</option>`).join('')}
                        </select>
                        <select id="al-type">
                            <option value="">All Alert Types</option>
                            ${ALERT_TYPES.map((t) => `<option value="${t}" ${filters.alertType === t ? 'selected' : ''}>${t}</option>`).join('')}
                        </select>
                        <select id="al-resolved">
                            <option value="">All States</option>
                            <option value="false" ${filters.resolved === 'false' ? 'selected' : ''}>Open Only</option>
                            <option value="true" ${filters.resolved === 'true' ? 'selected' : ''}>Resolved Only</option>
                        </select>
                        <button id="al-filter-btn" class="btn" type="button">Filter</button>
                    </div>
                </div>
            </div>

            <div class="card">
                <div class="card-header">
                    <h2 class="card-title">Integrity Alerts (${alerts.length})</h2>
                </div>
                ${alerts.length ? `
                    <div class="table-wrap">
                        <table>
                            <thead>
                                <tr>
                                    <th>Sample</th><th>Type</th><th>Severity</th><th>Message</th>
                                    <th>Created</th><th>Status</th><th>Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${alerts.map((a) => {
                                    const smp = sampleMap.get(a.sampleId);
                                    return `
                                        <tr>
                                            <td><strong>${escapeHtml(smp ? smp.sampleCode : `#${a.sampleId}`)}</strong></td>
                                            <td>${escapeHtml(a.alertType)}</td>
                                            <td>${severityBadge(a.severity)}</td>
                                            <td>${escapeHtml(a.message)}</td>
                                            <td>${formatDateTime(a.createdAt)}</td>
                                            <td>${a.resolved ? badge('RESOLVED', 'ok') : badge('OPEN', 'breach')}</td>
                                            <td class="actions-cell">
                                                <button class="btn btn-sm" type="button" data-al-view="${a.id}">Details</button>
                                                ${a.resolved ? '' : `<button class="btn btn-sm btn-primary" type="button" data-al-res="${a.id}">Resolve</button>`}
                                            </td>
                                        </tr>
                                    `;
                                }).join('')}
                            </tbody>
                        </table>
                    </div>
                ` : renderEmpty('No alerts match the selected filters.')}
            </div>
        `;

        document.getElementById('al-filter-btn').addEventListener('click', () => {
            filters.severity = document.getElementById('al-severity').value;
            filters.alertType = document.getElementById('al-type').value;
            filters.resolved = document.getElementById('al-resolved').value;
            load();
        });

        container.querySelectorAll('[data-al-view]').forEach((btn) => {
            btn.addEventListener('click', () => {
                const alert = alerts.find((a) => a.id === Number(btn.dataset.alView));
                if (!alert) return;
                const smp = sampleMap.get(alert.sampleId);
                openModal({
                    title: `Alert #${alert.id}`,
                    bodyHtml: `
                        <div class="detail-grid">
                            <div class="detail-item"><div class="detail-label">Sample</div><div class="detail-val">${escapeHtml(smp ? smp.sampleCode : `#${alert.sampleId}`)}</div></div>
                            <div class="detail-item"><div class="detail-label">Type</div><div class="detail-val">${escapeHtml(alert.alertType)}</div></div>
                            <div class="detail-item"><div class="detail-label">Severity</div><div class="detail-val">${severityBadge(alert.severity)}</div></div>
                            <div class="detail-item"><div class="detail-label">State</div><div class="detail-val">${alert.resolved ? badge('RESOLVED', 'ok') : badge('OPEN', 'breach')}</div></div>
                            <div class="detail-item"><div class="detail-label">Created</div><div class="detail-val">${formatDateTime(alert.createdAt)}</div></div>
                            <div class="detail-item"><div class="detail-label">Resolved By</div><div class="detail-val">${escapeHtml(alert.resolvedBy || '—')}</div></div>
                            <div class="detail-item"><div class="detail-label">Resolved At</div><div class="detail-val">${formatDateTime(alert.resolvedAt)}</div></div>
                        </div>
                        <p style="margin-bottom:14px;">${escapeHtml(alert.message)}</p>
                    `
                });
            });
        });

        container.querySelectorAll('[data-al-res]').forEach((btn) => {
            btn.addEventListener('click', () => {
                const alert = alerts.find((a) => a.id === Number(btn.dataset.alRes));
                if (!alert) return;
                openModal({
                    title: `Confirm Alert Resolution (#${alert.id})`,
                    bodyHtml: `
                        <p style="margin-bottom:12px; color:var(--text-secondary);">
                            Confirm resolution for <strong>${escapeHtml(alert.alertType)}</strong>: ${escapeHtml(alert.message)}
                        </p>
                        <form id="resolve-form">
                            <div class="form-field">
                                <label for="res-by">Resolved By (Inspector / Chemist Name) *</label>
                                <input id="res-by" type="text" required maxlength="100" placeholder="Dr. Claire Dupont">
                            </div>
                            <div class="form-actions">
                                <button type="button" class="btn" id="res-cancel">Cancel</button>
                                <button type="submit" class="btn btn-primary">Confirm Resolve</button>
                            </div>
                        </form>
                    `,
                    onMount: () => {
                        document.getElementById('res-cancel').onclick = closeModal;
                        document.getElementById('resolve-form').onsubmit = async (e) => {
                            e.preventDefault();
                            const resolvedBy = document.getElementById('res-by').value.trim();
                            try {
                                await api.resolveAlert(alert.id, resolvedBy);
                                showToast(`Alert #${alert.id} marked as resolved.`, 'success');
                                closeModal();
                                await load();
                            } catch (err) {
                                showToast(err.message, 'error');
                            }
                        };
                    }
                });
            });
        });
    }

    await load();
}
