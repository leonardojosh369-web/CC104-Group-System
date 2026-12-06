package boardinghouse;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Central in-memory store. No SQL / external database. */
public class DataStore {
    public static final DataStore I = new DataStore();

    public final List<Tenant> tenants = new ArrayList<>();          // ArrayList
    public final List<Room> rooms = new ArrayList<>();              // ArrayList
    public final List<Rental> rentals = new ArrayList<>();          // ArrayList
    public final List<Payment> payments = new ArrayList<>();        // ArrayList
    public final LinkedList<RentalHistoryEntry> history = new LinkedList<>();   // LinkedList
    public final LinkedList<CheckoutRecord> checkouts = new LinkedList<>();     // LinkedList
    public final Stack<ActivityEntry> activity = new Stack<>();     // Stack (recent actions)
    public final Queue<Reservation> queue = new ArrayDeque<>();     // Queue (FIFO reservations)

    private int tenantSeq = 1, roomSeq = 1, rentalSeq = 1, paySeq = 1;

    private DataStore() { seed(); }

    public String nextTenantId() { return String.format("T-%03d", tenantSeq++); }
    public String nextRoomId()    { return String.format("R-%03d", roomSeq++); }
    public String nextRentalId()  { return String.format("L-%03d", rentalSeq++); }
    public String nextPaymentId() { return String.format("P-%03d", paySeq++); }
    /** Next payment id WITHOUT consuming it (so a failed validation doesn't leave gaps). */
    public String peekPaymentId() { return String.format("P-%03d", paySeq); }

    public void log(String action) { activity.push(new ActivityEntry(LocalDateTime.now(), action)); }

    /** Stack snapshot, most recent first. */
    public List<ActivityEntry> recentActivity(int max) {
        List<ActivityEntry> out = new ArrayList<>();
        for (int i = activity.size() - 1; i >= 0 && out.size() < max; i--) out.add(activity.get(i));
        return out;
    }

    // ================= LINEAR SEARCH (manual) =================
    public List<Tenant> searchTenants(String key) {
        List<Tenant> out = new ArrayList<>();
        String k = key.trim().toLowerCase();
        if (k.isEmpty()) return new ArrayList<>(tenants);
        for (Tenant t : tenants)
            if (t.name.toLowerCase().contains(k) || t.contact.contains(k)
                    || t.id.toLowerCase().contains(k) || t.roomNumber.toLowerCase().contains(k)) out.add(t);
        return out;
    }
    public Room findRoomByNumber(String number) {
        for (Room r : rooms) if (r.roomNumber.equalsIgnoreCase(number)) return r;
        return null;
    }
    public List<Room> searchRooms(String key) {
        List<Room> out = new ArrayList<>();
        String k = key.trim().toLowerCase();
        if (k.isEmpty()) return new ArrayList<>(rooms);
        for (Room r : rooms)
            if (r.roomNumber.toLowerCase().contains(k) || r.type.toLowerCase().contains(k)
                    || r.status.toLowerCase().contains(k)) out.add(r);
        return out;
    }
    public List<Payment> searchPayments(String key) {
        List<Payment> out = new ArrayList<>();
        String k = key.trim().toLowerCase();
        if (k.isEmpty()) return new ArrayList<>(payments);
        for (Payment p : payments)
            if (p.tenantName.toLowerCase().contains(k) || p.id.toLowerCase().contains(k)
                    || p.roomNumber.toLowerCase().contains(k)) out.add(p);
        return out;
    }
    public List<Rental> searchRentals(String key) {
        List<Rental> out = new ArrayList<>();
        String k = key.trim().toLowerCase();
        if (k.isEmpty()) return new ArrayList<>(rentals);
        for (Rental r : rentals)
            if (r.tenantName.toLowerCase().contains(k) || r.id.toLowerCase().contains(k)
                    || r.roomNumber.toLowerCase().contains(k)) out.add(r);
        return out;
    }

