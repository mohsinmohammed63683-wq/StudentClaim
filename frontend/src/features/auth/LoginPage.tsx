import { useState, type FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { ApiError, loginStudent, registerStudent } from '../../lib/api';
import { useAuth } from './AuthContext';

type AuthMode = 'login' | 'register';

export function LoginPage() {
  const { user, loading, setUser } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState<AuthMode>('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (!loading && user) {
    return <Navigate to={user.onboardingComplete ? '/dashboard' : '/onboarding'} replace />;
  }

  function switchMode(nextMode: AuthMode) {
    setMode(nextMode);
    setError(null);
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);

    if (mode === 'register' && fullName.trim().length < 2) {
      setError('Full name must be at least 2 characters.');
      return;
    }
    if (!email.trim()) {
      setError('Email is required.');
      return;
    }
    if (mode === 'register' && password.length < 8) {
      setError('Password must be at least 8 characters.');
      return;
    }
    if (mode === 'login' && !password) {
      setError('Password is required.');
      return;
    }

    setSubmitting(true);
    try {
      const authenticatedUser =
        mode === 'register'
          ? await registerStudent({ fullName: fullName.trim(), email: email.trim(), password })
          : await loginStudent({ email: email.trim(), password });
      setUser(authenticatedUser);
      navigate(authenticatedUser.onboardingComplete ? '/dashboard' : '/onboarding', {
        replace: true,
      });
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError('Unable to reach the backend. Make sure the server is running on port 4000.');
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="page auth-page">
      <div className="card auth-card">
        <div className="header">
          <span className="badge">Step 1 of 3</span>
          <h1>{mode === 'login' ? 'Student Sign In' : 'Create Student Account'}</h1>
          <p className="muted">
            Karnataka B.E. / B.Tech scholarship discovery and eligibility portal.
          </p>
        </div>

        <div className="tab-row" role="tablist" aria-label="Authentication mode">
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'login'}
            className={`tab-btn ${mode === 'login' ? 'tab-btn-active' : ''}`}
            onClick={() => switchMode('login')}
          >
            Login
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'register'}
            className={`tab-btn ${mode === 'register' ? 'tab-btn-active' : ''}`}
            onClick={() => switchMode('register')}
          >
            Register
          </button>
        </div>

        <form className="auth-form" onSubmit={handleSubmit} noValidate>
          {mode === 'register' && (
            <label className="field">
              <span>Full Name</span>
              <input
                type="text"
                autoComplete="name"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="e.g., Asha Rao"
                required
              />
            </label>
          )}

          <label className="field">
            <span>Email Address</span>
            <input
              type="email"
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="student@example.edu"
              required
            />
          </label>

          <label className="field">
            <span>Password</span>
            <input
              type="password"
              autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder={mode === 'register' ? 'Minimum 8 characters' : 'Enter your password'}
              required
              minLength={mode === 'register' ? 8 : undefined}
              maxLength={72}
            />
          </label>

          {error && (
            <div className="alert-error" role="alert">
              {error}
            </div>
          )}

          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting
              ? mode === 'login'
                ? 'Signing in…'
                : 'Creating account…'
              : mode === 'login'
                ? 'Sign In'
                : 'Create Account'}
          </button>
        </form>

        <p className="auth-footer muted">
          <Link to="/dashboard">Back to dashboard overview</Link>
        </p>
        <p className="auth-note">
          Dev mode: accounts and sessions are stored in memory and reset when the backend restarts.
        </p>
      </div>
    </main>
  );
}
