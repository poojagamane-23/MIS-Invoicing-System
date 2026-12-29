package com.codeb.ims.auth;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;
import static com.codeb.ims.auth.AuthDtos.*;

@RestController @RequestMapping("/api/admin/users")
public class AdminUserController {
    private final AuthService service;
    public AdminUserController(AuthService service){this.service=service;}
    @GetMapping public List<UserResponse> list(){return service.list();}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public UserResponse add(@Valid @RequestBody Registration r){return service.adminCreate(r);}
    @PatchMapping("/{id}/active") public UserResponse active(@PathVariable Long id,@Valid @RequestBody ActiveRequest r,@AuthenticationPrincipal AccountPrincipal actor){return service.setActive(id,r.active(),actor.id());}
}
