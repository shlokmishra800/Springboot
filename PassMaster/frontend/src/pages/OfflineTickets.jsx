import { useState } from 'react';
import { QRCodeCanvas } from 'qrcode.react';
import { Trash2, Download } from 'lucide-react';
import { getOfflineTickets, removeOfflineTicket } from '../services/offlineTickets';
import { downloadTicketPdf } from '../services/pdfTicket';

export default function OfflineTickets() {
  const [tickets, setTickets] = useState(() => getOfflineTickets());

  const handleRemove = (code) => {
    removeOfflineTicket(code);
    setTickets(getOfflineTickets());
  };

  return (
    <div className="max-w-5xl mx-auto px-3 sm:px-6 py-5 sm:py-8 space-y-5 sm:space-y-6">
      <div>
        <h1 className="text-xl sm:text-2xl font-bold">Offline Ticket Access</h1>
        <p className="text-xs text-silver-500 mt-1">
          Tickets saved here are stored locally in your browser so you can open QR passes and download PDFs without internet.
        </p>
      </div>

      {tickets.length === 0 ? (
        <div className="p-8 rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 text-center text-sm text-silver-500">
          No offline tickets saved yet. Open My Bookings and click "Save Offline" on any confirmed ticket.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {tickets.map((b) => (
            <div key={b.bookingCode} className="rounded-xl border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 p-5 space-y-4">
              <div className="flex justify-between items-start">
                <div>
                  <span className="text-xs font-bold text-yellow-600 dark:text-yellow-400">{b.bookingCode}</span>
                  <h3 className="font-bold text-lg">{b.eventTitle}</h3>
                  <p className="text-xs text-silver-500">{b.venue}, {b.city}</p>
                </div>
                <button onClick={() => handleRemove(b.bookingCode)} className="text-red-500 p-1" aria-label="Remove">
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
              <div className="text-xs space-y-1">
                <p><strong>Date:</strong> {new Date(b.eventDateTime).toLocaleString()}</p>
                <p><strong>Tier & Seats:</strong> {b.tierName} — {b.seatLabels}</p>
                <p><strong>Holder:</strong> {b.customerName}</p>
              </div>
              <div className="flex items-center justify-between pt-2">
                <div className="p-2 bg-white rounded border border-silver-300">
                  <QRCodeCanvas value={b.qrToken || b.bookingCode} size={96} />
                </div>
                <button onClick={() => downloadTicketPdf(b)} className="px-4 py-2 rounded bg-yellow-500 text-charcoal-950 font-bold text-xs flex items-center gap-1.5">
                  <Download className="w-4 h-4" /> PDF Ticket
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

