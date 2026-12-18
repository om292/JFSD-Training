import { useEffect, useState } from 'react';
import { auth } from '../api/endpoints.js';

export default function UsersPage() {
  const [users, setUsers] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState('');
  const [error, setError] = useState('');

  async function loadUsers(nextPage = page) {
    setLoading(true);
    setError('');
    try {
      const response = await auth.users({ page: nextPage, size: 20 });
      setUsers(response.data?.content ?? []);
      setPage(response.data?.page ?? nextPage);
      setTotalPages(response.data?.totalPages ?? 0);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { loadUsers(0); }, []);

  async function toggleActive(user) {
    setBusyId(user.id);
    setError('');
    try {
      await auth.setUserActive(user.id, !user.active);
      await loadUsers(page);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId('');
    }
  }

  return (
    <section>
      <h1>Users</h1>
      <p className="muted">Administrator view of registered accounts. Password hashes are never returned by the API.</p>
      {error && <p className="error" role="alert">{error}</p>}
      {loading ? <p className="muted">Loading users…</p> : (
        <>
          {users.length === 0 ? <p className="card">No users found.</p> : (
            <table>
              <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Active</th><th>Open requests</th><th>Action</th></tr></thead>
              <tbody>
                {users.map((user) => (
                  <tr key={user.id}>
                    <td>{user.name}</td>
                    <td>{user.email}</td>
                    <td>{user.role}</td>
                    <td>{user.active ? 'Active' : 'Inactive'}</td>
                    <td>{user.activeRequestCount ?? 0}</td>
                    <td>
                      <button type="button" disabled={busyId === user.id || user.role === 'ADMIN'}
                        onClick={() => toggleActive(user)}>
                        {user.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <div className="pagination">
            <button type="button" disabled={page <= 0 || loading} onClick={() => loadUsers(page - 1)}>Previous</button>
            <span>Page {totalPages === 0 ? 0 : page + 1} of {totalPages}</span>
            <button type="button" disabled={page + 1 >= totalPages || loading} onClick={() => loadUsers(page + 1)}>Next</button>
          </div>
        </>
      )}
    </section>
  );
}
