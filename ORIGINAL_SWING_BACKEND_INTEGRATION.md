# Original Swing Logic Integration

RoomSync now reuses the original Swing project's domain/data logic without launching its Swing windows.

## Reused source files
- `src/main/java/boardinghouse/DataStore.java` — original ArrayList/LinkedList/Stack/Queue collections, linear search, binary search, Bubble Sort, Selection Sort, and recursive aggregate methods.
- `src/main/java/boardinghouse/Models.java` — original Tenant, Room, Rental, Payment, Reservation, history, checkout, and activity domain models.
- `src/main/java/boardinghouse/SwingLogicBridge.java` — adapts the active application's persisted JSON records into the original Swing model objects for algorithm calls, then maps results back to the original JSON records.

## Active application flow
The web-style UI remains HTML/CSS/JavaScript inside JavaFX WebView. Requests still enter `WebController` and `RoomSyncDataStore`. Search, supported sorting operations, tenant-name binary search, and recursive outstanding-balance calculation now delegate through `SwingLogicBridge` to the original Swing `DataStore` methods. CRUD and persistence remain in `RoomSyncDataStore` so existing JSON records and the current interface continue to work.

## Intentionally not copied into active source
Swing frame/panel classes such as `MainFrame`, `LoginFrame`, `Tenants`, `Rooms`, and `RentalsCheckInOut` are not added to the active runtime. They are GUI classes, not backend logic, and launching them would create the separate Swing interface the project is intended to avoid. The original ZIP remains represented in `original-swing/` for reference.
