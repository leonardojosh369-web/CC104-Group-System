package com.roomsync.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RoomOccupantDetailsTest {
    @TempDir Path tempDir;
    private String previousDataFile;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach void isolateStore() {
        previousDataFile = System.getProperty("roomsync.data-file");
        System.setProperty("roomsync.data-file", tempDir.resolve("occupants.json").toString());
    }

    @AfterEach void restoreStorePath() {
        if (previousDataFile == null) System.clearProperty("roomsync.data-file");
        else System.setProperty("roomsync.data-file", previousDataFile);
    }

    @Test void onlyActiveRentalTenantsAreReturnedAsCurrentOccupants() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        ObjectNode room = (ObjectNode) store.list("rooms").get(0);
        String roomNumber = room.path("roomNumber").asText();
        store.add("tenants", mapper.createObjectNode().put("id", "TEN-CURRENT").put("name", "Current Tenant"));
        store.add("tenants", mapper.createObjectNode().put("id", "TEN-FORMER").put("name", "Former Tenant"));
        store.add("rentals", mapper.createObjectNode().put("id", "RENT-CURRENT").put("tenantId", "TEN-CURRENT")
                .put("tenantName", "Fallback Name").put("roomNumber", roomNumber).put("status", "Active"));
        store.add("rentals", mapper.createObjectNode().put("id", "RENT-FORMER").put("tenantId", "TEN-FORMER")
                .put("tenantName", "Former Tenant").put("roomNumber", roomNumber).put("status", "Completed"));

        var details = new WebController(store).roomOccupantDetails(room);
        assertEquals(roomNumber, details.path("roomNumber").asText());
        assertEquals(1, details.path("occupancyCount").asInt());
        assertEquals("Current Tenant", details.path("occupants").get(0).path("name").asText());
        assertFalse(details.toString().contains("Former Tenant"));
    }


    @Test void transferAndCheckoutMoveTheCurrentOccupantBetweenRooms() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        ObjectNode firstRoom = (ObjectNode) store.list("rooms").get(0);
        ObjectNode secondRoom = (ObjectNode) store.list("rooms").get(1);
        String firstNumber = firstRoom.path("roomNumber").asText();
        String secondNumber = secondRoom.path("roomNumber").asText();
        ObjectNode tenant = store.add("tenants", mapper.createObjectNode()
                .put("id", "TEN-TRANSFER").put("name", "Transfer Tenant"));
        ObjectNode rental = store.add("rentals", mapper.createObjectNode()
                .put("id", "RENT-TRANSFER").put("tenantId", tenant.path("id").asText())
                .put("tenantName", "Transfer Tenant").put("roomNumber", firstNumber).put("status", "Active"));
        WebController controller = new WebController(store);

        assertEquals(1, controller.roomOccupantDetails(firstRoom).path("occupancyCount").asInt());
        ObjectNode moved = rental.deepCopy();
        moved.put("roomNumber", secondNumber);
        assertTrue(store.update("rentals", rental.path("id").asText(), moved));
        store.recalculateRoomOccupancy();
        assertEquals(0, controller.roomOccupantDetails(firstRoom).path("occupancyCount").asInt());
        assertEquals(1, controller.roomOccupantDetails(secondRoom).path("occupancyCount").asInt());

        ObjectNode checkedOut = moved.deepCopy();
        checkedOut.put("status", "Completed");
        assertTrue(store.update("rentals", rental.path("id").asText(), checkedOut));
        store.recalculateRoomOccupancy();
        assertEquals(0, controller.roomOccupantDetails(secondRoom).path("occupancyCount").asInt());
    }

    @Test void vacantRoomReturnsAnEmptyOccupantListAndZeroCount() {
        RoomSyncDataStore store = new RoomSyncDataStore();
        ObjectNode room = (ObjectNode) store.list("rooms").get(0);
        var details = new WebController(store).roomOccupantDetails(room);
        assertEquals(0, details.path("occupancyCount").asInt());
        assertTrue(details.path("occupants").isArray());
        assertEquals(0, details.path("occupants").size());
    }
}
