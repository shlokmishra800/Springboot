export default function SeatMap({ tiers, seats, selectedSeatIds, onToggleSeat, currentUserId }) {
  return (
    <div className="space-y-4">
      <div className="grid grid-cols-2 sm:flex sm:flex-wrap items-center gap-2.5 sm:gap-4 text-xs p-3 rounded border border-silver-300 dark:border-charcoal-700 bg-silver-100 dark:bg-charcoal-800">
        <span className="flex items-center gap-1.5"><span className="w-3.5 h-3.5 rounded bg-green-600 inline-block" /> Available</span>
        <span className="flex items-center gap-1.5"><span className="w-3.5 h-3.5 rounded bg-red-600 inline-block" /> Booked</span>
        <span className="flex items-center gap-1.5"><span className="w-3.5 h-3.5 rounded bg-yellow-500 inline-block" /> Temporarily Reserved</span>
        <span className="flex items-center gap-1.5"><span className="w-3.5 h-3.5 rounded bg-blue-600 inline-block" /> Selected by You</span>
      </div>

      <div className="text-center py-2 rounded bg-brown-900 text-yellow-400 text-xs font-bold tracking-widest border border-charcoal-700">
        STAGE / ARENA VIEW
      </div>

      <div className="space-y-4">
        {tiers.map((tier) => {
          const tierSeats = seats.filter((s) => s.tierId === tier.id);
          return (
            <div key={tier.id} className="p-3 rounded border border-silver-300 dark:border-charcoal-700 bg-white dark:bg-charcoal-900">
              <div className="flex justify-between items-center mb-2 text-xs">
                <span className="font-bold text-charcoal-900 dark:text-silver-100">
                  {tier.name} — ₹{Math.round(tier.effectivePrice)}
                </span>
                <span className="text-silver-500">{tier.availableSeats} / {tier.totalSeats} free</span>
              </div>
              <div className="grid grid-cols-4 sm:flex sm:flex-wrap gap-2">
                {tierSeats.map((seat) => {
                  const isSelected = selectedSeatIds.includes(seat.id);
                  const isBooked = seat.status === 'BOOKED';
                  const isLockedByOther = seat.status === 'LOCKED' && seat.lockedByUserId !== currentUserId;

                  let btnColor = 'bg-green-600 hover:bg-green-500 text-white';
                  if (isBooked) btnColor = 'bg-red-600 text-white cursor-not-allowed opacity-85';
                  else if (isLockedByOther) btnColor = 'bg-yellow-500 text-charcoal-950 cursor-not-allowed';
                  else if (isSelected) btnColor = 'bg-blue-600 text-white ring-2 ring-blue-300';

                  return (
                    <button
                      key={seat.id}
                      type="button"
                      disabled={isBooked || isLockedByOther}
                      onClick={() => onToggleSeat(seat)}
                      className={`px-2 py-2 sm:px-2.5 sm:py-1.5 rounded text-xs font-semibold min-h-[38px] sm:min-h-0 ${btnColor}`}
                    >
                      {seat.seatLabel}
                    </button>
                  );
                })}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

