package boardinghouse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.LocalDate;
import java.util.*;

/**
 * Adapter between RoomSync's persisted JSON records and the original Swing domain logic.
 * It intentionally reuses DataStore.java and Models.java from the original Swing project;
 * no Swing windows or duplicate UI are launched by this adapter.
 */
public final class SwingLogicBridge {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public ArrayNode linearSearch(String module, String query, Collection<ObjectNode> source) {
        DataStore domain = hydrate(source, module);
        List<String> ids = new ArrayList<>();
        switch (module) {
            case "tenants" -> domain.searchTenants(query).forEach(x -> ids.add(x.id));
            case "rooms" -> domain.searchRooms(query).forEach(x -> ids.add(x.id));
            case "rentals" -> domain.searchRentals(query).forEach(x -> ids.add(x.id));
            case "payments" -> domain.searchPayments(query).forEach(x -> ids.add(x.id));
            default -> { return genericSearch(query, source); }
        }
        return byIds(ids, source);
    }

    public ObjectNode binarySearchTenantByName(String name, Collection<ObjectNode> tenants) {
        DataStore domain = hydrate(tenants, "tenants");
        Tenant found = domain.binaryFindTenantByName(name);
        return found == null ? null : findById(found.id, tenants);
    }

    public ArrayNode sort(String module, String field, boolean bubble,
                          Collection<ObjectNode> source) {
        DataStore domain = hydrate(source, module);
        List<String> ids = new ArrayList<>();
        if (bubble) {
            if ("tenants".equals(module) && "name".equals(field)) domain.tenantsSortedByName().forEach(x -> ids.add(x.id));
            else if ("rooms".equals(module) && "roomNumber".equals(field)) domain.roomsSortedByNumber().forEach(x -> ids.add(x.id));
            else if ("payments".equals(module) && "tenantName".equals(field)) domain.paymentsSortedByTenant().forEach(x -> ids.add(x.id));
            else return null;
        } else {
            if ("tenants".equals(module) && "id".equals(field)) domain.tenantsSortedById().forEach(x -> ids.add(x.id));
            else if ("rooms".equals(module) && "rate".equals(field)) domain.roomsSortedByRate().forEach(x -> ids.add(x.id));
            else return null;
        }
        return byIds(ids, source);
    }

    public double recursiveOutstanding(Collection<ObjectNode> payments) {
        return hydrate(payments, "payments").totalOutstanding();
    }

    private DataStore hydrate(Collection<ObjectNode> source, String module) {
        DataStore d = new DataStore(false);
        for (ObjectNode n : source) {
            String id = text(n, "id"), name = text(n, "name"), room = text(n, "roomNumber", "-");
            switch (module) {
                case "tenants" -> d.tenants.add(new Tenant(id, name, text(n,"contact"), text(n,"gender"), room,
                        number(n,"monthlyRent", number(n,"dailyRate",0)), date(n,"moveIn"), date(n,"moveOut"),
                        n.path("rentDueDay").asInt(1), text(n,"status","Active")));
                case "rooms" -> d.rooms.add(new Room(id, room, text(n,"type"), n.path("capacity").asInt(1),
                        n.path("occupants").asInt(0), number(n,"rate",0), text(n,"status","Available")));
                case "rentals" -> d.rentals.add(new Rental(id, text(n,"tenantId"), text(n,"tenantName"), room,
                        number(n,"monthlyRent",number(n,"dailyRate",0)), date(n,"moveIn"),
                        date(n,"moveIn"), date(n,"moveOut"), date(n,"moveOut")));
                case "payments" -> d.payments.add(new Payment(id, text(n,"tenantId"), text(n,"tenantName"), room,
                        number(n,"amountDue",0), number(n,"amountPaid",0), date(n,"dueDate"), nullableDate(n,"paymentDate"),
                        text(n,"method","Cash"), text(n,"period","Daily")));
            }
        }
        return d;
    }

    private ArrayNode genericSearch(String query, Collection<ObjectNode> source) {
        ArrayNode out = mapper.createArrayNode(); String key = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (ObjectNode n : source) if (key.isEmpty() || n.toString().toLowerCase(Locale.ROOT).contains(key)) out.add(n.deepCopy());
        return out;
    }
    private ArrayNode byIds(List<String> ids, Collection<ObjectNode> source) {
        ArrayNode out = mapper.createArrayNode();
        for (String id : ids) { ObjectNode n = findById(id, source); if (n != null) out.add(n.deepCopy()); }
        return out;
    }
    private ObjectNode findById(String id, Collection<ObjectNode> source) {
        for (ObjectNode n : source) if (id.equals(n.path("id").asText())) return n;
        return null;
    }
    private String text(JsonNode n, String key) { return text(n,key,""); }
    private String text(JsonNode n, String key, String fallback) { String v=n.path(key).asText(""); return v.isBlank()?fallback:v; }
    private double number(JsonNode n, String key, double fallback) { return n.path(key).isNumber()?n.path(key).asDouble():fallback; }
    private LocalDate date(JsonNode n, String key) { LocalDate d=nullableDate(n,key); return d==null?LocalDate.now():d; }
    private LocalDate nullableDate(JsonNode n, String key) { try { String v=n.path(key).asText(""); return v.isBlank()?null:LocalDate.parse(v.length()>=10?v.substring(0,10):v); } catch(Exception ex) { return null; } }
}
