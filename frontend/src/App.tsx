import type { ReactNode } from 'react';
import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './auth';
import DashboardPage from './pages/DashboardPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import MyBookingsPage from './pages/MyBookingsPage';
import AdminPage from './pages/AdminPage';

// App renders the nav + routes but not the Router itself: main.tsx supplies
// BrowserRouter in the real app, tests supply MemoryRouter.

function NavBar() {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/login');
  }

  return (
    <header className="bg-slate-900 text-white">
      <nav className="mx-auto flex w-full max-w-5xl flex-wrap items-center gap-x-5 gap-y-2 px-4 py-3">
        <Link to="/" className="font-bold">
          Event Tickets
        </Link>
        {user ? (
          <>
            <Link to="/" className="text-sm hover:underline">
              Events
            </Link>
            <Link to="/my-bookings" className="text-sm hover:underline">
              My Bookings
            </Link>
            {isAdmin && (
              <Link to="/admin" className="text-sm hover:underline">
                Admin
              </Link>
            )}
            <span className="ml-auto text-sm text-slate-300">
              {user.email} ({user.role})
            </span>
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-md bg-white/10 px-3 py-1.5 text-sm font-medium hover:bg-white/20"
            >
              Logout
            </button>
          </>
        ) : (
          <span className="ml-auto flex gap-4">
            <Link to="/login" className="text-sm hover:underline">
              Login
            </Link>
            <Link to="/register" className="text-sm hover:underline">
              Register
            </Link>
          </span>
        )}
      </nav>
    </header>
  );
}

/** Route guard: unauthenticated visitors are sent to /login. */
function ProtectedRoute({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

/** Admin guard: login required, and non-admins are sent back to the dashboard. */
function AdminRoute({ children }: { children: ReactNode }) {
  const { user, isAdmin } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (!isAdmin) return <Navigate to="/" replace />;
  return <>{children}</>;
}

export default function App() {
  return (
    <AuthProvider>
      <NavBar />
      <Routes>
        <Route
          path="/"
          element={
            <ProtectedRoute>
              <DashboardPage />
            </ProtectedRoute>
          }
        />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route
          path="/my-bookings"
          element={
            <ProtectedRoute>
              <MyBookingsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin"
          element={
            <AdminRoute>
              <AdminPage />
            </AdminRoute>
          }
        />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AuthProvider>
  );
}
