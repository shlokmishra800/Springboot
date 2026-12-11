# PassMaster — End-to-End Testing Walkthrough

This guide walks you through starting **PassMaster** and testing every feature across User, Payment, Offline/Resale, AI Chatbot, and Admin flows.

---

## 1. Prerequisites & Starting the App

1. **MySQL**: Ensure MySQL Server 8.0 is running on `localhost:3306` (configured for `root` / `root` in `backend/src/main/resources/application.properties`; `passmaster_db` is auto-created on startup).
2. **Start Backend** (runs on `http://localhost:8080`):
   ```powershell
   cd "c:\Users\shlok mishra\Desktop\React_new_Projects\PassMaster"
   .\run-backend.ps1
   ```
   Wait until you see `Started PassMasterApplication` in the terminal.
3. **Start Frontend** (in a second terminal, runs on `http://localhost:5173`):
   ```powershell
   cd "c:\Users\shlok mishra\Desktop\React_new_Projects\PassMaster"
   .\run-frontend.ps1
   ```
4. Open **http://localhost:5173** in your browser.

---

## 2. Seeded Test Accounts & Codes

| Role | Email | Password | Notes |
| --- | --- | --- | --- |
| **Customer** | `demo@passmaster.in` | `demo123` | Has sample booking `PM-DEMO01`, wallet ₹350, referral `AARA2026` |
| **Admin** | `admin@passmaster.in` | `admin123` | Full access to `/admin` Control Center |

- **Active Promo Codes**: `PASS10` (10% off above ₹400), `VIP20` (20% off above ₹1000), `WELCOME15` (15% off above ₹250)
- **Referral Code**: `AARA2026` (₹100 wallet bonus for both referrer and new user)

---

## 3. Feature-by-Feature Test Checklist

### A. Authentication & Profile
1. **Sign Up + Referral**: Open `/signup`, create a new account, and enter `AARA2026` in the Referral Code field. Verify you receive ₹100 wallet balance and 50 reward points on `/profile`.
2. **Forgot / Reset Password**: Log out, click **Login** → **Forgot Password?**, enter your email, copy the generated 6-digit demo reset code shown on screen, set a new password, and log in with it.
3. **Google Login**: On `/login`, click **Continue with Google** to test Google OAuth / sandbox quick login.
4. **Profile Update**: Go to `/profile`, change your City or Interests (e.g., `Tech,Concert`), and save.

### B. Search, Explore & Recommendations
1. On **Home** (`/`), check **Trending Events**, **Recommended For You** (AI-scored), **Nearby Events (Within 5 km)**, and **Great For Groups & Friends**.
2. Open **Explore Events** (`/events`):
   - Search by keyword (e.g., `Arijit` or `Wankhede`), filter by **Category**, **City**, **Date**, **Max Price**.
   - Toggle checkboxes: **Available Only**, **Wheelchair Accessible**, **Within 5 km**, **Weekend**, **Last-Minute Deals**, and **Group Friendly**.
   - Change the sort dropdown (`Most Popular`, `Lowest Price`, `Highest Price`, `Highest Rating`).
3. Visit an event page, return to **Home**, and verify it appears under **Recently Viewed**.

### C. Queue, Live Seat Map, Price Drop Alerts & Razorpay Checkout
1. Open **India vs Australia T20 Night Clash** (`/events/1`) while logged in as `demo@passmaster.in`:
   - Notice the **Smart Virtual Waiting Queue** banner showing Queue Position and Estimated Wait Time; wait ~8 seconds for status to switch to **Access Granted**.
   - Check the **Outdoor Weather Alert** and **Parking Info**.
2. Compare **Silver / Gold / Platinum / VIP** prices and available seat counts in **Smart Price Comparison**.
3. On the **Interactive Seat Map**:
   - Green = Available, Red = Booked, Yellow = Temporarily Reserved, Blue = Selected by You.
   - Click 2 **Gold** green seats (subtotal > ₹400), enter promo code `PASS10`, check **Split Payment with Friends**, and enter a friend's email (e.g., `friend@passmaster.in`).
4. Click **Lock Seats & Pay with Razorpay**:
   - Observe the **5-minute Seat Lock** countdown timer.
   - *Optional Failure Test*: Check **Simulate payment failure** and click Pay — verify the error appears and the locked seats turn green again.
   - *Success Test*: Leave failure unchecked, pick **UPI / Card / Net Banking / Wallet**, and complete payment.
5. **Price Drop Alert**: On any event page, subscribe to a Price Drop Alert with a target price slightly below current price (or lower the Silver tier price as Admin in Section G to trigger it) and check the Bell icon in the navbar.

### D. My Bookings, QR Tickets, PDF, Offline Access & Refunds
1. Go to **My Bookings** (`/my-bookings`):
   - View your Booking ID (`PM-XXXXXX`), scannable **QR Code**, and customer/seat details.
   - Click **PDF Ticket** to download the A5 PDF pass with embedded QR.
   - Click **Save Offline**, then open **Offline Passes** (`/offline-tickets`) to verify the ticket and QR load directly from `localStorage`.
   - Under **Group Split Payments**, click **Mark Paid** on a friend's share.
2. **Transfer Ticket**: Click **Transfer** on a confirmed booking and enter another registered email (e.g., the account you created in Step A). Verify the ticket moves to that account with a regenerated QR token.
3. **Smart Cancellation & Refund**: Click **Cancel** on an eligible booking, verify the cancellation fee % and net refundable amount preview, confirm, and check **History / Cancelled** to see the `PROCESSED` refund tracker and increased wallet balance on `/profile`.

### E. Resale Marketplace
1. On **My Bookings**, click **Resell** on a confirmed unused ticket and set a price (up to 120% of original price).
2. Log in with a different user account, go to **Resale** (`/resale`), and click **Buy Ticket**. Verify the ticket transfers to the buyer with a fresh QR code and credits the seller's wallet.

### F. UX & Support Chatbot
1. Test the **EN / HI / ES** language selector and the **Dark / Light** theme toggle in the navbar.
2. Click **Support Chat** (bottom-right) and test the quick prompts:
   - *"Where is my ticket?"*
   - *"How can I cancel my booking?"*
   - *"Is my payment successful?"*
   - *"When will I receive my refund?"*

### G. Admin Control Center (`/admin`)
Log in as `admin@passmaster.in` / `admin123` and open **Admin**:
1. **ANALYTICS**: Inspect KPI cards and Recharts graphs (Daily Revenue, Monthly Revenue, Revenue by Category, Popular Events, Active Customers, Cancellation %).
2. **QR VERIFY**: Enter `PM-DEMO01` (or any confirmed Booking Code / `QR-...` token), click **Verify Only**, then **Verify & Check-In**. Verify scanning again reports `ALREADY_CHECKED_IN`.
3. **EVENTS**: Create a new event or click `(Edit)` on a Silver tier price to lower it and trigger pending Price Drop Alerts.
4. **USERS / BOOKINGS / PAYMENTS / REFUNDS / COUPONS / FRAUD**: Block/unblock a test user, inspect transactions, create/toggle a coupon, and check/resolve any fraud alerts.

