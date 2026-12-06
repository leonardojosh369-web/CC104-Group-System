package com.roomsync.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import boardinghouse.SwingLogicBridge;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Predicate;
import java.nio.file.*;
import java.io.IOException;

/**
 * In-memory RoomSync data store for the CC104 desktop project.
 * ArrayList is used for normal records, LinkedList for history/checkouts,
 * Stack for recent activity, and Queue for reservation applicants.
 * No SQL database is used. Collections are persisted as a local JSON snapshot.
 */
@Component
public class RoomSyncDataStore {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private final SwingLogicBridge swingLogic = new SwingLogicBridge();
    private final Map<String, ArrayList<ObjectNode>> records = new HashMap<>();
    private final LinkedList<ObjectNode> history = new LinkedList<>();
    private final LinkedList<ObjectNode> checkouts = new LinkedList<>();
    private final Stack<ObjectNode> activity = new Stack<>();
    private final Queue<ObjectNode> reservations = new ArrayDeque<>();
    private final Path dataFile = Path.of(System.getProperty("roomsync.data-file", Path.of(System.getProperty("user.home"), ".roomsync", "roomsync-data.json").toString()));
    private int schemaVersion = 4;
    private static final Set<String> MODULES = Set.of("tenants", "rooms", "rentals", "payments", "reservations",
            "activity", "history", "checkouts", "maintenance", "expenses", "settings");

    public RoomSyncDataStore() {
        for (String module : MODULES) records.put(module, new ArrayList<>());
        boolean loaded = loadFromDisk();
        if (loaded && schemaVersion < 2) migrateMonthlyRatesToDaily();
        // One-time clean slate for the requested empty starting state. Keep the room
        // inventory and its configured rates/capacities; clear every other module.
        if (loaded && schemaVersion < 4) clearAllDataExceptRooms();
        schemaVersion = 4;
        normalizeMonthlyAndDailyRates();
        if (records.get("rooms").isEmpty()) seedRooms();
        migrateRoomNumbersToOneThroughTwenty();
        removeFictionalSampleRecords();
        ensureTwentyRooms();
        removeObsoleteRoomFields();
        removeLegacyDepositFields();
        recalculateRoomOccupancy();
        persist();
    }


    /** Clears all saved operational data while preserving the configured room inventory. */
    private void clearAllDataExceptRooms() {
        for (String module : MODULES) {
            if (!"rooms".equals(module)) records.get(module).clear();
        }
        reservations.clear();
        activity.clear();
        history.clear();
        checkouts.clear();
        // Clear stale reservation/occupancy states while retaining room definitions,
        // capacities, and rates. A maintenance designation remains a room property.
        for (ObjectNode room : records.get("rooms")) {
            if (!"Maintenance".equalsIgnoreCase(room.path("status").asText())) {
                room.put("status", "Available");
            }
            room.put("occupants", 0);
        }
        // The occupancy indicators are derived from active rental records, all of
        // which were cleared above. Recompute without changing room pricing.
        recalculateRoomOccupancy();
    }

    private void migrateMonthlyRatesToDaily() {
        for (ObjectNode room : records.get("rooms")) {
            double monthly = room.path("rate").asDouble();
            double daily = Math.round((monthly / 30.0) * 100.0) / 100.0;
            room.put("monthlyRate", monthly); room.put("dailyRate", daily); room.put("rate", daily);
        }
        schemaVersion = 2;
    }

