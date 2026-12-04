export const SAMPLE_STATUSES = ['REGISTERED', 'IN_STORAGE', 'IN_TRANSIT', 'QUARANTINED', 'COMPROMISED', 'DISPOSED'];
export const HAZARD_CLASSES = ['FLAMMABLE', 'TOXIC', 'CORROSIVE', 'OXIDIZER', 'REACTIVE', 'NON_HAZARDOUS'];
export const SAMPLE_UNITS = ['mL', 'L', 'mg', 'g', 'kg', 'mol'];
export const FACILITY_TYPES = ['SYNTHESIS_LAB', 'TESTING_LAB', 'STORAGE_VAULT', 'TRANSIT_HUB'];
export const TRANSFER_ACTIONS = ['TRANSFERRED', 'DISPATCHED', 'RECEIVED', 'INSPECTED', 'QUARANTINED', 'DISPOSED'];
export const ALERT_SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
export const ALERT_TYPES = ['TEMPERATURE_EXCURSION', 'HUMIDITY_EXCURSION', 'SEAL_TAMPERED', 'CUSTODY_DISCREPANCY'];

export function escapeHtml(value) {
    if (value === null || value === undefined) return '';
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

export function formatDateTime(isoString) {
    if (!isoString) return '—';
    const date = new Date(isoString);
    if (Number.isNaN(date.getTime())) return escapeHtml(isoString);
    return date.toLocaleString(undefined, {
        year: 'numeric', month: 'short', day: '2-digit',
        hour: '2-digit', minute: '2-digit'
    });
}

export function badge(text, variant = 'neutral') {
    return `<span class="badge badge-${variant}">${escapeHtml(text)}</span>`;
}

export function sampleStatusBadge(status) {
    const map = {
        REGISTERED: 'info',
        IN_STORAGE: 'ok',
        IN_TRANSIT: 'info',
        QUARANTINED: 'warning',
        COMPROMISED: 'breach',
        DISPOSED: 'neutral'
    };
    return badge(status, map[status] || 'neutral');
}

export function integrityBadge(status) {
    if (status === 'OK') return badge('OK', 'ok');
    if (status === 'WARNING') return badge('WARNING', 'warning');
    if (status === 'BREACH') return badge('BREACH', 'breach');
    return badge(status, 'neutral');
}

export function severityBadge(severity) {
    const map = {
        LOW: 'info',
        MEDIUM: 'warning',
        HIGH: 'high',
        CRITICAL: 'critical'
    };
    return badge(severity, map[severity] || 'neutral');
}

export function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    if (!container) return;
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => toast.remove(), 4200);
}

export function renderLoading(container, label = 'Loading data...') {
    container.innerHTML = `<div class="loading-state">${escapeHtml(label)}</div>`;
}

export function renderEmpty(message) {
    return `<div class="empty-state">${escapeHtml(message)}</div>`;
}

export function openModal({ title, bodyHtml, wide = false, onMount = null }) {
    const root = document.getElementById('modal-root');
    root.hidden = false;
    root.innerHTML = `
        <div class="modal ${wide ? 'modal-wide' : ''}" role="dialog" aria-modal="true">
            <div class="modal-header">
                <h3>${escapeHtml(title)}</h3>
                <button class="btn btn-sm" type="button" id="modal-close-btn">Close</button>
            </div>
            <div id="modal-body">${bodyHtml}</div>
        </div>
    `;
    const closeBtn = document.getElementById('modal-close-btn');
    closeBtn.addEventListener('click', closeModal);
    root.onclick = (e) => {
        if (e.target === root) closeModal();
    };
    if (onMount) onMount(root);
}

export function closeModal() {
    const root = document.getElementById('modal-root');
    root.hidden = true;
    root.innerHTML = '';
}

export function confirmAction({ title, message, confirmLabel = 'Confirm', danger = false }) {
    return new Promise((resolve) => {
        openModal({
            title,
            bodyHtml: `
                <p style="margin-bottom: 16px; color: var(--text-secondary);">${escapeHtml(message)}</p>
                <div class="form-actions">
                    <button type="button" class="btn" id="confirm-cancel">Cancel</button>
                    <button type="button" class="btn ${danger ? 'btn-danger' : 'btn-primary'}" id="confirm-ok">
                        ${escapeHtml(confirmLabel)}
                    </button>
                </div>
            `,
            onMount: () => {
                document.getElementById('confirm-cancel').onclick = () => {
                    closeModal();
                    resolve(false);
                };
                document.getElementById('confirm-ok').onclick = () => {
                    closeModal();
                    resolve(true);
                };
            }
        });
    });
}

export function buildFacilityMap(facilities) {
    const map = new Map();
    for (const f of facilities) map.set(f.id, f);
    return map;
}

export function buildSampleMap(samples) {
    const map = new Map();
    for (const s of samples) map.set(s.id, s);
    return map;
}

export function facilityLabel(facilityMap, id) {
    if (!id) return '—';
    const f = facilityMap.get(id);
    return f ? `${f.code} (${f.name})` : `Facility #${id}`;
}
