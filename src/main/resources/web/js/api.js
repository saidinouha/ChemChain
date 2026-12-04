export const API_BASE = '/api';

export class ApiError extends Error {
    constructor(status, message, path = '') {
        super(message);
        this.name = 'ApiError';
        this.status = status;
        this.path = path;
    }
}

function setApiStatus(online) {
    const pill = document.getElementById('api-status-pill');
    if (!pill) return;
    pill.textContent = online ? 'API Connected' : 'API Unreachable';
    pill.classList.toggle('offline', !online);
}

async function performFetch(path, options = {}) {
    const url = `${API_BASE}${path}`;
    try {
        const response = await fetch(url, options);
        setApiStatus(true);
        return response;
    } catch (err) {
        setApiStatus(false);
        throw new ApiError(0, 'Unable to reach the ChemChain server. Please verify the backend is running.', path);
    }
}

async function parseError(response, path) {
    const contentType = response.headers.get('content-type') || '';
    let message = `Request failed with HTTP ${response.status}`;
    try {
        if (contentType.includes('application/json')) {
            const data = await response.json();
            if (data && data.message) {
                message = data.message;
            }
        } else {
            const text = await response.text();
            if (text && text.length < 300) {
                message = text;
            }
        }
    } catch (_) {
        // Fallback to HTTP status message.
    }
    throw new ApiError(response.status, message, path);
}

export async function requestJson(path, { method = 'GET', body = null } = {}) {
    const headers = { Accept: 'application/json' };
    const options = { method, headers };

    if (body !== null) {
        headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }

    const response = await performFetch(path, options);
    if (!response.ok) {
        await parseError(response, path);
    }
    if (response.status === 204) {
        return null;
    }
    const text = await response.text();
    return text ? JSON.parse(text) : null;
}

export async function requestXml(path) {
    const response = await performFetch(path, {
        method: 'GET',
        headers: { Accept: 'application/xml' }
    });
    if (!response.ok) {
        await parseError(response, path);
    }
    return response.text();
}

export const api = {
    // Facilities
    listFacilities: () => requestJson('/facilities'),
    getFacility: (id) => requestJson(`/facilities/${id}`),
    createFacility: (data) => requestJson('/facilities', { method: 'POST', body: data }),
    updateFacility: (id, data) => requestJson(`/facilities/${id}`, { method: 'PUT', body: data }),
    deleteFacility: (id) => requestJson(`/facilities/${id}`, { method: 'DELETE' }),

    // Samples
    listSamples: (filters = {}) => {
        const params = new URLSearchParams();
        if (filters.status) params.set('status', filters.status);
        if (filters.hazardClass) params.set('hazardClass', filters.hazardClass);
        if (filters.facilityId) params.set('facilityId', String(filters.facilityId));
        if (filters.q) params.set('q', filters.q);
        const qs = params.toString();
        return requestJson(`/samples${qs ? `?${qs}` : ''}`);
    },
    getSample: (id) => requestJson(`/samples/${id}`),
    getSampleByCode: (code) => requestJson(`/samples/code/${encodeURIComponent(code)}`),
    createSample: (data) => requestJson('/samples', { method: 'POST', body: data }),
    updateSample: (id, data) => requestJson(`/samples/${id}`, { method: 'PUT', body: data }),
    deleteSample: (id) => requestJson(`/samples/${id}`, { method: 'DELETE' }),
    getSampleManifestXml: (id) => requestXml(`/samples/${id}/manifest`),

    // Custody
    getCustodyHistory: (sampleId) => requestJson(`/custody/samples/${sampleId}`),
    transferSample: (data) => requestJson('/custody/transfers', { method: 'POST', body: data }),

    // Readings
    listReadings: () => requestJson('/readings'),
    getSampleReadings: (sampleId) => requestJson(`/readings/samples/${sampleId}`),
    submitReading: (data) => requestJson('/readings', { method: 'POST', body: data }),

    // Alerts
    listAlerts: (filters = {}) => {
        const params = new URLSearchParams();
        if (filters.severity) params.set('severity', filters.severity);
        if (filters.alertType) params.set('alertType', filters.alertType);
        if (filters.resolved !== undefined && filters.resolved !== '') params.set('resolved', String(filters.resolved));
        const qs = params.toString();
        return requestJson(`/alerts${qs ? `?${qs}` : ''}`);
    },
    getAlert: (id) => requestJson(`/alerts/${id}`),
    getSampleAlerts: (sampleId) => requestJson(`/alerts/samples/${sampleId}`),
    resolveAlert: (id, resolvedBy) => requestJson(`/alerts/${id}/resolve`, {
        method: 'PUT',
        body: { resolvedBy }
    })
};