    /** Version 3 keeps the original monthly rent and the short-term daily rate separately. */
    private void normalizeMonthlyAndDailyRates() {
        for (ObjectNode reservation : reservations) if (!reservation.hasNonNull("termType")) reservation.put("termType", "Long-term");
        Map<String, ObjectNode> byRoom = new HashMap<>();
        for (ObjectNode room : records.get("rooms")) {
            double legacyDaily = room.path("rate").asDouble();
            double daily = room.path("dailyRate").asDouble(legacyDaily);
            double monthly = room.path("monthlyRate").asDouble(0);
            if (monthly <= 0 && legacyDaily > 0) monthly = Math.round(legacyDaily * 30.0);
            if (daily <= 0) daily = legacyDaily;
            room.put("monthlyRate", Math.round(monthly)); room.put("dailyRate", Math.round(daily));
            room.put("rate", Math.round(daily));
            byRoom.put(room.path("roomNumber").asText(), room);
        }
        for (ObjectNode tenant : records.get("tenants")) {
            ObjectNode room = byRoom.get(tenant.path("roomNumber").asText());
            if (room == null) continue;
            double monthly = tenant.path("monthlyRent").asDouble(0), daily = tenant.path("dailyRate").asDouble(0);
            if (monthly <= 0) monthly = tenant.path("monthlyRate").asDouble(0);
            if (monthly <= 0) monthly = room.path("monthlyRate").asDouble();
            if (daily <= 0) daily = room.path("dailyRate").asDouble();
            if ("Long-term".equalsIgnoreCase(tenant.path("termType").asText("Long-term"))) {
                tenant.put("monthlyRent", monthly); tenant.put("monthlyRate", monthly); tenant.put("dailyRate", 0); tenant.put("stayDays", 0);
            } else { tenant.put("monthlyRent", 0); tenant.put("monthlyRate", 0); tenant.put("dailyRate", daily); }
        }
        for (ObjectNode rental : records.get("rentals")) {
            if ("Active".equalsIgnoreCase(rental.path("status").asText()) && !rental.hasNonNull("billingStart")) rental.put("billingStart", java.time.LocalDate.now().toString());
            ObjectNode room = byRoom.get(rental.path("roomNumber").asText());
            if (room == null) continue;
            double monthly = rental.path("monthlyRent").asDouble(0), daily = rental.path("dailyRate").asDouble(0);
            if (monthly <= 0) monthly = rental.path("monthlyRate").asDouble(0);
            if (monthly <= 0) monthly = room.path("monthlyRate").asDouble();
            if (daily <= 0) daily = room.path("dailyRate").asDouble();
            if ("Long-term".equalsIgnoreCase(rental.path("termType").asText("Long-term"))) {
                rental.put("monthlyRent", monthly); rental.put("monthlyRate", monthly); rental.put("dailyRate", 0); rental.put("stayDays", 0); rental.put("totalRoomCharge", 0);
            } else { rental.put("monthlyRent", 0); rental.put("monthlyRate", 0); rental.put("dailyRate", daily); int days=rental.path("stayDays").asInt(0); if(days>0 && rental.path("totalRoomCharge").asDouble(0)<=0)rental.put("totalRoomCharge",Math.round(daily*days)); }
        }
        for (ObjectNode payment : records.get("payments")) {
            double due=payment.path("amountDue").asDouble(0), paid=payment.path("amountPaid").asDouble(0);
            if (paid>=due && due>0) payment.put("status","Paid");
            else {
                String dueText=payment.path("dueDate").asText("");
                try { payment.put("status",java.time.LocalDate.parse(dueText).isBefore(java.time.LocalDate.now())?"Overdue":"Pending"); }
                catch(Exception ignored) { payment.put("status","Pending"); }
            }
        }
        schemaVersion = 3;
    }

    private double dailyRateFor(String roomNumber) {
        for (ObjectNode room : records.get("rooms")) if (roomNumber.equals(room.path("roomNumber").asText())) return room.path("rate").asDouble();
        return 0;
    }

    private void seedRooms() {
        addSeedRoom("R-001", "1", "Solo Bedroom", 1, 160, 4500);
        addSeedRoom("R-002", "2", "Solo Bedroom", 1, 160, 4500);
        addSeedRoom("R-003", "3", "Solo Bedroom", 1, 170, 4800);
        addSeedRoom("R-004", "4", "Solo Bedroom", 1, 170, 4800);
        addSeedRoom("R-005", "5", "Studio Type Room", 1, 200, 5500);
        addSeedRoom("R-006", "6", "Studio Type Room", 1, 210, 5800);
        addSeedRoom("R-007", "7", "Studio Type Room", 1, 220, 6000);
        addSeedRoom("R-008", "8", "Apartment", 2, 300, 8500);
        addSeedRoom("R-009", "9", "Apartment", 2, 320, 9000);
        addSeedRoom("R-010", "10", "Shared Bedroom", 2, 100, 2800);
        addSeedRoom("R-011", "11", "Shared Bedroom", 2, 100, 2800);
        addSeedRoom("R-012", "12", "Shared Bedroom", 2, 110, 3000);
        addSeedRoom("R-013", "13", "Shared Bedroom", 2, 110, 3000);
        addSeedRoom("R-014", "14", "Shared Studio Type Room", 2, 130, 3500);
        addSeedRoom("R-015", "15", "Shared Studio Type Room", 2, 130, 3500);
        addSeedRoom("R-016", "16", "Shared Studio Type Room", 3, 120, 3300);
        addSeedRoom("R-017", "17", "Shared Studio Type Room", 3, 120, 3300);
        addSeedRoom("R-018", "18", "Dormitory", 4, 80, 2200);
        addSeedRoom("R-019", "19", "Dormitory", 4, 80, 2200);
        addSeedRoom("R-020", "20", "Dormitory", 4, 90, 2400);
    }

