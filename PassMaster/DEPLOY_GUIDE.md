# PassMaster — Live Hosting & Sharing Guide

You can share **PassMaster** with friends either **permanently on the cloud (recommended)** or **instantly from your PC** in under 2 minutes.

---

## Option A: Permanent Cloud Hosting (Free Tiers)

Your project is already configured for cloud deployment with:
- `backend/Dockerfile` (Java 21 + Maven multi-stage build)
- `backend/src/main/resources/application.properties` (`PORT`, `MYSQL_URL`, `MYSQL_USER`, `MYSQL_PASSWORD`, `JWT_SECRET`, `GEMINI_API_KEY`)
- `frontend/src/services/api.js` (`VITE_API_URL` support)
- `frontend/vercel.json` (SPA routing rewrite for React Router)

### Step 1: Push Code to GitHub
From `c:\Users\shlok mishra\Desktop\React_new_Projects`:
```powershell
git add PassMaster
git commit -m "Add PassMaster online ticket booking system"
git push origin main
```

### Step 2: Create a Free Cloud MySQL Database
1. Sign up on **Aiven** (https://aiven.io — free MySQL tier) or **TiDB Cloud** (https://tidbcloud.com — MySQL-compatible free serverless tier) or **Railway** (https://railway.app).
2. Create a MySQL database named `passmaster_db` (or use the default database name provided).
3. Copy your connection details:
   - Host, Port, Database Name, Username, Password.
   - Format your JDBC URL as:
     ```text
     jdbc:mysql://<HOST>:<PORT>/<DB_NAME>?useSSL=true&requireSSL=true&serverTimezone=UTC
     ```
     *(If using Railway/local without SSL, use `useSSL=false&allowPublicKeyRetrieval=true`.)*

### Step 3: Deploy Spring Boot Backend (Render / Railway / Koyeb)
1. Create a new **Web Service** connected to your GitHub repo (`shlokmishra800/Development`).
2. Set **Root Directory** to `PassMaster/backend`.
3. Select **Docker** runtime (it will automatically use `PassMaster/backend/Dockerfile`).
4. Add these **Environment Variables**:
   - `MYSQL_URL` = your JDBC URL from Step 2
   - `MYSQL_USER` = your MySQL username
   - `MYSQL_PASSWORD` = your MySQL password
   - `JWT_SECRET` = a long random secret string (32+ characters)
   - `GEMINI_API_KEY` = your Gemini API key
   - *(Optional)* `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `GOOGLE_CLIENT_ID` (leave blank to keep built-in Sandbox modes active)
5. Deploy and copy your live backend URL (for example: `https://passmaster-api.onrender.com`).
6. Test it in browser: open `https://passmaster-api.onrender.com/api/events` — you should see the JSON list of seeded events.

### Step 4: Deploy React Frontend (Vercel)
1. Go to **Vercel** (https://vercel.com) → **Add New Project** → import your GitHub repository.
2. Set **Root Directory** to `PassMaster/frontend`.
3. Set **Framework Preset** to `Vite`.
4. Add **Environment Variable**:
   - `VITE_API_URL` = `https://passmaster-api.onrender.com/api` *(replace with your exact backend URL + `/api`)*
5. Click **Deploy**.
6. Once deployed, share the Vercel link (e.g., `https://passmaster.vercel.app`) with your friends!

---

## Option B: Instant Temporary Live Link from Your PC (1 Minute)

If you want friends to test right now on their phones without setting up cloud accounts:
1. Start Backend (`.\run-backend.ps1`) and Frontend (`.\run-frontend.ps1`).
2. Note: Because Vite runs on `5173` and proxies `/api` to `localhost:8080`, exposing port `5173` exposes **both** frontend and backend APIs through one tunnel!
3. Run **Cloudflare Quick Tunnel** (`cloudflared`) or **ngrok**:
   ```powershell
   winget install Cloudflare.cloudflared
   cloudflared tunnel --url http://localhost:5173
   ```
   *(Allow Vite host access if needed by adding `allowedHosts: true` under `server:` in `frontend/vite.config.js`.)*
4. Share the generated `https://....trycloudflare.com` URL with your friends! *(Active as long as your PC and terminals stay open.)*

---

## Demo Accounts to Share with Friends
- **Customer Login**: `demo@passmaster.in` / `demo123` (or ask friends to click **Sign Up** with referral code `AARA2026` to get ₹100 bonus!)
- **Admin Login**: `admin@passmaster.in` / `admin123`
- **Promo Codes**: `PASS10`, `VIP20`, `WELCOME15`

