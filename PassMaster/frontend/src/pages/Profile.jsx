import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function Profile() {
  const { user, setUser } = useAuth();
  const [form, setForm] = useState({ name: '', phone: '', city: 'Mumbai', interests: '', preferredLanguage: 'en' });
  const [wishlist, setWishlist] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [msg, setMsg] = useState('');

  useEffect(() => {
    if (user) {
      setForm({
        name: user.name || '',
        phone: user.phone || '',
        city: user.city || 'Mumbai',
        interests: user.interests || '',
        preferredLanguage: user.preferredLanguage || 'en',
      });
      api.get('/events/wishlist').then((r) => setWishlist(r.data)).catch(() => {});
      api.get('/events/price-alerts').then((r) => setAlerts(r.data)).catch(() => {});
    }
  }, [user]);

  const handleSave = async (e) => {
    e.preventDefault();
    const res = await api.put('/user/profile', form);
    setUser(res.data);
    setMsg('Profile updated successfully!');
  };

  return (
    <div className="max-w-5xl mx-auto px-3 sm:px-6 py-5 sm:py-8 space-y-6 sm:space-y-8">
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 text-xs">
        <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
          <p className="text-silver-500">Wallet Balance</p>
          <p className="text-2xl font-extrabold text-yellow-600 dark:text-yellow-400">₹{Math.round(user?.walletBalance || 0)}</p>
        </div>
        <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
          <p className="text-silver-500">Reward Points</p>
          <p className="text-2xl font-extrabold">{user?.rewardPoints || 0} pts</p>
        </div>
        <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
          <p className="text-silver-500">Your Referral Code (Invite & Earn ₹100)</p>
          <p className="text-xl font-extrabold text-yellow-600 dark:text-yellow-400">{user?.referralCode}</p>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <form onSubmit={handleSave} className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-6 space-y-4 text-xs">
          <h2 className="text-lg font-bold">Profile Settings</h2>
          {msg && <div className="p-2.5 rounded bg-brown-900 border border-yellow-500 text-yellow-300">{msg}</div>}
          <div>
            <label className="block font-semibold mb-1">Full Name</label>
            <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })}
              className="w-full px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
          </div>
          <div>
            <label className="block font-semibold mb-1">Phone</label>
            <input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })}
              className="w-full px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
          </div>
          <div>
            <label className="block font-semibold mb-1">City</label>
            <select value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })}
              className="w-full px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800">
              <option value="Mumbai">Mumbai</option>
              <option value="Bengaluru">Bengaluru</option>
              <option value="Delhi">Delhi</option>
              <option value="Pune">Pune</option>
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1">Favorite Categories (for AI Recommendations)</label>
            <input value={form.interests} onChange={(e) => setForm({ ...form, interests: e.target.value })}
              placeholder="Sports,Concert,Comedy"
              className="w-full px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
          </div>
          <button className="px-5 py-2.5 rounded bg-yellow-500 text-charcoal-950 font-bold">Save Changes</button>
        </form>

        <div className="space-y-6 text-xs">
          <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-5 space-y-3">
            <h3 className="font-bold text-base">Wishlist ({wishlist.length})</h3>
            {wishlist.length === 0 ? <p className="text-silver-500">No saved events yet.</p> : (
              <div className="space-y-2">
                {wishlist.map((ev) => (
                  <Link key={ev.id} to={`/events/${ev.id}`} className="block p-2.5 rounded border border-silver-200 dark:border-charcoal-800 hover:border-yellow-500">
                    <strong>{ev.title}</strong> — ₹{Math.round(ev.effectiveBasePrice)} ({ev.city})
                  </Link>
                ))}
              </div>
            )}
          </div>

          <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-5 space-y-3">
            <h3 className="font-bold text-base">Price Drop Alerts ({alerts.length})</h3>
            {alerts.length === 0 ? <p className="text-silver-500">No active price alerts.</p> : (
              <div className="space-y-2">
                {alerts.map((a) => (
                  <div key={a.id} className="p-2.5 rounded border border-silver-200 dark:border-charcoal-800 flex justify-between">
                    <span>{a.eventTitle} (Target: ₹{a.targetPrice})</span>
                    <span className={a.triggered ? 'text-green-500 font-bold' : 'text-yellow-500'}>
                      {a.triggered ? 'TRIGGERED' : `Current ₹${a.currentPrice}`}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

