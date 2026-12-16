import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './AuthContext.jsx';

/**
 * Not logged in -> login page. Wrong role -> a friendly message.
 * This only keeps the UI clean: the backend checks every call again.
 */
export default function RequireAuth({ roles, children }) {
  const { user, loading } = useAuth();
  const location = useLocation();

  if (loading) return <p className="muted">Checking your session…</p>;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  if (roles && !roles.includes(user.role)) {
    return <p className="card">This page is for {roles.join(' / ')} only.</p>;
  }
  return children;
}
