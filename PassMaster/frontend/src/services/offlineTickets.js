const OFFLINE_KEY = 'pm_offline_tickets';

export function getOfflineTickets() {
  try {
    return JSON.parse(localStorage.getItem(OFFLINE_KEY) || '[]');
  } catch {
    return [];
  }
}

export function saveOfflineTicket(booking) {
  const current = getOfflineTickets().filter((b) => b.bookingCode !== booking.bookingCode);
  current.unshift({ ...booking, savedOfflineAt: new Date().toISOString() });
  localStorage.setItem(OFFLINE_KEY, JSON.stringify(current));
}

export function removeOfflineTicket(bookingCode) {
  const current = getOfflineTickets().filter((b) => b.bookingCode !== bookingCode);
  localStorage.setItem(OFFLINE_KEY, JSON.stringify(current));
}

