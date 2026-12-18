import { Route, Routes } from 'react-router-dom';
import RequireAuth from './auth/RequireAuth.jsx';
import Layout from './components/Layout.jsx';
import LoginPage from './pages/LoginPage.jsx';
import DashboardPage from './pages/DashboardPage.jsx';
import RequestListPage from './pages/RequestListPage.jsx';
import RequestDetailPage from './pages/RequestDetailPage.jsx';
import RequestFormPage from './pages/RequestFormPage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';
import UsersPage from './pages/UsersPage.jsx';

/** URL -> page. Everything inside <Layout /> needs a login. */
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth><Layout /></RequireAuth>}>
        <Route index element={<DashboardPage />} />
        <Route path="requests" element={<RequestListPage />} />
        <Route path="requests/new" element={<RequireAuth roles={['USER']}><RequestFormPage /></RequireAuth>} />
        <Route path="requests/:id" element={<RequestDetailPage />} />
        <Route path="users" element={<RequireAuth roles={['ADMIN']}><UsersPage /></RequireAuth>} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