    /** Remove only records carrying the explicit fictional sample identifiers. */
    private void removeFictionalSampleRecords() {
        Set<String> sampleTenantIds = new HashSet<>();
        Set<String> sampleTenantNames = new HashSet<>();
        for (ObjectNode tenant : records.get("tenants")) {
            String id = tenant.path("id").asText("");
            if (id.startsWith("SAMPLE-TENANT-") || tenant.path("email").asText("").endsWith(".roomsync@gmail.com")
                    && tenant.path("emergency").asText("").contains("Sample")) {
                sampleTenantIds.add(id); String sampleName=tenant.path("name").asText(""); if(!sampleName.isBlank())sampleTenantNames.add(sampleName);
            }
        }
        retainRecords("tenants", t -> !sampleTenantIds.contains(t.path("id").asText())
                && !t.path("id").asText().startsWith("SAMPLE-TENANT-"));
        retainRecords("rentals", r -> !r.path("id").asText().startsWith("SAMPLE-RENTAL-")
                && !sampleTenantIds.contains(r.path("tenantId").asText())
                && !sampleTenantNames.contains(r.path("tenantName").asText()));
        retainRecords("payments", p -> !sampleTenantIds.contains(p.path("tenantId").asText())
                && !sampleTenantNames.contains(p.path("tenantName").asText())
                && !p.path("id").asText().startsWith("SAMPLE-PAYMENT-")
                && !p.path("billingKey").asText("").startsWith("SAMPLE-TENANT-"));
    }

    private void retainRecords(String module, Predicate<JsonNode> keep) {
        ArrayList<ObjectNode> retained=new ArrayList<>();
        for(ObjectNode item:records.get(module)) if(keep.test(item)) retained.add(item);
        records.put(module,retained);
    }

    /** Migrate the existing twenty-room inventory to the requested 1-20 labels. */
    private void migrateRoomNumbersToOneThroughTwenty() {
        Map<String, String> mapping = new HashMap<>();
        List<ObjectNode> rooms=records.get("rooms");
        if (rooms.size()==20) {
            for (int i=0;i<rooms.size();i++) {
                ObjectNode room=rooms.get(i);
                String old=room.path("roomNumber").asText();
                String target=String.valueOf(i+1);
                mapping.put(old,target);
                room.put("roomNumber",target);
            }
        } else {
            for (int i = 1; i <= 17; i++) mapping.put(String.valueOf(100 + i), String.valueOf(i));
            for (int i = 1; i <= 3; i++) mapping.put(String.valueOf(200 + i), String.valueOf(17 + i));
            for (ObjectNode room : rooms) {
                String old=room.path("roomNumber").asText();
                if(mapping.containsKey(old))room.put("roomNumber",mapping.get(old));
            }
        }
        for (String module : List.of("tenants", "rentals", "payments", "reservations", "history", "checkouts", "maintenance"))
            for (ObjectNode item : records.get(module)) {
                String old = item.path("roomNumber").asText();
                if (mapping.containsKey(old)) item.put("roomNumber", mapping.get(old));
                String assigned = item.path("assignedRoom").asText();
                if (mapping.containsKey(assigned)) item.put("assignedRoom", mapping.get(assigned));
            }
    }

    private void ensureTwentyRooms() {
        Set<String> existing = new HashSet<>();
        for (ObjectNode room : records.get("rooms")) existing.add(room.path("roomNumber").asText());
        RoomSeed[] defaults = {
            new RoomSeed("Solo Bedroom",1,160,4500),new RoomSeed("Solo Bedroom",1,160,4500),
            new RoomSeed("Solo Bedroom",1,170,4800),new RoomSeed("Solo Bedroom",1,170,4800),
            new RoomSeed("Studio Type Room",1,200,5500),new RoomSeed("Studio Type Room",1,210,5800),
            new RoomSeed("Studio Type Room",1,220,6000),new RoomSeed("Apartment",2,300,8500),
            new RoomSeed("Apartment",2,320,9000),new RoomSeed("Shared Bedroom",2,100,2800),
            new RoomSeed("Shared Bedroom",2,100,2800),new RoomSeed("Shared Bedroom",2,110,3000),
            new RoomSeed("Shared Bedroom",2,110,3000),new RoomSeed("Shared Studio Type Room",2,130,3500),
            new RoomSeed("Shared Studio Type Room",2,130,3500),new RoomSeed("Shared Studio Type Room",3,120,3300),
            new RoomSeed("Shared Studio Type Room",3,120,3300),new RoomSeed("Dormitory",4,80,2200),
            new RoomSeed("Dormitory",4,80,2200),new RoomSeed("Dormitory",4,90,2400)
        };
        for (int i=1;i<=20;i++) if (!existing.contains(String.valueOf(i))) {
            RoomSeed d=defaults[i-1]; addSeedRoom("R-%03d".formatted(i),String.valueOf(i),d.type,d.capacity,d.daily,d.monthly);
        }
    }

