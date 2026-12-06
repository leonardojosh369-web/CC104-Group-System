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
 private static final Set<String> MODULES = Set.of("tenants","rooms","rentals","payments","reservations","activity","history","checkouts");
 public JsonFileStore(@Value("${roomsync.data-dir:./data}") String dir) throws Exception {
  root = Paths.get(dir).toAbsolutePath().normalize(); Files.createDirectories(root);
  for (String m: MODULES) if (!Files.exists(file(m))) mapper.writeValue(file(m).toFile(), mapper.createArrayNode());
 }
 private Path file(String module) {
  if (!MODULES.contains(module)) throw new IllegalArgumentException("Unknown module");
  return root.resolve(module + ".json");
 }
 public ArrayNode list(String module) throws Exception {
  lock.readLock().lock();
  try { JsonNode n=mapper.readTree(file(module).toFile()); return n instanceof ArrayNode a ? a : mapper.createArrayNode(); }
  finally { lock.readLock().unlock(); }
 }
 public ObjectNode add(String module, JsonNode item) throws Exception {
  lock.writeLock().lock();
  try {
   ArrayNode all=listUnlocked(module);
   ObjectNode obj=item != null && item.isObject() ? (ObjectNode)item.deepCopy() : mapper.createObjectNode();
   if (!obj.hasNonNull("id")) obj.put("id", UUID.randomUUID().toString());
   all.add(obj); save(module,all); return obj;
  } finally { lock.writeLock().unlock(); }
 }
 public boolean update(String module, String id, JsonNode item) throws Exception {
  lock.writeLock().lock();
  try {
   ArrayNode all=listUnlocked(module);
   for(int i=0;i<all.size();i++) if(id.equals(all.get(i).path("id").asText())) {
    ObjectNode obj=item != null && item.isObject() ? (ObjectNode)item.deepCopy() : mapper.createObjectNode();
    obj.put("id",id); all.set(i,obj); save(module,all); return true;
   }
   return false;
  } finally { lock.writeLock().unlock(); }
 }
 public boolean delete(String module,String id) throws Exception {
  lock.writeLock().lock();
  try { ArrayNode all=listUnlocked(module); for(int i=0;i<all.size();i++) if(id.equals(all.get(i).path("id").asText())) { all.remove(i); save(module,all); return true; } return false; }
  finally { lock.writeLock().unlock(); }
 }
 private ArrayNode listUnlocked(String m) throws Exception { JsonNode n=mapper.readTree(file(m).toFile()); return n instanceof ArrayNode a ? a : mapper.createArrayNode(); }
 private void save(String m,ArrayNode a) throws Exception {
  Path target=file(m), temp=Files.createTempFile(root,m,".tmp");
  mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(),a);
  try { Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
  catch(AtomicMoveNotSupportedException e) { Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING); }
 }
}
