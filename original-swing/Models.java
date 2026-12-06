package boardinghouse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

class Tenant {
    String id, name, contact, email, gender, emergency, address, roomNumber = "-";
    double monthlyRent;
    LocalDate moveIn, expectedCheckout;
    int rentDueDay = 1;
    String status = "Active";

    Tenant(String id, String name, String contact, String gender, String roomNumber,
           double rent, LocalDate moveIn, LocalDate checkout, int dueDay, String status) {
        this.id = id; this.name = name; this.contact = contact; this.gender = gender;
        this.roomNumber = roomNumber; this.monthlyRent = rent; this.moveIn = moveIn;
        this.expectedCheckout = checkout; this.rentDueDay = dueDay; this.status = status;
    }
}

class Room {
    String id, roomNumber, type, status;
    int capacity, occupants;
    double rate;

    Room(String id, String number, String type, int capacity, int occupants, double rate, String status) {
        this.id = id; this.roomNumber = number; this.type = type; this.capacity = capacity;
        this.occupants = occupants; this.rate = rate; this.status = status;
    }
}

class Rental {
    String id, tenantId, tenantName, roomNumber, status = "Active";
    double monthlyRent, deposit;
    LocalDate moveIn, contractStart, contractEnd, expectedCheckout, rentDueDate;

    Rental(String id, String tenantId, String tenantName, String roomNumber, double rent, double deposit,
           LocalDate moveIn, LocalDate start, LocalDate end, LocalDate expectedCheckout) {
        this.id = id; this.tenantId = tenantId; this.tenantName = tenantName; this.roomNumber = roomNumber;
        this.monthlyRent = rent; this.deposit = deposit; this.moveIn = moveIn;
        this.contractStart = start; this.contractEnd = end; this.expectedCheckout = expectedCheckout;
        this.rentDueDate = moveIn;
    }
    long remainingDays() { return ChronoUnit.DAYS.between(LocalDate.now(), contractEnd); }
}

class Payment {
    String id, tenantId, tenantName, roomNumber, method = "Cash", period = "Monthly";
    double amountDue, amountPaid;
    LocalDate paymentDate, dueDate;

    Payment(String id, String tenantId, String tenantName, String roomNumber,
            double due, double paid, LocalDate dueDate, LocalDate payDate, String method, String period) {
        this.id = id; this.tenantId = tenantId; this.tenantName = tenantName; this.roomNumber = roomNumber;
        this.amountDue = due; this.amountPaid = paid; this.dueDate = dueDate;
        this.paymentDate = payDate; this.method = method; this.period = period;
    }
    double remainingBalance() { return Math.max(0, amountDue - amountPaid); }
    /** Auto-computed payment status. */
    String status() {
        if (amountPaid >= amountDue) return "Paid";
        LocalDate today = LocalDate.now();
        if (today.isAfter(dueDate)) return "Overdue";
        return amountPaid > 0 ? "Partial" : "Unpaid";
    }
}

class Reservation {
    int queueNumber;
    String name, contact, preferredType, status = "Waiting";
    LocalDate reservationDate, expectedMoveIn;

    Reservation(int qn, String name, String contact, String type, LocalDate resDate, LocalDate expMoveIn) {
        queueNumber = qn; this.name = name; this.contact = contact; preferredType = type;
        reservationDate = resDate; expectedMoveIn = expMoveIn;
    }
}

class ActivityEntry {
    LocalDateTime time; String text;
    ActivityEntry(LocalDateTime t, String text) { time = t; this.text = text; }
    String timeStr() { return time.format(DateTimeFormatter.ofPattern("MMM d, yyyy  hh:mm a")); }
}

class RentalHistoryEntry {
    String tenantName, roomNumber, status;
    LocalDate moveIn, checkout;
    long monthsStayed; double totalRentPaid;
    RentalHistoryEntry(String n, String room, LocalDate in, LocalDate out, long months, double paid, String st) {
        tenantName = n; roomNumber = room; moveIn = in; checkout = out; monthsStayed = months;
        totalRentPaid = paid; status = st;
    }
}

class CheckoutRecord {
    String id, tenantName, roomNumber, condition = "Good", status = "Completed";
    LocalDate checkin, actual, expected;
    double outstanding, damages, refund, finalAmount;
}

class DateUtil {
    private DateUtil() {}
    static LocalDate parse(String s, LocalDate def) {
        try { return LocalDate.parse(s.trim()); } catch (Exception e) { return def; }
    }
    static String fmt(LocalDate d) { return d == null ? "-" : d.toString(); }
}
