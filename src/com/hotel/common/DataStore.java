package com.hotel.common;

import com.hotel.common.Models.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Thread-safe persistent JSON datastore and hotel business logic.
 * Shared by both the Online REST Backend and the Offline Java Desktop App.
 */
public class DataStore {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path dataDir;
    private final boolean offlineMode;

    private final List<User> users = new ArrayList<User>();
    private final List<Room> rooms = new ArrayList<Room>();
    private final List<Guest> guests = new ArrayList<Guest>();
    private final List<Booking> bookings = new ArrayList<Booking>();
    private final List<Payment> payments = new ArrayList<Payment>();
    private int grcCounter = 6;
    private int bookingCounter = 1009;
    private int guestCounter = 1008;
    private int paymentCounter = 100;

    public DataStore(Path dataDir, boolean offlineMode) {
        this.dataDir = dataDir;
        this.offlineMode = offlineMode;
        init();
    }

    private synchronized void init() {
        try {
            Files.createDirectories(dataDir);
            Path roomsFile = dataDir.resolve("rooms.json");
            if (!Files.exists(roomsFile)) {
                users.clear(); rooms.clear(); guests.clear(); bookings.clear(); payments.clear();
                SeedData.populate(users, rooms, guests, bookings, payments);
                recalcCounters();
                saveAll();
            } else {
                loadAll();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize data directory: " + dataDir, e);
        }
    }

    @SuppressWarnings("unchecked")
    private void loadAll() throws IOException {
        users.clear();
        rooms.clear();
        guests.clear();
        bookings.clear();
        payments.clear();

        for (Object o : readList("users.json")) users.add(User.fromMap((Map<String, Object>) o));
        for (Object o : readList("rooms.json")) rooms.add(Room.fromMap((Map<String, Object>) o));
        for (Object o : readList("guests.json")) guests.add(Guest.fromMap((Map<String, Object>) o));
        for (Object o : readList("bookings.json")) bookings.add(Booking.fromMap((Map<String, Object>) o));
        for (Object o : readList("payments.json")) payments.add(Payment.fromMap((Map<String, Object>) o));

        Path metaFile = dataDir.resolve("meta.json");
        if (Files.exists(metaFile)) {
            Map<String, Object> meta = JsonUtil.parseObject(readText(metaFile));
            grcCounter = JsonUtil.asInt(meta, "grcCounter", grcCounter);
            bookingCounter = JsonUtil.asInt(meta, "bookingCounter", bookingCounter);
            guestCounter = JsonUtil.asInt(meta, "guestCounter", guestCounter);
            paymentCounter = JsonUtil.asInt(meta, "paymentCounter", paymentCounter);
        }
        recalcCounters();
    }

    private void recalcCounters() {
        for (Booking b : bookings) {
            bookingCounter = Math.max(bookingCounter, extractTrailingNum(b.id));
            grcCounter = Math.max(grcCounter, extractTrailingNum(b.grcNumber));
        }
        for (Guest g : guests) {
            guestCounter = Math.max(guestCounter, extractTrailingNum(g.id));
            grcCounter = Math.max(grcCounter, extractTrailingNum(g.grcNumber));
        }
        for (Payment p : payments) {
            paymentCounter = Math.max(paymentCounter, extractTrailingNum(p.id));
        }
    }

    private int extractTrailingNum(String s) {
        if (s == null || s.isEmpty()) return 0;
        int idx = s.lastIndexOf('-');
        if (idx < 0 || idx == s.length() - 1) return 0;
        try {
            return Integer.parseInt(s.substring(idx + 1).replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private synchronized void saveAll() {
        try {
            List<Map<String, Object>> ul = new ArrayList<Map<String, Object>>();
            for (User u : users) ul.add(u.toMap(true));
            writeTextAtomic(dataDir.resolve("users.json"), JsonUtil.stringifyPretty(ul));

            List<Map<String, Object>> rl = new ArrayList<Map<String, Object>>();
            for (Room r : rooms) rl.add(r.toMap());
            writeTextAtomic(dataDir.resolve("rooms.json"), JsonUtil.stringifyPretty(rl));

            List<Map<String, Object>> gl = new ArrayList<Map<String, Object>>();
            for (Guest g : guests) gl.add(g.toMap());
            writeTextAtomic(dataDir.resolve("guests.json"), JsonUtil.stringifyPretty(gl));

            List<Map<String, Object>> bl = new ArrayList<Map<String, Object>>();
            for (Booking b : bookings) bl.add(b.toMap());
            writeTextAtomic(dataDir.resolve("bookings.json"), JsonUtil.stringifyPretty(bl));

            List<Map<String, Object>> pl = new ArrayList<Map<String, Object>>();
            for (Payment p : payments) pl.add(p.toMap());
            writeTextAtomic(dataDir.resolve("payments.json"), JsonUtil.stringifyPretty(pl));

            Map<String, Object> meta = new LinkedHashMap<String, Object>();
            meta.put("grcCounter", grcCounter);
            meta.put("bookingCounter", bookingCounter);
            meta.put("guestCounter", guestCounter);
            meta.put("paymentCounter", paymentCounter);
            meta.put("lastSavedAt", nowTs());
            meta.put("offlineMode", offlineMode);
            writeTextAtomic(dataDir.resolve("meta.json"), JsonUtil.stringifyPretty(meta));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save datastore", e);
        }
    }

    private List<Object> readList(String filename) throws IOException {
        Path f = dataDir.resolve(filename);
        if (!Files.exists(f)) return new ArrayList<Object>();
        String text = readText(f).trim();
        if (text.isEmpty()) return new ArrayList<Object>();
        return JsonUtil.parseArray(text);
    }

    private String readText(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private void writeTextAtomic(Path target, String content) throws IOException {
        Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        Files.write(tmp, content.getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static String nowTs() {
        return LocalDateTime.now().format(TS);
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public Path getDataDir() {
        return dataDir;
    }

    // ==================== AUTH ====================

    public synchronized User authenticate(String email, String password) {
        if (email == null || password == null) return null;
        String cleanEmail = email.trim().toLowerCase();
        for (User u : users) {
            if (u.email.equalsIgnoreCase(cleanEmail) &&
                SecurityUtil.verifyPassword(password, u.salt, u.passwordHash)) {
                return u;
            }
        }
        return null;
    }

    // ==================== DASHBOARD ====================

    public synchronized Map<String, Object> getDashboardSummary() {
        String today = LocalDate.now().toString();
        int totalRooms = rooms.size();
        int available = 0;
        int occupied = 0;
        int maintenance = 0;
        for (Room r : rooms) {
            if ("AVAILABLE".equals(r.status)) available++;
            else if ("OCCUPIED".equals(r.status)) occupied++;
            else if ("MAINTENANCE".equals(r.status)) maintenance++;
        }

        int checkInsToday = 0;
        int checkOutsToday = 0;
        int inHouseBookings = 0;
        double totalStayValue = 0;
        double totalPaid = 0;
        double balanceDue = 0;
        List<Map<String, Object>> arrivals = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> departures = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> activeStays = new ArrayList<Map<String, Object>>();

        for (Booking b : bookings) {
            if ("CANCELLED".equals(b.status)) continue;
            if (!"CHECKED_OUT".equals(b.status)) {
                totalStayValue += b.totalAmount;
                totalPaid += b.amountPaid;
                balanceDue += Math.max(0.0, b.totalAmount - b.amountPaid);
            }
            if ("CONFIRMED".equals(b.status) && today.equals(b.checkInDate)) {
                checkInsToday++;
                arrivals.add(b.toMap());
            }
            if ("CHECKED_IN".equals(b.status)) {
                inHouseBookings++;
                activeStays.add(b.toMap());
                if (today.equals(b.checkOutDate)) {
                    checkOutsToday++;
                    departures.add(b.toMap());
                }
            }
        }

        double occupancyPct = totalRooms == 0 ? 0 : round2((occupied * 100.0) / totalRooms);

        Map<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("today", today);
        out.put("totalRooms", totalRooms);
        out.put("availableRooms", available);
        out.put("occupiedRooms", occupied);
        out.put("maintenanceRooms", maintenance);
        out.put("occupancyPct", occupancyPct);
        out.put("checkInsToday", checkInsToday);
        out.put("checkOutsToday", checkOutsToday);
        out.put("inHouseCount", inHouseBookings);
        out.put("totalGuests", guests.size());
        out.put("totalBookings", bookings.size());
        out.put("totalStayValue", round2(totalStayValue));
        out.put("paymentsReceived", round2(totalPaid));
        out.put("balanceDueNow", round2(balanceDue));
        out.put("pendingSyncCount", getPendingSyncCount());
        out.put("arrivalsToday", arrivals);
        out.put("departuresToday", departures);
        out.put("activeStays", activeStays);
        out.put("rooms", enrichRooms());
        return out;
    }

    private List<Map<String, Object>> enrichRooms() {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Room r : rooms) {
            Map<String, Object> rm = r.toMap();
            Booking active = findActiveBookingForRoom(r.id);
            if (active != null) {
                rm.put("currentBooking", active.toMap());
            }
            out.add(rm);
        }
        return out;
    }

    private Booking findActiveBookingForRoom(String roomId) {
        String today = LocalDate.now().toString();
        for (Booking b : bookings) {
            if (roomId.equals(b.roomId) && "CHECKED_IN".equals(b.status)) return b;
        }
        for (Booking b : bookings) {
            if (roomId.equals(b.roomId) && "CONFIRMED".equals(b.status) && today.equals(b.checkInDate)) return b;
        }
        return null;
    }

    // ==================== ROOMS ====================

    public synchronized List<Map<String, Object>> listRooms() {
        rooms.sort(Comparator.comparingInt((Room r) -> r.floor).thenComparing(r -> r.number));
        return enrichRooms();
    }

    public synchronized Room findRoomById(String id) {
        for (Room r : rooms) if (r.id.equals(id)) return r;
        return null;
    }

    public synchronized Room findRoomByNumber(String number) {
        for (Room r : rooms) if (r.number.equalsIgnoreCase(number)) return r;
        return null;
    }

    public synchronized Room saveRoom(Room input) {
        if (input.number == null || input.number.trim().isEmpty()) {
            throw new IllegalArgumentException("Room number is required.");
        }
        String cleanNum = input.number.trim();
        if (input.pricePerNight <= 0) {
            throw new IllegalArgumentException("Price per night must be greater than zero.");
        }
        if (input.capacity <= 0) input.capacity = 2;
        if (input.floor <= 0) input.floor = 1;
        if (input.type == null || input.type.trim().isEmpty()) input.type = "Standard";
        if (input.status == null || input.status.trim().isEmpty()) input.status = "AVAILABLE";

        Room existing = (input.id != null && !input.id.isEmpty()) ? findRoomById(input.id) : null;
        for (Room r : rooms) {
            if (r.number.equalsIgnoreCase(cleanNum) && (existing == null || !r.id.equals(existing.id))) {
                throw new IllegalArgumentException("Room number " + cleanNum + " already exists.");
            }
        }

        String now = nowTs();
        if (existing == null) {
            input.id = (input.id == null || input.id.isEmpty()) ? "RM-" + cleanNum.replaceAll("[^A-Za-z0-9]", "") : input.id;
            if (findRoomById(input.id) != null) {
                input.id = "RM-" + System.currentTimeMillis();
            }
            input.number = cleanNum;
            input.status = input.status.toUpperCase();
            input.updatedAt = now;
            input.dirty = offlineMode;
            rooms.add(input);
            saveAll();
            return input;
        } else {
            existing.number = cleanNum;
            existing.type = input.type.trim();
            existing.floor = input.floor;
            existing.pricePerNight = round2(input.pricePerNight);
            existing.capacity = input.capacity;
            existing.status = input.status.toUpperCase();
            existing.notes = input.notes == null ? "" : input.notes.trim();
            existing.updatedAt = now;
            existing.dirty = offlineMode;
            saveAll();
            return existing;
        }
    }

    public synchronized boolean deleteRoom(String id) {
        for (Booking b : bookings) {
            if (id.equals(b.roomId) && ("CHECKED_IN".equals(b.status) || "CONFIRMED".equals(b.status))) {
                throw new IllegalStateException("Cannot delete room with active or confirmed bookings.");
            }
        }
        boolean removed = rooms.removeIf(r -> r.id.equals(id));
        if (removed) saveAll();
        return removed;
    }

    public synchronized List<Map<String, Object>> getAvailableRooms(String checkIn, String checkOut, String excludeBookingId, String roomType) {
        LocalDate in = parseDate(checkIn, "Check-in date");
        LocalDate out = parseDate(checkOut, "Check-out date");
        if (!out.isAfter(in)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date.");
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Room r : rooms) {
            if ("MAINTENANCE".equals(r.status)) continue;
            if (roomType != null && !roomType.isEmpty() && !"ALL".equalsIgnoreCase(roomType) && !r.type.equalsIgnoreCase(roomType)) {
                continue;
            }
            if (isRoomAvailableForDates(r.id, in, out, excludeBookingId)) {
                result.add(r.toMap());
            }
        }
        return result;
    }

    private boolean isRoomAvailableForDates(String roomId, LocalDate checkIn, LocalDate checkOut, String excludeBookingId) {
        for (Booking b : bookings) {
            if (!roomId.equals(b.roomId)) continue;
            if (excludeBookingId != null && excludeBookingId.equals(b.id)) continue;
            if ("CANCELLED".equals(b.status) || "CHECKED_OUT".equals(b.status)) continue;
            try {
                LocalDate bIn = LocalDate.parse(b.checkInDate);
                LocalDate bOut = LocalDate.parse(b.checkOutDate);
                if (checkIn.isBefore(bOut) && bIn.isBefore(checkOut)) {
                    return false;
                }
            } catch (Exception ignored) {}
        }
        return true;
    }

    // ==================== GUESTS ====================

    public synchronized List<Map<String, Object>> listGuests(String query, String guestType, String stayStatus) {
        String q = query == null ? "" : query.trim().toLowerCase();
        String gt = guestType == null ? "" : guestType.trim().toUpperCase();
        String ss = stayStatus == null ? "" : stayStatus.trim().toUpperCase();

        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Guest g : guests) {
            if (!gt.isEmpty() && !"ALL".equals(gt) && !gt.equals(g.guestType.toUpperCase())) continue;
            boolean checkedIn = isGuestCheckedIn(g.id);
            if ("CHECKED_IN".equals(ss) && !checkedIn) continue;
            if ("NOT_CHECKED_IN".equals(ss) && checkedIn) continue;

            if (!q.isEmpty()) {
                String hay = (g.id + " " + g.fullName + " " + g.phone + " " + g.email + " " + g.idProofNumber + " " + g.grcNumber).toLowerCase();
                if (!hay.contains(q)) continue;
            }
            Map<String, Object> m = g.toMap();
            m.put("isCheckedIn", checkedIn);
            m.put("stayCount", countGuestStays(g.id));
            out.add(m);
        }
        out.sort((a, b) -> String.valueOf(b.get("createdAt")).compareTo(String.valueOf(a.get("createdAt"))));
        return out;
    }

    public synchronized Guest findGuestById(String id) {
        for (Guest g : guests) if (g.id.equals(id)) return g;
        return null;
    }

    private boolean isGuestCheckedIn(String guestId) {
        for (Booking b : bookings) {
            if (guestId.equals(b.guestId) && "CHECKED_IN".equals(b.status)) return true;
        }
        return false;
    }

    private int countGuestStays(String guestId) {
        int c = 0;
        for (Booking b : bookings) {
            if (guestId.equals(b.guestId) && !"CANCELLED".equals(b.status)) c++;
        }
        return c;
    }

    public synchronized List<Map<String, Object>> getGuestHistory(String guestId) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Booking b : bookings) {
            if (guestId.equals(b.guestId)) out.add(b.toMap());
        }
        out.sort((a, b) -> String.valueOf(b.get("checkInDate")).compareTo(String.valueOf(a.get("checkInDate"))));
        return out;
    }

    public synchronized Guest saveGuest(Guest input) {
        if (input.fullName == null || input.fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Guest full name is required.");
        }
        String now = nowTs();
        Guest existing = (input.id != null && !input.id.isEmpty()) ? findGuestById(input.id) : null;
        if (existing == null) {
            guestCounter++;
            input.id = (input.id == null || input.id.isEmpty()) ? "GST-" + guestCounter : input.id;
            input.fullName = input.fullName.trim();
            input.guestType = (input.guestType == null || input.guestType.trim().isEmpty()) ? "DOMESTIC" : input.guestType.toUpperCase();
            if (input.nationality == null || input.nationality.trim().isEmpty()) {
                input.nationality = "DOMESTIC".equals(input.guestType) ? "Indian" : "";
            }
            input.createdAt = now;
            input.updatedAt = now;
            input.dirty = offlineMode;
            guests.add(input);
            saveAll();
            return input;
        } else {
            existing.fullName = input.fullName.trim();
            existing.phone = nz(input.phone);
            existing.email = nz(input.email);
            existing.guestType = (input.guestType == null || input.guestType.trim().isEmpty()) ? "DOMESTIC" : input.guestType.toUpperCase();
            existing.idProofType = nz(input.idProofType);
            existing.idProofNumber = nz(input.idProofNumber);
            existing.address = nz(input.address);
            existing.nationality = nz(input.nationality);
            existing.gender = nz(input.gender);
            existing.dob = nz(input.dob);
            existing.notes = nz(input.notes);
            existing.updatedAt = now;
            existing.dirty = offlineMode;

            // Keep denormalized booking names/phones fresh
            for (Booking b : bookings) {
                if (existing.id.equals(b.guestId)) {
                    b.guestName = existing.fullName;
                    b.guestPhone = existing.phone;
                }
            }
            saveAll();
            return existing;
        }
    }

    public synchronized boolean deleteGuest(String id) {
        for (Booking b : bookings) {
            if (id.equals(b.guestId) && ("CHECKED_IN".equals(b.status) || "CONFIRMED".equals(b.status))) {
                throw new IllegalStateException("Cannot delete guest with active or confirmed bookings.");
            }
        }
        boolean removed = guests.removeIf(g -> g.id.equals(id));
        if (removed) saveAll();
        return removed;
    }

    // ==================== BOOKINGS ====================

    public synchronized List<Map<String, Object>> listBookings(String statusFilter, String query) {
        String sf = statusFilter == null ? "ALL" : statusFilter.trim().toUpperCase();
        String q = query == null ? "" : query.trim().toLowerCase();
        String today = LocalDate.now().toString();

        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Booking b : bookings) {
            boolean matchesStatus;
            if ("ALL".equals(sf)) matchesStatus = true;
            else if ("ARRIVALS_TODAY".equals(sf)) matchesStatus = "CONFIRMED".equals(b.status) && today.equals(b.checkInDate);
            else if ("CHECKOUTS_TODAY".equals(sf)) matchesStatus = "CHECKED_IN".equals(b.status) && today.equals(b.checkOutDate);
            else matchesStatus = sf.equals(b.status);

            if (!matchesStatus) continue;
            if (!q.isEmpty()) {
                String hay = (b.id + " " + b.guestName + " " + b.guestPhone + " " + b.roomNumber + " " + b.roomType + " " + b.grcNumber + " " + b.source).toLowerCase();
                if (!hay.contains(q)) continue;
            }
            out.add(b.toMap());
        }
        out.sort((a, b) -> String.valueOf(b.get("createdAt")).compareTo(String.valueOf(a.get("createdAt"))));
        return out;
    }

    public synchronized Booking findBookingById(String id) {
        for (Booking b : bookings) if (b.id.equals(id)) return b;
        return null;
    }

    public synchronized Map<String, Object> getBookingDetails(String id) {
        Booking b = findBookingById(id);
        if (b == null) return null;
        Map<String, Object> m = b.toMap();
        Guest g = findGuestById(b.guestId);
        Room r = findRoomById(b.roomId);
        m.put("guest", g == null ? null : g.toMap());
        m.put("room", r == null ? null : r.toMap());
        m.put("payments", getPaymentsForBooking(id));
        return m;
    }

    public synchronized List<Map<String, Object>> getPaymentsForBooking(String bookingId) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Payment p : payments) {
            if (bookingId.equals(p.bookingId)) out.add(p.toMap());
        }
        return out;
    }

    public synchronized Booking createBooking(Booking input, double advanceAmount, String advanceMethod) {
        Guest g = findGuestById(input.guestId);
        if (g == null) throw new IllegalArgumentException("Selected guest not found.");
        Room r = findRoomById(input.roomId);
        if (r == null) throw new IllegalArgumentException("Selected room not found.");
        if ("MAINTENANCE".equals(r.status)) {
            throw new IllegalStateException("Room " + r.number + " is under maintenance.");
        }

        LocalDate in = parseDate(input.checkInDate, "Check-in date");
        LocalDate out = parseDate(input.checkOutDate, "Check-out date");
        if (!out.isAfter(in)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date.");
        }
        if (!isRoomAvailableForDates(r.id, in, out, null)) {
            throw new IllegalStateException("Room " + r.number + " is already booked for those dates.");
        }

        int nights = (int) ChronoUnit.DAYS.between(in, out);
        double rate = input.ratePerNight > 0 ? round2(input.ratePerNight) : r.pricePerNight;
        double gstPct = input.gstPercent >= 0 ? input.gstPercent : 12.0;
        double subtotal = round2(nights * rate);
        double gstAmt = round2(subtotal * gstPct / 100.0);
        double total = round2(subtotal + gstAmt);

        bookingCounter++;
        String now = nowTs();
        Booking b = new Booking();
        b.id = "BK-" + bookingCounter;
        b.guestId = g.id;
        b.guestName = g.fullName;
        b.guestPhone = g.phone;
        b.roomId = r.id;
        b.roomNumber = r.number;
        b.roomType = r.type;
        b.checkInDate = in.toString();
        b.checkOutDate = out.toString();
        b.nights = nights;
        b.adults = Math.max(1, input.adults);
        b.children = Math.max(0, input.children);
        b.mealPlan = (input.mealPlan == null || input.mealPlan.isEmpty()) ? "CP" : input.mealPlan;
        b.ratePerNight = rate;
        b.gstPercent = gstPct;
        b.subtotal = subtotal;
        b.gstAmount = gstAmt;
        b.totalAmount = total;
        b.amountPaid = 0.0;
        b.source = (input.source == null || input.source.trim().isEmpty())
            ? (offlineMode ? "Offline Manual" : "Online")
            : input.source.trim();
        b.status = "CONFIRMED";
        b.notes = nz(input.notes);
        b.createdAt = now;
        b.updatedAt = now;
        b.dirty = offlineMode;

        bookings.add(b);
        if (advanceAmount > 0) {
            addPaymentInternal(b, advanceAmount, advanceMethod, "ADVANCE", "Booking advance payment");
        }
        saveAll();
        return b;
    }

    public synchronized Booking updateBooking(String id, Booking input) {
        Booking b = findBookingById(id);
        if (b == null) throw new IllegalArgumentException("Booking not found: " + id);
        if ("CANCELLED".equals(b.status)) throw new IllegalStateException("Cannot edit a cancelled booking.");

        Room r = (input.roomId != null && !input.roomId.isEmpty()) ? findRoomById(input.roomId) : findRoomById(b.roomId);
        if (r == null) throw new IllegalArgumentException("Room not found.");

        LocalDate in = parseDate(input.checkInDate != null && !input.checkInDate.isEmpty() ? input.checkInDate : b.checkInDate, "Check-in date");
        LocalDate out = parseDate(input.checkOutDate != null && !input.checkOutDate.isEmpty() ? input.checkOutDate : b.checkOutDate, "Check-out date");
        if (!out.isAfter(in)) throw new IllegalArgumentException("Check-out date must be after check-in date.");

        if (!"CHECKED_OUT".equals(b.status) && !isRoomAvailableForDates(r.id, in, out, b.id)) {
            throw new IllegalStateException("Room " + r.number + " is already booked for those dates.");
        }

        String oldRoomId = b.roomId;
        int nights = (int) ChronoUnit.DAYS.between(in, out);
        double rate = input.ratePerNight > 0 ? round2(input.ratePerNight) : r.pricePerNight;
        double gstPct = input.gstPercent >= 0 ? input.gstPercent : b.gstPercent;
        double subtotal = round2(nights * rate);
        double gstAmt = round2(subtotal * gstPct / 100.0);

        b.roomId = r.id;
        b.roomNumber = r.number;
        b.roomType = r.type;
        b.checkInDate = in.toString();
        b.checkOutDate = out.toString();
        b.nights = nights;
        b.adults = Math.max(1, input.adults > 0 ? input.adults : b.adults);
        b.children = Math.max(0, input.children);
        b.mealPlan = (input.mealPlan != null && !input.mealPlan.isEmpty()) ? input.mealPlan : b.mealPlan;
        b.ratePerNight = rate;
        b.gstPercent = gstPct;
        b.subtotal = subtotal;
        b.gstAmount = gstAmt;
        b.totalAmount = round2(subtotal + gstAmt);
        if (input.source != null && !input.source.trim().isEmpty()) b.source = input.source.trim();
        if (input.notes != null) b.notes = input.notes.trim();
        b.updatedAt = nowTs();
        b.dirty = offlineMode;

        if ("CHECKED_IN".equals(b.status) && !oldRoomId.equals(r.id)) {
            Room oldRoom = findRoomById(oldRoomId);
            if (oldRoom != null) {
                oldRoom.status = "AVAILABLE";
                oldRoom.updatedAt = nowTs();
                oldRoom.dirty = offlineMode;
            }
            r.status = "OCCUPIED";
            r.updatedAt = nowTs();
            r.dirty = offlineMode;
        }
        saveAll();
        return b;
    }

    public synchronized Booking cancelBooking(String id, String reason) {
        Booking b = findBookingById(id);
        if (b == null) throw new IllegalArgumentException("Booking not found.");
        if ("CHECKED_IN".equals(b.status)) {
            throw new IllegalStateException("Guest is currently checked in. Check out first instead of cancelling.");
        }
        if ("CHECKED_OUT".equals(b.status)) {
            throw new IllegalStateException("Cannot cancel a completed booking.");
        }
        b.status = "CANCELLED";
        if (reason != null && !reason.trim().isEmpty()) {
            b.notes = (b.notes == null || b.notes.isEmpty() ? "" : b.notes + " | ") + "Cancelled: " + reason.trim();
        }
        b.updatedAt = nowTs();
        b.dirty = offlineMode;
        saveAll();
        return b;
    }

    // ==================== CHECK-IN / CHECK-OUT ====================

    public synchronized Booking checkIn(String bookingId, String assignRoomId, String idProofType,
                                        String idProofNumber, double extraPayment, String paymentMethod, String notes) {
        Booking b = findBookingById(bookingId);
        if (b == null) throw new IllegalArgumentException("Booking not found.");
        if (!"CONFIRMED".equals(b.status)) {
            throw new IllegalStateException("Only CONFIRMED bookings can be checked in (current: " + b.status + ").");
        }

        Room room = (assignRoomId != null && !assignRoomId.isEmpty()) ? findRoomById(assignRoomId) : findRoomById(b.roomId);
        if (room == null) throw new IllegalArgumentException("Assigned room not found.");
        if ("MAINTENANCE".equals(room.status)) {
            throw new IllegalStateException("Room " + room.number + " is under maintenance.");
        }
        if ("OCCUPIED".equals(room.status) && !isRoomFreeOfOtherCheckIns(room.id, b.id)) {
            throw new IllegalStateException("Room " + room.number + " is currently occupied by another guest.");
        }

        Guest guest = findGuestById(b.guestId);
        String now = nowTs();
        if (guest != null) {
            if (idProofType != null && !idProofType.trim().isEmpty()) guest.idProofType = idProofType.trim();
            if (idProofNumber != null && !idProofNumber.trim().isEmpty()) guest.idProofNumber = idProofNumber.trim();
            if (guest.grcNumber == null || guest.grcNumber.isEmpty()) {
                guest.grcNumber = nextGrc();
            }
            guest.updatedAt = now;
            guest.dirty = offlineMode;
            b.grcNumber = guest.grcNumber;
        } else if (b.grcNumber == null || b.grcNumber.isEmpty()) {
            b.grcNumber = nextGrc();
        }

        b.roomId = room.id;
        b.roomNumber = room.number;
        b.roomType = room.type;
        b.status = "CHECKED_IN";
        b.checkInTime = now;
        if (notes != null && !notes.trim().isEmpty()) {
            b.notes = (b.notes == null || b.notes.isEmpty() ? "" : b.notes + " | ") + notes.trim();
        }
        b.updatedAt = now;
        b.dirty = offlineMode;

        room.status = "OCCUPIED";
        room.updatedAt = now;
        room.dirty = offlineMode;

        if (extraPayment > 0) {
            addPaymentInternal(b, extraPayment, paymentMethod, "CHECKIN", "Check-in payment");
        }
        saveAll();
        return b;
    }

    public synchronized Booking walkInCheckIn(Guest guestInput, Booking bookingInput, double paymentAmount, String paymentMethod) {
        Guest g = saveGuest(guestInput);
        bookingInput.guestId = g.id;
        if (bookingInput.checkInDate == null || bookingInput.checkInDate.isEmpty()) {
            bookingInput.checkInDate = LocalDate.now().toString();
        }
        if (bookingInput.checkOutDate == null || bookingInput.checkOutDate.isEmpty()) {
            bookingInput.checkOutDate = LocalDate.now().plusDays(1).toString();
        }
        if (bookingInput.source == null || bookingInput.source.isEmpty()) {
            bookingInput.source = offlineMode ? "Offline Manual" : "Walk-in";
        }
        Booking b = createBooking(bookingInput, 0, paymentMethod);
        return checkIn(b.id, b.roomId, g.idProofType, g.idProofNumber, paymentAmount, paymentMethod, "Walk-in check-in");
    }

    public synchronized Booking checkOut(String bookingId, double finalPayment, String paymentMethod, String notes) {
        Booking b = findBookingById(bookingId);
        if (b == null) throw new IllegalArgumentException("Booking not found.");
        if (!"CHECKED_IN".equals(b.status)) {
            throw new IllegalStateException("Only CHECKED_IN bookings can be checked out (current: " + b.status + ").");
        }

        String now = nowTs();
        if (finalPayment > 0) {
            addPaymentInternal(b, finalPayment, paymentMethod, "CHECKOUT", "Final checkout settlement");
        }

        b.status = "CHECKED_OUT";
        b.checkOutTime = now;
        if (notes != null && !notes.trim().isEmpty()) {
            b.notes = (b.notes == null || b.notes.isEmpty() ? "" : b.notes + " | ") + "Checkout: " + notes.trim();
        }
        b.updatedAt = now;
        b.dirty = offlineMode;

        Room room = findRoomById(b.roomId);
        if (room != null) {
            room.status = "AVAILABLE";
            room.updatedAt = now;
            room.dirty = offlineMode;
        }
        saveAll();
        return b;
    }

    public synchronized Booking undoCheckOut(String bookingId) {
        Booking b = findBookingById(bookingId);
        if (b == null) throw new IllegalArgumentException("Booking not found.");
        if (!"CHECKED_OUT".equals(b.status)) {
            throw new IllegalStateException("Only CHECKED_OUT bookings can be restored.");
        }
        Room room = findRoomById(b.roomId);
        if (room != null && "OCCUPIED".equals(room.status)) {
            throw new IllegalStateException("Room " + room.number + " is already occupied by another guest.");
        }
        String now = nowTs();
        b.status = "CHECKED_IN";
        b.checkOutTime = "";
        b.updatedAt = now;
        b.dirty = offlineMode;
        if (room != null) {
            room.status = "OCCUPIED";
            room.updatedAt = now;
            room.dirty = offlineMode;
        }
        saveAll();
        return b;
    }

    public synchronized Payment addPayment(String bookingId, double amount, String method, String type, String notes) {
        Booking b = findBookingById(bookingId);
        if (b == null) throw new IllegalArgumentException("Booking not found.");
        if (amount <= 0) throw new IllegalArgumentException("Payment amount must be greater than zero.");
        Payment p = addPaymentInternal(b, amount, method, type, notes);
        saveAll();
        return p;
    }

    private Payment addPaymentInternal(Booking b, double amount, String method, String type, String notes) {
        paymentCounter++;
        String now = nowTs();
        Payment p = new Payment();
        p.id = "PAY-" + paymentCounter;
        p.bookingId = b.id;
        p.amount = round2(amount);
        p.method = (method == null || method.trim().isEmpty()) ? "Cash" : method.trim();
        p.type = (type == null || type.trim().isEmpty()) ? "ADVANCE" : type.toUpperCase();
        p.notes = nz(notes);
        p.paidAt = now;
        p.source = offlineMode ? "OFFLINE_MANUAL" : "ONLINE";
        p.updatedAt = now;
        p.dirty = offlineMode;
        payments.add(p);

        b.amountPaid = round2(b.amountPaid + p.amount);
        b.updatedAt = now;
        b.dirty = offlineMode;
        return p;
    }

    private boolean isRoomFreeOfOtherCheckIns(String roomId, String bookingId) {
        for (Booking b : bookings) {
            if (roomId.equals(b.roomId) && "CHECKED_IN".equals(b.status) && !bookingId.equals(b.id)) {
                return false;
            }
        }
        return true;
    }

    private String nextGrc() {
        grcCounter++;
        return String.format("GRC-%d-%03d", LocalDate.now().getYear(), grcCounter);
    }

    private LocalDate parseDate(String s, String label) {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException(label + " is required.");
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid " + label + " (use YYYY-MM-DD).");
        }
    }

