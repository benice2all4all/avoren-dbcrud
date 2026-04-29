const panels = document.querySelectorAll('.panel');
const navButtons = document.querySelectorAll('.nav-button');
const refreshPageButton = document.getElementById('refresh-page');
const capabilityNotice = document.getElementById('connection-capability');
const driverCatalog = document.getElementById('driver-catalog');
const connectionListMeta = document.getElementById('connection-list-meta');
const connectionList = document.getElementById('connection-list');
const connectionFormTitle = document.getElementById('connection-form-title');
const connectionFormMode = document.getElementById('connection-form-mode');
const connectionIdInput = document.getElementById('connection-id');
const connectionNameInput = document.getElementById('connection-name');
const connectionEnvironmentInput = document.getElementById('connection-environment');
const connectionDriverTypeSelect = document.getElementById('connection-driver-type');
const connectionAuthModeSelect = document.getElementById('connection-auth-mode');
const connectionDriverClassInput = document.getElementById('connection-driver-class');
const connectionAuthNote = document.getElementById('connection-auth-note');
const connectionHostInput = document.getElementById('connection-host');
const connectionPortInput = document.getElementById('connection-port');
const connectionDatabaseInput = document.getElementById('connection-database');
const connectionUsernameInput = document.getElementById('connection-username');
const connectionPasswordInput = document.getElementById('connection-password');
const connectionSecretKeyInput = document.getElementById('connection-secret-key');
const connectionJdbcUrlInput = document.getElementById('connection-jdbc-url');
const connectionValidationQueryInput = document.getElementById('connection-validation-query');
const connectionAllowedRolesInput = document.getElementById('connection-allowed-roles');
const connectionNotesInput = document.getElementById('connection-notes');
const connectionEnabledInput = document.getElementById('connection-enabled');
const connectionFormStatus = document.getElementById('connection-form-status');
const connectionTestResult = document.getElementById('connection-test-result');

const state = {
  panel: 'home',
  pageData: { canManageConnections: false, drivers: [], connections: [] },
  selectedConnectionId: null,
};

const DEFAULT_DRAFT = {
  id: '',
  name: '',
  environment: 'prod',
  driverType: 'sqlserver',
  authMode: 'SQL_LOGIN',
  driverClassName: '',
  host: '',
  port: '',
  databaseName: '',
  jdbcUrl: '',
  username: '',
  password: '',
  secretKey: '',
  validationQuery: '',
  allowedRoles: ['editor_builder'],
  notes: '',
  enabled: true,
};

navButtons.forEach((button) => {
  button.addEventListener('click', () => setPanel(button.dataset.panel || 'home'));
});

refreshPageButton.addEventListener('click', loadPageData);
document.getElementById('connection-new').addEventListener('click', resetDraft);
document.getElementById('connection-load-selected').addEventListener('click', loadSelectedConnection);
document.getElementById('connection-build-url').addEventListener('click', buildJdbcUrlIntoForm);
document.getElementById('connection-test').addEventListener('click', testConnection);
document.getElementById('connection-save').addEventListener('click', saveConnection);
connectionDriverTypeSelect.addEventListener('change', () => syncDriverDefaults(true));
connectionAuthModeSelect.addEventListener('change', () => {
  applyAuthenticationMode();
  buildJdbcUrlIntoForm();
});

loadPageData();
resetDraft();

function setPanel(panel) {
  state.panel = panel;
  panels.forEach((section) => section.classList.toggle('active', section.id === `panel-${panel}`));
  navButtons.forEach((button) => button.classList.toggle('active', button.dataset.panel === panel));
}

async function loadPageData() {
  try {
    const response = await fetch('/api/admin/connections');
    if (!response.ok) {
      throw new Error(await describeError(response));
    }
    state.pageData = await response.json();
    renderDrivers();
    renderConnections();
    renderCapabilities();
    syncDriverDefaults(false, false);
  } catch (error) {
    setNotice(capabilityNotice, error.message || 'Failed to load connection page data.', 'danger');
    connectionListMeta.textContent = 'Unable to load saved connections.';
    driverCatalog.innerHTML = '<div class="notice notice-danger">Connection page data could not be loaded.</div>';
  }
}

function renderCapabilities() {
  if (state.pageData.canManageConnections) {
    setNotice(capabilityNotice, 'You can test and save connections from this page.', 'success');
  } else {
    setNotice(capabilityNotice, 'You can inspect drivers and saved connections, but only the connection_manager role can save new ones.', 'warning');
  }
}

