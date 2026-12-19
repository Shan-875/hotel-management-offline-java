package com.hotel.common;

import com.hotel.common.Models.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Seeds realistic sample hotel data relative to the current date.
 */
public final class SeedData {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private SeedData() {}

    public static void populate(
            List<User> users,
            List<Room> rooms,
            List<Guest> guests,
            List<Booking> bookings,
            List<Payment> payments) {

        String now = LocalDateTime.now().format(TS);
        LocalDate today = LocalDate.now();

        users.add(new User("USR-001", "Demo Super Admin", "admin@grandstay.com", "ADMIN", "Admin@123"));
        users.add(new User("USR-002", "Front Desk Reception", "reception@grandstay.com", "STAFF", "Reception@123"));

        // Floor 1 - Standard & Deluxe
        rooms.add(room("RM-101", "101", "Standard", 1, 2400, 2, "AVAILABLE", "Garden view, twin/queen bed", now));
        rooms.add(room("RM-102", "102", "Standard", 1, 2400, 2, "OCCUPIED", "Quiet wing, ground access", now));
        rooms.add(room("RM-103", "103", "Deluxe",   1, 3600, 2, "AVAILABLE", "King bed, balcony seating", now));
        rooms.add(room("RM-104", "104", "Deluxe",   1, 3600, 3, "OCCUPIED", "King bed, courtyard view", now));
        rooms.add(room("RM-105", "105", "Standard", 1, 2500, 2, "AVAILABLE", "Near reception lobby", now));
        rooms.add(room("RM-106", "106", "Deluxe",   1, 3800, 3, "MAINTENANCE", "AC servicing scheduled", now));

        // Floor 2 - Deluxe & Premium
        rooms.add(room("RM-201", "201", "Deluxe",   2, 3900, 2, "OCCUPIED", "Pool-facing balcony", now));
        rooms.add(room("RM-202", "202", "Deluxe",   2, 3900, 3, "AVAILABLE", "King bed, work desk", now));
        rooms.add(room("RM-203", "203", "Premium",  2, 5200, 3, "OCCUPIED", "Corner room, panoramic glass", now));
        rooms.add(room("RM-204", "204", "Premium",  2, 5200, 3, "AVAILABLE", "Jacuzzi bathtub", now));
        rooms.add(room("RM-205", "205", "Deluxe",   2, 3900, 2, "AVAILABLE", "Twin beds, extra space", now));
        rooms.add(room("RM-206", "206", "Premium",  2, 5400, 4, "AVAILABLE", "Interconnecting family option", now));

        // Floor 3 - Premium & Suite
        rooms.add(room("RM-301", "301", "Premium",  3, 5600, 3, "AVAILABLE", "Top-floor sunrise view", now));
        rooms.add(room("RM-302", "302", "Suite",    3, 8500, 4, "OCCUPIED", "Living lounge + king bedroom", now));
        rooms.add(room("RM-303", "303", "Suite",    3, 9200, 4, "AVAILABLE", "Presidential terrace suite", now));
        rooms.add(room("RM-304", "304", "Suite",    3, 8500, 4, "AVAILABLE", "Executive suite with dining", now));

        // Guests
        Guest g1 = guest("GST-1001", "Aarav Sharma", "+91 98201 11223", "aarav.sharma@email.com", "DOMESTIC", "Aadhaar", "4521-8890-1122", "Mumbai, Maharashtra", "Indian", "Male", "GRC-2026-001", now);
        Guest g2 = guest("GST-1002", "Priya Nair", "+91 98450 33445", "priya.nair@email.com", "DOMESTIC", "Driving License", "KA01-2020-55678", "Bengaluru, Karnataka", "Indian", "Female", "GRC-2026-002", now);
        Guest g3 = guest("GST-1003", "Rohan Kulkarni", "+91 97654 77889", "rohan.k@email.com", "DOMESTIC", "Aadhaar", "7823-4412-9091", "Pune, Maharashtra", "Indian", "Male", "GRC-2026-003", now);
        Guest g4 = guest("GST-1004", "Elena Rostova", "+44 7700 900123", "elena.rostova@email.co.uk", "FOREIGN", "Passport", "UK-88349210", "London, United Kingdom", "British", "Female", "GRC-2026-004", now);
        Guest g5 = guest("GST-1005", "Vikramaditya Rao", "+91 99001 66778", "vikram.rao@email.com", "DOMESTIC", "Voter ID", "TS-9023112", "Hyderabad, Telangana", "Indian", "Male", "GRC-2026-005", now);
        Guest g6 = guest("GST-1006", "Meera Deshmukh", "+91 98222 45678", "meera.d@email.com", "DOMESTIC", "Aadhaar", "3190-5542-8871", "Nagpur, Maharashtra", "Indian", "Female", "", now);
        Guest g7 = guest("GST-1007", "Daniel Chen", "+1 415 555 0192", "daniel.chen@email.com", "FOREIGN", "Passport", "US-61209348", "San Francisco, USA", "American", "Male", "", now);
        Guest g8 = guest("GST-1008", "Ananya Iyer", "+91 94440 22991", "ananya.iyer@email.com", "DOMESTIC", "Aadhaar", "6612-7731-4090", "Chennai, Tamil Nadu", "Indian", "Female", "GRC-2026-006", now);

        guests.add(g1); guests.add(g2); guests.add(g3); guests.add(g4);
        guests.add(g5); guests.add(g6); guests.add(g7); guests.add(g8);

        // Bookings
        // In-house stays (2 checking out today, 3 staying longer)
        Booking b1 = booking("BK-1001", g1, rooms.get(1), today.minusDays(2).toString(), today.toString(), 2, 0, "CP", 12, "Online", "CHECKED_IN", "GRC-2026-001", now, 3000, "Late checkout requested if possible", payments);
        Booking b2 = booking("BK-1002", g2, rooms.get(3), today.minusDays(1).toString(), today.plusDays(1).toString(), 2, 1, "MAP", 12, "Phone", "CHECKED_IN", "GRC-2026-002", now, 4000, "Extra pillow provided", payments);
        Booking b3 = booking("BK-1003", g3, rooms.get(6), today.minusDays(2).toString(), today.toString(), 2, 0, "EP", 12, "Walk-in", "CHECKED_IN", "GRC-2026-003", now, 8736, "Paid in full at check-in", payments);
        Booking b4 = booking("BK-1004", g4, rooms.get(8), today.minusDays(1).toString(), today.plusDays(3).toString(), 1, 0, "CP", 12, "Online", "CHECKED_IN", "GRC-2026-004", now, 10000, "Airport drop required on departure", payments);
        Booking b5 = booking("BK-1005", g5, rooms.get(13), today.minusDays(1).toString(), today.plusDays(2).toString(), 3, 1, "AP", 12, "Walk-in", "CHECKED_IN", "GRC-2026-005", now, 15000, "Anniversary suite setup", payments);

        // Today's arrivals (CONFIRMED)
        Booking b6 = booking("BK-1006", g6, rooms.get(2), today.toString(), today.plusDays(2).toString(), 2, 0, "CP", 12, "Online", "CONFIRMED", "", now, 2500, "Arriving around 2:30 PM", payments);
        Booking b7 = booking("BK-1007", g7, rooms.get(9), today.toString(), today.plusDays(3).toString(), 2, 0, "CP", 12, "Offline Manual", "CONFIRMED", "", now, 5000, "Passport verification pending at desk", payments);

        // Future reservation
        Booking b8 = booking("BK-1008", g6, rooms.get(14), today.plusDays(3).toString(), today.plusDays(5).toString(), 2, 0, "MAP", 12, "Phone", "CONFIRMED", "", now, 5000, "Quiet terrace suite", payments);

        // Completed checkout history
        Booking b9 = booking("BK-1009", g8, rooms.get(4), today.minusDays(5).toString(), today.minusDays(3).toString(), 2, 0, "CP", 12, "Online", "CHECKED_OUT", "GRC-2026-006", now, 5600, "Smooth checkout", payments);

        bookings.add(b1); bookings.add(b2); bookings.add(b3);
        bookings.add(b4); bookings.add(b5); bookings.add(b6);
        bookings.add(b7); bookings.add(b8); bookings.add(b9);
    }

