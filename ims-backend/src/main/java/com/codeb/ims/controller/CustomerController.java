package com.codeb.ims.controller;
import com.codeb.ims.service.CustomerService;
import com.codeb.ims.dto.Requests.*;
import com.codeb.ims.entity.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api")
public class CustomerController {
    private final CustomerService service;
    public CustomerController(CustomerService service){this.service=service;}

    @GetMapping("/{resource:groups|chains|brands|subzones}")
    public List<? extends NamedEntity> list(@PathVariable String resource){return service.listMaster(resource);}
    @GetMapping("/{resource:groups|chains|brands|subzones}/{id}")
    public NamedEntity get(@PathVariable String resource,@PathVariable String id){return service.getMaster(resource,id);}
    @PostMapping("/{resource:groups|chains|brands|subzones}") @ResponseStatus(HttpStatus.CREATED)
    public NamedEntity create(@PathVariable String resource,@Valid @RequestBody Master request){return service.saveMaster(resource,null,request);}
    @PutMapping("/{resource:groups|chains|brands|subzones}/{id}")
    public NamedEntity update(@PathVariable String resource,@PathVariable String id,@Valid @RequestBody Master request){return service.saveMaster(resource,id,request);}
    @DeleteMapping("/{resource:groups|chains|brands|subzones}/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String resource,@PathVariable String id){service.deleteMaster(resource,id);}

    // Group activation is admin-only under the existing SecurityConfig.
    public record GroupStatus(@jakarta.validation.constraints.NotNull Boolean active) {}
    @PatchMapping("/groups/{id}/active")
    public ClientGroup groupStatus(@PathVariable String id,@Valid @RequestBody GroupStatus request){
        return service.setGroupActive(id,request.active());
    }

    @GetMapping("/clients") public List<Client> clients(){return service.listClients();}
    @GetMapping("/clients/{id}") public Client client(@PathVariable String id){return service.getClient(id);}
    @PostMapping("/clients") @ResponseStatus(HttpStatus.CREATED)
    public Client newClient(@Valid @RequestBody ClientRequest r){return service.saveClient(null,r);}
    @PutMapping("/clients/{id}") public Client updateClient(@PathVariable String id,@Valid @RequestBody ClientRequest r){return service.saveClient(id,r);}
    @DeleteMapping("/clients/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClient(@PathVariable String id){service.deleteClient(id);}
}
