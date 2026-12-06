package com.roomsync.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

class RoomSyncDataStoreTest {
    private final ObjectMapper mapper = new ObjectMapper();
    @TempDir Path tempDir;
    private String previousDataFile;

    @BeforeEach void isolateStore() {
        previousDataFile = System.getProperty("roomsync.data-file");
        System.setProperty("roomsync.data-file", tempDir.resolve("roomsync-test.json").toString());
    }
    @AfterEach void restoreStorePath() {
        if (previousDataFile == null) System.clearProperty("roomsync.data-file");
        else System.setProperty("roomsync.data-file", previousDataFile);
    }

    @Test void requiredCollectionTypesAreActive() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        var types = store.collectionTypes();
        assertEquals("ArrayList", types.get("tenants"));
        assertEquals("ArrayList", types.get("rooms"));
        assertEquals("LinkedList", types.get("history"));
        assertEquals("LinkedList", types.get("checkouts"));
        assertEquals("Stack", types.get("activity"));
        assertTrue(types.get("reservations").startsWith("Queue<"));
    }

    @Test void manualLinearAndBinarySearchWork() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        ObjectNode a = mapper.createObjectNode().put("id", "T-002").put("name", "Zara Cruz").put("status", "Active");
        ObjectNode b = mapper.createObjectNode().put("id", "T-001").put("name", "Alex Reyes").put("status", "Active");
        store.add("tenants", a); store.add("tenants", b);
        assertEquals(1, store.linearSearch("tenants", "zara").size());
        assertEquals("Alex Reyes", store.binarySearchTenant("alex reyes").path("name").asText());
    }

    @Test void bubbleAndSelectionSortWork() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        store.add("tenants", mapper.createObjectNode().put("id", "T-2").put("name", "Zara"));
        store.add("tenants", mapper.createObjectNode().put("id", "T-1").put("name", "Alex"));
        assertEquals("Alex", store.bubbleSort("tenants", "name").get(0).path("name").asText());
        assertEquals("T-1", store.selectionSortRecords("tenants", "id").get(0).path("id").asText());
    }

    @Test void queueIsFifoAndActivityStackIsLifo() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        ObjectNode first = store.add("reservations", mapper.createObjectNode().put("name", "First").put("status", "Waiting"));
        store.add("reservations", mapper.createObjectNode().put("name", "Second").put("status", "Waiting"));
        assertEquals(first.path("id").asText(), store.peekNextReservation().path("id").asText());
        store.update("reservations", first.path("id").asText(), mapper.createObjectNode().put("status", "Served"));
        assertEquals("Second", store.peekNextReservation().path("name").asText());
        store.add("activity", mapper.createObjectNode().put("text", "Old"));
        store.add("activity", mapper.createObjectNode().put("text", "New"));
        assertEquals("New", store.popRecentActivity().path("text").asText());
    }

    @Test void recursiveOutstandingBalanceWorks() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        store.add("payments", mapper.createObjectNode().put("amountDue", 100).put("amountPaid", 40));
        store.add("payments", mapper.createObjectNode().put("amountDue", 80).put("amountPaid", 80));
        store.add("payments", mapper.createObjectNode().put("amountDue", 50).put("amountPaid", 0));
        assertEquals(110.0, store.recursiveOutstanding(), 0.001);
    }

    @Test void startupClearsAllSavedDataExceptTwentyConfiguredRooms() throws Exception {
        ObjectNode root=mapper.createObjectNode().put("schemaVersion",3);
        var rooms=mapper.createArrayNode();
        for(int i=1;i<=20;i++) {
            rooms.add(mapper.createObjectNode().put("id","R-%03d".formatted(i)).put("roomNumber",String.valueOf(i))
                    .put("type","Solo Bedroom").put("capacity",1).put("occupants",1)
                    .put("rate",150).put("dailyRate",150).put("monthlyRate",4500).put("status","Occupied"));
        }
        root.set("rooms",rooms);
        for (String module : java.util.List.of("tenants","rentals","payments","reservations","activity",
                "history","checkouts","maintenance","expenses","settings")) {
            root.set(module, mapper.createArrayNode().add(mapper.createObjectNode().put("id","OLD-"+module)));
        }
        Files.createDirectories(tempDir);
        mapper.writeValue(tempDir.resolve("roomsync-test.json").toFile(),root);
        RoomSyncDataStore store=new RoomSyncDataStore();
        assertEquals(20,store.list("rooms").size());
        for (String module : java.util.List.of("tenants","rentals","payments","reservations","activity",
                "history","checkouts","maintenance","expenses","settings")) {
            assertEquals(0,store.list(module).size(), module + " should be cleared");
        }
        assertEquals("Solo Bedroom",store.list("rooms").get(0).path("type").asText());
        assertEquals(150,store.list("rooms").get(0).path("dailyRate").asInt());
        assertEquals(4500,store.list("rooms").get(0).path("monthlyRate").asInt());
        assertEquals(0,store.list("rooms").get(0).path("occupants").asInt());
        assertEquals("Available",store.list("rooms").get(0).path("status").asText());
        ObjectNode persisted=mapper.readTree(tempDir.resolve("roomsync-test.json").toFile()).deepCopy();
        assertEquals(4,persisted.path("schemaVersion").asInt());
        assertEquals(20,persisted.path("rooms").size());
        assertEquals(0,persisted.path("tenants").size());
    }

    @Test void fictionalSampleTenantsAndTheirTransactionsAreRemoved() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        assertTrue(store.list("tenants").findValues("id").stream().noneMatch(v -> v.asText().startsWith("SAMPLE-TENANT-")));
        assertTrue(store.list("rentals").findValues("id").stream().noneMatch(v -> v.asText().startsWith("SAMPLE-RENTAL-")));
        assertTrue(store.list("payments").findValues("billingKey").stream().noneMatch(v -> v.asText().startsWith("SAMPLE-TENANT-")));
        for (var rental : store.list("rentals")) {
            if (rental.path("tenantId").asText().isBlank()) continue;
            assertTrue(store.list("tenants").findValues("id").stream().anyMatch(v -> v.asText().equals(rental.path("tenantId").asText())));
        }
    }

    @Test void exactlyTwentyWholeNumberPricedRoomsAreConfigured() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        var rooms = store.list("rooms");
        assertEquals(20, rooms.size());
        for (int i=1;i<=20;i++) {
            final String number=String.valueOf(i);
            assertTrue(rooms.findValues("roomNumber").stream().anyMatch(v -> number.equals(v.asText())));
        }
        for (var room : rooms) {
            assertTrue(room.path("dailyRate").asDouble() > 0);
            assertTrue(room.path("monthlyRate").asDouble() > 0);
            assertEquals(Math.rint(room.path("dailyRate").asDouble()), room.path("dailyRate").asDouble(), 0.001);
            assertEquals(Math.rint(room.path("monthlyRate").asDouble()), room.path("monthlyRate").asDouble(), 0.001);
        }
    }

    @Test void startupRemovesLegacyDepositRecordsAndExpenseNotes() throws Exception {
        ObjectNode root=mapper.createObjectNode().put("schemaVersion",4);
        root.set("payments",mapper.createArrayNode()
                .add(mapper.createObjectNode().put("id","OLD-SECURITY-DEPOSIT").put("billingType","Security deposit"))
                .add(mapper.createObjectNode().put("id","KEEP-RENT").put("billingType","Monthly rent")));
        root.set("expenses",mapper.createArrayNode().add(mapper.createObjectNode().put("id","EXP-1").put("notes","old notes")));
        root.set("reservations",mapper.createArrayNode().add(mapper.createObjectNode().put("id","RES-1").put("reservationDepositPaid",100)));
        Files.createDirectories(tempDir);
        mapper.writeValue(tempDir.resolve("roomsync-test.json").toFile(),root);
        RoomSyncDataStore store=new RoomSyncDataStore();
        assertEquals(1,store.list("payments").size());
        assertEquals("KEEP-RENT",store.list("payments").get(0).path("id").asText());
        assertFalse(store.list("expenses").get(0).has("notes"));
        assertFalse(store.list("reservations").get(0).has("reservationDepositPaid"));
    }

    @Test void newRoomsReceiveNextNumberAndStartWithZeroOccupants() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        ObjectNode room = store.add("rooms", mapper.createObjectNode().put("type", "Apartment")
                .put("capacity", 2).put("occupants", 1).put("dailyRate", 300).put("monthlyRate", 8500)
                .put("floor", "2").put("amenities", "Wi-Fi").put("description", "Old details"));
        assertEquals("21", room.path("roomNumber").asText());
        assertEquals(0, room.path("occupants").asInt());
        assertFalse(room.has("floor"));
        assertFalse(room.has("amenities"));
        assertFalse(room.has("description"));
        assertEquals(21, store.list("rooms").size());
    }

    @Test void tenantSearchReturnsEveryCaseInsensitivePartialNameMatch() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        store.add("tenants", mapper.createObjectNode().put("id", "T-SAM-1").put("name", "Samantha Cruz"));
        store.add("tenants", mapper.createObjectNode().put("id", "T-SAM-2").put("name", "Ana Samantha Reyes"));
        store.add("tenants", mapper.createObjectNode().put("id", "T-OTHER").put("name", "Sam Cruz"));
        assertEquals(2, store.linearSearch("tenants", "sAmAnThA").size());
        assertEquals(2, store.linearSearch("tenants", "CRUZ").size());
        assertEquals(1, store.linearSearch("tenants", "Ana Samantha Reyes").size());
    }

    @Test void occupancyIsRecalculatedFromActiveRentalRecords() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        var room = store.list("rooms").get(0);
        for (int i=0;i<room.path("capacity").asInt();i++) {
            store.add("rentals", mapper.createObjectNode().put("id", "OCC-"+i).put("tenantId", "TEN-"+i)
                    .put("roomNumber", room.path("roomNumber").asText()).put("status", "Active"));
        }
        store.recalculateRoomOccupancy();
        var refreshed = store.list("rooms").get(0);
        assertEquals(room.path("capacity").asInt(), refreshed.path("occupants").asInt());
        assertEquals("Fully Occupied", refreshed.path("status").asText());
    }

    @Test void seededRoomsKeepSeparateMonthlyAndDailyRates() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        for (var room : store.list("rooms")) {
            assertTrue(room.path("dailyRate").asDouble() > 0);
            assertTrue(room.path("monthlyRate").asDouble() > 0);
            assertNotEquals(room.path("dailyRate").asDouble() * 30, room.path("monthlyRate").asDouble());
        }
    }

    @Test void longTermRentIsBilledOncePerMonthWithoutDurationTotals() throws Exception {
        RoomSyncDataStore store = new RoomSyncDataStore();
        var room=store.list("rooms").get(0);
        ObjectNode tenant=store.add("tenants",mapper.createObjectNode().put("id","BILL-TENANT").put("name","Bill Tenant")
                .put("roomNumber",room.path("roomNumber").asText()).put("moveIn",java.time.LocalDate.now().toString())
                .put("rentDueDay",java.time.LocalDate.now().getDayOfMonth()).put("status","Active"));
        ObjectNode rental=store.add("rentals",mapper.createObjectNode().put("id","BILL-RENTAL").put("tenantId",tenant.path("id").asText())
                .put("tenantName","Bill Tenant").put("roomNumber",room.path("roomNumber").asText()).put("monthlyRent",4500)
                .put("termType","Long-term").put("moveIn",java.time.LocalDate.now().toString()).put("billingStart",java.time.LocalDate.now().toString()).put("status","Active"));
        WebController controller = new WebController(store);
        var method = WebController.class.getDeclaredMethod("ensureMonthlyBills");
        method.setAccessible(true);
        method.invoke(controller);
        String key = rental.path("tenantId").asText() + "|" + java.time.YearMonth.now();
        long firstCount = store.list("payments").findValues("billingKey").stream().filter(v -> key.equals(v.asText())).count();
        assertEquals(1, firstCount);
        var bill=store.list("payments").get(0);
        assertEquals(java.time.YearMonth.now().atDay(java.time.LocalDate.now().getDayOfMonth()).toString(),bill.path("dueDate").asText());
        assertEquals("Pending",bill.path("status").asText());
        method.invoke(controller);
        long secondCount = store.list("payments").findValues("billingKey").stream().filter(v -> key.equals(v.asText())).count();
        assertEquals(1, secondCount, "Monthly invoice generation must not duplicate the same billing period");
    }

    @Test void shortTermExtensionPaymentsAreExcludedFromLateFees() throws Exception {
        RoomSyncDataStore store = new RoomSyncDataStore();
        WebController controller = new WebController(store);
        var method = WebController.class.getDeclaredMethod("withBillingDetails", com.fasterxml.jackson.databind.JsonNode.class);
        method.setAccessible(true);
        ObjectNode shortTerm = mapper.createObjectNode().put("billingType", "Short-term extension")
                .put("amountDue", 1500).put("amountPaid", 0)
                .put("dueDate", java.time.LocalDate.now().minusDays(5).toString());
        ObjectNode details = (ObjectNode) method.invoke(controller, shortTerm);
        assertFalse(details.path("lateFeeEligible").asBoolean());
        assertEquals(0, details.path("accumulatedLateFee").asDouble(), 0.001);
        assertEquals(1500, details.path("totalAmountCurrentlyDue").asDouble(), 0.001);
    }

    @Test void recordsPersistAcrossStoreRestart() {
        RoomSyncDataStore first = new RoomSyncDataStore();
        first.add("expenses", mapper.createObjectNode().put("id", "PERSIST-1").put("description", "Persistence test"));
        RoomSyncDataStore restarted = new RoomSyncDataStore();
        assertEquals("Persistence test", restarted.list("expenses").get(0).path("description").asText());
    }
}