    private record RoomSeed(String type,int capacity,int daily,int monthly) {}


    private void removeLegacyDepositFields() {
        for (ObjectNode expense : records.get("expenses")) expense.remove("notes");
        records.get("payments").removeIf(payment -> {
            String type = payment.path("billingType").asText("").toLowerCase(Locale.ROOT);
            String label = payment.path("description").asText("").toLowerCase(Locale.ROOT);
            return type.contains("deposit") || label.contains("security deposit");
        });
        for (String module : List.of("tenants", "rentals", "reservations", "checkouts", "history")) {
            for (ObjectNode record : records.get(module)) {
                record.remove("deposit"); record.remove("depositRequired"); record.remove("depositPaid");
                record.remove("depositBalance"); record.remove("depositType"); record.remove("securityDepositRequired");
                record.remove("securityDepositPaid"); record.remove("secondDepositPaid");
                record.remove("checkoutRefund"); record.remove("refund");
                record.remove("reservationDepositBaseRate"); record.remove("reservationDepositInitialRequired");
                record.remove("reservationDepositStatus"); record.remove("reservationDepositPaid");
            }
        }
    }

    private void removeObsoleteRoomFields() {
        for (ObjectNode room : records.get("rooms")) {
            room.remove("floor");
            room.remove("amenities");
            room.remove("description");
        }
    }

    /** Occupancy is derived from active rental records, never trusted from a stale counter. */
    public synchronized void recalculateRoomOccupancy() {
        Map<String,Integer> counts = new HashMap<>();
        for (ObjectNode rental : records.get("rentals")) if ("Active".equalsIgnoreCase(rental.path("status").asText()))
            counts.merge(rental.path("roomNumber").asText(),1,Integer::sum);
        for (ObjectNode room : records.get("rooms")) {
            int occupants=counts.getOrDefault(room.path("roomNumber").asText(),0), capacity=Math.max(1,room.path("capacity").asInt(1));
            room.put("occupants",occupants);
            String occupancy=occupants==0?"Not occupied":occupants>=capacity?"Fully occupied":"Occupied";
            room.put("occupancyStatus",occupancy);
            String operational=room.path("status").asText("Available");
            if(!"Maintenance".equalsIgnoreCase(operational)&&!"Reserved".equalsIgnoreCase(operational))
                room.put("status",occupants==0?"Available":occupants>=capacity?"Fully Occupied":"Occupied");
        }
    }

    private boolean loadFromDisk() {
        if (!Files.isRegularFile(dataFile)) return false;
        try {
            JsonNode root = mapper.readTree(dataFile.toFile());
            schemaVersion = root.path("schemaVersion").asInt(1);
            for (String module : MODULES) {
                JsonNode array = root.path(module);
                if (array.isArray()) for (JsonNode item : array) {
                    ObjectNode copy = item.deepCopy();
                    switch (module) {
                        case "history" -> history.add(copy);
                        case "checkouts" -> checkouts.add(copy);
                        case "activity" -> activity.add(copy);
                        case "reservations" -> reservations.offer(copy);
                        default -> records.get(module).add(copy);
                    }
                }
            }
            return true;
        } catch (Exception ex) {
            System.err.println("RoomSync data could not be loaded: " + ex.getMessage());
            return false;
        }
    }

    private synchronized void persist() {
        try {
            Files.createDirectories(dataFile.getParent());
            ObjectNode root = mapper.createObjectNode();
            root.put("schemaVersion", schemaVersion);
            for (String module : MODULES) {
                ArrayNode values = mapper.createArrayNode();
                for (ObjectNode item : collectionFor(module)) values.add(item.deepCopy());
                root.set(module, values);
            }
            Path temp = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
            mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), root);
            try { Files.move(temp, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp, dataFile, StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException ex) {
            System.err.println("RoomSync data could not be saved: " + ex.getMessage());
        }
    }

