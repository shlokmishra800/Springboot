import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function ResaleMarketplace() {
  const { user, refreshProfile } = useAuth();
  const navigate = useNavigate();
  const [listings, setListings] = useState([]);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = () => api.get('/resale').then((r) => setListings(r.data)).catch(() => {});

  useEffect(() => {
    load();
  }, []);

  const handleBuy = async (id) => {
    if (!user) return navigate('/login');
    setErr('');
    setMsg('');
    try {
      const res = await api.post(`/resale/${id}/buy`);
      setMsg(`Purchased resale ticket ${res.data.bookingCode}! Check My Bookings.`);
      load();
      refreshProfile();
    } catch (e) {
      setErr(e.response?.data?.message || 'Could not purchase listing.');
    }
  };

  return (
    <div className="max-w-6xl mx-auto px-3 sm:px-6 py-5 sm:py-8 space-y-5 sm:space-y-6">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold">Verified Ticket Resale Marketplace</h1>
        <p className="text-xs text-silver-500 mt-1">Buy genuine user-resold tickets at capped fair prices with fresh QR regeneration.</p>
      </div>

      {msg && <div className="p-3 rounded bg-brown-900 border border-yellow-500 text-yellow-300 text-xs">{msg}</div>}
      {err && <div className="p-3 rounded bg-red-950/60 border border-red-600 text-red-200 text-xs">{err}</div>}

      {listings.length === 0 ? (
        <div className="p-8 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 text-center text-sm text-silver-500">
          No resale tickets listed right now. You can list any confirmed unused ticket from My Bookings.
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 sm:gap-6">
          {listings.map((item) => (
            <div key={item.id} className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-5 space-y-3 text-xs">
              <span className="font-bold text-yellow-600 dark:text-yellow-400">{item.tierName} • {item.seatLabels}</span>
              <h3 className="font-bold text-base">{item.eventTitle}</h3>
              <p className="text-silver-500">{item.venue}, {item.city}</p>
              <p>Seller: <strong>{item.sellerName}</strong></p>
              <div className="flex justify-between items-center pt-2 border-t border-silver-200 dark:border-charcoal-800">
                <div>
                  <span className="text-base font-extrabold">₹{item.resalePrice}</span>
                  <span className="text-silver-500 line-through ml-1.5">₹{item.originalPrice}</span>
                </div>
                <button onClick={() => handleBuy(item.id)} className="px-4 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold">
                  Buy Ticket
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

