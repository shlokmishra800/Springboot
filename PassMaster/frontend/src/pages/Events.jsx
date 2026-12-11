import { useEffect, useState } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import api from '../services/api';
import EventCard from '../components/EventCard';
import { useAuth } from '../context/AuthContext';

const CATEGORIES = ['ALL', 'Sports', 'Concert', 'Comedy', 'Tech', 'Theater', 'Movie'];
const CITIES = ['ALL', 'Mumbai', 'Bengaluru', 'Delhi', 'Pune'];

export default function Events() {
  const [searchParams] = useSearchParams();
  const { user } = useAuth();
  const navigate = useNavigate();

  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [wishlistIds, setWishlistIds] = useState([]);

  const [query, setQuery] = useState(searchParams.get('query') || '');
  const [category, setCategory] = useState('ALL');
  const [city, setCity] = useState('ALL');
  const [date, setDate] = useState('');
  const [maxPrice, setMaxPrice] = useState('');
  const [sortBy, setSortBy] = useState('popular');
  const [accessibleOnly, setAccessibleOnly] = useState(false);
  const [availableOnly, setAvailableOnly] = useState(false);
  const [nearbyOnly, setNearbyOnly] = useState(false);
  const [weekendOnly, setWeekendOnly] = useState(false);
  const [lastMinuteOnly, setLastMinuteOnly] = useState(false);
  const [groupOnly, setGroupOnly] = useState(false);

  const loadEvents = async () => {
    setLoading(true);
    try {
      const params = {
        query: query || undefined,
        category,
        city,
        date: date || undefined,
        maxPrice: maxPrice || undefined,
        sortBy,
        accessibleOnly: accessibleOnly || undefined,
        availableOnly: availableOnly || undefined,
        nearbyOnly: nearbyOnly || undefined,
        weekendOnly: weekendOnly || undefined,
        lastMinuteOnly: lastMinuteOnly || undefined,
        groupOnly: groupOnly || undefined,
      };
      const res = await api.get('/events', { params });
      setEvents(res.data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadEvents();
  }, [category, city, date, sortBy, accessibleOnly, availableOnly, nearbyOnly, weekendOnly, lastMinuteOnly, groupOnly]);

  useEffect(() => {
    if (user) {
      api.get('/events/wishlist').then((r) => setWishlistIds(r.data.map((e) => e.id))).catch(() => {});
    }
  }, [user]);

  const toggleWishlist = async (eventId) => {
    if (!user) return navigate('/login');
    const res = await api.post(`/events/${eventId}/wishlist`);
    setWishlistIds((prev) => res.data.wishlisted ? [...prev, eventId] : prev.filter((id) => id !== eventId));
  };

  return (
    <div className="max-w-7xl mx-auto px-3 sm:px-6 py-5 sm:py-8 space-y-5 sm:space-y-6">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold">Explore Events</h1>
        <p className="text-xs text-silver-500 mt-1">Search by name, city, date, price, accessibility, and live availability.</p>
      </div>

      {/* Filters Box */}
      <div className="rounded-lg border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-3.5 sm:p-4 space-y-4">
        <form onSubmit={(e) => { e.preventDefault(); loadEvents(); }} className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-2.5 sm:gap-3">
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Event, venue, or city..."
            className="sm:col-span-2 lg:col-span-2 px-3 py-2.5 sm:py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs"
          />
          <select value={city} onChange={(e) => setCity(e.target.value)} className="px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs">
            {CITIES.map((c) => <option key={c} value={c}>{c === 'ALL' ? 'All Cities' : c}</option>)}
          </select>
          <input
            type="date"
            value={date}
            onChange={(e) => setDate(e.target.value)}
            className="px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs"
          />
          <input
            type="number"
            value={maxPrice}
            onChange={(e) => setMaxPrice(e.target.value)}
            placeholder="Max Price (₹)"
            className="px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs"
          />
          <button type="submit" className="px-4 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold text-xs hover:bg-yellow-400">
            Search
          </button>
        </form>

        <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t border-silver-200 dark:border-charcoal-800">
          <div className="flex flex-wrap gap-1.5">
            {CATEGORIES.map((cat) => (
              <button
                key={cat}
                onClick={() => setCategory(cat)}
                className={`px-3 py-1 rounded text-xs font-semibold border ${
                  category === cat
                    ? 'bg-brown-800 text-yellow-400 border-yellow-500'
                    : 'border-silver-300 dark:border-charcoal-700 text-silver-500 dark:text-silver-300'
                }`}
              >
                {cat}
              </button>
            ))}
          </div>

          <select value={sortBy} onChange={(e) => setSortBy(e.target.value)} className="px-3 py-1.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs">
            <option value="popular">Sort: Most Popular</option>
            <option value="price_asc">Sort: Lowest Price</option>
            <option value="price_desc">Sort: Highest Price</option>
            <option value="rating">Sort: Highest Rating</option>
          </select>
        </div>

        <div className="flex flex-wrap gap-4 text-xs">
          <label className="flex items-center gap-1.5 cursor-pointer">
            <input type="checkbox" checked={availableOnly} onChange={(e) => setAvailableOnly(e.target.checked)} /> Available Only
          </label>
          <label className="flex items-center gap-1.5 cursor-pointer">
            <input type="checkbox" checked={accessibleOnly} onChange={(e) => setAccessibleOnly(e.target.checked)} /> Wheelchair Accessible
          </label>
          <label className="flex items-center gap-1.5 cursor-pointer">
            <input type="checkbox" checked={nearbyOnly} onChange={(e) => setNearbyOnly(e.target.checked)} /> Within 5 km
          </label>
          <label className="flex items-center gap-1.5 cursor-pointer">
            <input type="checkbox" checked={weekendOnly} onChange={(e) => setWeekendOnly(e.target.checked)} /> Weekend
          </label>
          <label className="flex items-center gap-1.5 cursor-pointer">
            <input type="checkbox" checked={lastMinuteOnly} onChange={(e) => setLastMinuteOnly(e.target.checked)} /> Last-Minute Deals
          </label>
          <label className="flex items-center gap-1.5 cursor-pointer">
            <input type="checkbox" checked={groupOnly} onChange={(e) => setGroupOnly(e.target.checked)} /> Group Friendly
          </label>
        </div>
      </div>

      {loading ? (
        <p className="text-sm text-silver-500 py-8 text-center">Loading events...</p>
      ) : events.length === 0 ? (
        <p className="text-sm text-silver-500 py-8 text-center">No events matched your filters.</p>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 sm:gap-6">
          {events.map((ev) => (
            <EventCard key={ev.id} event={ev} onToggleWishlist={toggleWishlist} wishlisted={wishlistIds.includes(ev.id)} />
          ))}
        </div>
      )}
    </div>
  );
}

