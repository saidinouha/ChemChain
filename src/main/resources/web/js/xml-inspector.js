import { api } from './api.js';
import { badge, escapeHtml, formatDateTime, renderEmpty, renderLoading, showToast } from './utils.js';

export async function renderXmlInspector(container, params = {}) {
    renderLoading(container, 'Loading XML Manifest Inspector...');

    try {
        const samples = await api.listSamples();
        if (!samples.length) {
            container.innerHTML = renderEmpty('Register a chemical sample to generate an XML manifest.');
            return;
        }

        const initialSampleId = params.sampleId ? Number(params.sampleId) : samples[0].id;

        container.innerHTML = `
            <div class="card">
                <div class="toolbar">
                    <div class="filter-group" style="flex: 1;">
                        <label for="xml-sample-select" style="font-weight:600;">Sample:</label>
                        <select id="xml-sample-select" style="max-width: 360px;">
                            ${samples.map((s) => `
                                <option value="${s.id}" ${s.id === initialSampleId ? 'selected' : ''}>
                                    ${escapeHtml(s.sampleCode)} — ${escapeHtml(s.chemicalName)}
                                </option>
                            `).join('')}
                        </select>
                        <button id="xml-load-btn" class="btn btn-primary" type="button">Generate XML Manifest</button>
                    </div>
                    <button id="xml-copy-btn" class="btn" type="button" disabled>Copy XML</button>
                </div>
            </div>

            <div id="xml-summary-host"></div>

            <div class="card">
                <div class="card-header">
                    <h2 class="card-title">SampleManifest XML Output</h2>
                    <span id="xml-xsd-badge"></span>
                </div>
                <div id="xml-output-host">
                    ${renderEmpty('Select a sample and click "Generate XML Manifest" to inspect the XSD-validated XML.')}
                </div>
            </div>
        `;

        const selectEl = document.getElementById('xml-sample-select');
        const loadBtn = document.getElementById('xml-load-btn');
        const copyBtn = document.getElementById('xml-copy-btn');
        const summaryHost = document.getElementById('xml-summary-host');
        const outputHost = document.getElementById('xml-output-host');
        const xsdBadgeHost = document.getElementById('xml-xsd-badge');

        let latestXml = '';

        async function loadManifest(sampleId) {
            outputHost.innerHTML = '<div class="loading-state">Generating and validating XML manifest...</div>';
            copyBtn.disabled = true;
            try {
                const xml = await api.getSampleManifestXml(sampleId);
                latestXml = xml;
                copyBtn.disabled = false;

                const doc = new DOMParser().parseFromString(xml, 'text/xml');
                const root = doc.documentElement;
                const ns = root?.namespaceURI || 'http://chemchain.com/xml/manifest/v1';
                const schemaVersion = root?.getAttribute('schemaVersion') || '1.0';
                const generatedAt = doc.getElementsByTagNameNS(ns, 'generatedAt')[0]?.textContent || '';
                const sampleCode = doc.getElementsByTagNameNS(ns, 'sampleCode')[0]?.textContent || '';
                const custodyCount = doc.getElementsByTagNameNS(ns, 'custodyEvent').length;
                const readingCount = doc.getElementsByTagNameNS(ns, 'reading').length;
                const alertCount = doc.getElementsByTagNameNS(ns, 'alert').length;

                xsdBadgeHost.innerHTML = badge('XSD Validated (sample-manifest.xsd)', 'ok');
                summaryHost.innerHTML = `
                    <div class="detail-grid" style="margin-bottom:0;">
                        <div class="detail-item"><div class="detail-label">Sample Code</div><div class="detail-val">${escapeHtml(sampleCode)}</div></div>
                        <div class="detail-item"><div class="detail-label">Schema Version</div><div class="detail-val">${escapeHtml(schemaVersion)}</div></div>
                        <div class="detail-item"><div class="detail-label">Generated At</div><div class="detail-val">${formatDateTime(generatedAt)}</div></div>
                        <div class="detail-item"><div class="detail-label">Custody / Readings / Alerts</div><div class="detail-val">${custodyCount} / ${readingCount} / ${alertCount}</div></div>
                    </div>
                `;

                const pre = document.createElement('pre');
                pre.className = 'xml-viewer';
                const code = document.createElement('code');
                code.textContent = xml; // Safely escapes XML as text, never executed as HTML
                pre.appendChild(code);
                outputHost.innerHTML = '';
                outputHost.appendChild(pre);
            } catch (err) {
                xsdBadgeHost.innerHTML = badge('Validation / Load Error', 'breach');
                summaryHost.innerHTML = '';
                outputHost.innerHTML = renderEmpty(`Unable to retrieve XML manifest: ${err.message}`);
                showToast(err.message, 'error');
            }
        }

        loadBtn.addEventListener('click', () => loadManifest(Number(selectEl.value)));
        copyBtn.addEventListener('click', async () => {
            if (!latestXml) return;
            try {
                await navigator.clipboard.writeText(latestXml);
                showToast('XML manifest copied to clipboard.', 'success');
            } catch (_) {
                showToast('Clipboard permission denied by browser.', 'error');
            }
        });

        await loadManifest(Number(selectEl.value));
    } catch (err) {
        showToast(err.message, 'error');
        container.innerHTML = renderEmpty(err.message);
    }
}
