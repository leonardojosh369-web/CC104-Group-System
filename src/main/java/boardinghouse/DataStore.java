package boardinghouse;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Central in-memory store. No SQL / external database. */
public class DataStore {
    public static final DataStore I = new DataStore(false);

    public final List<Tenant> tenants = new ArrayList<>();          // ArrayList
    public final List<Room> rooms = new ArrayList<>();              // ArrayList
    public final List<Rental> rentals = new ArrayList<>();          // ArrayList
    public final List<Payment> payments = new ArrayList<>();        // ArrayList
    public final LinkedList<RentalHistoryEntry> history = new LinkedList<>();   // LinkedList
    public final LinkedList<CheckoutRecord> checkouts = new LinkedList<>();     // LinkedList
    public final Stack<ActivityEntry> activity = new Stack<>();     // Stack (recent actions)
    public final Queue<Reservation> queue = new ArrayDeque<>();     // Queue (FIFO reservations)

    private int tenantSeq = 1, roomSeq = 1, rentalSeq = 1, paySeq = 1;

    private DataStore() { this(false); }

    /** Creates an isolated data-store snapshot. Demo/sample records are never seeded. */
    public DataStore(boolean ignoredLegacySeedFlag) { }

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

    /** Binary search by exact tenant name, using the original Bubble-Sorted name snapshot. */
    public Tenant binaryFindTenantByName(String name) {
        if (name == null) return null;
        List<Tenant> sorted = tenantsSortedByName();
        int low = 0, high = sorted.size() - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            int comparison = sorted.get(mid).name.compareToIgnoreCase(name.trim());
            if (comparison == 0) return sorted.get(mid);
            if (comparison < 0) low = mid + 1; else high = mid - 1;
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

}