function renderDrivers() {
  const drivers = state.pageData.drivers || [];
  connectionDriverTypeSelect.innerHTML = drivers
    .map((driver) => `<option value="${escapeHtml(driver.type)}">${escapeHtml(driver.label)}</option>`)
    .join('');

  driverCatalog.innerHTML = drivers.map((driver) => `
    <article class="driver-card">
      <div>
        <strong>${escapeHtml(driver.label)}</strong>
        <p class="muted">${escapeHtml(driver.driverClassName)}</p>
      </div>
      <div class="tag-group">
        <span class="tag ${driver.installed ? 'success' : 'warning'}">${driver.installed ? 'Driver installed' : 'Driver missing'}</span>
        <span class="tag">Port ${escapeHtml(String(driver.defaultPort || ''))}</span>
      </div>
      <div class="muted">Validation query: <code>${escapeHtml(driver.validationQuery || '')}</code></div>
      <div class="muted">Sample JDBC URL:</div>
      <code>${escapeHtml(driver.sampleJdbcUrl || '')}</code>
      <a href="${escapeHtml(driver.downloadUrl || '#')}" target="_blank" rel="noreferrer">Driver download/help</a>
    </article>
  `).join('');
}

function renderConnections() {
  const connections = state.pageData.connections || [];
  connectionListMeta.textContent = connections.length
    ? `${connections.length} saved connection${connections.length === 1 ? '' : 's'}`
    : 'No saved connections yet.';

  connectionList.innerHTML = connections.length ? connections.map((connection) => `
    <button class="registry-item ${state.selectedConnectionId === connection.id ? 'active' : ''}" data-connection-id="${escapeHtml(connection.id)}">
      <div class="registry-item-top">
        <div>
          <div class="registry-kind">${escapeHtml(labelForType(connection.driverType))}</div>
          <strong>${escapeHtml(connection.name || connection.id)}</strong>
        </div>
        <div class="registry-id">${escapeHtml(connection.id)}</div>
      </div>
      <div class="muted">${escapeHtml(connection.host || 'custom host')} • ${escapeHtml(connection.databaseName || connection.jdbcUrl || '')}</div>
      <div class="tag-group">
        <span class="tag ${connection.enabled === false ? 'warning' : 'success'}">${connection.enabled === false ? 'Disabled' : 'Enabled'}</span>
        <span class="tag ${connectionStateTone(connection)}">${escapeHtml(connectionStateLabel(connection))}</span>
        ${(connection.allowedRoles || []).map((role) => `<span class="tag">use: ${escapeHtml(role)}</span>`).join('')}
      </div>
      <div class="muted">${escapeHtml(connection.options?.lastTestMessage || 'No connection test recorded yet.')}</div>
    </button>
  `).join('') : '<div class="notice notice-info">Save your first connection to start building out reusable database access.</div>';

  connectionList.querySelectorAll('[data-connection-id]').forEach((button) => {
    button.addEventListener('click', () => {
      state.selectedConnectionId = button.dataset.connectionId;
      renderConnections();
    });
  });
}

function resetDraft() {
  state.selectedConnectionId = null;
  connectionFormMode.value = 'create';
  applyDraft(DEFAULT_DRAFT);
  renderConnections();
  setNotice(connectionFormStatus, 'New connection draft ready.', 'info');
  setNotice(connectionTestResult, 'Connection test output will appear here.', 'info');
}

function loadSelectedConnection() {
  const connection = selectedConnection();
  if (!connection) {
    setNotice(connectionFormStatus, 'Pick a saved connection first.', 'warning');
    return;
  }
  connectionFormMode.value = 'update';
  applyDraft({
    id: connection.id || '',
    name: connection.name || '',
    environment: connection.environment || '',
    driverType: connection.driverType || 'sqlserver',
    authMode: connection.options?.authMode || 'SQL_LOGIN',
    driverClassName: connection.driverClassName || '',
    host: connection.host || '',
    port: connection.port || '',
    databaseName: connection.databaseName || '',
    jdbcUrl: connection.jdbcUrl || '',
    username: connection.parameters?.username || '',
    password: connection.parameters?.password || '',
    secretKey: connection.secretKey || '',
    validationQuery: connection.validationQuery || '',
    allowedRoles: connection.allowedRoles || [],
    notes: connection.notes || '',
    enabled: connection.enabled !== false,
  });
  setNotice(connectionFormStatus, `Loaded ${connection.id} into the form.`, 'success');
}

