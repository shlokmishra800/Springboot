import { useEffect, useState } from 'react';
import { QRCodeCanvas } from 'qrcode.react';
import { CalendarPlus, Download, HardDriveDownload, RefreshCw, Send, Tag, XCircle } from 'lucide-react';
import api from '../services/api';
import { downloadTicketPdf } from '../services/pdfTicket';
import { saveOfflineTicket } from '../services/offlineTickets';
import { useAuth } from '../context/AuthContext';

export default function MyBookings() {
  const { refreshProfile } = useAuth();
  const [bookings, setBookings] = useState([]);
  const [tab, setTab] = useState('UPCOMING');
  const [msg, setMsg] = useState('');

  const [cancelPreview, setCancelPreview] = useState(null);
  const [transferTarget, setTransferTarget] = useState({ bookingId: null, email: '' });
  const [resaleTarget, setResaleTarget] = useState({ bookingId: null, price: '' });

  const loadBookings = async () => {
    const res = await api.get('/bookings');
    setBookings(res.data);
  };

  useEffect(() => {
    loadBookings();
  }, []);

  const openCancelPreview = async (id) => {
    const res = await api.get(`/bookings/${id}/cancel-preview`);
    setCancelPreview(res.data);
  };

  const confirmCancel = async () => {
    await api.post(`/bookings/${cancelPreview.bookingId}/cancel`, { reason: 'User cancelled' });
    setMsg(`Booking ${cancelPreview.bookingCode} cancelled and ₹${cancelPreview.refundableAmount} refunded.`);
    setCancelPreview(null);
    loadBookings();
    refreshProfile();
  };

  const handleTransfer = async (e) => {
    e.preventDefault();
    await api.post(`/bookings/${transferTarget.bookingId}/transfer`, { targetEmail: transferTarget.email });
    setMsg('Ticket transferred successfully!');
    setTransferTarget({ bookingId: null, email: '' });
    loadBookings();
  };

  const handleListResale = async (e) => {
    e.preventDefault();
    await api.post('/resale/list', { bookingId: resaleTarget.bookingId, resalePrice: Number(resaleTarget.price) });
    setMsg('Ticket listed on Resale Marketplace!');
    setResaleTarget({ bookingId: null, price: '' });
    loadBookings();
  };

  const handleSplitPay = async (bookingId, email) => {
    await api.post(`/bookings/${bookingId}/split-pay`, { email });
    setMsg(`Marked ${email} share as PAID.`);
    loadBookings();
  };

  const filtered = bookings.filter((b) =>
    tab === 'UPCOMING' ? b.status === 'CONFIRMED' || b.status === 'PENDING_PAYMENT' : b.status !== 'CONFIRMED' && b.status !== 'PENDING_PAYMENT'
  );

  return (
    <div className="max-w-6xl mx-auto px-3 sm:px-6 py-5 sm:py-8 space-y-5 sm:space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl sm:text-2xl font-bold">My Bookings & Digital Tickets</h1>
        <div className="flex gap-2">
          <button
            onClick={() => setTab('UPCOMING')}
            className={`px-4 py-2 rounded text-xs font-bold ${tab === 'UPCOMING' ? 'bg-yellow-500 text-charcoal-950' : 'border border-silver-300 dark:border-charcoal-700'}`}
          >
            Upcoming
          </button>
          <button
            onClick={() => setTab('HISTORY')}
            className={`px-4 py-2 rounded text-xs font-bold ${tab === 'HISTORY' ? 'bg-yellow-500 text-charcoal-950' : 'border border-silver-300 dark:border-charcoal-700'}`}
          >
            History / Cancelled
          </button>
        </div>
      </div>

      {msg && <div className="p-3 rounded bg-brown-900 border border-yellow-500/60 text-yellow-300 text-xs font-medium">{msg}</div>}

      {filtered.length === 0 ? (
        <p className="text-sm text-silver-500 py-8 text-center">No bookings in this tab.</p>
      ) : (
        <div className="space-y-4">
          {filtered.map((b) => (
            <div key={b.id} className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-5 flex flex-col md:flex-row justify-between gap-6">
              <div className="space-y-2 flex-1 text-xs">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-bold text-sm text-yellow-600 dark:text-yellow-400">{b.bookingCode}</span>
                  <span className="px-2 py-0.5 rounded bg-charcoal-800 text-silver-200 font-semibold">{b.status}</span>
                  {b.checkedIn && <span className="px-2 py-0.5 rounded bg-green-700 text-white font-semibold">CHECKED IN</span>}
                </div>
                <h3 className="text-lg font-bold text-charcoal-900 dark:text-silver-100">{b.eventTitle}</h3>
                <p className="text-silver-500">{b.venue}, {b.city} • {new Date(b.eventDateTime).toLocaleString()}</p>
                <p><strong>Tier:</strong> {b.tierName} | <strong>Seats:</strong> {b.seatLabels || `${b.quantity}x`} | <strong>Total:</strong> ₹{b.totalAmount}</p>
                <p className="text-silver-500">Customer: {b.customerName} ({b.customerEmail})</p>

                {b.splitEnabled && b.splitShares?.length > 0 && (
                  <div className="p-3 rounded bg-silver-100 dark:bg-charcoal-800 space-y-1.5 mt-2">
                    <p className="font-bold">Group Split Payments:</p>
                    {b.splitShares.map((s) => (
                      <div key={s.email} className="flex justify-between items-center">
                        <span>{s.email} — ₹{s.amount}</span>
                        {s.status === 'PAID' ? (
                          <span className="text-green-500 font-bold">PAID</span>
                        ) : (
                          <button onClick={() => handleSplitPay(b.id, s.email)} className="px-2 py-0.5 rounded bg-yellow-500 text-charcoal-950 font-bold">
                            Mark Paid
                          </button>
                        )}
                      </div>
                    ))}
                  </div>
                )}

                {b.refund && (
                  <div className="p-3 rounded bg-brown-900/60 border border-yellow-600/40 space-y-1 mt-2">
                    <p className="font-bold text-yellow-400 flex items-center gap-1.5">
                      <RefreshCw className="w-3.5 h-3.5" /> Refund Status: {b.refund.status}
                    </p>
                    <p>Refunded: ₹{b.refund.refundAmount} (Cancellation Fee: ₹{b.refund.cancellationFee})</p>
                  </div>
                )}

                {b.status === 'CONFIRMED' && (
                  <div className="flex flex-wrap gap-2 pt-2">
                    <button onClick={() => downloadTicketPdf(b)} className="px-3 py-1.5 rounded bg-yellow-500 text-charcoal-950 font-bold flex items-center gap-1.5">
                      <Download className="w-3.5 h-3.5" /> PDF Ticket
                    </button>
                    <button
                      onClick={() => { saveOfflineTicket(b); setMsg(`Saved ${b.bookingCode} for Offline Ticket Access!`); }}
                      className="px-3 py-1.5 rounded border border-silver-300 dark:border-charcoal-700 font-semibold flex items-center gap-1.5"
                    >
                      <HardDriveDownload className="w-3.5 h-3.5" /> Save Offline
                    </button>
                    <button
                      onClick={() => setTransferTarget({ bookingId: b.id, email: '' })}
                      className="px-3 py-1.5 rounded border border-silver-300 dark:border-charcoal-700 font-semibold flex items-center gap-1.5"
                    >
                      <Send className="w-3.5 h-3.5" /> Transfer
                    </button>
                    <button
                      onClick={() => setResaleTarget({ bookingId: b.id, price: String(Math.round(b.totalAmount)) })}
                      className="px-3 py-1.5 rounded border border-silver-300 dark:border-charcoal-700 font-semibold flex items-center gap-1.5"
                    >
                      <Tag className="w-3.5 h-3.5" /> Resell
                    </button>
                    <button
                      onClick={() => openCancelPreview(b.id)}
                      className="px-3 py-1.5 rounded bg-red-700 text-white font-semibold flex items-center gap-1.5"
                    >
                      <XCircle className="w-3.5 h-3.5" /> Cancel
                    </button>
                  </div>
                )}
              </div>

              {b.status === 'CONFIRMED' && (
                <div className="flex flex-col items-center justify-center self-center md:self-start p-3 sm:p-4 rounded bg-white text-charcoal-950 border border-silver-300 shrink-0 w-full sm:w-auto">
                  <QRCodeCanvas value={b.qrToken || b.bookingCode} size={120} />
                  <span className="text-[10px] font-mono font-bold mt-2 break-all text-center">{b.qrToken}</span>
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      {/* Cancel Preview Modal */}
      {cancelPreview && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-3 sm:p-4 overflow-y-auto">
          <div className="max-w-sm w-full max-h-[90dvh] overflow-y-auto rounded-lg bg-white dark:bg-charcoal-900 border border-charcoal-700 p-5 space-y-4 text-xs">
            <h3 className="font-bold text-base">Confirm Cancellation</h3>
            <p>Booking: <strong>{cancelPreview.bookingCode}</strong></p>
            <div className="p-3 rounded bg-silver-100 dark:bg-charcoal-800 space-y-1">
              <div className="flex justify-between"><span>Total Paid</span><span>₹{cancelPreview.totalPaid}</span></div>
              <div className="flex justify-between text-red-500"><span>Cancellation Fee ({cancelPreview.cancellationFeePercent}%)</span><span>-₹{cancelPreview.cancellationFee}</span></div>
              <div className="flex justify-between font-bold text-green-500 pt-1 border-t border-charcoal-700"><span>Refund Amount</span><span>₹{cancelPreview.refundableAmount}</span></div>
            </div>
            <div className="flex gap-2">
              <button onClick={() => setCancelPreview(null)} className="flex-1 py-2 rounded border border-charcoal-700">Keep Ticket</button>
              <button onClick={confirmCancel} className="flex-1 py-2 rounded bg-red-600 text-white font-bold">Confirm Cancel</button>
            </div>
          </div>
        </div>
      )}

      {/* Transfer Modal */}
      {transferTarget.bookingId && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-3 sm:p-4 overflow-y-auto">
          <form onSubmit={handleTransfer} className="max-w-sm w-full max-h-[90dvh] overflow-y-auto rounded-lg bg-white dark:bg-charcoal-900 border border-charcoal-700 p-5 space-y-4 text-xs">
            <h3 className="font-bold text-base">Transfer Ticket to Friend</h3>
            <input
              type="email"
              required
              value={transferTarget.email}
              onChange={(e) => setTransferTarget({ ...transferTarget, email: e.target.value })}
              placeholder="Recipient registered email"
              className="w-full px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800"
            />
            <div className="flex gap-2">
              <button type="button" onClick={() => setTransferTarget({ bookingId: null, email: '' })} className="flex-1 py-2 rounded border border-charcoal-700">Cancel</button>
              <button type="submit" className="flex-1 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold">Transfer</button>
            </div>
          </form>
        </div>
      )}

      {/* Resale Modal */}
      {resaleTarget.bookingId && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-3 sm:p-4 overflow-y-auto">
          <form onSubmit={handleListResale} className="max-w-sm w-full max-h-[90dvh] overflow-y-auto rounded-lg bg-white dark:bg-charcoal-900 border border-charcoal-700 p-5 space-y-4 text-xs">
            <h3 className="font-bold text-base">List Ticket for Resale</h3>
            <p className="text-silver-500">Platform rule: max resale price is capped at 120% of original price.</p>
            <input
              type="number"
              required
              value={resaleTarget.price}
              onChange={(e) => setResaleTarget({ ...resaleTarget, price: e.target.value })}
              placeholder="Resale price (₹)"
              className="w-full px-3 py-2 rounded border border-charcoal-700 bg-silver-100 dark:bg-charcoal-800"
            />
            <div className="flex gap-2">
              <button type="button" onClick={() => setResaleTarget({ bookingId: null, price: '' })} className="flex-1 py-2 rounded border border-charcoal-700">Cancel</button>
              <button type="submit" className="flex-1 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold">List Ticket</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}

