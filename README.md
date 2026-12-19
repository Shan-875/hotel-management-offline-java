# GrandStay HMS — Offline Java Hotel Management Software

> **Live Working Demo (GitHub Pages — Offline-Capable):**
> - **Offline Manual Entry Portal:** https://shan-875.github.io/hotel-management-offline-java/
> *(Caches via Service Worker & persists in browser `localStorage` so it continues working even without internet after loading! For the pure Java 8 local server & Swing desktop app, clone the repo and run `run-offline-web.bat` or `run-offline-desktop.bat`.)*
>
> **College Mini Project · 100% Offline Java Edition**  
> Built in **pure Java 8** with **zero internet requirement** and **zero external dependencies**. Staff can perform full manual entry for room bookings, guests, and check-in/check-out even when completely offline — via either a **Localhost Web Portal** (`http://localhost:8081`) or a **Java Swing Desktop GUI App**.

---

## Core Features (Works Without Internet!)
- **Manual Room Bookings:** Select guest & room, enter dates & rate, auto-calculate nights + 12% GST, record advance payment, prevent double-bookings (`409 Conflict`)
- **Walk-In Quick Check-In:** Add a new walk-in guest + assign room + check in immediately with auto **GRC** generation
- **Check-In / Check-Out:** Pending arrivals, in-house stays, bill settlement, **printable receipt**, checkout history, and **Undo Checkout**
- **Guest Management:** Add, edit, delete, and search guest profiles (Domestic/Foreign, ID proof details)
- **Rooms Master:** Visual floor status board (`AVAILABLE`, `OCCUPIED`, `MAINTENANCE`) + full Add/Edit/Delete CRUD
- **CSV Backup Export:** Export `rooms.csv`, `guests.csv`, and `bookings.csv` into `offline-exports/`
- **Optional Sync:** When internet / the companion Online Server is available, push pending offline manual entries with 1 click

---

## Two Ways to Run Offline

### Option A — Offline Java Localhost Portal (`http://localhost:8081`)
```bash
build.bat
run-offline-web.bat
```
Open `http://localhost:8081/` in any browser — served directly by pure Java 8, zero internet needed.

### Option B — Offline Java Swing Desktop App (GUI Window)
```bash
build.bat
run-offline-desktop.bat
```
**Demo Login (Swing App):** `admin@grandstay.com` / `Admin@123`

On Linux/macOS:
```bash
mkdir -p out
javac -encoding UTF-8 -d out src/com/hotel/common/*.java src/com/hotel/offline/*.java
java -cp out com.hotel.offline.OfflineJavaWebServer 8081
# or Swing GUI:
java -cp out com.hotel.offline.HotelOfflineApp
```

---

## Offline Architecture

```mermaid
flowchart LR
    U["Reception Staff\n(No Internet Needed)"] --> W["OfflineJavaWebServer\n(http://localhost:8081)"]
    U --> D["HotelOfflineApp\n(Java Swing Desktop GUI)"]
    W --> S["DataStore\n(offlineMode = true)"]
    D --> S
    S --> DB[("offline-data/*.json\n(Schema: database/schema.sql)")]
    S --> CSV["offline-exports/*.csv"]
    S -.->|"Optional 1-Click Sync"| ON["Online Server\n(Companion Repo :8080)"]
```

Every record created or edited offline is flagged with `dirty = true` until you optionally sync it with the companion Online Edition.

---

## Database Schema
Normalized relational SQL schema (SQLite / MySQL / PostgreSQL compatible) is included in [`database/schema.sql`](database/schema.sql) covering `users`, `rooms`, `guests`, `bookings`, and `payments`.

---

## Companion Online Repository
The **Online Web Edition** (Customer Online Booking Website + Reception Portal) is maintained in its own separate repository:  
`https://github.com/Shan-875/hotel-management-online`

---

## Project Structure
```
hotel-management-offline-java/
├── src/com/hotel/
│   ├── common/      DataStore, Models, JsonUtil, SecurityUtil, SeedData
│   └── offline/     OfflineJavaWebServer (localhost:8081) & HotelOfflineApp (Swing GUI)
├── database/        schema.sql (Normalized SQL relational schema)
├── build.bat
├── run-offline-web.bat
├── run-offline-desktop.bat
└── README.md
```