function selectedConnection() {
  return (state.pageData.connections || []).find((connection) => connection.id === state.selectedConnectionId) || null;
}

function applyDraft(draft) {
  connectionFormTitle.textContent = draft.id ? `Connection draft: ${draft.id}` : 'New connection';
  connectionIdInput.value = draft.id || '';
  connectionNameInput.value = draft.name || '';
  connectionEnvironmentInput.value = draft.environment || '';
  connectionDriverTypeSelect.value = draft.driverType || 'sqlserver';
  connectionAuthModeSelect.value = draft.authMode || 'SQL_LOGIN';
  connectionDriverClassInput.value = draft.driverClassName || '';
  connectionHostInput.value = draft.host || '';
  connectionPortInput.value = draft.port || '';
  connectionDatabaseInput.value = draft.databaseName || '';
  connectionUsernameInput.value = draft.username || '';
  connectionPasswordInput.value = draft.password || '';
  connectionSecretKeyInput.value = draft.secretKey || '';
  connectionJdbcUrlInput.value = draft.jdbcUrl || '';
  connectionValidationQueryInput.value = draft.validationQuery || '';
  connectionAllowedRolesInput.value = (draft.allowedRoles || []).join('\n');
  connectionNotesInput.value = draft.notes || '';
  connectionEnabledInput.checked = draft.enabled !== false;
  applyAuthenticationMode();
  syncDriverDefaults(false, false);
}

function syncDriverDefaults(forceReplace = false, rebuildUrl = false) {
  const driver = selectedDriver();
  if (!driver) {
    return;
  }
  if (forceReplace || !connectionDriverClassInput.value) {
    connectionDriverClassInput.value = driver.driverClassName || '';
  }
  if (forceReplace || !connectionPortInput.value) {
    connectionPortInput.value = driver.defaultPort || '';
  }
  if (forceReplace || !connectionValidationQueryInput.value) {
    connectionValidationQueryInput.value = driver.validationQuery || '';
  }
  if (rebuildUrl) {
    buildJdbcUrlIntoForm();
  }
}

function buildJdbcUrlIntoForm() {
  const driver = selectedDriver();
  if (!driver) {
    return;
  }
  const host = connectionHostInput.value.trim();
  const port = connectionPortInput.value.trim() || String(driver.defaultPort || '');
  const databaseName = connectionDatabaseInput.value.trim();
  if (!host || !databaseName) {
    setNotice(connectionFormStatus, 'Host and database/library are required before building the JDBC URL.', 'warning');
    return;
  }
  const authMode = connectionAuthModeSelect.value;
  if (driver.type === 'sqlserver' && authMode === 'WINDOWS_AUTH') {
    connectionJdbcUrlInput.value = `jdbc:sqlserver://${host}:${port};databaseName=${databaseName};integratedSecurity=true;authenticationScheme=JavaKerberos;encrypt=true;trustServerCertificate=true`;
  } else {
    connectionJdbcUrlInput.value = (driver.sampleJdbcUrl || '')
      .replace('server.example.internal', host)
      .replace(String(driver.defaultPort || ''), port)
      .replace('SAMPLEDB', databaseName);
  }
  if (!connectionDriverClassInput.value) {
    connectionDriverClassInput.value = driver.driverClassName || '';
  }
  setNotice(connectionFormStatus, 'Built JDBC URL from the current form values.', 'info');
}

async function testConnection() {
  try {
    const response = await fetch('/api/admin/connections/test', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(buildPayload()),
    });
    const result = await response.json();
    if (!response.ok) {
      throw new Error(result.message || 'Connection test failed.');
    }
    setNotice(connectionTestResult, formatTestResult(result), result.success ? 'success' : 'danger');
  } catch (error) {
    setNotice(connectionTestResult, error.message || 'Connection test failed.', 'danger');
  }
}

