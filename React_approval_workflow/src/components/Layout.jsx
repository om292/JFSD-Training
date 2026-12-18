import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';

/** The frame around every page after login. <Outlet /> is where the child route renders. */
export default function Layout() {
  const { user, logout } = useAuth();
  return (
    <>
      <header className="topbar">
        <strong>Approval Workflow</strong>
        <nav>
          <NavLink to="/" end>Dashboard</NavLink>
          <NavLink to="/requests">Requests</NavLink>
          {user.role === 'USER' && <NavLink to="/requests/new">New request</NavLink>}
          {user.role === 'ADMIN' && <NavLink to="/users">Users</NavLink>}
        </nav>
        <span className="who">
          {user.name} · {user.role}
          <button type="button" onClick={logout}>Log out</button>
        </span>
      </header>
      <main className="page">
        <Outlet />
      </main>
    </>
  );
}