    private void addSeedRoom(String id, String number, String type, int capacity, int dailyRate, int monthlyRate) {
        ObjectNode room = mapper.createObjectNode();
        room.put("id", id); room.put("roomNumber", number); room.put("type", type);
        room.put("capacity", capacity); room.put("occupants", 0); room.put("rate", dailyRate);
        room.put("dailyRate", dailyRate); room.put("monthlyRate", monthlyRate); room.put("status", "Available");
        records.get("rooms").add(room);
    }

    public synchronized ArrayNode list(String module) {
        requireModule(module);
        ArrayNode result = mapper.createArrayNode();
        for (ObjectNode item : collectionFor(module)) result.add(item.deepCopy());
        return result;
    }

    private Collection<ObjectNode> collectionFor(String module) {
        requireModule(module);
        return switch (module) {
            case "history" -> history;
            case "checkouts" -> checkouts;
            case "activity" -> activity; // Stack iteration is oldest-to-newest; pop/peek remain LIFO.
            case "reservations" -> reservations;
            default -> records.get(module);
        };
    }

    public synchronized ObjectNode add(String module, JsonNode item) {
        requireModule(module);
        ObjectNode copy = item != null && item.isObject() ? (ObjectNode) item.deepCopy() : mapper.createObjectNode();
        if ("rooms".equals(module)) {
            int next = 1;
            for (ObjectNode room : records.get("rooms")) {
                try { next = Math.max(next, Integer.parseInt(room.path("roomNumber").asText()) + 1); }
                catch (NumberFormatException ignored) { }
            }
            copy.put("roomNumber", String.valueOf(next));
            copy.put("occupants", 0);
            if (!copy.hasNonNull("status")) copy.put("status", "Available");
            copy.remove("floor"); copy.remove("amenities"); copy.remove("description");
        }
        if (!copy.hasNonNull("id") || copy.path("id").asText().isBlank()) copy.put("id", UUID.randomUUID().toString());
        switch (module) {
            case "history" -> history.add(copy);
            case "checkouts" -> checkouts.add(copy);
            case "activity" -> activity.push(copy);
            case "reservations" -> reservations.offer(copy);
            default -> records.get(module).add(copy);
        }
        persist();
        return copy.deepCopy();
    }

    public synchronized boolean update(String module, String id, JsonNode item) {
        requireModule(module);
        if ("reservations".equals(module)) {
            List<ObjectNode> copy = new ArrayList<>(reservations);
            for (int i = 0; i < copy.size(); i++) if (id.equals(copy.get(i).path("id").asText())) {
                ObjectNode changed = copy.get(i).deepCopy();
                if (item != null && item.isObject()) item.fields().forEachRemaining(e -> changed.set(e.getKey(), e.getValue().deepCopy()));
                changed.put("id", id);
                copy.remove(i);
                if ("Waiting".equalsIgnoreCase(changed.path("status").asText())) copy.add(i, changed);
                reservations.clear(); reservations.addAll(copy);
                persist(); return true;
            }
            return false;
        }
        List<ObjectNode> list = mutableList(module);
        for (int i = 0; i < list.size(); i++) {
            ObjectNode old = list.get(i);
            if (id.equals(old.path("id").asText())) {
                ObjectNode changed = old.deepCopy();
                if (item != null && item.isObject()) item.fields().forEachRemaining(e -> changed.set(e.getKey(), e.getValue().deepCopy()));
                changed.put("id", id); list.set(i, changed); persist(); return true;
            }
        }
        return false;
    }

    public synchronized boolean delete(String module, String id) {
        requireModule(module);
        if ("reservations".equals(module)) {
            List<ObjectNode> copy = new ArrayList<>(reservations);
            boolean removed = copy.removeIf(item -> id.equals(item.path("id").asText()));
            reservations.clear(); reservations.addAll(copy); if (removed) persist(); return removed;
        }
        List<ObjectNode> list = mutableList(module);
        for (int i = 0; i < list.size(); i++) if (id.equals(list.get(i).path("id").asText())) { list.remove(i); persist(); return true; }
        return false;
    }

    @SuppressWarnings("unchecked")
    private List<ObjectNode> mutableList(String module) {
        return (List<ObjectNode>) collectionFor(module);
    }

