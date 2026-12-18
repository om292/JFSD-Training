import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { requests } from '../api/endpoints.js';
import { useAuth } from '../auth/AuthContext.jsx';

const STATUSES = ['DRAFT', 'PENDING', 'ESCALATED', 'APPROVED', 'REJECTED', 'CLOSED'];

export default function DashboardPage() {
  const { user } = useAuth();
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    requests.search({ page: 0, size: 100 })
      .then((res) => {
        const rows = res.data?.content ?? [];
        const byStatus = Object.fromEntries(STATUSES.map((status) => [
          status, rows.filter((item) => item.status === status).length,
        ]));
        setSummary({ total: res.data?.totalElements ?? rows.length, byStatus, breached: rows.filter((item) => item.sla?.breached).length });
      })
      .catch((err) => setError(err.message));
  }, []);

  if (error) return <p className="error" role="alert">{error}</p>;
  if (!summary) return <p className="muted">Loading…</p>;

  return (
    <section>
      <h1>Welcome, {user.name}</h1>
      <div className="tiles">
        <div className="tile"><b>{summary.total}</b>requests</div>
        <div className="tile warn"><b>{summary.breached}</b>SLA breached (loaded page)</div>
        {STATUSES.map((status) => (
          <Link key={status} className="tile" to={`/requests?status=${status}`}>
            <b>{summary.byStatus[status] ?? 0}</b>{status}
          </Link>
        ))}
      </div>
      <p className="muted">Status counts are calculated from the first page returned by the API.</p>
    </section>
  );
}
