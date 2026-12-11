import { Link } from 'react-router-dom';

export default function Footer() {
  return (
    <footer className="border-t border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 py-8 mt-12">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 flex flex-col sm:flex-row justify-between items-center gap-4 text-xs text-silver-500 dark:text-silver-400">
        <p>© 2026 PassMaster Ticketing. Built with React, Tailwind CSS, Spring Boot & MySQL.</p>
        <div className="flex gap-5">
          <Link to="/events" className="hover:text-yellow-500">Explore Events</Link>
          <Link to="/resale" className="hover:text-yellow-500">Resale Market</Link>
          <Link to="/offline-tickets" className="hover:text-yellow-500">Offline Passes</Link>
          <Link to="/my-bookings" className="hover:text-yellow-500">My Bookings</Link>
        </div>
      </div>
    </footer>
  );
}

