import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { request } from './api';

export function Unavailable({ title, reason, needs }) {
  return <section className="card" role="region" aria-label={title}><h2>{title}</h2>
    <p role="status">Not available in this backend.</p><p>{reason}</p>
    {needs && <p>Needed before this screen can work: <code>{needs}</code></p>}
    <p>The rest of IncidentOps is unaffected.</p></section>;
}
export const KnowledgeBase = () => <Unavailable title="Knowledge Base"
  reason="This repository has no knowledge ingestion, versioning or retrieval API, so nothing can be uploaded or searched. No fake data is shown."
  needs="POST /teams/{id}/knowledge/sources, GET /teams/{id}/knowledge/search"/>;
export const AiInvestigation = () => <Unavailable title="AI Investigation"
  reason="No AI investigation endpoint exists, so there are no sources, confidence or advisory actions to show. AI is effectively disabled; incidents, alerts, SLA and notifications work without it."
  needs="POST /teams/{id}/incidents/{id}/ai-investigations"/>;
export const AuditLogs = () => <Unavailable title="Audit logs"
  reason="Audit evidence is only exposed per incident. Open an incident to read its audit entries; there is no team-wide audit list API."
  needs="GET /teams/{id}/audit"/>;
export const Unauthorized = () => <section className="card"><h2>Not allowed</h2>
  <p role="alert">Your role does not permit this page. The server enforces this regardless of what the interface shows.</p><Link to="/dashboard">Back to dashboard</Link></section>;
export const NotFound = () => <section className="card"><h2>Page not found</h2><p role="alert">This address does not exist.</p><Link to="/dashboard">Back to dashboard</Link></section>;

export function Dashboard({ summary, role, team }) {
  if (!team) return <p>Choose a team.</p>;
  if (!summary) return <p role="status">Loading dashboard…</p>;
  return <section className="card"><h2>Dashboard</h2><p>Your role in this team: <strong>{role}</strong></p>
    <ul><li>Active incidents: {summary.active}</li><li>Total incidents: {summary.total}</li>
      <li>Overdue or late SLA targets: {summary.breachedTargets}</li></ul>
    <p>As of {new Date(summary.generatedAt).toLocaleTimeString()} (cached up to 10 seconds).</p>
    <Link to="/incidents">Open incidents</Link></section>;
}

export function Teams({ teams, team, token }) {
  const [members, setMembers] = useState(null), [error, setError] = useState(null);
  useEffect(() => { let on = true; setMembers(null); setError(null);
    if (team) request(`/teams/${team}/members?page=0&size=100`, token).then(r => on && setMembers(r.items)).catch(e => on && setError(e));
    return () => { on = false; }; }, [team, token]);
  return <section className="card"><h2>Teams</h2>
    {!teams.length && <p>No teams are available for this account.</p>}
    <ul>{teams.map(t => <li key={t.id}>{t.name} — {t.role}{t.id === team ? ' (selected)' : ''}</li>)}</ul>
    <h3>Members of the selected team</h3>
    {error && <p role="alert" className="error">{error.status === 403 ? 'Your role does not allow reading members.' : error.message}</p>}
    {!members && !error && <p role="status">Loading members…</p>}
    {members && !members.length && <p>No members.</p>}
    {members && <ul>{members.map(m => <li key={m.userId}>{m.displayName} — {m.role}</li>)}</ul>}</section>;
}

export function Users({ token }) {
  const [page, setPage] = useState(0), [data, setData] = useState(null), [error, setError] = useState(null);
  useEffect(() => { let on = true; setError(null);
    request(`/users?page=${page}&size=20`, token).then(r => on && setData(r)).catch(e => on && setError(e));
    return () => { on = false; }; }, [page, token]);
  if (error) return error.status === 403 ? <Unauthorized/> : <p role="alert" className="error">{error.message}</p>;
  if (!data) return <p role="status">Loading users…</p>;
  return <section className="card"><h2>Users</h2>{!data.items.length && <p>No users.</p>}
    <ul>{data.items.map(u => <li key={u.id}>{u.displayName} · {u.email} · {u.role}{u.enabled ? '' : ' · disabled'}</li>)}</ul>
    <div className="pagination"><button disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
      <span>Page {page + 1} of {Math.max(data.totalPages, 1)}</span>
      <button disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Next</button></div></section>;
}

export function NotificationsPage({ children, count }) {
  return <section><h2>Notifications</h2>{!count && <p>No notifications yet.</p>}{children}</section>;
}
