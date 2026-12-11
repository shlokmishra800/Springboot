import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function SignUp() {
  const { signup } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({ name: '', email: '', phone: '', city: 'Mumbai', password: '', referralCode: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      await signup(form);
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || 'Sign up failed.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="max-w-md mx-auto px-4 py-10">
      <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-6 space-y-5">
        <div>
          <h1 className="text-2xl font-bold">Create Account</h1>
          <p className="text-xs text-silver-500 mt-1">Use referral code AARA2026 to earn ₹100 welcome bonus.</p>
        </div>

        {error && <div className="p-2.5 rounded bg-red-950/60 border border-red-600 text-red-200 text-xs">{error}</div>}

        <form onSubmit={handleSubmit} className="space-y-3 text-xs">
          <input required placeholder="Full Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })}
            className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
          <input required type="email" placeholder="Email Address" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })}
            className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
          <input required placeholder="Phone Number" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })}
            className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
          <select value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })}
            className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800">
            <option value="Mumbai">Mumbai</option>
            <option value="Bengaluru">Bengaluru</option>
            <option value="Delhi">Delhi</option>
            <option value="Pune">Pune</option>
          </select>
          <input required type="password" placeholder="Password (min 6 chars)" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })}
            className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
          <input placeholder="Referral Code (optional)" value={form.referralCode} onChange={(e) => setForm({ ...form, referralCode: e.target.value })}
            className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />

          <button disabled={busy} className="w-full py-2.5 rounded bg-yellow-500 text-charcoal-950 font-bold hover:bg-yellow-400">
            {busy ? 'Creating Account...' : 'Sign Up'}
          </button>
        </form>

        <p className="text-center text-xs text-silver-500">
          Already registered? <Link to="/login" className="text-yellow-600 dark:text-yellow-400 font-semibold">Log In</Link>
        </p>
      </div>
    </div>
  );
}