    private String nz(String s) {
        return s == null ? "" : s.trim();
    }

    // ==================== SYNC (ONLINE <-> OFFLINE JAVA) ====================

    public synchronized int getPendingSyncCount() {
        int c = 0;
        for (Room r : rooms) if (r.dirty) c++;
        for (Guest g : guests) if (g.dirty) c++;
        for (Booking b : bookings) if (b.dirty) c++;
        for (Payment p : payments) if (p.dirty) c++;
        return c;
    }

    public synchronized Map<String, Object> exportSyncPayload(boolean dirtyOnly) {
        List<Map<String, Object>> rl = new ArrayList<Map<String, Object>>();
        for (Room r : rooms) if (!dirtyOnly || r.dirty) rl.add(r.toMap());

        List<Map<String, Object>> gl = new ArrayList<Map<String, Object>>();
        for (Guest g : guests) if (!dirtyOnly || g.dirty) gl.add(g.toMap());

        List<Map<String, Object>> bl = new ArrayList<Map<String, Object>>();
        for (Booking b : bookings) if (!dirtyOnly || b.dirty) bl.add(b.toMap());

        List<Map<String, Object>> pl = new ArrayList<Map<String, Object>>();
        for (Payment p : payments) if (!dirtyOnly || p.dirty) pl.add(p.toMap());

        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("exportedAt", nowTs());
        payload.put("rooms", rl);
        payload.put("guests", gl);
        payload.put("bookings", bl);
        payload.put("payments", pl);
        return payload;
    }

