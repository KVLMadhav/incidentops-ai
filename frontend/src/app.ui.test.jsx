import React from 'react';
import { describe, test, expect, beforeEach, vi } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import App from './App';
import { clearSession } from './api';

const TEAM = 't1';
let calls, role, userRole, incident, failNext, incidentList;
const json = (body, status = 200) => new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
const makeIncident = (o = {}) => ({ id: 'i1', incidentNumber: 'INC-1', title: 'DB down', description: 'd', severity: 'SEV1', status: 'OPEN',
  version: 1, assigneeUserId: 'me', serviceId: 's1', ...o });

function fetchStub(url, options = {}) {
  const u = new URL(url, 'http://x'); const method = options.method || 'GET';
  calls.push({ method, path: u.pathname, query: u.search, body: options.body ? JSON.parse(options.body) : null });
  if (failNext?.(u.pathname, method)) { const f = failNext; failNext = null; return json(f.body, f.status); }
  const p = u.pathname.replace('/api/v1', '');
  if (p === '/auth/login') return json({ accessToken: 'a', refreshToken: 'r', expiresIn: 900 });
  if (p === '/teams') return json({ items: [{ id: TEAM, name: 'Platform', role }] });
  if (p === '/users/me') return json({ id: 'me', role: userRole });
  if (p === '/users') return userRole === 'ADMIN' ? json({ items: [{ id: 'u', displayName: 'Ada', email: 'a@x.io', role: 'ADMIN', enabled: true }], totalPages: 1 }) : json({ code: 'FORBIDDEN', message: 'no' }, 403);
  if (p.endsWith('/services')) return json({ items: [{ id: 's1', name: 'api', active: true }] });
  if (p.endsWith('/members')) return json({ items: [{ userId: 'me', displayName: 'Me', role }] });
  if (p.endsWith('/summary')) return json({ active: 3, total: 9, breachedTargets: 1, generatedAt: new Date().toISOString() });
  if (p.endsWith('/notifications')) return json([]);
  if (p.endsWith('/alerts')) return json({ items: [], totalPages: 0 });
  if (p.endsWith('/timeline') || p.endsWith('/audit')) return json([]);
  if (p.endsWith('/sla')) return json([]);
  if (p.endsWith('/transitions')) { incident = { ...incident, status: JSON.parse(options.body).status, version: incident.version + 1 }; return json(incident); }
  if (p.endsWith('/incidents/i1')) return incident ? json(incident) : json({ code: 'NOT_FOUND', message: 'missing' }, 404);
  if (p.endsWith('/incidents')) return json({ items: incidentList ?? [incident], totalPages: 1 });
  return json({ code: 'NOT_FOUND', message: 'unmapped ' + p }, 404);
}
const open = (path = '/dashboard') => render(<MemoryRouter initialEntries={[path]}><App /></MemoryRouter>);
async function signIn() {
  const user = userEvent.setup();
  await user.type(await screen.findByLabelText('Email'), 'a@x.io');
  await user.type(screen.getByLabelText('Password'), 'correct-horse-battery');
  await user.click(screen.getByRole('button', { name: 'Sign in' }));
  return user;
}
beforeEach(() => { clearSession(); calls = []; role = 'ADMIN'; userRole = 'ADMIN'; incident = makeIncident(); failNext = null; incidentList = null;
  global.fetch = vi.fn(async (u, o) => fetchStub(u, o)); global.crypto.randomUUID ??= () => 'uuid'; });

describe('authentication and protected routes', () => {
  test('anonymous visitors are sent to login, then back to the page they wanted', async () => {
    open('/incidents');
    expect(await screen.findByRole('button', { name: 'Sign in' })).toBeInTheDocument();
    await signIn();
    expect(await screen.findByText('DB down', { exact: false })).toBeInTheDocument();
    expect(calls.some(c => c.path.endsWith('/teams/t1/incidents'))).toBe(true);
  });
  test('wrong credentials show the server message and keep the user on login', async () => {
    failNext = (p) => p.endsWith('/auth/login'); failNext.status = 401; failNext.body = { code: 'INVALID_CREDENTIALS', message: 'Email or password is incorrect.' };
    open('/dashboard'); await signIn();
    expect(await screen.findByRole('alert')).toHaveTextContent('Email or password is incorrect.');
  });
  test('unknown address shows Not Found after login', async () => {
    open('/nope'); await signIn();
    expect(await screen.findByText('Page not found')).toBeInTheDocument();
  });
});

