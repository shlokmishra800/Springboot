import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Bell, Menu, Moon, Sun, Ticket, User as UserIcon, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useLanguage } from '../context/LanguageContext';
import api from '../services/api';

export default function Navbar() {
  const { user, logout } = useAuth();
  const { dark, toggleTheme } = useTheme();
  const { lang, changeLanguage, t } = useLanguage();
  const navigate = useNavigate();

  const [notifications, setNotifications] = useState([]);
  const [showNotifs, setShowNotifs] = useState(false);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  useEffect(() => {
    if (!user) {
      setNotifications([]);
      return;
    }
    api.get('/notifications').then((r) => setNotifications(r.data)).catch(() => {});
  }, [user]);

  const unreadCount = notifications.filter((n) => !n.read && !n.isRead).length;

  const handleMarkRead = async () => {
    try {
      await api.post('/notifications/read-all');
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true, isRead: true })));
    } catch {}
  };

  const closeMenu = () => setMobileMenuOpen(false);

  return (
    <header className="sticky top-0 z-40 border-b border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
      <div className="max-w-7xl mx-auto px-3 sm:px-6 h-14 sm:h-16 flex items-center justify-between gap-2">
        <Link to="/" onClick={closeMenu} className="flex items-center gap-2 font-bold text-base sm:text-lg text-charcoal-900 dark:text-silver-100 shrink-0">
          <span className="h-8 w-8 sm:h-9 sm:w-9 rounded-lg bg-brown-800 border border-yellow-500/60 flex items-center justify-center text-yellow-400">
            <Ticket className="w-4 h-4 sm:w-5 sm:h-5" />
          </span>
          <span>{t.brand}</span>
        </Link>

        {/* Desktop & 720p Navigation */}
        <nav className="hidden lg:flex items-center gap-5 xl:gap-6 text-sm font-medium text-charcoal-700 dark:text-silver-300">
          <Link to="/" className="hover:text-yellow-600 dark:hover:text-yellow-400 whitespace-nowrap">{t.home}</Link>
          <Link to="/events" className="hover:text-yellow-600 dark:hover:text-yellow-400 whitespace-nowrap">{t.explore}</Link>
          <Link to="/resale" className="hover:text-yellow-600 dark:hover:text-yellow-400 whitespace-nowrap">{t.resale}</Link>
          <Link to="/offline-tickets" className="hover:text-yellow-600 dark:hover:text-yellow-400 whitespace-nowrap">{t.offline}</Link>
          {user && (
            <Link to="/my-bookings" className="hover:text-yellow-600 dark:hover:text-yellow-400 whitespace-nowrap">{t.myBookings}</Link>
          )}
          {user?.role === 'ADMIN' && (
            <Link to="/admin" className="text-yellow-600 dark:text-yellow-400 font-semibold whitespace-nowrap">{t.admin}</Link>
          )}
        </nav>

        {/* Right Actions */}
        <div className="flex items-center gap-1.5 sm:gap-2.5">
          <select
            value={lang}
            onChange={(e) => changeLanguage(e.target.value)}
            aria-label="Language"
            className="hidden sm:block text-xs rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-charcoal-900 dark:text-silver-200 px-2 py-1.5"
          >
            <option value="en">EN</option>
            <option value="hi">HI</option>
            <option value="es">ES</option>
          </select>

          <button
            onClick={toggleTheme}
            aria-label="Toggle Theme"
            className="p-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-charcoal-800 dark:text-yellow-400 min-h-[36px] min-w-[36px] flex items-center justify-center"
          >
            {dark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
          </button>

          {user && (
            <div className="relative">
              <button
                onClick={() => setShowNotifs((v) => !v)}
                aria-label="Notifications"
                className="p-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 relative min-h-[36px] min-w-[36px] flex items-center justify-center"
              >
                <Bell className="w-4 h-4 text-charcoal-800 dark:text-silver-200" />
                {unreadCount > 0 && (
                  <span className="absolute -top-1 -right-1 bg-yellow-500 text-charcoal-950 text-[10px] font-bold px-1.5 rounded-full">
                    {unreadCount}
                  </span>
                )}
              </button>
              {showNotifs && (
                <div className="fixed sm:absolute left-3 right-3 sm:left-auto sm:right-0 top-16 sm:top-auto sm:mt-2 sm:w-80 rounded-lg border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 shadow-lg p-3 z-50">
                  <div className="flex items-center justify-between pb-2 border-b border-silver-200 dark:border-charcoal-700">
                    <span className="text-sm font-semibold">Notifications</span>
                    <button onClick={handleMarkRead} className="text-xs text-yellow-600 dark:text-yellow-400 hover:underline">
                      Mark all read
                    </button>
                  </div>
                  <div className="max-h-64 overflow-y-auto divide-y divide-silver-200 dark:divide-charcoal-800">
                    {notifications.length === 0 ? (
                      <p className="text-xs text-silver-500 py-4 text-center">No notifications yet.</p>
                    ) : (
                      notifications.slice(0, 8).map((n) => (
                        <div key={n.id} className="py-2 text-xs">
                          <p className="font-semibold text-charcoal-900 dark:text-silver-100">{n.title}</p>
                          <p className="text-silver-500 dark:text-silver-400 mt-0.5">{n.message}</p>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>
          )}

          {/* Desktop Auth Controls */}
          {user ? (
            <div className="hidden sm:flex items-center gap-2">
              <Link
                to="/profile"
                className="flex items-center gap-1.5 px-2.5 py-1.5 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 text-xs font-semibold whitespace-nowrap"
              >
                <UserIcon className="w-3.5 h-3.5 text-yellow-600 dark:text-yellow-400" />
                <span>{user.name?.split(' ')[0]}</span>
                <span className="text-yellow-600 dark:text-yellow-400">₹{Math.round(user.walletBalance || 0)}</span>
              </Link>
              <button
                onClick={() => { logout(); navigate('/login'); }}
                className="px-3 py-1.5 rounded bg-brown-800 text-silver-100 text-xs font-semibold hover:bg-brown-700"
              >
                {t.logout}
              </button>
            </div>
          ) : (
            <div className="hidden sm:flex items-center gap-2">
              <Link to="/login" className="px-3 py-1.5 text-xs font-semibold text-charcoal-800 dark:text-silver-200 hover:text-yellow-600">
                {t.login}
              </Link>
              <Link to="/signup" className="px-3.5 py-1.5 rounded bg-yellow-500 text-charcoal-950 text-xs font-bold hover:bg-yellow-400">
                {t.signup}
              </Link>
            </div>
          )}

          {/* Mobile & Tablet Hamburger */}
          <button
            onClick={() => setMobileMenuOpen((v) => !v)}
            aria-label="Toggle navigation menu"
            className="lg:hidden p-2 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 min-h-[36px] min-w-[36px] flex items-center justify-center"
          >
            {mobileMenuOpen ? <X className="w-4 h-4" /> : <Menu className="w-4 h-4" />}
          </button>
        </div>
      </div>

      {/* Responsive Drawer for Android / iOS / Tablet */}
      {mobileMenuOpen && (
        <div className="lg:hidden border-t border-silver-200 dark:border-charcoal-800 bg-white dark:bg-charcoal-900 px-4 py-3 space-y-3">
          <nav className="grid grid-cols-2 gap-2 text-sm font-medium">
            <Link to="/" onClick={closeMenu} className="px-3 py-2.5 rounded bg-silver-100 dark:bg-charcoal-800">{t.home}</Link>
            <Link to="/events" onClick={closeMenu} className="px-3 py-2.5 rounded bg-silver-100 dark:bg-charcoal-800">{t.explore}</Link>
            <Link to="/resale" onClick={closeMenu} className="px-3 py-2.5 rounded bg-silver-100 dark:bg-charcoal-800">{t.resale}</Link>
            <Link to="/offline-tickets" onClick={closeMenu} className="px-3 py-2.5 rounded bg-silver-100 dark:bg-charcoal-800">{t.offline}</Link>
            {user && (
              <Link to="/my-bookings" onClick={closeMenu} className="px-3 py-2.5 rounded bg-silver-100 dark:bg-charcoal-800">{t.myBookings}</Link>
            )}
            {user?.role === 'ADMIN' && (
              <Link to="/admin" onClick={closeMenu} className="px-3 py-2.5 rounded bg-brown-900 text-yellow-400 font-semibold">{t.admin}</Link>
            )}
          </nav>

          <div className="flex items-center justify-between gap-3 pt-2 border-t border-silver-200 dark:border-charcoal-800">
            <select
              value={lang}
              onChange={(e) => changeLanguage(e.target.value)}
              aria-label="Mobile Language"
              className="text-xs rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800 px-2.5 py-2"
            >
              <option value="en">English (EN)</option>
              <option value="hi">Hindi (HI)</option>
              <option value="es">Spanish (ES)</option>
            </select>

            {user ? (
              <div className="flex items-center gap-2">
                <Link to="/profile" onClick={closeMenu} className="px-3 py-2 rounded border border-silver-300 dark:border-charcoal-700 text-xs font-semibold">
                  {user.name?.split(' ')[0]} (₹{Math.round(user.walletBalance || 0)})
                </Link>
                <button
                  onClick={() => { logout(); closeMenu(); navigate('/login'); }}
                  className="px-3 py-2 rounded bg-brown-800 text-silver-100 text-xs font-semibold"
                >
                  {t.logout}
                </button>
              </div>
            ) : (
              <div className="flex items-center gap-2">
                <Link to="/login" onClick={closeMenu} className="px-3.5 py-2 rounded border border-silver-300 dark:border-charcoal-700 text-xs font-semibold">
                  {t.login}
                </Link>
                <Link to="/signup" onClick={closeMenu} className="px-3.5 py-2 rounded bg-yellow-500 text-charcoal-950 text-xs font-bold">
                  {t.signup}
                </Link>
              </div>
            )}
          </div>
        </div>
      )}
    </header>
  );
}