    @SuppressWarnings("unchecked")
    public synchronized Map<String, Object> mergeSyncPayload(Map<String, Object> payload, boolean markClean) {
        int mergedRooms = 0, mergedGuests = 0, mergedBookings = 0, mergedPayments = 0;

        Object rObj = payload.get("rooms");
        if (rObj instanceof List) {
            for (Object o : (List<Object>) rObj) {
                Room incoming = Room.fromMap((Map<String, Object>) o);
                incoming.dirty = !markClean && incoming.dirty;
                Room cur = findRoomById(incoming.id);
                if (cur == null) {
                    rooms.add(incoming);
                    mergedRooms++;
                } else if (isNewer(incoming.updatedAt, cur.updatedAt)) {
                    int idx = rooms.indexOf(cur);
                    rooms.set(idx, incoming);
                    mergedRooms++;
                }
            }
        }

        Object gObj = payload.get("guests");
        if (gObj instanceof List) {
            for (Object o : (List<Object>) gObj) {
                Guest incoming = Guest.fromMap((Map<String, Object>) o);
                incoming.dirty = !markClean && incoming.dirty;
                Guest cur = findGuestById(incoming.id);
                if (cur == null) {
                    guests.add(incoming);
                    mergedGuests++;
                } else if (isNewer(incoming.updatedAt, cur.updatedAt)) {
                    int idx = guests.indexOf(cur);
                    guests.set(idx, incoming);
                    mergedGuests++;
                }
            }
        }

        Object bObj = payload.get("bookings");
        if (bObj instanceof List) {
            for (Object o : (List<Object>) bObj) {
                Booking incoming = Booking.fromMap((Map<String, Object>) o);
                incoming.dirty = !markClean && incoming.dirty;
                Booking cur = findBookingById(incoming.id);
                if (cur == null) {
                    bookings.add(incoming);
                    mergedBookings++;
                } else if (isNewer(incoming.updatedAt, cur.updatedAt)) {
                    int idx = bookings.indexOf(cur);
                    bookings.set(idx, incoming);
                    mergedBookings++;
                }
            }
        }

        Object pObj = payload.get("payments");
        if (pObj instanceof List) {
            for (Object o : (List<Object>) pObj) {
                Payment incoming = Payment.fromMap((Map<String, Object>) o);
                incoming.dirty = !markClean && incoming.dirty;
                Payment cur = findPaymentById(incoming.id);
                if (cur == null) {
                    payments.add(incoming);
                    mergedPayments++;
                }
            }
        }

        recalcCounters();
        saveAll();

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("mergedRooms", mergedRooms);
        result.put("mergedGuests", mergedGuests);
        result.put("mergedBookings", mergedBookings);
        result.put("mergedPayments", mergedPayments);
        result.put("syncedAt", nowTs());
        return result;
    }

