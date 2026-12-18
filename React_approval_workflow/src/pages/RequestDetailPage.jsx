import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { requests } from '../api/endpoints.js';
import StatusBadge from '../components/StatusBadge.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

const LABELS = { SUBMIT: 'Submit', APPROVE: 'Approve', REJECT: 'Reject', CLOSE: 'Close', ARCHIVE: 'Archive', DELETE: 'Delete' };

/**
 * The buttons come from allowedActions in the API response (Stage 6): the backend decides what
 * this user may do in this state. The UI never repeats the workflow rules.
 */
export default function RequestDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const [request, setRequest] = useState(null);
  const [error, setError] = useState('');
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    requests.get(id).then((res) => setRequest(res.data)).catch((err) => setError(err.message));
  }, [id]);

  async function run(action) {
    setBusy(true);
    setError('');
    try {
      if (action === 'DELETE') {
        await requests.remove(id);
        navigate('/requests', { replace: true });
        return;
      }
      const call = {
        SUBMIT: () => requests.submit(id),
        APPROVE: () => requests.approve(id, reason),
        REJECT: () => requests.reject(id, reason),
        CLOSE: () => requests.close(id),
        ARCHIVE: () => requests.archive(id),
      }[action];
      const res = await call();
      setRequest(res.data);            // the response is the updated request, with new allowedActions
      setReason('');
    } catch (err) {
      setError(err.errors?.reason ?? err.message);   // e.g. 400 "Rejection reason is mandatory", 409 ...
    } finally {
      setBusy(false);
    }
  }

  if (!request) return error ? <p className="error">{error}</p> : <p className="muted">Loading…</p>;

  // Stage 5 response DTO does not contain allowedActions. Derive visible actions from
  // the documented Stage 5 status/role rules; the backend remains the authority.
  const isOwner = request.createdBy?.userId === user.id;
  const isAdmin = user.role === 'ADMIN';
  const canReview = isAdmin || user.role === 'REVIEWER';
  const actions = [];
  if (request.status === 'DRAFT' && isOwner) actions.push('SUBMIT', 'DELETE');
  if (['PENDING', 'ESCALATED'].includes(request.status) && canReview) actions.push('APPROVE', 'REJECT');
  if (['APPROVED', 'REJECTED'].includes(request.status) && isAdmin) actions.push('CLOSE');
  if (request.status === 'CLOSED' && isAdmin) actions.push('ARCHIVE');
  const needsReason = actions.includes('APPROVE') || actions.includes('REJECT');

  return (
    <section>
      <p><Link to="/requests">← Back to the list</Link></p>
      <h1>{request.requestNo} · {request.title} <StatusBadge status={request.status} /></h1>
      <p>{request.description}</p>
      <dl className="facts">
        <dt>Priority</dt><dd>{request.priority}</dd>
        <dt>Category</dt><dd>{request.category}</dd>
        <dt>Created by</dt><dd>{request.createdBy?.name ?? '—'}</dd>
        <dt>Reviewer</dt><dd>{request.assignedReviewer?.name ?? '—'}</dd>
        <dt>SLA due</dt><dd>{request.sla?.dueAt ? new Date(request.sla.dueAt).toLocaleString() : '—'}
          {request.sla?.breached && <span className="breached"> breached</span>}</dd>
        {request.decision && (<><dt>Decision</dt><dd>{request.decision.outcome} by {request.decision.by?.name ?? '—'}{request.decision.reason && ` — “${request.decision.reason}”`}</dd></>)}
      </dl>

      {actions.length === 0 ? (
        <p className="card muted">No actions available for you on this request (read-only).</p>
      ) : (
        <div className="card actions">
          {needsReason && (
            <label>Reason (required to reject)
              <textarea value={reason} onChange={(e) => setReason(e.target.value)} rows={2} />
            </label>
          )}
          {actions.map((a) => (
            <button key={a} type="button" disabled={busy} className={a === 'REJECT' || a === 'DELETE' ? 'danger' : ''}
              onClick={() => run(a)}>{LABELS[a]}</button>
          ))}
        </div>
      )}
      {error && <p className="error" role="alert">{error}</p>}

      <h2>History</h2>
      <ol className="history">
        {(request.history ?? []).map((h, i) => (
          <li key={i}>
            <b>{h.action}</b> {h.fromStatus && `${h.fromStatus} → `}{h.toStatus} · {h.performedBy?.name} · {new Date(h.at).toLocaleString()}
            {h.remarks && <> · “{h.remarks}”</>}
          </li>
        ))}
      </ol>
    </section>
  );
}
