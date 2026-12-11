import { jsPDF } from 'jspdf';
import QRCode from 'qrcode';

export async function downloadTicketPdf(booking) {
  const doc = new jsPDF({ unit: 'pt', format: 'a5' });

  doc.setFillColor(28, 26, 24);
  doc.rect(0, 0, 420, 72, 'F');
  doc.setTextColor(234, 179, 8);
  doc.setFontSize(20);
  doc.text('PASSMASTER DIGITAL TICKET', 24, 38);
  doc.setTextColor(212, 212, 216);
  doc.setFontSize(10);
  doc.text(`Booking ID: ${booking.bookingCode}`, 24, 56);

  doc.setTextColor(30, 30, 30);
  doc.setFontSize(14);
  doc.text(booking.eventTitle || 'Event Ticket', 24, 105);

  doc.setFontSize(10);
  const dateText = booking.eventDateTime ? new Date(booking.eventDateTime).toLocaleString() : 'TBA';
  const rows = [
    ['Customer', `${booking.customerName} (${booking.customerEmail})`],
    ['Venue', `${booking.venue}, ${booking.city}`],
    ['Date & Time', dateText],
    ['Tier', booking.tierName || '-'],
    ['Seats', booking.seatLabels || `${booking.quantity} ticket(s)`],
    ['Total Paid', `Rs. ${Math.round(booking.totalAmount)}`],
    ['Status', booking.status],
    ['Verify Token', booking.qrToken || booking.bookingCode],
  ];

  let y = 132;
  rows.forEach(([label, val]) => {
    doc.setFont(undefined, 'bold');
    doc.text(`${label}:`, 24, y);
    doc.setFont(undefined, 'normal');
    doc.text(String(val), 115, y, { maxWidth: 270 });
    y += 22;
  });

  const qrDataUrl = await QRCode.toDataURL(booking.qrToken || booking.bookingCode, { width: 150, margin: 1 });
  doc.addImage(qrDataUrl, 'PNG', 135, y + 10, 150, 150);

  doc.setFontSize(9);
  doc.setTextColor(100, 100, 100);
  doc.text('Present this QR code at the venue entry gate for verification.', 75, y + 175);

  doc.save(`PassMaster-${booking.bookingCode}.pdf`);
}

