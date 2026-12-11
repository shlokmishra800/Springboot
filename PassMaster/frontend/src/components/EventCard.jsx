import { Link } from 'react-router-dom';
import { Calendar, Heart, MapPin, Star, Accessibility } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';

export default function EventCard({ event, onToggleWishlist, wishlisted }) {
  const { t } = useLanguage();
  const dateStr = event.eventDateTime
    ? new Date(event.eventDateTime).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
    : 'TBA';

  return (
    <div className="rounded-lg border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900 overflow-hidden flex flex-col justify-between">
      <div>
        <div className="bg-brown-900 px-4 py-3 border-b border-charcoal-700 flex items-center justify-between">
          <span className="text-xs font-bold uppercase tracking-wider text-yellow-400">{event.category}</span>
          <div className="flex items-center gap-2">
            {event.lastMinuteDealPercent > 0 && (
              <span className="bg-yellow-500 text-charcoal-950 text-[10px] font-bold px-2 py-0.5 rounded">
                {event.lastMinuteDealPercent}% OFF DEAL
              </span>
            )}
            {onToggleWishlist && (
              <button
                onClick={() => onToggleWishlist(event.id)}
                aria-label="Wishlist"
                className="text-silver-300 hover:text-yellow-400"
              >
                <Heart className={`w-4 h-4 ${wishlisted ? 'fill-yellow-400 text-yellow-400' : ''}`} />
              </button>
            )}
          </div>
        </div>

        <div className="p-4 space-y-2.5">
          <h3 className="font-bold text-base text-charcoal-900 dark:text-silver-100 line-clamp-1">{event.title}</h3>
          <p className="text-xs text-silver-500 dark:text-silver-400 line-clamp-2">{event.description}</p>

          <div className="text-xs text-charcoal-700 dark:text-silver-300 space-y-1 pt-1">
            <div className="flex items-center gap-1.5">
              <Calendar className="w-3.5 h-3.5 text-yellow-600 dark:text-yellow-400" />
              <span>{dateStr}</span>
            </div>
            <div className="flex items-center gap-1.5">
              <MapPin className="w-3.5 h-3.5 text-yellow-600 dark:text-yellow-400" />
              <span>{event.venue}, {event.city} ({event.distanceKm} km)</span>
            </div>
          </div>

          <div className="flex items-center justify-between pt-2 text-xs">
            <span className="flex items-center gap-1 font-semibold text-yellow-600 dark:text-yellow-400">
              <Star className="w-3.5 h-3.5 fill-current" /> {event.ratingAvg} ({event.reviewCount})
            </span>
            {event.wheelchairAccessible && (
              <span className="flex items-center gap-1 text-silver-500 dark:text-silver-400">
                <Accessibility className="w-3.5 h-3.5" /> Accessible
              </span>
            )}
          </div>

          {/* Popularity Meter */}
          <div className="pt-1">
            <div className="flex justify-between text-[11px] text-silver-500 mb-1">
              <span>Popularity</span>
              <span>{event.popularityScore}%</span>
            </div>
            <div className="h-1.5 rounded bg-silver-200 dark:bg-charcoal-800 overflow-hidden">
              <div className="h-full bg-yellow-500" style={{ width: `${event.popularityScore}%` }} />
            </div>
          </div>
        </div>
      </div>

      <div className="px-4 py-3 border-t border-silver-200 dark:border-charcoal-800 bg-silver-100/60 dark:bg-charcoal-800/60 flex items-center justify-between">
        <div>
          <span className="text-[11px] text-silver-500 block">From</span>
          <span className="text-base font-bold text-charcoal-900 dark:text-silver-100">
            ₹{Math.round(event.effectiveBasePrice)}
          </span>
          {event.lastMinuteDealPercent > 0 && (
            <span className="text-xs line-through text-silver-500 ml-1.5">₹{Math.round(event.basePrice)}</span>
          )}
        </div>
        <Link
          to={`/events/${event.id}`}
          className="px-4 py-2 rounded bg-yellow-500 text-charcoal-950 text-xs font-bold hover:bg-yellow-400"
        >
          {t.bookNow}
        </Link>
      </div>
    </div>
  );
}