async function saveConnection() {
  if (!state.pageData.canManageConnections) {
    setNotice(connectionFormStatus, 'Only connection_manager can save new connections.', 'danger');
    return;
  }
  const payload = buildPayload();
  const mode = connectionFormMode.value;
  const target = mode === 'update'
    ? `/api/admin/connections/${encodeURIComponent(connectionIdInput.value.trim())}`
    : '/api/admin/connections';
  const method = mode === 'update' ? 'PUT' : 'POST';

  try {
    const response = await fetch(target, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    if (!response.ok) {
      throw new Error(await describeError(response));
    }
    const saved = await response.json();
    state.selectedConnectionId = saved.id;
    const savedActive = Boolean(saved.options?.lastTestSuccessful) && saved.enabled !== false;
    setNotice(
      connectionFormStatus,
      savedActive
        ? `Saved ${saved.id}. Connection is active because the last test succeeded.`
        : `Saved ${saved.id}. Connection is inactive until a test succeeds. ${saved.options?.lastTestMessage || ''}`.trim(),
      savedActive ? 'success' : 'warning'
    );
    await loadPageData();
    loadSelectedConnection();
  } catch (error) {
    setNotice(connectionFormStatus, error.message || 'Save failed.', 'danger');
  }
}

function buildPayload() {
  return {
    id: connectionIdInput.value.trim(),
    name: connectionNameInput.value.trim(),
    environment: connectionEnvironmentInput.value.trim(),
    driverType: connectionDriverTypeSelect.value,
    driverClassName: connectionDriverClassInput.value.trim(),
    options: {
      authMode: connectionAuthModeSelect.value,
    },
    host: connectionHostInput.value.trim(),
    port: connectionPortInput.value ? Number(connectionPortInput.value) : null,
    databaseName: connectionDatabaseInput.value.trim(),
    jdbcUrl: connectionJdbcUrlInput.value.trim(),
    username: connectionUsernameInput.value,
    password: connectionPasswordInput.value,
    secretKey: connectionSecretKeyInput.value.trim(),
    validationQuery: connectionValidationQueryInput.value.trim(),
    allowedRoles: connectionAllowedRolesInput.value
      .split(/\r?\n|,/)
      .map((value) => value.trim())
      .filter(Boolean),
    notes: connectionNotesInput.value.trim(),
    enabled: connectionEnabledInput.checked,
  };
}

function selectedDriver() {
  return (state.pageData.drivers || []).find((driver) => driver.type === connectionDriverTypeSelect.value) || null;
}

function applyAuthenticationMode() {
  const usingWindowsAuth = connectionDriverTypeSelect.value === 'sqlserver' && connectionAuthModeSelect.value === 'WINDOWS_AUTH';
  connectionUsernameInput.disabled = usingWindowsAuth;
  connectionPasswordInput.disabled = usingWindowsAuth;
  connectionUsernameInput.placeholder = usingWindowsAuth ? 'Not used for integrated auth' : 'db_user';
  connectionPasswordInput.placeholder = usingWindowsAuth ? 'Not used for integrated auth' : 'password';
  if (usingWindowsAuth) {
    connectionUsernameInput.value = '';
    connectionPasswordInput.value = '';
    setNotice(
      connectionAuthNote,
      'Windows / integrated auth usually requires the app host to be configured for Kerberos or Windows-integrated access to SQL Server. On Linux hosts, that is typically not automatic.',
      'warning'
    );
  } else {
    setNotice(
      connectionAuthNote,
      'SQL login uses a database username and password. Use Windows / integrated auth only when the app host is configured for it.',
      'info'
    );
  }
}

function labelForType(type) {
  const driver = (state.pageData.drivers || []).find((item) => item.type === type);
  return driver ? driver.label : (type || 'Connection');
}

function connectionStateLabel(connection) {
  if (connection.enabled === false) {
    return 'Inactive';
  }
  return connection.options?.lastTestSuccessful ? 'Active' : 'Needs successful test';
}

function connectionStateTone(connection) {
  if (connection.enabled === false) {
    return 'warning';
  }
  return connection.options?.lastTestSuccessful ? 'success' : 'danger';
}

function formatTestResult(result) {
  const pieces = [result.message || (result.success ? 'Connection succeeded.' : 'Connection failed.')];
  if (connectionDriverTypeSelect.value === 'sqlserver' && connectionAuthModeSelect.value === 'WINDOWS_AUTH' && !result.success) {
    pieces.push('Integrated auth failures often mean the app host is not configured for Kerberos/AD access to SQL Server yet.');
  }
  if (result.driverInstalled === false && result.downloadUrl) {
    pieces.push(`Driver help: ${result.downloadUrl}`);
  }
  if (result.jdbcUrl) {
    pieces.push(`JDBC URL: ${result.jdbcUrl}`);
  }
  return pieces.join(' ');
}

function setNotice(element, message, tone = 'info') {
  element.className = `notice notice-${tone}`;
  element.textContent = message;
}

async function describeError(response) {
  try {
    const payload = await response.json();
    return payload.message || payload.error || `${response.status} ${response.statusText}`;
  } catch (error) {
    return `${response.status} ${response.statusText}`;
  }
}

function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}
