import { useState } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';

/** A controlled form: React state holds the input values, onSubmit sends them to the API. */
export default function LoginPage() {
  const { user, login } = useAuth();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  // Logged in (now or already): go back to the page that sent us here, or to the dashboard.
  if (user) return <Navigate to={location.state?.from ?? '/'} replace />;

  function handleChange(event) {
    const { name, value } = event.target;
    setForm((prev) => ({ ...prev, [name]: value }));   // immutable update
  }

  async function handleSubmit(event) {
    event.preventDefault();                            // no full page reload
    setBusy(true);
    setError('');
    try {
      await login(form.email, form.password);   // sets user -> this page re-renders -> <Navigate>
    } catch (err) {
      setError(err.message);                           // "Invalid email or password"
      setBusy(false);
    }
  }

  return (
    <main className="login">
      <form className="card" onSubmit={handleSubmit}>
        <h1>Sign in</h1>
        <label>
          Email
          <input name="email" type="email" value={form.email} onChange={handleChange} required />
        </label>
        <label>
          Password
          <input name="password" type="password" value={form.password} onChange={handleChange} required />
        </label>
        {error && <p className="error" role="alert">{error}</p>}
        <button type="submit" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'}</button>
        <p className="muted">Sample users: asha@approvalflow.test, ravi.reviewer@approvalflow.test,
          admin@approvalflow.test — password Password@123</p>
      </form>
    </main>
  );
}
