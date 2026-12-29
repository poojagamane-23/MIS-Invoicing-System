package com.codeb.ims.service;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class ServiceSupport {
    private ServiceSupport(){}
    static String id(String prefix){return prefix+"-"+UUID.randomUUID().toString().toUpperCase();}
    static <T> T find(JpaRepository<T,String> repository,String id){
        return repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Record not found: "+id));
    }
    static void require(boolean valid,String message){
        if(!valid)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);
    }
    static void conflict(boolean condition,String message){
        if(condition)throw new ResponseStatusException(HttpStatus.CONFLICT,message);
    }
    static String choice(String value,String... allowed){
        require(Arrays.asList(allowed).contains(value),"Invalid value: "+value);
        return value;
    }
    static <T> T optional(JpaRepository<T,String> repo,String id){
        return id==null||id.isBlank()?null:find(repo,id);
    }
}
