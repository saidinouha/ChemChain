import { renderAlerts } from './alerts.js';
import { renderCustody } from './custody.js';
import { renderDashboard } from './dashboard.js';
import { renderFacilities } from './facilities.js';
import { renderMonitoring } from './monitoring.js';
import { renderSamples } from './samples.js';
import { renderXmlInspector } from './xml-inspector.js';

const ROUTES = {
    dashboard: {
        title: 'Dashboard',
        subtitle: 'Chemical Sample Traceability & Integrity Overview',
        render: renderDashboard
    },
    samples: {
        title: 'Chemical Samples',
        subtitle: 'Register, search, update, and inspect tracked samples',
        render: renderSamples
    },
    facilities: {
        title: 'Facilities',
        subtitle: 'Manage laboratories, storage vaults, and transit hubs',
        render: renderFacilities
    },
    custody: {
        title: 'Custody Tracking',
        subtitle: 'Atomic facility transfers and chain-of-custody timeline',
        render: renderCustody
    },
    monitoring: {
        title: 'Integrity Monitoring',
        subtitle: 'Submit simulated/manual sensor readings and review history',
        render: renderMonitoring
    },
    alerts: {
        title: 'Integrity Alerts',
        subtitle: 'Filter and resolve threshold breach and tamper alerts',
        render: renderAlerts
    },
    xml: {
        title: 'XML Manifest Inspector',
        subtitle: 'Generate and inspect XSD-validated SampleManifest XML documents',
        render: renderXmlInspector
    }
};

const sidebar = document.getElementById('sidebar');
const backdrop = document.getElementById('sidebar-backdrop');
const menuToggle = document.getElementById('menu-toggle');
const pageTitle = document.getElementById('page-title');
const pageSubtitle = document.getElementById('page-subtitle');
const content = document.getElementById('app-content');

function closeMobileSidebar() {
    sidebar.classList.remove('open');
    backdrop.hidden = true;
}

menuToggle.addEventListener('click', () => {
    const isOpen = sidebar.classList.toggle('open');
    backdrop.hidden = !isOpen;
});
backdrop.addEventListener('click', closeMobileSidebar);

export function navigate(routeName, params = {}) {
    const route = ROUTES[routeName] || ROUTES.dashboard;
    const activeKey = ROUTES[routeName] ? routeName : 'dashboard';

    document.querySelectorAll('.nav-item').forEach((btn) => {
        btn.classList.toggle('active', btn.dataset.route === activeKey);
    });

    pageTitle.textContent = route.title;
    pageSubtitle.textContent = route.subtitle;
    closeMobileSidebar();

    if (window.location.hash !== `#${activeKey}`) {
        history.replaceState(null, '', `#${activeKey}`);
    }

    route.render(content, params, navigate);
}

document.querySelectorAll('.nav-item').forEach((btn) => {
    btn.addEventListener('click', () => navigate(btn.dataset.route));
});

const initialRoute = window.location.hash ? window.location.hash.slice(1) : 'dashboard';
navigate(initialRoute);
