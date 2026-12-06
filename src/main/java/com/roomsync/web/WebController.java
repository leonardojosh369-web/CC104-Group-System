package com.roomsync.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class WebController {
 private final JsonFileStore store;
 @Value("${roomsync.admin-user:admin}") private String adminUser;
 @Value("${roomsync.admin-password:admin123}") private String adminPassword;
 public WebController(JsonFileStore store) { this.store=store; }

 @PostMapping("/login") public ResponseEntity<?> login(@RequestBody Map<String,String> body,HttpSession session) {
  if (adminUser.equals(body.get("username")) && adminPassword.equals(body.get("password"))) {
   session.setAttribute("roomsync-auth",true); return ResponseEntity.ok(Map.of("ok",true));
  }
  return ResponseEntity.status(401).body(Map.of("error","Invalid username or password"));
 }
 @PostMapping("/logout") public Map<String,Boolean> logout(HttpSession s) { s.invalidate(); return Map.of("ok",true); }
 @GetMapping("/me") public ResponseEntity<?> me(HttpSession s) { return authenticated(s)?ResponseEntity.ok(Map.of("authenticated",true)):ResponseEntity.status(401).body(Map.of("authenticated",false)); }

 @GetMapping("/{module}") public ResponseEntity<?> list(@PathVariable String module,HttpSession s) throws Exception {
  if(!authenticated(s)) return unauthorized(); return ResponseEntity.ok(store.list(module));
 }
 @PostMapping("/{module}") public ResponseEntity<?> add(@PathVariable String module,@RequestBody JsonNode item,HttpSession s) throws Exception {
  if(!authenticated(s)) return unauthorized(); return ResponseEntity.ok(store.add(module,item));
 }
 @PutMapping("/{module}/{id}") public ResponseEntity<?> update(@PathVariable String module,@PathVariable String id,@RequestBody JsonNode item,HttpSession s) throws Exception {
  if(!authenticated(s)) return unauthorized(); return store.update(module,id,item)?ResponseEntity.ok(Map.of("ok",true)):ResponseEntity.notFound().build();
 }
 @DeleteMapping("/{module}/{id}") public ResponseEntity<?> delete(@PathVariable String module,@PathVariable String id,HttpSession s) throws Exception {
  if(!authenticated(s)) return unauthorized(); return store.delete(module,id)?ResponseEntity.ok(Map.of("ok",true)):ResponseEntity.notFound().build();
 }
 private boolean authenticated(HttpSession s) { return Boolean.TRUE.equals(s.getAttribute("roomsync-auth")); }
 private ResponseEntity<Map<String,String>> unauthorized() { return ResponseEntity.status(401).body(Map.of("error","Please sign in")); }
}
