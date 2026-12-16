import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { requests } from '../api/endpoints.js';
import StatusBadge from '../components/StatusBadge.jsx';
import Pagination from '../components/Pagination.jsx';

const STATUSES = ['DRAFT', 'PENDING', 'ESCALATED', 'APPROVED', 'REJECTED', 'CLOSED'];
const SORTS = { 'createdAt,desc': 'Newest first', 'createdAt,asc': 'Oldest first', 'sla.dueAt,asc': 'SLA due soonest', 'title,asc': 'Title A–Z' };

/** URL ?query -> API parameters. Missing values are left out, so the backend uses its defaults. */
function toQuery(params) {
  return {
    q: params.get('q') || undefined,
    status: params.get('status') || undefined,
    sort: params.get('sort') ?? 'createdAt,desc',
    page: Number(params.get('page') ?? 0),
    size: 5,
  };
}

/**
 * The filters live in the URL (?q=laptop&status=PENDING&page=1): refresh, back button and
 * shared links all keep them. Every change of the URL loads the page again from the API.
 */
export default function RequestListPage() {
  const [params, setParams] = useSearchParams();
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [q, setQ] = useState(params.get('q') ?? '');

  const query = toQuery(params);

  useEffect(() => {
    let ignore = false;                     // a newer request may finish first: ignore the old one
    setError('');
    requests.search(toQuery(params))
      .then((res) => { if (!ignore) setResult(res.data); })
      .catch((err) => { if (!ignore) setError(err.message); });
    return () => { ignore = true; };        // cleanup: runs before the next effect
  }, [params]);                             // run again whenever the URL's ?query changes

  function update(changes) {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([key, value]) => (value === '' || value == null ? next.delete(key) : next.set(key, value)));
    if (!('page' in changes)) next.delete('page');   // a new filter starts at page 0
    setParams(next);
  }

  return (
    <section>
      <h1>Requests</h1>
      <form className="filters" onSubmit={(e) => { e.preventDefault(); update({ q: q.trim() }); }}>
        <input aria-label="Search" placeholder="Search title, description, number" value={q} onChange={(e) => setQ(e.target.value)} />
        <select aria-label="Status" value={params.get('status') ?? ''} onChange={(e) => update({ status: e.target.value })}>
          <option value="">All statuses</option>
          {STATUSES.map((s) => <option key={s}>{s}</option>)}
        </select>
        <select aria-label="Sort" value={query.sort} onChange={(e) => update({ sort: e.target.value })}>
          {Object.entries(SORTS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
        <button type="submit">Search</button>
      </form>

      {error && <p className="error">{error}</p>}
      {!result && !error && <p className="muted">Loading…</p>}
      {result && result.content.length === 0 && <p className="card">No requests match these filters.</p>}
      {result && result.content.length > 0 && (
        <table>
          <thead>
            <tr><th>Number</th><th>Title</th><th>Priority</th><th>Status</th><th>Created by</th></tr>
          </thead>
          <tbody>
            {result.content.map((r) => (
              <tr key={r.id}>
                <td><Link to={`/requests/${r.id}`}>{r.requestNo}</Link></td>
                <td>{r.title}</td>
                <td>{r.priority}</td>
                <td><StatusBadge status={r.status} />{r.sla?.breached && <span className="breached"> SLA breached</span>}</td>
                <td>{r.createdBy.name}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {result && <Pagination {...result} onPage={(page) => update({ page })} />}
    </section>
  );
}