    public synchronized void markAllClean() {
        for (Room r : rooms) r.dirty = false;
        for (Guest g : guests) g.dirty = false;
        for (Booking b : bookings) b.dirty = false;
        for (Payment p : payments) p.dirty = false;
        saveAll();
    }

    private Payment findPaymentById(String id) {
        for (Payment p : payments) if (p.id.equals(id)) return p;
        return null;
    }

    private boolean isNewer(String incoming, String current) {
        if (current == null || current.isEmpty()) return true;
        if (incoming == null || incoming.isEmpty()) return false;
        return incoming.compareTo(current) >= 0;
    }

    public synchronized void exportCsvBundle(Path outDir) throws IOException {
        Files.createDirectories(outDir);

        StringBuilder roomsCsv = new StringBuilder("ID,Number,Type,Floor,PricePerNight,Capacity,Status,Notes\n");
        for (Room r : rooms) {
            roomsCsv.append(csv(r.id)).append(',').append(csv(r.number)).append(',')
                .append(csv(r.type)).append(',').append(r.floor).append(',')
                .append(r.pricePerNight).append(',').append(r.capacity).append(',')
                .append(csv(r.status)).append(',').append(csv(r.notes)).append('\n');
        }
        writeTextAtomic(outDir.resolve("rooms.csv"), roomsCsv.toString());

        StringBuilder guestsCsv = new StringBuilder("ID,GRC,FullName,Phone,Email,Type,IDProofType,IDProofNumber,Address,Nationality\n");
        for (Guest g : guests) {
            guestsCsv.append(csv(g.id)).append(',').append(csv(g.grcNumber)).append(',')
                .append(csv(g.fullName)).append(',').append(csv(g.phone)).append(',')
                .append(csv(g.email)).append(',').append(csv(g.guestType)).append(',')
                .append(csv(g.idProofType)).append(',').append(csv(g.idProofNumber)).append(',')
                .append(csv(g.address)).append(',').append(csv(g.nationality)).append('\n');
        }
        writeTextAtomic(outDir.resolve("guests.csv"), guestsCsv.toString());

        StringBuilder bookingsCsv = new StringBuilder("BookingID,GRC,GuestName,Phone,Room,RoomType,CheckIn,CheckOut,Nights,MealPlan,Source,Status,TotalAmount,AmountPaid,BalanceDue\n");
        for (Booking b : bookings) {
            double bal = Math.max(0.0, round2(b.totalAmount - b.amountPaid));
            bookingsCsv.append(csv(b.id)).append(',').append(csv(b.grcNumber)).append(',')
                .append(csv(b.guestName)).append(',').append(csv(b.guestPhone)).append(',')
                .append(csv(b.roomNumber)).append(',').append(csv(b.roomType)).append(',')
                .append(csv(b.checkInDate)).append(',').append(csv(b.checkOutDate)).append(',')
                .append(b.nights).append(',').append(csv(b.mealPlan)).append(',')
                .append(csv(b.source)).append(',').append(csv(b.status)).append(',')
                .append(b.totalAmount).append(',').append(b.amountPaid).append(',').append(bal).append('\n');
        }
        writeTextAtomic(outDir.resolve("bookings.csv"), bookingsCsv.toString());
    }

    private String csv(String s) {
        if (s == null) return "";
        String clean = s.replace("\"", "\"\"");
        if (clean.contains(",") || clean.contains("\"") || clean.contains("\n")) {
            return "\"" + clean + "\"";
        }
        return clean;
    }
}
