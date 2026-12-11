import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { AlertTriangle, BellRing, CalendarPlus, Car, Clock, Heart, Star, Users } from 'lucide-react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import SeatMap from '../components/SeatMap';
import PaymentModal from '../components/PaymentModal';

export default function EventDetails() {
  const { id } = useParams();
  const { user, refreshProfile } = useAuth();
  const navigate = useNavigate();

  const [event, setEvent] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Queue state for high-demand events
  const [queueInfo, setQueueInfo] = useState(null);

  // Booking selection
  const [selectedTierId, setSelectedTierId] = useState(null);
  const [selectedSeatIds, setSelectedSeatIds] = useState([]);
  const [quantity, setQuantity] = useState(1);
  const [useSeatMap, setUseSeatMap] = useState(true);
  const [promoCode, setPromoCode] = useState('');
  const [coupons, setCoupons] = useState([]);

  // Group split payment
  const [splitEnabled, setSplitEnabled] = useState(false);
  const [splitEmailsRaw, setSplitEmailsRaw] = useState('');

  // Price drop alert & review
  const [targetPrice, setTargetPrice] = useState('');
  const [alertMsg, setAlertMsg] = useState('');
  const [reviewRating, setReviewRating] = useState(5);
  const [reviewComment, setReviewComment] = useState('');

  // Pending booking & payment modal
  const [pendingBooking, setPendingBooking] = useState(null);
  const [bookingBusy, setBookingBusy] = useState(false);

  const loadEvent = async () => {
    try {
      const res = await api.get(`/events/${id}`);
      setEvent(res.data);
      if (res.data.tiers?.length && !selectedTierId) {
        setSelectedTierId(res.data.tiers[0].id);
      }
      if (!targetPrice) {
        setTargetPrice(String(Math.max(100, Math.round(res.data.effectiveBasePrice * 0.85))));
      }
    } catch (err) {
      setError('Event not found.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadEvent();
    if (user) {
      api.get('/bookings/coupons').then((r) => setCoupons(r.data)).catch(() => {});
    }
  }, [id, user]);

  // Queue polling if queueEnabled
  useEffect(() => {
    if (!event?.queueEnabled || !user) return;
    let timer;
    const checkQueue = async () => {
      try {
        const res = await api.post(`/events/${id}/queue`);
        setQueueInfo(res.data);
      } catch {}
    };
    checkQueue();
    timer = setInterval(checkQueue, 3000);
    return () => clearInterval(timer);
  }, [event?.queueEnabled, user, id]);

  const handleToggleSeat = (seat) => {
    setSelectedSeatIds((prev) =>
      prev.includes(seat.id) ? prev.filter((sid) => sid !== seat.id) : [...prev, seat.id]
    );
  };

  const handleProceedToCheckout = async () => {
    if (!user) return navigate('/login');
    setError('');
    setBookingBusy(true);
    try {
      const splitEmails = splitEnabled
        ? splitEmailsRaw.split(',').map((s) => s.trim()).filter(Boolean)
        : [];
      const payload = {
        eventId: event.id,
        tierId: selectedTierId,
        seatIds: useSeatMap ? selectedSeatIds : [],
        quantity: useSeatMap ? selectedSeatIds.length : quantity,
        promoCode: promoCode.trim(),
        groupBooking: (useSeatMap ? selectedSeatIds.length : quantity) > 1,
        splitEnabled,
        splitEmails,
      };
      if (useSeatMap && selectedSeatIds.length === 0) {
        setError('Please select at least 1 green seat from the seat map.');
        setBookingBusy(false);
        return;
      }
      const res = await api.post('/bookings/lock-and-create', payload);
      setPendingBooking(res.data);
      loadEvent();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not reserve seats.');
    } finally {
      setBookingBusy(false);
    }
  };

  const handlePriceAlert = async (e) => {
    e.preventDefault();
    if (!user) return navigate('/login');
    const res = await api.post(`/events/${id}/price-alert`, { targetPrice: Number(targetPrice) });
    setAlertMsg(res.data.triggered ? 'Alert triggered immediately! Check notifications.' : 'Subscribed! We will notify you on price drop.');
  };

  const handleAddReview = async (e) => {
    e.preventDefault();
    if (!user) return navigate('/login');
    await api.post(`/events/${id}/reviews`, { rating: reviewRating, comment: reviewComment });
    setReviewComment('');
    loadEvent();
  };

  const googleCalendarUrl = () => {
    if (!event?.eventDateTime) return '#';
    const start = new Date(event.eventDateTime);
    const end = new Date(start.getTime() + 3 * 60 * 60 * 1000);
    const fmt = (d) => d.toISOString().replace(/[-:]/g, '').split('.')[0] + 'Z';
    return `https://calendar.google.com/calendar/render?action=TEMPLATE&text=${encodeURIComponent(event.title)}&dates=${fmt(start)}/${fmt(end)}&location=${encodeURIComponent(event.venue + ', ' + event.city)}`;
  };

  if (loading) return <div className="p-10 text-center text-sm">Loading event...</div>;
  if (!event) return <div className="p-10 text-center text-sm text-red-500">{error || 'Event not found'}</div>;

  const queueBlocked = event.queueEnabled && user && queueInfo && !queueInfo.bookingAccessGranted;

  return (
    <div className="max-w-7xl mx-auto px-3 sm:px-6 py-5 sm:py-8 space-y-6 sm:space-y-8">
      {/* Header Card */}
      <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 sm:p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:justify-between sm:items-start gap-4">
          <div className="space-y-1">
            <span className="text-xs font-bold uppercase text-yellow-600 dark:text-yellow-400">{event.category} • {event.city}</span>
            <h1 className="text-xl sm:text-2xl lg:text-3xl font-extrabold">{event.title}</h1>
            <p className="text-xs sm:text-sm text-silver-500 dark:text-silver-400 max-w-3xl">{event.description}</p>
          </div>
          <div className="flex flex-wrap gap-2">
            <a
              href={googleCalendarUrl()}
              target="_blank"
              rel="noreferrer"
              className="px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 text-xs font-semibold flex items-center gap-1.5 hover:border-yellow-500"
            >
              <CalendarPlus className="w-4 h-4 text-yellow-500" /> Google Calendar
            </a>
            {user && (
              <button
                onClick={async () => { await api.post(`/events/${id}/wishlist`); loadEvent(); }}
                className="px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 text-xs font-semibold flex items-center gap-1.5"
              >
                <Heart className={`w-4 h-4 ${event.wishlisted ? 'fill-yellow-400 text-yellow-400' : ''}`} />
                {event.wishlisted ? 'Saved' : 'Wishlist'}
              </button>
            )}
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs pt-2 border-t border-silver-200 dark:border-charcoal-800">
          <div><strong>Venue:</strong> {event.venue}, {event.address}</div>
          <div><strong>Date:</strong> {new Date(event.eventDateTime).toLocaleString()}</div>
          <div className="flex items-center gap-1.5"><Car className="w-4 h-4 text-yellow-500" /> <span>{event.parkingInfo} (₹{event.parkingFee})</span></div>
        </div>

        {event.weatherAlert && (
          <div className="p-3 rounded bg-brown-900/70 border border-yellow-600/40 text-yellow-300 text-xs flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 shrink-0" />
            <span><strong>Outdoor Weather Alert:</strong> {event.weatherAlert}</span>
          </div>
        )}
      </div>

      {/* Virtual Waiting Queue Banner */}
      {event.queueEnabled && user && queueInfo && (
        <div className="rounded-lg border border-yellow-500/60 bg-brown-900 p-4 flex flex-wrap items-center justify-between gap-4 text-xs text-silver-100">
          <div className="flex items-center gap-3">
            <Clock className="w-5 h-5 text-yellow-400" />
            <div>
              <p className="font-bold text-yellow-400">Smart Virtual Waiting Queue</p>
              <p>
                Status: <strong>{queueInfo.status}</strong> | Queue Position: <strong>#{queueInfo.position}</strong> | Est. Wait: <strong>{queueInfo.estimatedWaitSeconds}s</strong>
              </p>
            </div>
          </div>
          <span className={`px-3 py-1 rounded font-bold ${queueInfo.bookingAccessGranted ? 'bg-green-600 text-white' : 'bg-yellow-500 text-charcoal-950'}`}>
            {queueInfo.bookingAccessGranted ? 'Access Granted' : 'Holding Spot...'}
          </span>
        </div>
      )}

      {/* Smart Price Comparison */}
      <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 sm:p-5 space-y-3">
        <h2 className="font-bold text-base sm:text-lg">Smart Price Comparison</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          {event.tiers.map((t) => (
            <div
              key={t.id}
              onClick={() => setSelectedTierId(t.id)}
              className={`p-4 rounded border cursor-pointer ${
                selectedTierId === t.id
                  ? 'border-yellow-500 bg-yellow-500/10'
                  : 'border-silver-300 dark:border-charcoal-700'
              }`}
            >
              <div className="flex justify-between items-center">
                <span className="font-bold text-sm">{t.name}</span>
                <span className="font-extrabold text-yellow-600 dark:text-yellow-400">₹{Math.round(t.effectivePrice)}</span>
              </div>
              <p className="text-[11px] text-silver-500 mt-1">{t.perks}</p>
              <p className="text-xs font-semibold mt-2 text-green-600 dark:text-green-400">{t.availableSeats} seats available</p>
            </div>
          ))}
        </div>
      </div>

      {/* Seat Selection + Booking Box */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 sm:gap-8">
        <div className="lg:col-span-2 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 sm:p-5 space-y-4">
          <div className="flex flex-wrap justify-between items-center gap-2">
            <h2 className="font-bold text-base sm:text-lg">Live Seat Selection (5-Min Lock)</h2>
            <label className="text-xs flex items-center gap-1.5 cursor-pointer">
              <input type="checkbox" checked={useSeatMap} onChange={(e) => setUseSeatMap(e.target.checked)} /> Interactive Seat Map
            </label>
          </div>

          {useSeatMap ? (
            <SeatMap
              tiers={event.tiers}
              seats={event.seats}
              selectedSeatIds={selectedSeatIds}
              onToggleSeat={handleToggleSeat}
              currentUserId={user?.id}
            />
          ) : (
            <div className="p-4 rounded border border-silver-300 dark:border-charcoal-700 space-y-3 text-xs">
              <p>Quick auto-assign seats from selected tier:</p>
              <input
                type="number"
                min="1"
                max="8"
                value={quantity}
                onChange={(e) => setQuantity(Number(e.target.value))}
                className="w-28 px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800"
              />
            </div>
          )}
        </div>

        {/* Summary & Extras */}
        <div className="space-y-5">
          <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-5 space-y-4">
            <h3 className="font-bold text-lg">Booking Summary</h3>

            <div className="text-xs space-y-1">
              <p>Selected Seats: <strong>{useSeatMap ? (selectedSeatIds.length || 0) : quantity}</strong></p>
              {coupons.length > 0 && (
                <p className="text-silver-500">Try promo codes: {coupons.map((c) => c.code).join(', ')}</p>
              )}
            </div>

            <input
              value={promoCode}
              onChange={(e) => setPromoCode(e.target.value)}
              placeholder="Promo code (e.g. PASS10)"
              className="w-full px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs"
            />

            <div className="pt-2 border-t border-silver-200 dark:border-charcoal-800 space-y-2">
              <label className="flex items-center gap-2 text-xs font-semibold cursor-pointer">
                <input type="checkbox" checked={splitEnabled} onChange={(e) => setSplitEnabled(e.target.checked)} />
                <Users className="w-4 h-4 text-yellow-500" /> Split Payment with Friends
              </label>
              {splitEnabled && (
                <input
                  value={splitEmailsRaw}
                  onChange={(e) => setSplitEmailsRaw(e.target.value)}
                  placeholder="Friend emails (comma separated)"
                  className="w-full px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs"
                />
              )}
            </div>

            {error && <div className="p-2.5 rounded bg-red-950/60 border border-red-600 text-red-200 text-xs">{error}</div>}

            <button
              disabled={bookingBusy || queueBlocked}
              onClick={handleProceedToCheckout}
              className="w-full py-3 rounded bg-yellow-500 text-charcoal-950 font-bold text-sm hover:bg-yellow-400 disabled:opacity-50"
            >
              {queueBlocked ? 'Waiting in Queue...' : bookingBusy ? 'Locking Seats...' : 'Lock Seats & Pay with Razorpay'}
            </button>
          </div>

          {/* Price Drop Alert */}
          <form onSubmit={handlePriceAlert} className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 sm:p-5 space-y-3">
            <h4 className="font-bold text-sm flex items-center gap-1.5">
              <BellRing className="w-4 h-4 text-yellow-500" /> Price Drop Alert
            </h4>
            <div className="flex flex-col sm:flex-row gap-2">
              <input
                type="number"
                value={targetPrice}
                onChange={(e) => setTargetPrice(e.target.value)}
                className="flex-1 px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs"
              />
              <button type="submit" className="px-4 py-2 rounded bg-brown-800 text-yellow-400 text-xs font-bold">Notify Me</button>
            </div>
            {alertMsg && <p className="text-xs text-green-500">{alertMsg}</p>}
          </form>
        </div>
      </div>

      {/* Reviews */}
      <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-6 space-y-4">
        <h3 className="font-bold text-lg">Event Reviews ({event.reviews?.length || 0})</h3>
        {user && (
          <form onSubmit={handleAddReview} className="flex flex-col sm:flex-row gap-3">
            <select
              value={reviewRating}
              onChange={(e) => setReviewRating(Number(e.target.value))}
              className="px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs"
            >
              {[5, 4, 3, 2, 1].map((r) => <option key={r} value={r}>{r} Stars</option>)}
            </select>
            <input
              value={reviewComment}
              onChange={(e) => setReviewComment(e.target.value)}
              placeholder="Share your experience..."
              className="flex-1 px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs"
            />
            <button type="submit" className="px-4 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold text-xs">Post Review</button>
          </form>
        )}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {(event.reviews || []).map((rev) => (
            <div key={rev.id} className="p-3 rounded border border-silver-200 dark:border-charcoal-800 text-xs space-y-1">
              <div className="flex justify-between font-bold">
                <span>{rev.userName}</span>
                <span className="text-yellow-500 flex items-center gap-1"><Star className="w-3.5 h-3.5 fill-current" /> {rev.rating}</span>
              </div>
              <p className="text-silver-500 dark:text-silver-400">{rev.comment}</p>
            </div>
          ))}
        </div>
      </div>

      {pendingBooking && (
        <PaymentModal
          booking={pendingBooking}
          onClose={() => setPendingBooking(null)}
          onSuccess={() => {
            setPendingBooking(null);
            refreshProfile();
            navigate('/my-bookings');
          }}
        />
      )}
    </div>
  );
}