    private static Room room(String id, String number, String type, int floor, double price, int capacity, String status, String notes, String now) {
        Room r = new Room();
        r.id = id;
        r.number = number;
        r.type = type;
        r.floor = floor;
        r.pricePerNight = price;
        r.capacity = capacity;
        r.status = status;
        r.notes = notes;
        r.updatedAt = now;
        r.dirty = false;
        return r;
    }

    private static Guest guest(String id, String name, String phone, String email, String type, String idType, String idNum, String addr, String nat, String gender, String grc, String now) {
        Guest g = new Guest();
        g.id = id;
        g.fullName = name;
        g.phone = phone;
        g.email = email;
        g.guestType = type;
        g.idProofType = idType;
        g.idProofNumber = idNum;
        g.address = addr;
        g.nationality = nat;
        g.gender = gender;
        g.grcNumber = grc;
        g.createdAt = now;
        g.updatedAt = now;
        g.dirty = false;
        return g;
    }

    private static Booking booking(String id, Guest g, Room r, String inDate, String outDate, int adults, int children,
                                   String mealPlan, double gstPct, String source, String status, String grc,
                                   String now, double paid, String notes, List<Payment> payments) {
        int nights = (int) Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(inDate), LocalDate.parse(outDate)));
        double subtotal = round2(nights * r.pricePerNight);
        double gstAmount = round2(subtotal * gstPct / 100.0);
        double total = round2(subtotal + gstAmount);

        Booking b = new Booking();
        b.id = id;
        b.guestId = g.id;
        b.guestName = g.fullName;
        b.guestPhone = g.phone;
        b.roomId = r.id;
        b.roomNumber = r.number;
        b.roomType = r.type;
        b.checkInDate = inDate;
        b.checkOutDate = outDate;
        b.nights = nights;
        b.adults = adults;
        b.children = children;
        b.mealPlan = mealPlan;
        b.ratePerNight = r.pricePerNight;
        b.gstPercent = gstPct;
        b.subtotal = subtotal;
        b.gstAmount = gstAmount;
        b.totalAmount = total;
        b.amountPaid = round2(paid);
        b.source = source;
        b.status = status;
        b.grcNumber = grc;
        b.checkInTime = ("CHECKED_IN".equals(status) || "CHECKED_OUT".equals(status)) ? inDate + " 13:15:00" : "";
        b.checkOutTime = "CHECKED_OUT".equals(status) ? outDate + " 11:05:00" : "";
        b.notes = notes;
        b.createdAt = now;
        b.updatedAt = now;
        b.dirty = false;

        if (paid > 0) {
            Payment p = new Payment();
            p.id = "PAY-" + id.replace("BK-", "") + "-1";
            p.bookingId = id;
            p.amount = round2(paid);
            p.method = "UPI";
            p.type = "CHECKED_OUT".equals(status) ? "CHECKOUT" : "ADVANCE";
            p.notes = "Seeded payment";
            p.paidAt = now;
            p.source = source.toUpperCase().contains("OFFLINE") ? "OFFLINE_MANUAL" : "ONLINE";
            p.updatedAt = now;
            p.dirty = false;
            payments.add(p);
        }
        return b;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
