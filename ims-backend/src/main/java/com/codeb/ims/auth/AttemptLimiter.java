package com.codeb.ims.auth;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
// Single-instance development limiter. Use a shared store or gateway in production.
final class AttemptLimiter {
    private record Window(Instant until,int count){}
    private final Map<String,Window> attempts=new HashMap<>();
    synchronized void check(String key,int max){
        Instant now=Instant.now();attempts.entrySet().removeIf(e->e.getValue().until().isBefore(now));
        Window w=attempts.getOrDefault(key,new Window(now.plusSeconds(900),0));
        if(w.count()>=max||attempts.size()>10000)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many attempts. Try again later.");
        attempts.put(key,new Window(w.until(),w.count()+1));
    }
    synchronized void clear(String key){attempts.remove(key);}
}
