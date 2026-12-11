import { useEffect, useState } from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, LineChart, Line, PieChart, Pie, Cell } from 'recharts';
import api from '../services/api';

const PIE_COLORS = ['#EAB308', '#785543', '#A1A1AA', '#CA8A04', '#5C4033', '#D4D4D8'];

export default function AdminDashboard() {
  const [tab, setTab] = useState('ANALYTICS');
  const [analytics, setAnalytics] = useState(null);
  const [users, setUsers] = useState([]);
  const [events, setEvents] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [payments, setPayments] = useState([]);
  const [refunds, setRefunds] = useState([]);
  const [coupons, setCoupons] = useState([]);
  const [fraudAlerts, setFraudAlerts] = useState([]);

  const [qrInput, setQrInput] = useState('');
  const [qrResult, setQrResult] = useState(null);

  const [newEvent, setNewEvent] = useState({
    title: '', description: '', category: 'Concert', city: 'Mumbai', venue: '',
    basePrice: '399', lastMinuteDealPercent: '0', wheelchairAccessible: true, queueEnabled: false,
  });

  const [newCoupon, setNewCoupon] = useState({ code: '', discountPercent: '15', maxDiscount: '300', minOrderAmount: '400' });

  const loadAll = async () => {
    try {
      const [an, us, ev, bk, py, rf, cp, fr] = await Promise.all([
        api.get('/admin/analytics'),
        api.get('/admin/users'),
        api.get('/events'),
        api.get('/admin/bookings'),
        api.get('/admin/payments'),
        api.get('/admin/refunds'),
        api.get('/admin/coupons'),
        api.get('/admin/fraud-alerts'),
      ]);
      setAnalytics(an.data);
      setUsers(us.data);
      setEvents(ev.data);
      setBookings(bk.data);
      setPayments(py.data);
      setRefunds(rf.data);
      setCoupons(cp.data);
      setFraudAlerts(fr.data);
    } catch {}
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleVerifyQr = async (checkIn) => {
    const res = await api.post('/admin/verify-qr', { code: qrInput, checkIn });
    setQrResult(res.data);
    if (checkIn) loadAll();
  };

  const handleCreateEvent = async (e) => {
    e.preventDefault();
    await api.post('/admin/events', newEvent);
    setNewEvent({ title: '', description: '', category: 'Concert', city: 'Mumbai', venue: '', basePrice: '399', lastMinuteDealPercent: '0', wheelchairAccessible: true, queueEnabled: false });
    loadAll();
  };

  const handleUpdateTierPrice = async (tierId, currentPrice) => {
    const val = prompt('Enter new ticket tier price (₹):', String(currentPrice));
    if (!val || isNaN(Number(val))) return;
    await api.put(`/admin/tiers/${tierId}`, { price: Number(val) });
    loadAll();
  };

  const handleCreateCoupon = async (e) => {
    e.preventDefault();
    await api.post('/admin/coupons', newCoupon);
    setNewCoupon({ code: '', discountPercent: '15', maxDiscount: '300', minOrderAmount: '400' });
    loadAll();
  };

  const tabs = ['ANALYTICS', 'QR_VERIFY', 'EVENTS', 'USERS', 'BOOKINGS', 'PAYMENTS', 'REFUNDS', 'COUPONS', 'FRAUD'];

  return (
    <div className="max-w-7xl mx-auto px-3 sm:px-6 py-5 sm:py-8 space-y-5 sm:space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <h1 className="text-xl sm:text-2xl font-bold">Admin Control Center</h1>
        <div className="flex flex-wrap gap-1.5">
          {tabs.map((t) => (
            <button
              key={t}
              onClick={() => setTab(t)}
              className={`px-3 py-1.5 rounded text-xs font-bold border ${
                tab === t ? 'bg-yellow-500 text-charcoal-950 border-yellow-500' : 'border-silver-300 dark:border-charcoal-700'
              }`}
            >
              {t.replace('_', ' ')}
            </button>
          ))}
        </div>
      </div>

      {/* ANALYTICS */}
      {tab === 'ANALYTICS' && analytics && (
        <div className="space-y-6">
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3 sm:gap-4 text-xs">
            <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
              <p className="text-silver-500">Total Users</p><p className="text-xl font-extrabold">{analytics.totalUsers}</p>
            </div>
            <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
              <p className="text-silver-500">Total Bookings</p><p className="text-xl font-extrabold">{analytics.totalBookings}</p>
            </div>
            <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
              <p className="text-silver-500">Tickets Sold</p><p className="text-xl font-extrabold">{analytics.totalTicketsSold}</p>
            </div>
            <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
              <p className="text-silver-500">Total Revenue</p><p className="text-xl font-extrabold text-yellow-500">₹{Math.round(analytics.totalRevenue)}</p>
            </div>
            <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
              <p className="text-silver-500">Active Events</p><p className="text-xl font-extrabold">{analytics.activeEvents}</p>
            </div>
            <div className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
              <p className="text-silver-500">Cancellation %</p><p className="text-xl font-extrabold text-red-500">{analytics.cancellationPercent}%</p>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4 sm:gap-6">
            <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4">
              <h3 className="font-bold text-sm mb-3">Daily Revenue (Last 7 Days)</h3>
              <div className="h-56">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={analytics.dailyRevenue}>
                    <XAxis dataKey="date" tick={{ fontSize: 10 }} />
                    <YAxis tick={{ fontSize: 10 }} />
                    <Tooltip />
                    <Bar dataKey="revenue" fill="#EAB308" isAnimationActive={false} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4">
              <h3 className="font-bold text-sm mb-3">Monthly Revenue</h3>
              <div className="h-56">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={analytics.monthlyRevenue}>
                    <XAxis dataKey="month" tick={{ fontSize: 10 }} />
                    <YAxis tick={{ fontSize: 10 }} />
                    <Tooltip />
                    <Line type="monotone" dataKey="revenue" stroke="#EAB308" strokeWidth={2} isAnimationActive={false} />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4">
              <h3 className="font-bold text-sm mb-3">Revenue by Category</h3>
              <div className="h-56">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie data={analytics.revenueByCategory} dataKey="revenue" nameKey="category" outerRadius={75} isAnimationActive={false}>
                      {analytics.revenueByCategory.map((_, i) => <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />)}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 text-xs">
            <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 space-y-2">
              <h3 className="font-bold text-sm">Most Popular Events</h3>
              {analytics.popularEvents.map((e) => (
                <div key={e.id} className="flex justify-between py-1.5 border-b border-silver-200 dark:border-charcoal-800">
                  <span>{e.title} ({e.category})</span>
                  <strong>{e.ticketsSold} sold • {e.popularityScore}%</strong>
                </div>
              ))}
            </div>
            <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 space-y-2">
              <h3 className="font-bold text-sm">Most Active Customers</h3>
              {analytics.activeCustomers.map((c) => (
                <div key={c.id} className="flex justify-between py-1.5 border-b border-silver-200 dark:border-charcoal-800">
                  <span>{c.name} ({c.email})</span>
                  <strong>{c.bookingsCount} bookings • ₹{c.totalSpent}</strong>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* QR VERIFICATION */}
      {tab === 'QR_VERIFY' && (
        <div className="max-w-xl rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-6 space-y-4 text-xs">
          <h2 className="font-bold text-lg">Entry Gate QR & Ticket Verifier</h2>
          <p className="text-silver-500">Enter a Booking ID (e.g. PM-DEMO01) or scanned QR Token (e.g. QR-DEMO1234567890AB).</p>
          <input
            value={qrInput}
            onChange={(e) => setQrInput(e.target.value)}
            placeholder="Booking ID or QR Token..."
            className="w-full px-3 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800"
          />
          <div className="flex gap-3">
            <button onClick={() => handleVerifyQr(false)} className="px-4 py-2 rounded border border-yellow-500 text-yellow-500 font-bold">Verify Only</button>
            <button onClick={() => handleVerifyQr(true)} className="px-4 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold">Verify & Check-In</button>
          </div>
          {qrResult && (
            <div className={`p-4 rounded border ${qrResult.valid ? 'border-green-600 bg-green-950/30' : 'border-red-600 bg-red-950/30'}`}>
              <p className="font-bold text-sm">{qrResult.status}</p>
              <p className="mt-1">{qrResult.message}</p>
              {qrResult.booking && (
                <p className="mt-2 text-silver-400">
                  Event: {qrResult.booking.eventTitle} | Seats: {qrResult.booking.seatLabels} | Tier: {qrResult.booking.tierName}
                </p>
              )}
            </div>
          )}
        </div>
      )}

      {/* EVENTS & TIERS */}
      {tab === 'EVENTS' && (
        <div className="space-y-6 text-xs">
          <form onSubmit={handleCreateEvent} className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-5 grid grid-cols-1 sm:grid-cols-3 gap-3">
            <h3 className="sm:col-span-3 font-bold text-base">Create New Event</h3>
            <input required placeholder="Event Title" value={newEvent.title} onChange={(e) => setNewEvent({ ...newEvent, title: e.target.value })}
              className="px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <input required placeholder="Venue" value={newEvent.venue} onChange={(e) => setNewEvent({ ...newEvent, venue: e.target.value })}
              className="px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <select value={newEvent.category} onChange={(e) => setNewEvent({ ...newEvent, category: e.target.value })}
              className="px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800">
              {['Concert', 'Sports', 'Comedy', 'Tech', 'Theater', 'Movie'].map((c) => <option key={c}>{c}</option>)}
            </select>
            <select value={newEvent.city} onChange={(e) => setNewEvent({ ...newEvent, city: e.target.value })}
              className="px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800">
              {['Mumbai', 'Bengaluru', 'Delhi', 'Pune'].map((c) => <option key={c}>{c}</option>)}
            </select>
            <input type="number" placeholder="Base Price (₹)" value={newEvent.basePrice} onChange={(e) => setNewEvent({ ...newEvent, basePrice: e.target.value })}
              className="px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <input type="number" placeholder="Last-Minute Deal %" value={newEvent.lastMinuteDealPercent} onChange={(e) => setNewEvent({ ...newEvent, lastMinuteDealPercent: e.target.value })}
              className="px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <input placeholder="Description" value={newEvent.description} onChange={(e) => setNewEvent({ ...newEvent, description: e.target.value })}
              className="sm:col-span-2 px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <button type="submit" className="py-2 rounded bg-yellow-500 text-charcoal-950 font-bold">Add Event</button>
          </form>

          <div className="space-y-3">
            {events.map((ev) => (
              <div key={ev.id} className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 space-y-2">
                <div className="flex justify-between items-center">
                  <div>
                    <strong className="text-sm">{ev.title}</strong> ({ev.category} • {ev.city})
                  </div>
                  <button onClick={async () => { await api.delete(`/admin/events/${ev.id}`); loadAll(); }} className="px-3 py-1 rounded bg-red-700 text-white font-semibold">
                    Delete
                  </button>
                </div>
                <div className="flex flex-wrap gap-2">
                  {ev.tiers.map((t) => (
                    <button key={t.id} onClick={() => handleUpdateTierPrice(t.id, t.price)}
                      className="px-2.5 py-1 rounded border border-charcoal-700 hover:border-yellow-500">
                      {t.name}: ₹{t.price} (Edit)
                    </button>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* USERS */}
      {tab === 'USERS' && (
        <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 overflow-x-auto text-xs">
          <table className="w-full min-w-[600px] text-left">
            <thead><tr className="border-b border-charcoal-700"><th className="py-2">Name</th><th>Email</th><th>Role</th><th>Wallet</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id} className="border-b border-charcoal-800">
                  <td className="py-2">{u.name}</td><td>{u.email}</td><td>{u.role}</td><td>₹{u.walletBalance}</td>
                  <td>{u.blocked ? <span className="text-red-500 font-bold">BLOCKED</span> : <span className="text-green-500">ACTIVE</span>}</td>
                  <td>
                    {u.role !== 'ADMIN' && (
                      <button onClick={async () => { await api.post(`/admin/users/${u.id}/toggle-block`); loadAll(); }}
                        className="px-2.5 py-1 rounded bg-brown-800 text-yellow-400 font-semibold">
                        {u.blocked ? 'Unblock' : 'Block'}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* BOOKINGS */}
      {tab === 'BOOKINGS' && (
        <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 overflow-x-auto text-xs">
          <table className="w-full min-w-[640px] text-left">
            <thead><tr className="border-b border-charcoal-700"><th className="py-2">Code</th><th>Customer</th><th>Event</th><th>Seats</th><th>Total</th><th>Status</th></tr></thead>
            <tbody>
              {bookings.map((b) => (
                <tr key={b.id} className="border-b border-charcoal-800">
                  <td className="py-2 font-bold text-yellow-500">{b.bookingCode}</td><td>{b.customerName}</td><td>{b.eventTitle}</td><td>{b.seatLabels}</td><td>₹{b.totalAmount}</td><td>{b.status}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* PAYMENTS */}
      {tab === 'PAYMENTS' && (
        <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 overflow-x-auto text-xs">
          <table className="w-full min-w-[640px] text-left">
            <thead><tr className="border-b border-charcoal-700"><th className="py-2">Order ID</th><th>Booking</th><th>Method</th><th>Gateway</th><th>Amount</th><th>Status</th></tr></thead>
            <tbody>
              {payments.map((p) => (
                <tr key={p.id} className="border-b border-charcoal-800">
                  <td className="py-2">{p.razorpayOrderId}</td><td>{p.bookingCode}</td><td>{p.method}</td><td>{p.gateway}</td><td>₹{p.amount}</td><td>{p.status}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* REFUNDS */}
      {tab === 'REFUNDS' && (
        <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 space-y-3 text-xs">
          {refunds.length === 0 ? <p className="text-silver-500">No refund records yet.</p> : refunds.map((r) => (
            <div key={r.id} className="flex flex-wrap justify-between items-center p-3 rounded border border-charcoal-800">
              <div><strong>{r.bookingCode}</strong> — Refund ₹{r.refundAmount} (Fee ₹{r.cancellationFee}) • Status: <strong>{r.status}</strong></div>
              {r.status !== 'PROCESSED' && (
                <button onClick={async () => { await api.post(`/admin/refunds/${r.id}`, { status: 'PROCESSED' }); loadAll(); }}
                  className="px-3 py-1 rounded bg-yellow-500 text-charcoal-950 font-bold">
                  Approve & Process
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      {/* COUPONS */}
      {tab === 'COUPONS' && (
        <div className="space-y-4 text-xs">
          <form onSubmit={handleCreateCoupon} className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 flex flex-wrap gap-3">
            <input required placeholder="Code (e.g. FEST25)" value={newCoupon.code} onChange={(e) => setNewCoupon({ ...newCoupon, code: e.target.value })}
              className="px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <input type="number" placeholder="Discount %" value={newCoupon.discountPercent} onChange={(e) => setNewCoupon({ ...newCoupon, discountPercent: e.target.value })}
              className="w-28 px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <input type="number" placeholder="Max ₹" value={newCoupon.maxDiscount} onChange={(e) => setNewCoupon({ ...newCoupon, maxDiscount: e.target.value })}
              className="w-28 px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800" />
            <button type="submit" className="px-4 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold">Create Coupon</button>
          </form>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {coupons.map((c) => (
              <div key={c.id} className="p-4 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 flex justify-between items-center">
                <div><strong className="text-yellow-500">{c.code}</strong><p>{c.discountPercent}% off (max ₹{c.maxDiscount})</p></div>
                <button onClick={async () => { await api.post(`/admin/coupons/${c.id}/toggle`); loadAll(); }} className="px-3 py-1 rounded border border-charcoal-700">
                  {c.active ? 'Disable' : 'Enable'}
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* FRAUD ALERTS */}
      {tab === 'FRAUD' && (
        <div className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 space-y-3 text-xs">
          {fraudAlerts.length === 0 ? <p className="text-silver-500">No suspicious booking patterns detected.</p> : fraudAlerts.map((f) => (
            <div key={f.id} className="flex justify-between items-center p-3 rounded border border-red-800/60">
              <div><strong className="text-red-400">[{f.severity}] {f.userEmail}</strong><p>{f.reason}</p></div>
              {!f.resolved ? (
                <button onClick={async () => { await api.post(`/admin/fraud-alerts/${f.id}/resolve`); loadAll(); }}
                  className="px-3 py-1 rounded bg-yellow-500 text-charcoal-950 font-bold">Resolve</button>
              ) : <span className="text-green-500 font-bold">RESOLVED</span>}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

