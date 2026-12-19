package com.hotel.offline;

import com.hotel.common.DataStore;
import com.hotel.common.JsonUtil;
import com.hotel.common.Models.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.Executors;

/**
 * Offline Mode (Localhost Java Manual Entry Portal):
 * Pure Java 8 HTTP server on http://localhost:8081 backed by local offline-data/.
 * Works 100% without internet. Supports manual entry for Guests, Bookings,
 * Walk-In Check-In, Check-Out with printable receipt, Undo Check-Out, Rooms CRUD,
 * CSV Backup Export, and optional two-way sync to the companion Online Server.
 */
public class OfflineJavaWebServer {

    private static final int DEFAULT_PORT = 8081;

    private final DataStore store;
    private final HttpServer server;

    public OfflineJavaWebServer(int port, Path dataDir) throws IOException {
        this.store = new DataStore(dataDir, true);
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.setExecutor(Executors.newFixedThreadPool(8));
        this.server.createContext("/api/", new OfflineApiHandler());
        this.server.createContext("/", new OfflinePageHandler());
    }

    public void start() {
        server.start();
    }

    public static void main(String[] args) throws Exception {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0].trim()); } catch (NumberFormatException ignored) {}
        }
        Path dataDir = Paths.get(".").toAbsolutePath().normalize().resolve("offline-data");
        OfflineJavaWebServer app = new OfflineJavaWebServer(port, dataDir);
        app.start();

        System.out.println("==========================================================");
        System.out.println("  GrandStay HMS - OFFLINE JAVA MANUAL ENTRY (LOCALHOST)");
        System.out.println("==========================================================");
        System.out.println("  Offline URL   : http://localhost:" + port);
        System.out.println("  Local Storage : " + dataDir);
        System.out.println("  Internet Req. : NONE (100% Offline Java 8)");
        System.out.println("  Press Ctrl+C to stop.");
        System.out.println("==========================================================");
    }

    private class OfflineApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            String method = ex.getRequestMethod().toUpperCase();
            if ("OPTIONS".equals(method)) {
                ex.sendResponseHeaders(204, -1);
                ex.close();
                return;
            }
            String path = ex.getRequestURI().getPath();
            try {
                if ("/api/summary".equals(path) && "GET".equals(method)) {
                    Map<String, Object> out = store.getDashboardSummary();
                    out.put("mode", "OFFLINE_JAVA");
                    out.put("dataDir", store.getDataDir().toString());
                    out.put("roomsList", store.listRooms());
                    out.put("guestsList", store.listGuests("", "ALL", "ALL"));
                    out.put("bookingsList", store.listBookings("ALL", ""));
                    sendJson(ex, 200, out);
                    return;
                }
                if ("/api/guest".equals(path) && "POST".equals(method)) {
                    Map<String, Object> body = readJson(ex);
                    Guest g = Guest.fromMap(body);
                    sendJson(ex, g.id == null || g.id.isEmpty() ? 201 : 200, store.saveGuest(g).toMap());
                    return;
                }
                if ("/api/guest/delete".equals(path) && "POST".equals(method)) {
                    String id = JsonUtil.asString(readJson(ex), "id", "");
                    sendJson(ex, 200, Collections.singletonMap("deleted", store.deleteGuest(id)));
                    return;
                }
                if ("/api/booking".equals(path) && "POST".equals(method)) {
                    Map<String, Object> body = readJson(ex);
                    Booking b = Booking.fromMap(body);
                    b.source = "Offline Manual";
                    double adv = JsonUtil.asDouble(body, "advanceAmount", 0.0);
                    String advMethod = JsonUtil.asString(body, "advanceMethod", "Cash");
                    sendJson(ex, 201, store.createBooking(b, adv, advMethod).toMap());
                    return;
                }
                if ("/api/walkin".equals(path) && "POST".equals(method)) {
                    Map<String, Object> body = readJson(ex);
                    @SuppressWarnings("unchecked")
                    Map<String, Object> gMap = (Map<String, Object>) body.get("guest");
                    @SuppressWarnings("unchecked")
                    Map<String, Object> bMap = (Map<String, Object>) body.get("booking");
                    Guest g = Guest.fromMap(gMap);
                    g.id = "";
                    Booking b = Booking.fromMap(bMap);
                    b.source = "Offline Manual";
                    double amt = JsonUtil.asDouble(body, "paymentAmount", 0.0);
                    String pm = JsonUtil.asString(body, "paymentMethod", "Cash");
                    sendJson(ex, 201, store.walkInCheckIn(g, b, amt, pm).toMap());
                    return;
                }
                if ("/api/checkin".equals(path) && "POST".equals(method)) {
                    Map<String, Object> body = readJson(ex);
                    String id = JsonUtil.asString(body, "bookingId", "");
                    double amt = JsonUtil.asDouble(body, "paymentAmount", 0.0);
                    String pm = JsonUtil.asString(body, "paymentMethod", "Cash");
                    sendJson(ex, 200, store.checkIn(id, "", JsonUtil.asString(body, "idProofType", ""),
                        JsonUtil.asString(body, "idProofNumber", ""), amt, pm, "Offline manual check-in").toMap());
                    return;
                }
                if ("/api/checkout".equals(path) && "POST".equals(method)) {
                    Map<String, Object> body = readJson(ex);
                    String id = JsonUtil.asString(body, "bookingId", "");
                    double amt = JsonUtil.asDouble(body, "paymentAmount", 0.0);
                    String pm = JsonUtil.asString(body, "paymentMethod", "Cash");
                    sendJson(ex, 200, store.checkOut(id, amt, pm, "Offline manual check-out").toMap());
                    return;
                }
                if ("/api/undo-checkout".equals(path) && "POST".equals(method)) {
                    String id = JsonUtil.asString(readJson(ex), "bookingId", "");
                    sendJson(ex, 200, store.undoCheckOut(id).toMap());
                    return;
                }
                if ("/api/room".equals(path) && "POST".equals(method)) {
                    Room r = Room.fromMap(readJson(ex));
                    sendJson(ex, r.id == null || r.id.isEmpty() ? 201 : 200, store.saveRoom(r).toMap());
                    return;
                }
                if ("/api/room/delete".equals(path) && "POST".equals(method)) {
                    String id = JsonUtil.asString(readJson(ex), "id", "");
                    sendJson(ex, 200, Collections.singletonMap("deleted", store.deleteRoom(id)));
                    return;
                }
                if ("/api/cancel".equals(path) && "POST".equals(method)) {
                    String id = JsonUtil.asString(readJson(ex), "bookingId", "");
                    sendJson(ex, 200, store.cancelBooking(id, "Cancelled offline").toMap());
                    return;
                }
                if ("/api/export-csv".equals(path) && "POST".equals(method)) {
                    Path outDir = Paths.get(".").toAbsolutePath().normalize().resolve("offline-exports");
                    store.exportCsvBundle(outDir);
                    Map<String, Object> res = new LinkedHashMap<String, Object>();
                    res.put("ok", true);
                    res.put("path", outDir.toString());
                    sendJson(ex, 200, res);
                    return;
                }
                if ("/api/sync".equals(path) && "POST".equals(method)) {
                    Map<String, Object> body = readJson(ex);
                    String url = JsonUtil.asString(body, "serverUrl", "http://localhost:8080");
                    String email = JsonUtil.asString(body, "email", "admin@grandstay.com");
                    String password = JsonUtil.asString(body, "password", "Admin@123");
                    sendJson(ex, 200, syncWithOnline(url, email, password));
                    return;
                }
                sendError(ex, 404, "Endpoint not found");
            } catch (IllegalArgumentException e) {
                sendError(ex, 400, e.getMessage());
            } catch (IllegalStateException e) {
                sendError(ex, 409, e.getMessage());
            } catch (Exception e) {
                sendError(ex, 500, e.getMessage());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> syncWithOnline(String baseUrl, String email, String password) throws IOException {
        String base = baseUrl.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);

        Map<String, Object> loginPayload = new LinkedHashMap<String, Object>();
        loginPayload.put("email", email);
        loginPayload.put("password", password);
        String loginRes = httpCall(base + "/api/auth/login", "POST", JsonUtil.stringify(loginPayload), null);
        String token = JsonUtil.asString(JsonUtil.parseObject(loginRes), "token", "");
        if (token.isEmpty()) throw new IOException("Login failed on online server.");

        int pending = store.getPendingSyncCount();
        Map<String, Object> dirty = store.exportSyncPayload(true);
        String pushRes = httpCall(base + "/api/sync/push", "POST", JsonUtil.stringify(dirty), token);
        Map<String, Object> pushMap = JsonUtil.parseObject(pushRes);
        Object snap = pushMap.get("snapshot");
        if (snap instanceof Map) {
            store.mergeSyncPayload((Map<String, Object>) snap, true);
        }
        store.markAllClean();

        Map<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("ok", true);
        out.put("pushedPending", pending);
        out.put("mergedBookings", pushMap.get("mergedBookings"));
        out.put("mergedGuests", pushMap.get("mergedGuests"));
        out.put("syncedAt", DataStore.nowTs());
        return out;
    }

    private String httpCall(String urlStr, String method, String jsonBody, String token) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(4000);
        c.setReadTimeout(8000);
        c.setRequestProperty("Accept", "application/json");
        if (token != null) c.setRequestProperty("Authorization", "Bearer " + token);
        if (jsonBody != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (OutputStreamWriter w = new OutputStreamWriter(c.getOutputStream(), StandardCharsets.UTF_8)) {
                w.write(jsonBody);
            }
        }
        int code = c.getResponseCode();
        InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        if (is != null) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
        }
        String res = new String(baos.toByteArray(), StandardCharsets.UTF_8);
        if (code >= 400) throw new IOException("HTTP " + code + ": " + res);
        return res;
    }

    private class OfflinePageHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            byte[] html = buildHtml().getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            ex.getResponseHeaders().set("Cache-Control", "no-cache");
            ex.sendResponseHeaders(200, html.length);
            OutputStream os = ex.getResponseBody();
            os.write(html);
            os.close();
        }
    }

    private static Map<String, Object> readJson(HttpExchange ex) throws IOException {
        InputStream is = ex.getRequestBody();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
        String body = new String(baos.toByteArray(), StandardCharsets.UTF_8).trim();
        return body.isEmpty() ? new LinkedHashMap<String, Object>() : JsonUtil.parseObject(body);
    }

    private static void sendJson(HttpExchange ex, int status, Object payload) throws IOException {
        byte[] bytes = JsonUtil.stringify(payload).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        OutputStream os = ex.getResponseBody();
        os.write(bytes);
        os.close();
    }

    private static void sendError(HttpExchange ex, int status, String msg) throws IOException {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("error", msg);
        sendJson(ex, status, m);
    }

    private String buildHtml() {
        String today = LocalDate.now().toString();
        String tomorrow = LocalDate.now().plusDays(1).toString();
        return "<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'/>" +
            "<meta name='viewport' content='width=device-width,initial-scale=1'/>" +
            "<title>GrandStay HMS — Offline Java Manual Entry</title>" +
            "<style>" +
            ":root{--bg:#f6f3ec;--surface:#fff;--forest:#182419;--gold:#b98e3b;--gold-soft:#f5ecda;--border:#e2dacb;--text:#1c241d;--muted:#667067}" +
            "*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--text);font-family:system-ui,'Segoe UI',sans-serif;font-size:13.5px;line-height:1.45}" +
            "header{background:linear-gradient(120deg,#122014 0%,#262013 100%);color:#fff;padding:16px 26px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;box-shadow:0 4px 18px rgba(0,0,0,.18)}" +
            ".brand{display:flex;align-items:center;gap:12px}.logo{width:40px;height:40px;border-radius:10px;background:var(--gold);color:#182419;font-family:Georgia,serif;font-size:22px;font-weight:700;display:flex;align-items:center;justify-content:center}" +
            "header h1{margin:0;font-family:Georgia,serif;font-size:21px;font-weight:600}header small{color:#dfbe74;font-size:11.5px;display:block;letter-spacing:.03em}" +
            ".badge-off{background:var(--gold);color:#1a150a;padding:6px 13px;border-radius:99px;font-weight:700;font-size:11.5px;display:inline-flex;align-items:center;gap:6px}" +
            ".dot{width:8px;height:8px;border-radius:50%;background:#15803d;display:inline-block}" +
            ".wrap{max-width:1280px;margin:0 auto;padding:20px 22px 48px}" +
            ".kpis{display:grid;grid-template-columns:repeat(6,1fr);gap:11px;margin-bottom:18px}" +
            ".kpi{background:var(--surface);border:1px solid var(--border);border-left:4px solid var(--gold);border-radius:12px;padding:13px 15px;box-shadow:0 4px 14px rgba(15,36,18,.04)}" +
            ".kpi.green{border-left-color:#15803d}.kpi.blue{border-left-color:#1d4ed8}.kpi.red{border-left-color:#b42318}" +
            ".kpi span{font-size:11px;color:var(--muted);display:block;font-weight:500}.kpi strong{font-family:Georgia,serif;font-size:24px}" +
            ".tabs{display:flex;gap:7px;flex-wrap:wrap;margin-bottom:16px}" +
            ".tab{border:1px solid var(--border);background:var(--surface);color:var(--text);padding:9px 16px;border-radius:10px;font-weight:600;cursor:pointer;font-size:13px;transition:.15s}" +
            ".tab:hover{background:var(--gold-soft)}.tab.active{background:var(--forest);color:#fff;border-color:var(--forest)}" +
            ".grid2{display:grid;grid-template-columns:1fr 1fr;gap:15px;margin-bottom:15px}" +
            ".card{background:var(--surface);border:1px solid var(--border);border-radius:14px;padding:18px 20px;margin-bottom:15px;box-shadow:0 6px 20px rgba(15,36,18,.05)}" +
            ".card-head{display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:13px}" +
            ".card h3{margin:0;font-family:Georgia,serif;font-size:18px;color:var(--forest)}" +
            ".fg{display:grid;grid-template-columns:1fr 1fr;gap:11px}.fg .full{grid-column:1/-1}" +
            "label{font-size:11.5px;font-weight:600;color:var(--muted);display:block;margin-bottom:4px}" +
            "input,select{width:100%;padding:8px 10px;border:1px solid #d2cbb9;border-radius:8px;font-size:13px;background:#fff;outline:none}" +
            "input:focus,select:focus{border-color:var(--gold)}" +
            ".search{max-width:260px}" +
            ".est{background:var(--gold-soft);border:1px solid #e2cfa1;padding:9px 12px;border-radius:8px;font-size:12.5px;display:flex;justify-content:space-between;align-items:center}" +
            ".btn{border:0;border-radius:8px;padding:8px 14px;font-weight:600;cursor:pointer;font-size:12.5px;transition:.12s}.btn:hover{opacity:.9}" +
            ".btn-sm{padding:4px 9px;font-size:11.5px;border-radius:6px}" +
            ".btn-dark{background:var(--forest);color:#fff}.btn-gold{background:var(--gold);color:#1a150a}.btn-green{background:#15803d;color:#fff}.btn-red{background:#b42318;color:#fff}.btn-light{background:#ede7d9;color:var(--forest)}" +
            "table{width:100%;border-collapse:collapse;font-size:12.5px}th,td{padding:9px 9px;border-bottom:1px solid #ebe5d8;text-align:left;vertical-align:middle}" +
            "th{background:#f7f2e7;font-size:11px;text-transform:uppercase;color:#5a5446;letter-spacing:.04em}tr:hover td{background:#faf8f3}" +
            ".pill{padding:3px 9px;border-radius:99px;font-size:10.5px;font-weight:700;display:inline-block}" +
            ".AVAILABLE,.CHECKED_OUT{background:#e7f6ec;color:#146c38}.OCCUPIED,.CHECKED_IN{background:#e6efff;color:#1d4ed8}" +
            ".CONFIRMED{background:#fff4df;color:#9a6006}.MAINTENANCE,.CANCELLED{background:#fce8e8;color:#b42318}.PEND{background:#fff4df;color:#9a6006}" +
            ".rooms-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(185px,1fr));gap:11px}" +
            ".rtile{padding:12px 13px;border-radius:11px;border:1.5px solid var(--border)}" +
            ".rtile.AVAILABLE{background:#e7f6ec;border-color:#86efac}.rtile.OCCUPIED{background:#e6efff;border-color:#93c5fd}.rtile.MAINTENANCE{background:#fce8e8;border-color:#fca5a5}" +
            ".hide{display:none}.toast{position:fixed;right:20px;bottom:20px;padding:11px 16px;border-radius:10px;font-size:13px;font-weight:600;color:#fff;background:var(--forest);border-left:4px solid var(--gold);box-shadow:0 10px 26px rgba(0,0,0,.25);z-index:99}" +
            ".toast.err{background:#7f1d1d;border-left-color:#fca5a5}" +
            "@media(max-width:920px){.kpis{grid-template-columns:repeat(2,1fr)}.grid2,.fg{grid-template-columns:1fr}}" +
            "</style></head><body>" +
            "<header><div class='brand'><div class='logo'>G</div><div><h1>GrandStay HMS · Offline Java Manual Entry</h1>" +
            "<small>100% OFFLINE · Pure Java 8 · Local Database: offline-data/ · Works Without Internet</small></div></div>" +
            "<div style='display:flex;gap:10px;align-items:center;flex-wrap:wrap'>" +
            "<span id='pendingBadge' class='badge-off'><span class='dot'></span> OFFLINE · 0 pending sync</span>" +
            "</div></header>" +
            "<div class='wrap'>" +
            "<div id='kpis' class='kpis'></div>" +
            "<div class='tabs'>" +
            "<button class='tab active' onclick=\"showTab('manual',this)\">Manual Bookings &amp; Walk-In</button>" +
            "<button class='tab' onclick=\"showTab('desk',this)\">Check-In / Check-Out</button>" +
            "<button class='tab' onclick=\"showTab('guests',this)\">Guest Management</button>" +
            "<button class='tab' onclick=\"showTab('rooms',this)\">Rooms Master</button>" +
            "<button class='tab' onclick=\"showTab('sync',this)\">Optional Sync &amp; CSV Backup</button>" +
            "</div>" +

            // TAB: MANUAL ENTRY
            "<div id='tab-manual'>" +
            "<div class='grid2'>" +
            "<div class='card'><div class='card-head'><h3>Manual Booking Entry</h3><span class='pill CONFIRMED'>Saved Offline</span></div><form id='bkForm'><div class='fg'>" +
            "<div class='full'><label>Select Guest *</label><select id='bkGuest' required></select></div>" +
            "<div><label>Select Room *</label><select id='bkRoom' required></select></div>" +
            "<div><label>Rate / Night (₹)</label><input id='bkRate' type='number' min='1' required/></div>" +
            "<div><label>Check-In Date *</label><input id='bkIn' type='date' value='" + today + "' required/></div>" +
            "<div><label>Check-Out Date *</label><input id='bkOut' type='date' value='" + tomorrow + "' required/></div>" +
            "<div><label>Advance Paid (₹)</label><input id='bkAdv' type='number' min='0' value='0'/></div>" +
            "<div><label>Payment Mode</label><select id='bkMethod'><option>Cash</option><option>UPI</option><option>Card</option><option>Bank Transfer</option></select></div>" +
            "<div class='full est' id='bkEst'>Estimate: —</div>" +
            "<div class='full'><button class='btn btn-dark' type='submit' style='width:100%'>Save Offline Booking</button></div>" +
            "</div></form></div>" +

            "<div class='card'><div class='card-head'><h3>Walk-In Quick Check-In</h3><span class='pill AVAILABLE'>Auto GRC</span></div><form id='wiForm'><div class='fg'>" +
            "<div><label>Guest Full Name *</label><input id='wiName' required placeholder='Enter name'/></div>" +
            "<div><label>Mobile Number *</label><input id='wiPhone' required placeholder='+91 ...'/></div>" +
            "<div><label>ID Proof Type</label><select id='wiIdType'><option>Aadhaar</option><option>Passport</option><option>Driving License</option><option>Voter ID</option></select></div>" +
            "<div><label>ID Proof Number</label><input id='wiIdNum' placeholder='Document no.'/></div>" +
            "<div><label>Assign Room *</label><select id='wiRoom' required></select></div>" +
            "<div><label>Check-Out Date *</label><input id='wiOut' type='date' value='" + tomorrow + "' required/></div>" +
            "<div><label>Payment Now (₹)</label><input id='wiPay' type='number' min='0' value='0'/></div>" +
            "<div><label>Payment Method</label><select id='wiMethod'><option>Cash</option><option>UPI</option><option>Card</option><option>Bank Transfer</option></select></div>" +
            "<div class='full'><button class='btn btn-gold' type='submit' style='width:100%'>Check In Walk-In Guest Now</button></div>" +
            "</div></form></div>" +
            "</div>" +

            "<div class='card'><div class='card-head'><h3>All Offline Bookings</h3>" +
            "<input id='bkSearch' class='search' type='search' placeholder='Search ID, guest, room...' oninput='render()'/></div>" +
            "<div style='overflow-x:auto'><table><thead><tr>" +
            "<th>Booking</th><th>GRC</th><th>Guest</th><th>Room</th><th>Stay Dates</th><th>Source</th><th>Total</th><th>Paid</th><th>Due</th><th>Status</th><th>Sync</th><th>Actions</th>" +
            "</tr></thead><tbody id='bkBody'></tbody></table></div></div>" +
            "</div>" +

            // TAB: CHECK-IN / CHECK-OUT
            "<div id='tab-desk' class='hide'>" +
            "<div class='card'><div class='card-head'><h3>Pending Check-Ins (Confirmed Bookings)</h3></div>" +
            "<div style='overflow-x:auto'><table><thead><tr>" +
            "<th>Booking</th><th>Guest</th><th>Room</th><th>Dates</th><th>Total</th><th>Due</th><th>Action</th>" +
            "</tr></thead><tbody id='arrBody'></tbody></table></div></div>" +
            "<div class='card'><div class='card-head'><h3>In-House Guests (Active Stays)</h3></div>" +
            "<div style='overflow-x:auto'><table><thead><tr>" +
            "<th>Booking / GRC</th><th>Guest</th><th>Room</th><th>Dates</th><th>Total</th><th>Paid</th><th>Due</th><th>Action</th>" +
            "</tr></thead><tbody id='inBody'></tbody></table></div></div>" +
            "<div class='card'><div class='card-head'><h3>Checked-Out History</h3></div>" +
            "<div style='overflow-x:auto'><table><thead><tr>" +
            "<th>Booking / GRC</th><th>Guest</th><th>Room</th><th>Dates</th><th>Total</th><th>Status</th><th>Action</th>" +
            "</tr></thead><tbody id='outBody'></tbody></table></div></div>" +
            "</div>" +

            // TAB: GUESTS
            "<div id='tab-guests' class='hide'>" +
            "<div class='card'><div class='card-head'><h3 id='gFormTitle'>Add Guest Manually (Offline)</h3>" +
            "<button class='btn btn-light btn-sm hide' id='gCancelBtn' onclick='resetGuestForm()'>Cancel Edit</button></div>" +
            "<form id='gForm'><input type='hidden' id='gId'/><div class='fg'>" +
            "<div><label>Full Name *</label><input id='gName' required/></div>" +
            "<div><label>Mobile</label><input id='gPhone'/></div>" +
            "<div><label>Email</label><input id='gEmail' type='email'/></div>" +
            "<div><label>Type</label><select id='gType'><option>DOMESTIC</option><option>FOREIGN</option></select></div>" +
            "<div><label>ID Proof Type</label><select id='gIdType'><option>Aadhaar</option><option>Passport</option><option>Driving License</option><option>Voter ID</option></select></div>" +
            "<div><label>ID Proof Number</label><input id='gIdNum'/></div>" +
            "<div class='full'><label>Address / City</label><input id='gAddr'/></div>" +
            "<div class='full'><button class='btn btn-dark' type='submit' id='gSaveBtn'>Save Guest Offline</button></div>" +
            "</div></form></div>" +
            "<div class='card'><div class='card-head'><h3>Guest Directory</h3>" +
            "<input id='gSearch' class='search' type='search' placeholder='Search name, phone, ID...' oninput='render()'/></div>" +
            "<div style='overflow-x:auto'><table><thead><tr>" +
            "<th>ID / GRC</th><th>Name</th><th>Phone</th><th>Type / ID Proof</th><th>Address</th><th>Stays</th><th>Sync</th><th>Actions</th>" +
            "</tr></thead><tbody id='gBody'></tbody></table></div></div>" +
            "</div>" +

            // TAB: ROOMS
            "<div id='tab-rooms' class='hide'>" +
            "<div class='card'><div class='card-head'><h3>Live Room Board (Offline Local View)</h3></div><div id='roomsGrid' class='rooms-grid'></div></div>" +
            "<div class='card'><div class='card-head'><h3 id='rFormTitle'>Add Room</h3>" +
            "<button class='btn btn-light btn-sm hide' id='rCancelBtn' onclick='resetRoomForm()'>Cancel Edit</button></div>" +
            "<form id='rForm'><input type='hidden' id='rId'/><div class='fg'>" +
            "<div><label>Room No. *</label><input id='rNum' required placeholder='305'/></div>" +
            "<div><label>Type</label><select id='rType'><option>Standard</option><option>Deluxe</option><option>Premium</option><option>Suite</option></select></div>" +
            "<div><label>Floor</label><input id='rFloor' type='number' min='1' value='1'/></div>" +
            "<div><label>Rate / Night (₹)</label><input id='rPrice' type='number' min='1' value='3500'/></div>" +
            "<div><label>Capacity</label><input id='rCap' type='number' min='1' value='2'/></div>" +
            "<div><label>Status</label><select id='rStatus'><option>AVAILABLE</option><option>OCCUPIED</option><option>MAINTENANCE</option></select></div>" +
            "<div class='full'><button class='btn btn-dark' type='submit' id='rSaveBtn'>Save Room</button></div>" +
            "</div></form></div>" +
            "<div class='card'><div class='card-head'><h3>Rooms Master List</h3></div><div style='overflow-x:auto'><table><thead><tr>" +
            "<th>Room</th><th>Type</th><th>Floor</th><th>Rate/Night</th><th>Capacity</th><th>Status</th><th>Actions</th>" +
            "</tr></thead><tbody id='rBody'></tbody></table></div></div>" +
            "</div>" +

            // TAB: SYNC
            "<div id='tab-sync' class='hide'>" +
            "<div class='card'><h3>Optional Sync With Online Server &amp; CSV Backup</h3>" +
            "<p style='color:var(--muted);margin-top:4px'>This app runs <b>100% offline</b> even with no internet or server. Whenever you want to share local manual entries with the companion Online Server, use the sync button below or export CSV files.</p>" +
            "<form id='syncForm'><div class='fg'>" +
            "<div class='full'><label>Online Server URL</label><input id='sUrl' value='http://localhost:8080'/></div>" +
            "<div><label>Reception Email</label><input id='sEmail' value='admin@grandstay.com'/></div>" +
            "<div><label>Password</label><input id='sPass' type='password' value='Admin@123'/></div>" +
            "<div class='full' style='display:flex;gap:10px;flex-wrap:wrap;margin-top:8px'>" +
            "<button class='btn btn-gold' type='submit'>Push Offline Entries &amp; Sync Now</button>" +
            "<button class='btn btn-dark' type='button' onclick='exportCsv()'>Export Offline CSV Backup</button>" +
            "</div></div></form></div></div>" +
            "</div>" +

            "<div id='toastBox'></div>" +
            "<script>" +
            "let DATA=null;" +
            "function esc(s){return String(s==null?'':s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/\"/g,'&quot;').replace(/'/g,'&#39;');}" +
            "function toast(t,err){const el=document.createElement('div');el.className='toast'+(err?' err':'');el.textContent=t;toastBox.appendChild(el);setTimeout(()=>el.remove(),3800);}" +
            "function showTab(id,el){['manual','desk','guests','rooms','sync'].forEach(t=>document.getElementById('tab-'+t).classList.toggle('hide',t!==id));document.querySelectorAll('.tab').forEach(b=>b.classList.remove('active'));el.classList.add('active');}" +
            "async function api(p,o){const r=await fetch(p,Object.assign({headers:{'Content-Type':'application/json'}},o||{}));const d=await r.json().catch(()=>({}));if(!r.ok)throw new Error(d.error||'Error');return d;}" +
            "async function load(){DATA=await api('/api/summary');render();}" +
            "function updateEst(){const n=Math.max(0,Math.round((new Date(bkOut.value)-new Date(bkIn.value))/86400000));const sub=n*(+bkRate.value||0);const tot=Math.round(sub*1.12*100)/100;bkEst.innerHTML=`<span>${n} night(s) × ₹${bkRate.value||0} + 12% GST</span><strong>Total: ₹${tot}</strong>`;}" +
            "function render(){" +
            "const d=DATA;pendingBadge.innerHTML=\"<span class='dot'></span> OFFLINE · \"+d.pendingSyncCount+\" pending sync\";" +
            "kpis.innerHTML=`<div class='kpi'><span>Total Rooms</span><strong>${d.totalRooms}</strong></div>`+" +
            "`<div class='kpi green'><span>Available</span><strong>${d.availableRooms}</strong></div>`+" +
            "`<div class='kpi blue'><span>Occupied</span><strong>${d.occupiedRooms}</strong></div>`+" +
            "`<div class='kpi'><span>Occupancy</span><strong>${d.occupancyPct}%</strong></div>`+" +
            "`<div class='kpi'><span>Arrivals Today</span><strong>${d.checkInsToday}</strong></div>`+" +
            "`<div class='kpi red'><span>Balance Due</span><strong>₹${d.balanceDueNow}</strong></div>`;" +
            "const prevG=bkGuest.value,prevR=bkRoom.value;" +
            "bkGuest.innerHTML=d.guestsList.map(g=>`<option value='${esc(g.id)}'>${esc(g.fullName)} (${esc(g.phone)})</option>`).join('');" +
            "if(prevG)bkGuest.value=prevG;" +
            "const rOpts=d.roomsList.filter(r=>r.status!=='MAINTENANCE').map(r=>`<option value='${esc(r.id)}' data-rate='${r.pricePerNight}'>Room ${esc(r.number)} — ${esc(r.type)} (₹${r.pricePerNight})</option>`).join('');" +
            "bkRoom.innerHTML=rOpts;wiRoom.innerHTML=rOpts;if(prevR)bkRoom.value=prevR;" +
            "const sel=bkRoom.options[bkRoom.selectedIndex];if(sel&&!bkRate.dataset.touched)bkRate.value=sel.dataset.rate;updateEst();" +
            "const bq=(bkSearch.value||'').toLowerCase();" +
            "const bl=d.bookingsList.filter(b=>!bq||(b.id+' '+b.guestName+' '+b.roomNumber+' '+b.grcNumber+' '+b.status).toLowerCase().includes(bq));" +
            "bkBody.innerHTML=bl.map(b=>`<tr><td><b>${esc(b.id)}</b></td><td>${esc(b.grcNumber||'—')}</td><td>${esc(b.guestName)}</td><td>Room ${esc(b.roomNumber)}</td><td>${esc(b.checkInDate)} → ${esc(b.checkOutDate)}</td><td>${esc(b.source)}</td><td>₹${b.totalAmount}</td><td>₹${b.amountPaid}</td><td><b>₹${b.balanceDue}</b></td><td><span class='pill ${esc(b.status)}'>${esc(b.status)}</span></td><td>${b.dirty?\"<span class='pill PEND'>Pending</span>\":'Synced'}</td><td>${b.status==='CONFIRMED'?`<button class='btn btn-green btn-sm' onclick=\"doCheckIn('${esc(b.id)}')\">Check In</button> <button class='btn btn-red btn-sm' onclick=\"doCancel('${esc(b.id)}')\">Cancel</button>`:''}${b.status==='CHECKED_IN'?`<button class='btn btn-gold btn-sm' onclick=\"doCheckOut('${esc(b.id)}',${b.balanceDue})\">Check Out</button>`:''}${b.status==='CHECKED_OUT'?`<button class='btn btn-light btn-sm' onclick='printReceipt(${JSON.stringify(b)})'>Receipt</button>`:''}</td></tr>`).join('')||'<tr><td colspan=12 style=\"text-align:center;color:#777\">No bookings found.</td></tr>';" +
            "arrBody.innerHTML=d.bookingsList.filter(b=>b.status==='CONFIRMED').map(b=>`<tr><td><b>${esc(b.id)}</b></td><td>${esc(b.guestName)} (${esc(b.guestPhone)})</td><td>Room ${esc(b.roomNumber)}</td><td>${esc(b.checkInDate)} → ${esc(b.checkOutDate)}</td><td>₹${b.totalAmount}</td><td>₹${b.balanceDue}</td><td><button class='btn btn-green btn-sm' onclick=\"doCheckIn('${esc(b.id)}')\">Check In Now</button></td></tr>`).join('')||'<tr><td colspan=7 style=\"text-align:center;color:#777\">No pending check-ins.</td></tr>';" +
            "inBody.innerHTML=d.bookingsList.filter(b=>b.status==='CHECKED_IN').map(b=>`<tr><td><b>${esc(b.id)}</b> · ${esc(b.grcNumber)}</td><td>${esc(b.guestName)}</td><td>Room ${esc(b.roomNumber)}</td><td>${esc(b.checkInDate)} → ${esc(b.checkOutDate)}</td><td>₹${b.totalAmount}</td><td>₹${b.amountPaid}</td><td><b>₹${b.balanceDue}</b></td><td><button class='btn btn-gold btn-sm' onclick=\"doCheckOut('${esc(b.id)}',${b.balanceDue})\">Settle &amp; Check Out</button></td></tr>`).join('')||'<tr><td colspan=8 style=\"text-align:center;color:#777\">No in-house guests.</td></tr>';" +
            "outBody.innerHTML=d.bookingsList.filter(b=>b.status==='CHECKED_OUT').map(b=>`<tr><td><b>${esc(b.id)}</b> · ${esc(b.grcNumber)}</td><td>${esc(b.guestName)}</td><td>Room ${esc(b.roomNumber)}</td><td>${esc(b.checkInDate)} → ${esc(b.checkOutDate)}</td><td>₹${b.totalAmount}</td><td><span class='pill CHECKED_OUT'>CHECKED OUT</span></td><td><button class='btn btn-light btn-sm' onclick='printReceipt(${JSON.stringify(b)})'>Print</button> <button class='btn btn-light btn-sm' onclick=\"undoOut('${esc(b.id)}')\">Undo</button></td></tr>`).join('')||'<tr><td colspan=7 style=\"text-align:center;color:#777\">No checkout history yet.</td></tr>';" +
            "const gq=(gSearch.value||'').toLowerCase();" +
            "const gl=d.guestsList.filter(g=>!gq||(g.id+' '+g.fullName+' '+g.phone+' '+g.idProofNumber).toLowerCase().includes(gq));" +
            "gBody.innerHTML=gl.map(g=>`<tr><td><b>${esc(g.id)}</b><br/><small>${esc(g.grcNumber||'')}</small></td><td><b>${esc(g.fullName)}</b></td><td>${esc(g.phone)}</td><td>${esc(g.guestType)} · ${esc(g.idProofType)} ${esc(g.idProofNumber)}</td><td>${esc(g.address)}</td><td>${g.stayCount}</td><td>${g.dirty?\"<span class='pill PEND'>Pending</span>\":'Synced'}</td><td><button class='btn btn-light btn-sm' onclick='editGuest(${JSON.stringify(g)})'>Edit</button> <button class='btn btn-red btn-sm' onclick=\"delGuest('${esc(g.id)}')\">Delete</button></td></tr>`).join('')||'<tr><td colspan=8 style=\"text-align:center;color:#777\">No guests found.</td></tr>';" +
            "roomsGrid.innerHTML=d.roomsList.map(r=>`<div class='rtile ${esc(r.status)}'><b>Room ${esc(r.number)}</b> <span class='pill ${esc(r.status)}'>${esc(r.status)}</span><div style='font-size:12px;margin-top:3px'>${esc(r.type)} · Floor ${r.floor}</div><div style='font-size:12px'>₹${r.pricePerNight} / night</div>${r.currentBooking?`<div style='margin-top:6px;padding-top:5px;border-top:1px dashed rgba(0,0,0,.15);font-weight:600;font-size:12px'>${esc(r.currentBooking.guestName)}</div>`:''}</div>`).join('');" +
            "rBody.innerHTML=d.roomsList.map(r=>`<tr><td><b>Room ${esc(r.number)}</b></td><td>${esc(r.type)}</td><td>Floor ${r.floor}</td><td>₹${r.pricePerNight}</td><td>${r.capacity}</td><td><span class='pill ${esc(r.status)}'>${esc(r.status)}</span></td><td><button class='btn btn-light btn-sm' onclick='editRoom(${JSON.stringify(r)})'>Edit</button> <button class='btn btn-red btn-sm' onclick=\"delRoom('${esc(r.id)}')\">Delete</button></td></tr>`).join('');" +
            "}" +
            "bkRoom.addEventListener('change',e=>{const o=e.target.options[e.target.selectedIndex];if(o)bkRate.value=o.dataset.rate;delete bkRate.dataset.touched;updateEst();});" +
            "bkRate.addEventListener('input',()=>{bkRate.dataset.touched='1';updateEst();});bkIn.addEventListener('change',updateEst);bkOut.addEventListener('change',updateEst);" +
            "bkForm.addEventListener('submit',async e=>{e.preventDefault();try{await api('/api/booking',{method:'POST',body:JSON.stringify({guestId:bkGuest.value,roomId:bkRoom.value,ratePerNight:+bkRate.value,checkInDate:bkIn.value,checkOutDate:bkOut.value,advanceAmount:+bkAdv.value,advanceMethod:bkMethod.value,gstPercent:12,adults:2,mealPlan:'CP'})});toast('Offline booking saved! Marked pending sync.');load();}catch(err){toast(err.message,true);}});" +
            "wiForm.addEventListener('submit',async e=>{e.preventDefault();try{const r=wiRoom.options[wiRoom.selectedIndex];const b=await api('/api/walkin',{method:'POST',body:JSON.stringify({guest:{fullName:wiName.value,phone:wiPhone.value,idProofType:wiIdType.value,idProofNumber:wiIdNum.value,guestType:'DOMESTIC'},booking:{roomId:wiRoom.value,checkInDate:'" + today + "',checkOutDate:wiOut.value,ratePerNight:+(r?r.dataset.rate:0),gstPercent:12,adults:2,mealPlan:'CP'},paymentAmount:+wiPay.value,paymentMethod:wiMethod.value})});e.target.reset();toast('Walk-in checked in! GRC: '+b.grcNumber);load();}catch(err){toast(err.message,true);}});" +
            "function editGuest(g){gId.value=g.id;gName.value=g.fullName;gPhone.value=g.phone;gEmail.value=g.email;gType.value=g.guestType;gIdType.value=g.idProofType||'Aadhaar';gIdNum.value=g.idProofNumber;gAddr.value=g.address;gFormTitle.textContent='Edit Guest '+g.id;gSaveBtn.textContent='Update Guest';gCancelBtn.classList.remove('hide');}" +
            "function resetGuestForm(){gForm.reset();gId.value='';gFormTitle.textContent='Add Guest Manually (Offline)';gSaveBtn.textContent='Save Guest Offline';gCancelBtn.classList.add('hide');}" +
            "gForm.addEventListener('submit',async e=>{e.preventDefault();try{await api('/api/guest',{method:'POST',body:JSON.stringify({id:gId.value,fullName:gName.value,phone:gPhone.value,email:gEmail.value,guestType:gType.value,idProofType:gIdType.value,idProofNumber:gIdNum.value,address:gAddr.value})});resetGuestForm();toast('Guest saved offline!');load();}catch(err){toast(err.message,true);}});" +
            "async function delGuest(id){if(!confirm('Delete guest '+id+'?'))return;try{await api('/api/guest/delete',{method:'POST',body:JSON.stringify({id})});toast('Guest deleted.');load();}catch(err){toast(err.message,true);}}" +
            "function editRoom(r){rId.value=r.id;rNum.value=r.number;rType.value=r.type;rFloor.value=r.floor;rPrice.value=r.pricePerNight;rCap.value=r.capacity;rStatus.value=r.status;rFormTitle.textContent='Edit Room '+r.number;rSaveBtn.textContent='Update Room';rCancelBtn.classList.remove('hide');}" +
            "function resetRoomForm(){rForm.reset();rId.value='';rFormTitle.textContent='Add Room';rSaveBtn.textContent='Save Room';rCancelBtn.classList.add('hide');}" +
            "rForm.addEventListener('submit',async e=>{e.preventDefault();try{await api('/api/room',{method:'POST',body:JSON.stringify({id:rId.value,number:rNum.value,type:rType.value,floor:+rFloor.value,pricePerNight:+rPrice.value,capacity:+rCap.value,status:rStatus.value})});resetRoomForm();toast('Room saved offline!');load();}catch(err){toast(err.message,true);}});" +
            "async function delRoom(id){if(!confirm('Delete room '+id+'?'))return;try{await api('/api/room/delete',{method:'POST',body:JSON.stringify({id})});toast('Room deleted.');load();}catch(err){toast(err.message,true);}}" +
            "syncForm.addEventListener('submit',async e=>{e.preventDefault();try{const r=await api('/api/sync',{method:'POST',body:JSON.stringify({serverUrl:sUrl.value,email:sEmail.value,password:sPass.value})});toast('Synced! Pushed '+r.pushedPending+' offline record(s).');load();}catch(err){toast(err.message,true);}});" +
            "async function doCheckIn(id){const idNum=prompt('Verify ID proof number (optional):','');if(idNum===null)return;try{const b=await api('/api/checkin',{method:'POST',body:JSON.stringify({bookingId:id,idProofNumber:idNum})});toast('Checked in! GRC: '+b.grcNumber);load();}catch(err){toast(err.message,true);}}" +
            "async function doCheckOut(id,due){const p=prompt('Final payment amount to collect (₹):',due);if(p===null)return;try{const b=await api('/api/checkout',{method:'POST',body:JSON.stringify({bookingId:id,paymentAmount:+p,paymentMethod:'Cash'})});toast('Checked out '+id+'! Room is now AVAILABLE.');load();printReceipt(b);}catch(err){toast(err.message,true);}}" +
            "async function undoOut(id){try{await api('/api/undo-checkout',{method:'POST',body:JSON.stringify({bookingId:id})});toast('Checkout undone.');load();}catch(err){toast(err.message,true);}}" +
            "async function doCancel(id){if(!confirm('Cancel '+id+'?'))return;try{await api('/api/cancel',{method:'POST',body:JSON.stringify({bookingId:id})});toast('Cancelled '+id);load();}catch(err){toast(err.message,true);}}" +
            "async function exportCsv(){try{const r=await api('/api/export-csv',{method:'POST',body:'{}'});toast('CSV exported to '+r.path);}catch(err){toast(err.message,true);}}" +
            "function printReceipt(b){const w=window.open('','_blank','width=680,height=600');if(!w)return;w.document.write(`<!DOCTYPE html><html><head><title>Receipt ${esc(b.id)}</title><style>body{font-family:Georgia,serif;padding:34px;color:#1c241d}h1{margin:0;color:#182419}table{width:100%;border-collapse:collapse;margin:18px 0;font-family:sans-serif;font-size:13px}td,th{padding:8px;border-bottom:1px solid #ddd;text-align:left}.tot td{font-weight:700;font-size:15px;border-top:2px solid #182419}@media print{button{display:none}}</style></head><body><h1>GrandStay Hotel (Offline)</h1><p style='font-family:sans-serif;font-size:12px;color:#666'>Booking: ${esc(b.id)} · GRC: ${esc(b.grcNumber||'—')} · Guest: ${esc(b.guestName)}</p><table><tr><td>Room</td><td>Room ${esc(b.roomNumber)} (${esc(b.roomType)})</td></tr><tr><td>Dates</td><td>${esc(b.checkInDate)} to ${esc(b.checkOutDate)} (${b.nights}N)</td></tr><tr><td>Room Rent</td><td>₹${b.subtotal}</td></tr><tr><td>GST (${b.gstPercent}%)</td><td>₹${b.gstAmount}</td></tr><tr class='tot'><td>Total Bill</td><td>₹${b.totalAmount}</td></tr><tr><td>Paid</td><td>₹${b.amountPaid}</td></tr><tr><td>Balance Due</td><td>₹${b.balanceDue}</td></tr></table><button onclick='window.print()'>Print Receipt</button></body></html>`);w.document.close();}" +
            "load();" +
            "</script></body></html>";
    }
}
