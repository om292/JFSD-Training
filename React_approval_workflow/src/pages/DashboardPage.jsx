import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { requests } from '../api/endpoints.js';
import { useAuth } from '../auth/AuthContext.jsx';

const STATUSES = ['DRAFT', 'PENDING', 'ESCALATED', 'APPROVED', 'REJECTED', 'CLOSED'];

/** Counts for the caller's scope: USER own · REVIEWER assigned · ADMIN all (the backend decides). */
export default function DashboardPage() {
  const { user } = useAuth();
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    requests.summary()
      .then((res) => setSummary(res.data))
      .catch((err) => setError(err.message));
  }, []);

  if (error) return <p className="error">{error}</p>;
  if (!summary) return <p className="muted">Loading…</p>;

  return (
    <section>
      <h1>Welcome, {user.name}</h1>
      <div className="tiles">
        <div className="tile"><b>{summary.total}</b>requests</div>
        <div className="tile warn"><b>{summary.breached}</b>SLA breached</div>
        {STATUSES.map((s) => (
          <Link key={s} className="tile" to={`/requests?status=${s}`}>
            <b>{summary.byStatus[s] ?? 0}</b>{s}
          </Link>
        ))}
      </div>
    </section>
  );
}
