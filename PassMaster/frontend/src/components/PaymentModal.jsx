import { useEffect, useState } from 'react';
import { CreditCard, ShieldCheck, Smartphone, Landmark, Wallet } from 'lucide-react';
import api from '../services/api';

export default function PaymentModal({ booking, onClose, onSuccess }) {
  const [method, setMethod] = useState('UPI');
  const [simulateFailure, setSimulateFailure] = useState(false);
  const [processing, setProcessing] = useState(false);
  const [error, setError] = useState('');
  const [secondsLeft, setSecondsLeft] = useState(300);

  useEffect(() => {
    const timer = setInterval(() => {
      setSecondsLeft((prev) => (prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => clearInterval(timer);
  }, []);

  const mins = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const secs = String(secondsLeft % 60).padStart(2, '0');

  const handlePay = async () => {
    setError('');
    setProcessing(true);
    try {
      const orderRes = await api.post('/payments/create-order', {
        bookingId: booking.id,
        method,
      });
      const verifyRes = await api.post('/payments/verify', {
        orderId: orderRes.data.orderId,
        simulateFailure,
      });
      onSuccess(verifyRes.data.booking);
    } catch (err) {
      setError(err.response?.data?.message || 'Payment failed. Seats released.');
    } finally {
      setProcessing(false);
    }
  };

  const methods = [
    { id: 'UPI', label: 'UPI (GPay / PhonePe / Paytm)', icon: Smartphone },
    { id: 'CARD', label: 'Credit / Debit Card', icon: CreditCard },
    { id: 'NETBANKING', label: 'Net Banking', icon: Landmark },
    { id: 'WALLET', label: 'Digital Wallets', icon: Wallet },
  ];

  return (
    <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-3 sm:p-4 overflow-y-auto">
      <div className="max-w-md w-full max-h-[90dvh] overflow-y-auto rounded-lg border border-charcoal-700 bg-white dark:bg-charcoal-900 p-4 sm:p-6 space-y-4">
        <div className="flex justify-between items-center border-b border-silver-200 dark:border-charcoal-700 pb-3">
          <div>
            <h3 className="font-bold text-lg text-charcoal-900 dark:text-silver-100">Razorpay Checkout</h3>
            <p className="text-xs text-silver-500">Booking {booking.bookingCode}</p>
          </div>
          <span className="px-2.5 py-1 rounded bg-yellow-500/20 text-yellow-600 dark:text-yellow-400 text-xs font-bold">
            Seat Lock: {mins}:{secs}
          </span>
        </div>

        <div className="p-3 rounded bg-silver-100 dark:bg-charcoal-800 text-xs space-y-1">
          <div className="flex justify-between"><span>Tickets ({booking.quantity}x {booking.tierName})</span><span>₹{booking.ticketSubtotal}</span></div>
          <div className="flex justify-between"><span>Convenience Fee</span><span>₹{booking.convenienceFee}</span></div>
          {booking.discountAmount > 0 && (
            <div className="flex justify-between text-green-600 dark:text-green-400">
              <span>Promo Discount ({booking.promoCodeUsed})</span><span>-₹{booking.discountAmount}</span>
            </div>
          )}
          <div className="flex justify-between font-bold text-sm pt-1 border-t border-silver-300 dark:border-charcoal-700">
            <span>Total Payable</span><span>₹{booking.totalAmount}</span>
          </div>
        </div>

        <div className="space-y-2">
          <p className="text-xs font-semibold text-silver-500">Select Payment Method</p>
          {methods.map((m) => {
            const Icon = m.icon;
            return (
              <button
                key={m.id}
                type="button"
                onClick={() => setMethod(m.id)}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded border text-xs font-medium text-left ${
                  method === m.id
                    ? 'border-yellow-500 bg-yellow-500/10 text-charcoal-900 dark:text-yellow-400'
                    : 'border-silver-300 dark:border-charcoal-700'
                }`}
              >
                <Icon className="w-4 h-4" />
                <span>{m.label}</span>
              </button>
            );
          })}
        </div>

        <label className="flex items-center gap-2 text-xs text-silver-500 cursor-pointer">
          <input
            type="checkbox"
            checked={simulateFailure}
            onChange={(e) => setSimulateFailure(e.target.checked)}
          />
          <span>Simulate payment failure (tests auto seat release)</span>
        </label>

        {error && (
          <div className="p-2.5 rounded bg-red-950/60 border border-red-600 text-red-200 text-xs">{error}</div>
        )}

        <div className="flex gap-3 pt-2">
          <button
            type="button"
            onClick={onClose}
            className="flex-1 py-2.5 rounded border border-silver-300 dark:border-charcoal-700 text-xs font-semibold"
          >
            Cancel
          </button>
          <button
            type="button"
            disabled={processing || secondsLeft === 0}
            onClick={handlePay}
            className="flex-1 py-2.5 rounded bg-yellow-500 text-charcoal-950 text-xs font-bold hover:bg-yellow-400 disabled:opacity-50 flex items-center justify-center gap-1.5"
          >
            <ShieldCheck className="w-4 h-4" />
            <span>{processing ? 'Processing...' : `Pay ₹${booking.totalAmount}`}</span>
          </button>
        </div>
      </div>
    </div>
  );
}