    /** Linear search delegates to the original Swing DataStore algorithms for core modules. */
    public synchronized ArrayNode linearSearch(String module, String query) {
        return swingLogic.linearSearch(module, query, collectionFor(module));
    }

    /** Binary search delegates to the original Swing DataStore's sorted tenant snapshot. */
    public synchronized ObjectNode binarySearchTenant(String name) {
        return swingLogic.binarySearchTenantByName(name, records.get("tenants"));
    }

    /** Bubble Sort uses the original Swing DataStore implementation where supported. */
    public synchronized ArrayNode bubbleSort(String module, String field) {
        ArrayNode original = swingLogic.sort(module, field, true, collectionFor(module));
        if (original != null) return original;
        List<ObjectNode> sorted = new ArrayList<>();
        for (ObjectNode item : collectionFor(module)) sorted.add(item.deepCopy());
        for (int end = sorted.size() - 1; end > 0; end--) {
            boolean swapped = false;
            for (int i = 0; i < end; i++) if (compare(sorted.get(i), sorted.get(i + 1), field) > 0) {
                ObjectNode temp = sorted.get(i); sorted.set(i, sorted.get(i + 1)); sorted.set(i + 1, temp); swapped = true;
            }
            if (!swapped) break;
        }
        return toArray(sorted);
    }

    /** Selection Sort uses the original Swing DataStore implementation where supported. */
    public synchronized ArrayNode selectionSortRecords(String module, String field) {
        ArrayNode original = swingLogic.sort(module, field, false, collectionFor(module));
        return original != null ? original : toArray(selectionSort(collectionFor(module), field));
    }

    private List<ObjectNode> selectionSort(Collection<ObjectNode> source, String field) {
        List<ObjectNode> sorted = new ArrayList<>();
        for (ObjectNode item : source) sorted.add(item.deepCopy());
        for (int i = 0; i < sorted.size() - 1; i++) {
            int min = i;
            for (int j = i + 1; j < sorted.size(); j++) if (compare(sorted.get(j), sorted.get(min), field) < 0) min = j;
            if (min != i) { ObjectNode temp = sorted.get(i); sorted.set(i, sorted.get(min)); sorted.set(min, temp); }
        }
        return sorted;
    }

    private int compare(JsonNode a, JsonNode b, String field) {
        JsonNode av = a.path(field), bv = b.path(field);
        if (av.isNumber() && bv.isNumber()) return Double.compare(av.asDouble(), bv.asDouble());
        return av.asText("").compareToIgnoreCase(bv.asText(""));
    }

    private ArrayNode toArray(List<ObjectNode> list) {
        ArrayNode result = mapper.createArrayNode();
        for (ObjectNode item : list) result.add(item.deepCopy());
        return result;
    }

    /** Recursive outstanding-balance calculation reuses the original Swing DataStore method. */
    public synchronized double recursiveOutstanding() { return swingLogic.recursiveOutstanding(records.get("payments")); }
    public synchronized int recursiveCount(String module, String field, String value) {
        List<ObjectNode> list = new ArrayList<>(collectionFor(module));
        return recursiveCount(list, field, value, list.size() - 1);
    }
    private int recursiveCount(List<ObjectNode> list, String field, String value, int index) {
        if (index < 0) return 0;
        int match = value.equalsIgnoreCase(list.get(index).path(field).asText()) ? 1 : 0;
        return match + recursiveCount(list, field, value, index - 1);
    }

    public synchronized ObjectNode peekNextReservation() { return reservations.isEmpty() ? null : reservations.peek().deepCopy(); }
    public synchronized ObjectNode popRecentActivity() { if (activity.isEmpty()) return null; ObjectNode item = activity.pop().deepCopy(); persist(); return item; }
    public synchronized int reservationQueueSize() { return reservations.size(); }
    public synchronized int activityStackSize() { return activity.size(); }
    public synchronized Map<String, String> collectionTypes() {
        return Map.of("tenants", records.get("tenants").getClass().getSimpleName(),
                "rooms", records.get("rooms").getClass().getSimpleName(),
                "rentals", records.get("rentals").getClass().getSimpleName(),
                "payments", records.get("payments").getClass().getSimpleName(),
                "history", history.getClass().getSimpleName(),
                "checkouts", checkouts.getClass().getSimpleName(),
                "activity", activity.getClass().getSimpleName(),
                "reservations", "Queue<" + reservations.getClass().getSimpleName() + ">");
    }

    private void requireModule(String module) {
        if (!MODULES.contains(module)) throw new IllegalArgumentException("Unknown module: " + module);
    }
}
