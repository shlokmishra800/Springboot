import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Login() {
  const { login, googleLogin } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const data = await login(email, password);
      navigate(data.user.role === 'ADMIN' ? '/admin' : '/');
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed.');
    } finally {
      setBusy(false);
    }
  };

  const handleGoogleSandbox = async () => {
    setBusy(true);
    try {
      await googleLogin('google.user@passmaster.in', 'Google User');
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || 'Google login failed.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="max-w-md mx-auto px-4 py-12">
      <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-6 space-y-5">
        <div>
          <h1 className="text-2xl font-bold">Sign In to PassMaster</h1>
          <p className="text-xs text-silver-500 mt-1">Demo User: demo@passmaster.in / demo123 • Admin: admin@passmaster.in / admin123</p>
        </div>

        {error && <div className="p-2.5 rounded bg-red-950/60 border border-red-600 text-red-200 text-xs">{error}</div>}

        <form onSubmit={handleSubmit} className="space-y-4 text-xs">
          <div>
            <label className="block font-semibold mb-1">Email</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800"
            />
          </div>
          <div>
            <label className="block font-semibold mb-1">Password</label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800"
            />
          </div>
          <div className="flex justify-end">
            <Link to="/forgot-password" className="text-yellow-600 dark:text-yellow-400 hover:underline">Forgot Password?</Link>
          </div>
          <button disabled={busy} className="w-full py-2.5 rounded bg-yellow-500 text-charcoal-950 font-bold hover:bg-yellow-400">
            {busy ? 'Signing in...' : 'Log In'}
          </button>
        </form>

        <button
          type="button"
          onClick={handleGoogleSandbox}
          className="w-full py-2.5 rounded border border-silver-300 dark:border-charcoal-700 text-xs font-semibold hover:border-yellow-500"
        >
          Continue with Google
        </button>

        <p className="text-center text-xs text-silver-500">
          New to PassMaster? <Link to="/signup" className="text-yellow-600 dark:text-yellow-400 font-semibold">Create Account</Link>
        </p>
      </div>
    </div>
  );
}