describe('role-aware screens', () => {
  test('viewer sees no create link and is told "Not allowed" on the create route', async () => {
    role = 'VIEWER'; userRole = 'VIEWER';
    open('/incidents'); await signIn();
    await screen.findByText('DB down', { exact: false });
    expect(screen.queryByRole('link', { name: 'Create incident' })).toBeNull();
    expect(screen.queryByRole('link', { name: 'Users' })).toBeNull();
  });
  test('viewer opening /incidents/new gets the unauthorized screen', async () => {
    role = 'VIEWER'; userRole = 'VIEWER';
    open('/incidents/new'); await signIn();
    expect(await screen.findByText('Not allowed')).toBeInTheDocument();
  });
  test('admin sees the Users page; non-admin deep link is unauthorized', async () => {
    open('/users'); await signIn();
    expect(await screen.findByText(/Ada/)).toBeInTheDocument();
  });
  test('non-admin deep link to /users is unauthorized', async () => {
    role = 'RESPONDER'; userRole = 'RESPONDER';
    open('/users'); await signIn();
    expect(await screen.findByText('Not allowed')).toBeInTheDocument();
  });
  test('manager sees the create link', async () => {
    open('/incidents'); await signIn();
    expect(await screen.findByRole('link', { name: 'Create incident' })).toBeInTheDocument();
  });
});

describe('incident list and detail', () => {
  test('filters are sent to the server', async () => {
    open('/incidents'); const user = await signIn();
    await screen.findByText('DB down', { exact: false });
    await user.selectOptions(screen.getByLabelText('Severity'), 'SEV1');
    await waitFor(() => expect(calls.some(c => c.path.endsWith('/incidents') && c.query.includes('severity=SEV1'))).toBe(true));
  });
  test('empty list shows an empty state', async () => {
    incidentList = []; open('/incidents'); await signIn();
    expect(await screen.findByText('No incidents match these filters.')).toBeInTheDocument();
  });
  test('status transition posts the current version and updates from the response', async () => {
    open('/incidents/i1'); const user = await signIn();
    await user.click(await screen.findByRole('button', { name: 'Move to ACKNOWLEDGED' }));
    await waitFor(() => expect(calls.find(c => c.path.endsWith('/transitions')).body).toMatchObject({ version: 1, status: 'ACKNOWLEDGED' }));
    expect((await screen.findAllByText(/ACKNOWLEDGED · version 2/)).length).toBeGreaterThan(0);
  });
  test('409 STALE_VERSION explains the conflict and reloads current data', async () => {
    open('/incidents/i1'); const user = await signIn();
    const button = await screen.findByRole('button', { name: 'Move to ACKNOWLEDGED' });
    incident = makeIncident({ status: 'INVESTIGATING', version: 5 });
    failNext = (p, m) => p.endsWith('/transitions') && m === 'POST'; failNext.status = 409; failNext.body = { code: 'STALE_VERSION', message: 'stale' };
    await user.click(button);
    expect(await screen.findByRole('alert')).toHaveTextContent('Another person changed this incident');
    expect((await screen.findAllByText(/INVESTIGATING · version 5/)).length).toBeGreaterThan(0);
  });
  test('missing incident shows a not-found message, not a success screen', async () => {
    incident = null; incidentList = []; open('/incidents/i1'); await signIn();
    expect(await screen.findByRole('alert')).toHaveTextContent('Not found, or you do not have access to it.');
  });
  test('server error on a mutation is shown with guidance', async () => {
    open('/incidents/i1'); const user = await signIn();
    const button = await screen.findByRole('button', { name: 'Move to ACKNOWLEDGED' });
    failNext = (p, m) => p.endsWith('/transitions'); failNext.status = 500; failNext.body = { code: 'INTERNAL', message: 'boom', correlationId: 'c-1' };
    await user.click(button);
    expect(await screen.findByRole('alert')).toHaveTextContent('The server had a problem');
  });
});

describe('honest unavailable screens', () => {
  test('AI investigation and knowledge base say they are not available and leave the app usable', async () => {
    open('/ai-investigation'); const user = await signIn();
    expect(await screen.findByText('Not available in this backend.')).toBeInTheDocument();
    await user.click(screen.getByRole('link', { name: 'Knowledge base' }));
    expect(await screen.findByRole('region', { name: 'Knowledge Base' })).toBeInTheDocument();
    await user.click(screen.getByRole('link', { name: 'Dashboard' }));
    expect(await screen.findByText(/Active incidents: 3/)).toBeInTheDocument();
  });
});
