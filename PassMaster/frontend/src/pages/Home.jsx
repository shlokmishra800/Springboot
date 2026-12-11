import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Flame, MapPin, Search, Sparkles, Users } from 'lucide-react';
import api from '../services/api';
import EventCard from '../components/EventCard';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';

export default function Home() {
  const { user } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();

  const [events, setEvents] = useState([]);
  const [recommended, setRecommended] = useState([]);
  const [recent, setRecent] = useState([]);
  const [wishlistIds, setWishlistIds] = useState([]);
  const [searchText, setSearchText] = useState('');

  useEffect(() => {
    api.get('/events').then((r) => setEvents(r.data)).catch(() => {});
    api.get('/events/recommendations').then((r) => setRecommended(r.data)).catch(() => {});
    if (user) {
      api.get('/events/recently-viewed').then((r) => setRecent(r.data)).catch(() => {});
      api.get('/events/wishlist').then((r) => setWishlistIds(r.data.map((e) => e.id))).catch(() => {});
    }
  }, [user]);

  const toggleWishlist = async (eventId) => {
    if (!user) return navigate('/login');
    const res = await api.post(`/events/${eventId}/wishlist`);
    setWishlistIds((prev) => res.data.wishlisted ? [...prev, eventId] : prev.filter((id) => id !== eventId));
  };

  const handleQuickSearch = (e) => {
    e.preventDefault();
    navigate(`/events?query=${encodeURIComponent(searchText.trim())}`);
  };

  const trending = events.filter((e) => e.trending).slice(0, 3);
  const groupEvents = events.filter((e) => e.groupRecommended).slice(0, 3);
  const nearbyEvents = events.filter((e) => e.distanceKm <= 5).slice(0, 3);

  return (
    <div className="max-w-7xl mx-auto px-3 sm:px-6 py-5 sm:py-8 space-y-8 sm:space-y-12">
      {/* Clean Hero Section */}
      <section className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-5 sm:p-8 lg:p-10">
        <div className="max-w-3xl space-y-3 sm:space-y-4">
          <span className="inline-block px-3 py-1 rounded bg-brown-800 text-yellow-400 text-[11px] sm:text-xs font-bold uppercase tracking-wider">
            Live Box Office • Razorpay • Digital QR
          </span>
          <h1 className="text-2xl sm:text-3xl lg:text-4xl font-extrabold text-charcoal-900 dark:text-silver-100 leading-tight">
            {t.heroTitle}
          </h1>
          <p className="text-sm sm:text-base text-silver-500 dark:text-silver-400">
            {t.heroSub}
          </p>

          <form onSubmit={handleQuickSearch} className="flex flex-col sm:flex-row gap-3 pt-2">
            <div className="flex-1 relative">
              <Search className="w-4 h-4 text-silver-500 absolute left-3 top-3" />
              <input
                value={searchText}
                onChange={(e) => setSearchText(e.target.value)}
                placeholder="Search concerts, cricket, comedy, city, or venue..."
                className="w-full pl-9 pr-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-sm focus:outline-none focus:border-yellow-500"
              />
            </div>
            <button type="submit" className="px-6 py-2.5 rounded bg-yellow-500 text-charcoal-950 font-bold text-sm hover:bg-yellow-400">
              {t.browseEvents}
            </button>
          </form>
        </div>
      </section>

      {/* Trending Events */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-bold flex items-center gap-2">
            <Flame className="w-5 h-5 text-yellow-500" /> {t.trending}
          </h2>
          <Link to="/events" className="text-xs font-semibold text-yellow-600 dark:text-yellow-400 hover:underline">View All</Link>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 sm:gap-6">
          {trending.map((ev) => (
            <EventCard key={ev.id} event={ev} onToggleWishlist={toggleWishlist} wishlisted={wishlistIds.includes(ev.id)} />
          ))}
        </div>
      </section>

      {/* AI Recommendations */}
      <section className="space-y-4">
        <h2 className="text-xl font-bold flex items-center gap-2">
          <Sparkles className="w-5 h-5 text-yellow-500" /> {t.recommended}
        </h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-5">
          {recommended.map((ev) => (
            <EventCard key={ev.id} event={ev} onToggleWishlist={toggleWishlist} wishlisted={wishlistIds.includes(ev.id)} />
          ))}
        </div>
      </section>

      {/* Nearby & Group Picks */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <section className="space-y-4">
          <h2 className="text-lg font-bold flex items-center gap-2">
            <MapPin className="w-5 h-5 text-yellow-500" /> Nearby Events (Within 5 km)
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {nearbyEvents.slice(0, 2).map((ev) => (
              <EventCard key={ev.id} event={ev} onToggleWishlist={toggleWishlist} wishlisted={wishlistIds.includes(ev.id)} />
            ))}
          </div>
        </section>

        <section className="space-y-4">
          <h2 className="text-lg font-bold flex items-center gap-2">
            <Users className="w-5 h-5 text-yellow-500" /> Great For Groups & Friends
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {groupEvents.slice(0, 2).map((ev) => (
              <EventCard key={ev.id} event={ev} onToggleWishlist={toggleWishlist} wishlisted={wishlistIds.includes(ev.id)} />
            ))}
          </div>
        </section>
      </div>

      {/* Recently Viewed */}
      {recent.length > 0 && (
        <section className="space-y-4">
          <h2 className="text-xl font-bold">{t.recentlyViewed}</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-5">
            {recent.slice(0, 4).map((ev) => (
              <EventCard key={ev.id} event={ev} onToggleWishlist={toggleWishlist} wishlisted={wishlistIds.includes(ev.id)} />
            ))}
          </div>
        </section>
      )}
    </div>
  );
}

