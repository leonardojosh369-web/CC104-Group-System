package com.roomsync.web;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.file.*;
import java.util.*;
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
