package com.roomsync.web;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.file.*;
import java.util.*;
import java.time.LocalDate;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Component
public class JsonFileStore {
 private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
 private final Path root;
 private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
 private static final Set<String> MODULES = Set.of("tenants","rooms","rentals","payments","reservations","activity","history","checkouts","maintenance","expenses","settings");
 public JsonFileStore(@Value("${roomsync.data-dir:./data}") String dir) throws Exception {
  root=Paths.get(dir).toAbsolutePath().normalize(); Files.createDirectories(root);
  for(String m:MODULES) if(!Files.exists(file(m))) writeInitial(m);
  seedDemoTenantsIfFresh();
 }

 private void seedDemoTenantsIfFresh() throws Exception {
  ArrayNode tenants=list("tenants"), rentals=list("rentals"), rooms=list("rooms");
  if(tenants.size()>0 || rentals.size()>0 || rooms.size()<17) return;
  String[][] sample={
   {"Alex Reyes","09170000001","alex.reyes@example.com","101"},{"Jamie Santos","09170000002","jamie.santos@example.com","102"},
   {"Morgan Cruz","09170000003","morgan.cruz@example.com","103"},{"Taylor Garcia","09170000004","taylor.garcia@example.com","104"},
   {"Casey Mendoza","09170000005","casey.mendoza@example.com","105"},{"Riley Flores","09170000006","riley.flores@example.com","106"},
   {"Jordan Aquino","09170000007","jordan.aquino@example.com","107"},{"Sam Dela Cruz","09170000008","sam.delacruz@example.com","108"},
   {"Avery Ramos","09170000009","avery.ramos@example.com","108"},{"Cameron Torres","09170000010","cameron.torres@example.com","109"},
   {"Drew Castillo","09170000011","drew.castillo@example.com","110"},{"Quinn Bautista","09170000012","quinn.bautista@example.com","110"},
   {"Parker Lim","09170000013","parker.lim@example.com","111"},{"Robin Villanueva","09170000014","robin.villanueva@example.com","111"},
   {"Skyler Navarro","09170000015","skyler.navarro@example.com","112"},{"Emery Valdez","09170000016","emery.valdez@example.com","114"},
   {"Finley Mercado","09170000017","finley.mercado@example.com","114"}
  };
  LocalDate today=LocalDate.now(); Map<String,ObjectNode> byRoom=new HashMap<>();
  for(JsonNode n:rooms) byRoom.put(n.path("roomNumber").asText(),(ObjectNode)n);
  for(String[] x:sample){ObjectNode room=byRoom.get(x[3]);if(room==null)continue;double rate=room.path("rate").asDouble();ObjectNode t=mapper.createObjectNode();t.put("name",x[0]);t.put("contact",x[1]);t.put("email",x[2]);t.put("gender","Other");t.put("roomNumber",x[3]);t.put("monthlyRent",rate);t.put("moveIn",today.minusDays(20).toString());t.put("moveOut",today.plusMonths(5).toString());t.put("status","Active");t.put("registrationType","Sample tenant");if(!t.hasNonNull("id"))t.put("id",UUID.randomUUID().toString());tenants.add(t);ObjectNode rental=mapper.createObjectNode();rental.put("id",UUID.randomUUID().toString());rental.put("tenantId",t.path("id").asText());rental.put("tenantName",x[0]);rental.put("roomNumber",x[3]);rental.put("monthlyRent",rate);rental.put("deposit",rate);rental.put("depositRequired",rate);rental.put("depositPaid",rate);rental.put("depositBalance",0);rental.put("depositType","Walk-in · 100% of room price");rental.put("moveIn",today.minusDays(20).toString());rental.put("moveOut",today.plusMonths(5).toString());rental.put("status","Active");rentals.add(rental);room.put("occupants",room.path("occupants").asInt()+1);room.put("status",room.path("occupants").asInt()>=room.path("capacity").asInt(1)?"Occupied":"Available");}
  mapper.writerWithDefaultPrettyPrinter().writeValue(file("tenants").toFile(),tenants);mapper.writerWithDefaultPrettyPrinter().writeValue(file("rentals").toFile(),rentals);mapper.writerWithDefaultPrettyPrinter().writeValue(file("rooms").toFile(),rooms);
 }
 private Path file(String m){ if(!MODULES.contains(m)) throw new IllegalArgumentException("Unknown module: "+m); return root.resolve(m+".json"); }
 private void writeInitial(String m)throws Exception{
  if (!"rooms".equals(m)) { mapper.writeValue(file(m).toFile(),mapper.createArrayNode()); return; }
  ArrayNode rooms=mapper.createArrayNode();
  addSeedRoom(rooms,"R-001","101","Solo Bedroom",1,3500);
  addSeedRoom(rooms,"R-002","102","Solo Bedroom",1,3500);
  addSeedRoom(rooms,"R-003","103","Solo Bedroom",1,3800);
  addSeedRoom(rooms,"R-004","104","Solo Bedroom",1,3800);
  addSeedRoom(rooms,"R-005","105","Studio Type Room",1,4500);
  addSeedRoom(rooms,"R-006","106","Studio Type Room",1,4800);
  addSeedRoom(rooms,"R-007","107","Studio Type Room",1,5000);
  addSeedRoom(rooms,"R-008","108","Apartment",2,6500);
  addSeedRoom(rooms,"R-009","109","Apartment",2,7000);
  addSeedRoom(rooms,"R-010","110","Shared Bedroom",2,2500);
  addSeedRoom(rooms,"R-011","111","Shared Bedroom",2,2500);
  addSeedRoom(rooms,"R-012","112","Shared Bedroom",2,2700);
  addSeedRoom(rooms,"R-013","113","Shared Bedroom",2,2700);
  addSeedRoom(rooms,"R-014","114","Shared Studio Type Room",2,3200);
  addSeedRoom(rooms,"R-015","115","Shared Studio Type Room",2,3200);
  addSeedRoom(rooms,"R-016","116","Shared Studio Type Room",3,3000);
  addSeedRoom(rooms,"R-017","117","Shared Studio Type Room",3,3000);
  addSeedRoom(rooms,"R-018","201","Dormitory",4,1800);
  addSeedRoom(rooms,"R-019","202","Dormitory",4,1800);
  addSeedRoom(rooms,"R-020","203","Dormitory",4,2000);
  mapper.writerWithDefaultPrettyPrinter().writeValue(file(m).toFile(),rooms);
 }
 private void addSeedRoom(ArrayNode rooms,String id,String number,String type,int capacity,double rate){
  ObjectNode room=mapper.createObjectNode();
  room.put("id",id); room.put("roomNumber",number); room.put("type",type);
  room.put("capacity",capacity); room.put("occupants",0); room.put("rate",rate);
  room.put("status","Available"); rooms.add(room);
 }
 public ArrayNode list(String m)throws Exception{lock.readLock().lock();try{JsonNode n=mapper.readTree(file(m).toFile());return n instanceof ArrayNode a?a:mapper.createArrayNode();}finally{lock.readLock().unlock();}}
 public ObjectNode add(String m,JsonNode item)throws Exception{lock.writeLock().lock();try{ArrayNode all=listUnlocked(m);ObjectNode o=item!=null&&item.isObject()?(ObjectNode)item.deepCopy():mapper.createObjectNode();if(!o.hasNonNull("id"))o.put("id",UUID.randomUUID().toString());all.add(o);save(m,all);return o;}finally{lock.writeLock().unlock();}}
 public boolean update(String m,String id,JsonNode item)throws Exception{lock.writeLock().lock();try{ArrayNode a=listUnlocked(m);for(int i=0;i<a.size();i++)if(id.equals(a.get(i).path("id").asText())){ObjectNode o=(ObjectNode)a.get(i).deepCopy();if(item!=null&&item.isObject())item.fields().forEachRemaining(e->o.set(e.getKey(),e.getValue().deepCopy()));o.put("id",id);a.set(i,o);save(m,a);return true;}return false;}finally{lock.writeLock().unlock();}}
 public boolean delete(String m,String id)throws Exception{lock.writeLock().lock();try{ArrayNode a=listUnlocked(m);for(int i=0;i<a.size();i++)if(id.equals(a.get(i).path("id").asText())){a.remove(i);save(m,a);return true;}return false;}finally{lock.writeLock().unlock();}}
 private ArrayNode listUnlocked(String m)throws Exception{JsonNode n=mapper.readTree(file(m).toFile());return n instanceof ArrayNode a?a:mapper.createArrayNode();}
 private void save(String m,ArrayNode a)throws Exception{Path t=Files.createTempFile(root,m,".tmp");try{mapper.writerWithDefaultPrettyPrinter().writeValue(t.toFile(),a);try{Files.move(t,file(m),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(t,file(m),StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(t);}}
}
