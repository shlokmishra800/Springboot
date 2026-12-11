import { useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../services/api';

export default function ForgotPassword() {
  const [step, setStep] = useState(1);
  const [email, setEmail] = useState('');
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const handleRequestCode = async (e) => {
    e.preventDefault();
    setErr('');
    try {
      const res = await api.post('/auth/forgot-password', { email });
      setMsg(`${res.data.message} Demo Code: ${res.data.demoResetCode}`);
      setToken(res.data.demoResetCode);
      setStep(2);
    } catch (e2) {
      setErr(e2.response?.data?.message || 'Request failed.');
    }
  };

  const handleReset = async (e) => {
    e.preventDefault();
    setErr('');
    try {
      const res = await api.post('/auth/reset-password', { email, token, newPassword });
      setMsg(res.data.message);
      setStep(3);
    } catch (e2) {
      setErr(e2.response?.data?.message || 'Reset failed.');
    }
  };

  return (
    <div className="max-w-md mx-auto px-4 py-12">
      <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-6 space-y-4 text-xs">
        <h1 className="text-xl font-bold">Reset Password</h1>
        {msg && <div className="p-2.5 rounded bg-brown-900 border border-yellow-500 text-yellow-300">{msg}</div>}
        {err && <div className="p-2.5 rounded bg-red-950/60 border border-red-600 text-red-200">{err}</div>}

        {step === 1 && (
          <form onSubmit={handleRequestCode} className="space-y-3">
            <input required type="email" placeholder="Registered email" value={email} onChange={(e) => setEmail(e.target.value)}
              className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <button className="w-full py-2.5 rounded bg-yellow-500 text-charcoal-950 font-bold">Send Reset Code</button>
          </form>
        )}

        {step === 2 && (
          <form onSubmit={handleReset} className="space-y-3">
            <input required placeholder="6-digit Reset Code" value={token} onChange={(e) => setToken(e.target.value)}
              className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <input required type="password" placeholder="New Password (min 6 chars)" value={newPassword} onChange={(e) => setNewPassword(e.target.value)}
              className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <button className="w-full py-2.5 rounded bg-yellow-500 text-charcoal-950 font-bold">Reset Password</button>
          </form>
        )}

        {step === 3 && (
          <Link to="/login" className="block text-center py-2.5 rounded bg-yellow-500 text-charcoal-950 font-bold">Back to Login</Link>
        )}
      </div>
    </div>
  );
}

