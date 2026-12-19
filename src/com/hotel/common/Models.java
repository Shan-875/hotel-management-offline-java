package com.hotel.common;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared domain models used by both the Online REST Backend and the Offline Java Desktop App.
 */
public final class Models {

    private Models() {}

    public static final class User {
        public String id;
        public String name;
        public String email;
        public String role;
        public String salt;
        public String passwordHash;

        public User() {}

        public User(String id, String name, String email, String role, String rawPassword) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.role = role;
            this.salt = SecurityUtil.generateSalt();
            this.passwordHash = SecurityUtil.hashPassword(rawPassword, this.salt);
        }

        public Map<String, Object> toMap(boolean includeSecret) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", id);
            m.put("name", name);
            m.put("email", email);
            m.put("role", role);
            if (includeSecret) {
                m.put("salt", salt);
                m.put("passwordHash", passwordHash);
            }
            return m;
        }

        public static User fromMap(Map<String, Object> m) {
            User u = new User();
            u.id = JsonUtil.asString(m, "id", "");
            u.name = JsonUtil.asString(m, "name", "");
            u.email = JsonUtil.asString(m, "email", "");
            u.role = JsonUtil.asString(m, "role", "STAFF");
            u.salt = JsonUtil.asString(m, "salt", "");
            u.passwordHash = JsonUtil.asString(m, "passwordHash", "");
            return u;
        }
    }

    public static final class Room {
        public String id;
        public String number;
        public String type;      // Standard, Deluxe, Premium, Suite
        public int floor;
        public double pricePerNight;
        public int capacity;
        public String status;    // AVAILABLE, OCCUPIED, MAINTENANCE
        public String notes;
        public String updatedAt;
        public boolean dirty;    // true when modified offline and pending sync

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", id);
            m.put("number", number);
            m.put("type", type);
            m.put("floor", floor);
            m.put("pricePerNight", pricePerNight);
            m.put("capacity", capacity);
            m.put("status", status);
            m.put("notes", notes == null ? "" : notes);
            m.put("updatedAt", updatedAt == null ? "" : updatedAt);
            m.put("dirty", dirty);
            return m;
        }

        public static Room fromMap(Map<String, Object> m) {
            Room r = new Room();
            r.id = JsonUtil.asString(m, "id", "");
            r.number = JsonUtil.asString(m, "number", "");
            r.type = JsonUtil.asString(m, "type", "Standard");
            r.floor = JsonUtil.asInt(m, "floor", 1);
            r.pricePerNight = JsonUtil.asDouble(m, "pricePerNight", 2500.0);
            r.capacity = JsonUtil.asInt(m, "capacity", 2);
            r.status = JsonUtil.asString(m, "status", "AVAILABLE").toUpperCase();
            r.notes = JsonUtil.asString(m, "notes", "");
            r.updatedAt = JsonUtil.asString(m, "updatedAt", "");
            r.dirty = JsonUtil.asBool(m, "dirty", false);
            return r;
        }
    }

    public static final class Guest {
        public String id;
        public String fullName;
        public String phone;
        public String email;
        public String guestType;     // DOMESTIC, FOREIGN
        public String idProofType;   // Aadhaar, Passport, Driving License, Voter ID
        public String idProofNumber;
        public String address;
        public String nationality;
        public String gender;
        public String dob;
        public String notes;
        public String grcNumber;     // Auto-generated upon check-in
        public String createdAt;
        public String updatedAt;
        public boolean dirty;

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", id);
            m.put("fullName", fullName);
            m.put("phone", phone == null ? "" : phone);
            m.put("email", email == null ? "" : email);
            m.put("guestType", guestType == null ? "DOMESTIC" : guestType);
            m.put("idProofType", idProofType == null ? "" : idProofType);
            m.put("idProofNumber", idProofNumber == null ? "" : idProofNumber);
            m.put("address", address == null ? "" : address);
            m.put("nationality", nationality == null ? "Indian" : nationality);
            m.put("gender", gender == null ? "" : gender);
            m.put("dob", dob == null ? "" : dob);
            m.put("notes", notes == null ? "" : notes);
            m.put("grcNumber", grcNumber == null ? "" : grcNumber);
            m.put("createdAt", createdAt == null ? "" : createdAt);
            m.put("updatedAt", updatedAt == null ? "" : updatedAt);
            m.put("dirty", dirty);
            return m;
        }

        public static Guest fromMap(Map<String, Object> m) {
            Guest g = new Guest();
            g.id = JsonUtil.asString(m, "id", "");
            g.fullName = JsonUtil.asString(m, "fullName", "");
            g.phone = JsonUtil.asString(m, "phone", "");
            g.email = JsonUtil.asString(m, "email", "");
            g.guestType = JsonUtil.asString(m, "guestType", "DOMESTIC").toUpperCase();
            g.idProofType = JsonUtil.asString(m, "idProofType", "");
            g.idProofNumber = JsonUtil.asString(m, "idProofNumber", "");
            g.address = JsonUtil.asString(m, "address", "");
            g.nationality = JsonUtil.asString(m, "nationality", "Indian");
            g.gender = JsonUtil.asString(m, "gender", "");
            g.dob = JsonUtil.asString(m, "dob", "");
            g.notes = JsonUtil.asString(m, "notes", "");
            g.grcNumber = JsonUtil.asString(m, "grcNumber", "");
            g.createdAt = JsonUtil.asString(m, "createdAt", "");
            g.updatedAt = JsonUtil.asString(m, "updatedAt", "");
            g.dirty = JsonUtil.asBool(m, "dirty", false);
            return g;
        }
    }

    public static final class Booking {
        public String id;
        public String guestId;
        public String guestName;
        public String guestPhone;
        public String roomId;
        public String roomNumber;
        public String roomType;
        public String checkInDate;     // YYYY-MM-DD
        public String checkOutDate;    // YYYY-MM-DD
        public int nights;
        public int adults;
        public int children;
        public String mealPlan;        // EP, CP, MAP, AP
        public double ratePerNight;
        public double gstPercent;
        public double subtotal;
        public double gstAmount;
        public double totalAmount;
        public double amountPaid;
        public String source;          // Online, Walk-in, Phone, Email, Offline Manual
        public String status;          // CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED
        public String grcNumber;
        public String checkInTime;
        public String checkOutTime;
        public String notes;
        public String createdAt;
        public String updatedAt;
        public boolean dirty;

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", id);
            m.put("guestId", guestId);
            m.put("guestName", guestName == null ? "" : guestName);
            m.put("guestPhone", guestPhone == null ? "" : guestPhone);
            m.put("roomId", roomId);
            m.put("roomNumber", roomNumber == null ? "" : roomNumber);
            m.put("roomType", roomType == null ? "" : roomType);
            m.put("checkInDate", checkInDate);
            m.put("checkOutDate", checkOutDate);
            m.put("nights", nights);
            m.put("adults", adults);
            m.put("children", children);
            m.put("mealPlan", mealPlan == null ? "CP" : mealPlan);
            m.put("ratePerNight", ratePerNight);
            m.put("gstPercent", gstPercent);
            m.put("subtotal", subtotal);
            m.put("gstAmount", gstAmount);
            m.put("totalAmount", totalAmount);
            m.put("amountPaid", amountPaid);
            m.put("balanceDue", Math.max(0.0, Math.round((totalAmount - amountPaid) * 100.0) / 100.0));
            m.put("source", source == null ? "Online" : source);
            m.put("status", status == null ? "CONFIRMED" : status);
            m.put("grcNumber", grcNumber == null ? "" : grcNumber);
            m.put("checkInTime", checkInTime == null ? "" : checkInTime);
            m.put("checkOutTime", checkOutTime == null ? "" : checkOutTime);
            m.put("notes", notes == null ? "" : notes);
            m.put("createdAt", createdAt == null ? "" : createdAt);
            m.put("updatedAt", updatedAt == null ? "" : updatedAt);
            m.put("dirty", dirty);
            return m;
        }

        public static Booking fromMap(Map<String, Object> m) {
            Booking b = new Booking();
            b.id = JsonUtil.asString(m, "id", "");
            b.guestId = JsonUtil.asString(m, "guestId", "");
            b.guestName = JsonUtil.asString(m, "guestName", "");
            b.guestPhone = JsonUtil.asString(m, "guestPhone", "");
            b.roomId = JsonUtil.asString(m, "roomId", "");
            b.roomNumber = JsonUtil.asString(m, "roomNumber", "");
            b.roomType = JsonUtil.asString(m, "roomType", "");
            b.checkInDate = JsonUtil.asString(m, "checkInDate", "");
            b.checkOutDate = JsonUtil.asString(m, "checkOutDate", "");
            b.nights = JsonUtil.asInt(m, "nights", 1);
            b.adults = JsonUtil.asInt(m, "adults", 1);
            b.children = JsonUtil.asInt(m, "children", 0);
            b.mealPlan = JsonUtil.asString(m, "mealPlan", "CP");
            b.ratePerNight = JsonUtil.asDouble(m, "ratePerNight", 0.0);
            b.gstPercent = JsonUtil.asDouble(m, "gstPercent", 12.0);
            b.subtotal = JsonUtil.asDouble(m, "subtotal", 0.0);
            b.gstAmount = JsonUtil.asDouble(m, "gstAmount", 0.0);
            b.totalAmount = JsonUtil.asDouble(m, "totalAmount", 0.0);
            b.amountPaid = JsonUtil.asDouble(m, "amountPaid", 0.0);
            b.source = JsonUtil.asString(m, "source", "Online");
            b.status = JsonUtil.asString(m, "status", "CONFIRMED").toUpperCase();
            b.grcNumber = JsonUtil.asString(m, "grcNumber", "");
            b.checkInTime = JsonUtil.asString(m, "checkInTime", "");
            b.checkOutTime = JsonUtil.asString(m, "checkOutTime", "");
            b.notes = JsonUtil.asString(m, "notes", "");
            b.createdAt = JsonUtil.asString(m, "createdAt", "");
            b.updatedAt = JsonUtil.asString(m, "updatedAt", "");
            b.dirty = JsonUtil.asBool(m, "dirty", false);
            return b;
        }
    }

    public static final class Payment {
        public String id;
        public String bookingId;
        public double amount;
        public String method;   // Cash, Card, UPI, Bank Transfer
        public String type;     // ADVANCE, CHECKIN, CHECKOUT, REFUND
        public String notes;
        public String paidAt;
        public String source;   // ONLINE, OFFLINE_MANUAL
        public String updatedAt;
        public boolean dirty;

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", id);
            m.put("bookingId", bookingId);
            m.put("amount", amount);
            m.put("method", method == null ? "Cash" : method);
            m.put("type", type == null ? "ADVANCE" : type);
            m.put("notes", notes == null ? "" : notes);
            m.put("paidAt", paidAt == null ? "" : paidAt);
            m.put("source", source == null ? "ONLINE" : source);
            m.put("updatedAt", updatedAt == null ? "" : updatedAt);
            m.put("dirty", dirty);
            return m;
        }

        public static Payment fromMap(Map<String, Object> m) {
            Payment p = new Payment();
            p.id = JsonUtil.asString(m, "id", "");
            p.bookingId = JsonUtil.asString(m, "bookingId", "");
            p.amount = JsonUtil.asDouble(m, "amount", 0.0);
            p.method = JsonUtil.asString(m, "method", "Cash");
            p.type = JsonUtil.asString(m, "type", "ADVANCE");
            p.notes = JsonUtil.asString(m, "notes", "");
            p.paidAt = JsonUtil.asString(m, "paidAt", "");
            p.source = JsonUtil.asString(m, "source", "ONLINE");
            p.updatedAt = JsonUtil.asString(m, "updatedAt", "");
            p.dirty = JsonUtil.asBool(m, "dirty", false);
            return p;
        }
    }
}