    // ================= BINARY SEARCH (manual, needs sorted list) =================
    public Tenant binaryFindTenant(String id) {
        if (id == null) return null;
        List<Tenant> s = tenantsSortedById();      // selection sort, then binary search
        int lo = 0, hi = s.size() - 1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            int c = s.get(mid).id.compareToIgnoreCase(id);
            if (c == 0) return s.get(mid);
            if (c < 0) lo = mid + 1; else hi = mid - 1;
        }
        return null;
    }
    public Rental binaryFindRental(String id) {
        List<Rental> s = new ArrayList<>(rentals); // rental IDs are sequential
        for (int i = 0; i < s.size() - 1; i++) { int min = i;
            for (int j = i + 1; j < s.size(); j++) if (s.get(j).id.compareToIgnoreCase(s.get(min).id) < 0) min = j;
            Rental tmp = s.get(i); s.set(i, s.get(min)); s.set(min, tmp); }
        int lo = 0, hi = s.size() - 1;
        while (lo <= hi) { int mid = (lo + hi) / 2; int c = s.get(mid).id.compareToIgnoreCase(id);
            if (c == 0) return s.get(mid); if (c < 0) lo = mid + 1; else hi = mid - 1; }
        return null;
    }

    // ================= BUBBLE SORT (manual) =================
    public List<Tenant> tenantsSortedByName() {
        List<Tenant> out = new ArrayList<>(tenants);
        for (int i = 0; i < out.size() - 1; i++) {
            boolean swapped = false;
            for (int j = 0; j < out.size() - 1 - i; j++) {
                Tenant a = out.get(j), b = out.get(j + 1);
                if (a.name.compareToIgnoreCase(b.name) > 0) { out.set(j, b); out.set(j + 1, a); swapped = true; }
            }
            if (!swapped) break;
        }
        return out;
    }
    public List<Room> roomsSortedByNumber() { return roomsSortedByNumber(rooms); }
    public List<Room> roomsSortedByNumber(List<Room> source) {
        List<Room> out = new ArrayList<>(source);
        for (int i = 0; i < out.size() - 1; i++) {
            boolean swapped = false;
            for (int j = 0; j < out.size() - 1 - i; j++) {
                Room a = out.get(j), b = out.get(j + 1);
                if (a.roomNumber.compareToIgnoreCase(b.roomNumber) > 0) { out.set(j, b); out.set(j + 1, a); swapped = true; }
            }
            if (!swapped) break;
        }
        return out;
    }

    public List<Payment> paymentsSortedByTenant() { return paymentsSortedByTenant(payments); }
    public List<Payment> paymentsSortedByTenant(List<Payment> source) {
        List<Payment> out = new ArrayList<>(source);
        for (int i = 0; i < out.size() - 1; i++) {
            boolean swapped = false;
            for (int j = 0; j < out.size() - 1 - i; j++) {
                Payment a = out.get(j), b = out.get(j + 1);
                if (a.tenantName.compareToIgnoreCase(b.tenantName) > 0) { out.set(j, b); out.set(j + 1, a); swapped = true; }
            }
            if (!swapped) break;
        }
        return out;
    }

    // ================= SELECTION SORT (manual) =================
    public List<Tenant> tenantsSortedById() {
        List<Tenant> out = new ArrayList<>(tenants);
        for (int i = 0; i < out.size() - 1; i++) { int min = i;
            for (int j = i + 1; j < out.size(); j++) if (out.get(j).id.compareToIgnoreCase(out.get(min).id) < 0) min = j;
            Tenant tmp = out.get(i); out.set(i, out.get(min)); out.set(min, tmp); }
        return out;
    }
    public List<Room> roomsSortedByRate() { return roomsSortedByRate(rooms); }
    public List<Room> roomsSortedByRate(List<Room> source) {
        List<Room> out = new ArrayList<>(source);
        for (int i = 0; i < out.size() - 1; i++) { int min = i;
            for (int j = i + 1; j < out.size(); j++) if (out.get(j).rate < out.get(min).rate) min = j;
            Room tmp = out.get(i); out.set(i, out.get(min)); out.set(min, tmp); }
        return out;
    }

    // ================= RECURSION =================
    public double totalOutstanding() { return outstanding(payments.size() - 1); }
    private double outstanding(int i) { return i < 0 ? 0 : payments.get(i).remainingBalance() + outstanding(i - 1); }

    public int occupiedRoomCount() { return occupied(rooms.size() - 1); }
    private int occupied(int i) { return i < 0 ? 0 : ("Occupied".equals(rooms.get(i).status) ? 1 : 0) + occupied(i - 1); }

    public int availableRoomCount() { return available(rooms.size() - 1); }
    private int available(int i) { return i < 0 ? 0 : ("Available".equals(rooms.get(i).status) ? 1 : 0) + available(i - 1); }

    public int overduePaymentCount() { return overdue(payments.size() - 1); }
    private int overdue(int i) { return i < 0 ? 0 : ("Overdue".equals(payments.get(i).status()) ? 1 : 0) + overdue(i - 1); }

    // ================= Aggregates & helpers =================
    public double tenantBalance(Tenant t) {
        double s = 0; for (Payment p : payments) if (p.tenantId.equals(t.id)) s += p.remainingBalance();
        return s;
    }
    public LocalDate lastPaymentDate(Tenant t) {
        LocalDate d = null;
        for (Payment p : payments) if (p.tenantId.equals(t.id) && p.paymentDate != null
                && (d == null || p.paymentDate.isAfter(d))) d = p.paymentDate;
        return d;
    }
    public LocalDate nextDue(Tenant t) {
        LocalDate n = LocalDate.now();
        LocalDate due = n.withDayOfMonth(Math.min(t.rentDueDay, n.lengthOfMonth()));
        if (due.isBefore(n)) due = due.plusMonths(1);
        return due;
    }
    public int dueTodayCount() { int n = 0;
        for (Payment p : payments) if (p.remainingBalance() > 0 && p.dueDate.equals(LocalDate.now())) n++;
        return n; }
    public List<Tenant> upcomingCheckouts() {
        List<Tenant> out = new ArrayList<>();
        for (Tenant t : tenants)
            if ("Active".equals(t.status) && t.expectedCheckout != null) {
                long d = ChronoUnit.DAYS.between(LocalDate.now(), t.expectedCheckout);
                if (d >= 0 && d <= 7) out.add(t);
            }
        return out;
    }
    public List<Payment> upcomingPayments(int days) {
        List<Payment> out = new ArrayList<>();
        LocalDate limit = LocalDate.now().plusDays(days);
        for (Payment p : payments) if (p.remainingBalance() > 0 && !p.dueDate.isAfter(limit)) out.add(p);
        for (int i = 0; i < out.size(); i++) { int min = i;                       // selection sort by due date
            for (int j = i + 1; j < out.size(); j++) if (out.get(j).dueDate.isBefore(out.get(min).dueDate)) min = j;
            Payment tmp = out.get(i); out.set(i, out.get(min)); out.set(min, tmp); }
        return out;
    }
    public double monthIncome(YearMonth m) { double s = 0;
        for (Payment p : payments) if (p.paymentDate != null && YearMonth.from(p.paymentDate).equals(m)) s += p.amountPaid;
        return s; }
    public double monthDue(YearMonth m) { double s = 0;
        for (Payment p : payments) if (YearMonth.from(p.dueDate).equals(m)) s += p.amountDue;
        return s; }
    public double monthOverdue(YearMonth m) { double s = 0;
        for (Payment p : payments) if (YearMonth.from(p.dueDate).equals(m) && "Overdue".equals(p.status())) s += p.remainingBalance();
        return s; }

    // ================= Seed data (demo) =================
    private void seed() {
        LocalDate t = LocalDate.now();
        // Rooms
        rooms.add(new Room("R-001", "101", "Single", 1, 1, 3500, "Occupied"));
        rooms.add(new Room("R-002", "102", "Single", 1, 0, 3500, "Available"));
        rooms.add(new Room("R-003", "103", "Shared", 2, 1, 2500, "Occupied"));
        rooms.add(new Room("R-004", "104", "Shared", 2, 1, 2500, "Occupied"));
        rooms.add(new Room("R-005", "105", "Dormitory", 6, 4, 1800, "Occupied"));
        rooms.add(new Room("R-006", "201", "Single", 1, 0, 4000, "Reserved"));
        rooms.add(new Room("R-007", "202", "Shared", 2, 0, 2600, "Available"));
        rooms.add(new Room("R-008", "203", "Dormitory", 6, 0, 1800, "Maintenance"));
        // Tenants
        tenants.add(new Tenant("T-001", "Maria Santos", "09171234567", "Female", "101", 3500,
                t.minusMonths(3), t.plusMonths(3), 1, "Active"));
        tenants.add(new Tenant("T-002", "Juan Dela Cruz", "09181234567", "Male", "103", 2500,
                t.minusMonths(2), t.plusMonths(4), 5, "Active"));
        tenants.add(new Tenant("T-003", "Ana Reyes", "09191234567", "Female", "104", 2500,
                t.minusMonths(5), t.plusDays(5), 3, "Active"));
        tenants.add(new Tenant("T-004", "Pedro Ramos", "09201234567", "Male", "105", 1800,
                t.minusMonths(1), t.plusMonths(5), 15, "Overdue"));
        tenants.add(new Tenant("T-005", "Liza Manalo", "09211234567", "Female", "-", 0,
                null, null, 1, "Reserved"));
        tenants.add(new Tenant("T-006", "Carlo Cruz", "09221234567", "Male", "-", 3500,
                t.minusMonths(8), t.minusMonths(1), 1, "Checked Out"));
        tenants.add(new Tenant("T-007", "Grace Lim", "09231234567", "Female", "105", 1800,
                t.minusMonths(2), t.plusMonths(4), 28, "Active"));
        // Rentals
        rentals.add(new Rental("L-001", "T-001", "Maria Santos", "101", 3500, 3500,
                t.minusMonths(3), t.minusMonths(3), t.plusMonths(3), t.plusMonths(3)));
        rentals.add(new Rental("L-002", "T-002", "Juan Dela Cruz", "103", 2500, 2500,
                t.minusMonths(2), t.minusMonths(2), t.plusMonths(4), t.plusMonths(4)));
        rentals.add(new Rental("L-003", "T-003", "Ana Reyes", "104", 2500, 2500,
                t.minusMonths(5), t.minusMonths(5), t.plusDays(5), t.plusDays(5)));
        rentals.add(new Rental("L-004", "T-004", "Pedro Ramos", "105", 1800, 1800,
                t.minusMonths(1), t.minusMonths(1), t.plusMonths(5), t.plusMonths(5)));
        rentals.add(new Rental("L-005", "T-007", "Grace Lim", "105", 1800, 1800,
                t.minusMonths(2), t.minusMonths(2), t.plusMonths(4), t.plusMonths(4)));
        // Payments
        payments.add(new Payment("P-001", "T-001", "Maria Santos", "101", 3500, 3500,
                t.withDayOfMonth(1), t.withDayOfMonth(1), "GCash", "Monthly"));
        payments.add(new Payment("P-002", "T-002", "Juan Dela Cruz", "103", 2500, 0,
                t.plusDays(3), null, "Cash", "Monthly"));
        payments.add(new Payment("P-003", "T-003", "Ana Reyes", "104", 2500, 0,
                t, null, "Bank Transfer", "Monthly"));
        payments.add(new Payment("P-004", "T-004", "Pedro Ramos", "105", 1800, 1000,
                t.minusDays(6), t.minusDays(6), "Cash", "Monthly"));
        payments.add(new Payment("P-005", "T-007", "Grace Lim", "105", 1800, 0,
                t.minusDays(2), null, "GCash", "Monthly"));
        for (int k = 1; k <= 5; k++) { // past months, fully paid -> income chart
            YearMonth m = YearMonth.now().minusMonths(k);
            payments.add(new Payment(String.format("P-%03d", 5 + k), "T-001", "Maria Santos", "101", 3500, 3500,
                    m.atDay(1), m.atDay(1), "GCash", "Monthly"));
            payments.add(new Payment(String.format("P-%03d", 10 + k), "T-002", "Juan Dela Cruz", "103", 2500, 2500,
                    m.atDay(5), m.atDay(5), "Cash", "Monthly"));
            payments.add(new Payment(String.format("P-%03d", 15 + k), "T-003", "Ana Reyes", "104", 2500, 2500,
                    m.atDay(3), m.atDay(3), "Bank Transfer", "Monthly"));
        }
        // FIFO queue of waiting applicants
        queue.add(new Reservation(1, "Miguel Tan", "09301112233", "Single", t, t.plusDays(7)));
        queue.add(new Reservation(2, "Sofia Garcia", "09302223344", "Shared", t, t.plusDays(10)));
        queue.add(new Reservation(3, "Rico Villa", "09303334455", "Dormitory", t, t.plusDays(14)));
        // History & checkouts (LinkedList)
        history.add(new RentalHistoryEntry("Carlo Cruz", "102", t.minusMonths(8), t.minusMonths(1), 7, 24500, "Completed"));
        history.add(new RentalHistoryEntry("Ella Bautista", "202", t.minusMonths(14), t.minusMonths(6), 8, 20800, "Completed"));
        CheckoutRecord c = new CheckoutRecord();
        c.id = "C-001"; c.tenantName = "Carlo Cruz"; c.roomNumber = "102";
        c.checkin = t.minusMonths(8); c.actual = t.minusMonths(1); c.expected = t.minusMonths(1);
        c.outstanding = 0; c.damages = 500; c.refund = 3000; c.finalAmount = 500; c.condition = "Minor scratches";
        checkouts.add(c);
        // Activity stack
        log("System started. Admin logged in.");
        log("Checked in tenant Grace Lim to Room 105");
        log("Recorded rent payment P-001 for Maria Santos");
        tenantSeq = 8; roomSeq = 9; rentalSeq = 6; paySeq = 21;
    }
}