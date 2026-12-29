package com.codeb.ims.auth;
import jakarta.validation.constraints.*;
public final class AuthDtos {
    private AuthDtos(){}
    public record Registration(@NotBlank @Size(max=150) String name,
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(min=8,max=72) String password,
        @NotNull Role role){}
    public record Login(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(max=72) String password){}
    public record EmailRequest(@NotBlank @Email @Size(max=254) String email){}
    public record TokenRequest(@NotBlank @Size(max=100) String token){}
    public record ResetRequest(@NotBlank @Size(max=100) String token,@NotBlank @Size(min=8,max=72) String password){}
    public record ActiveRequest(@NotNull Boolean active){}
    public record UserResponse(Long id,String name,String email,Role role,boolean verified,boolean active) {
        static UserResponse of(UserAccount u){return new UserResponse(u.id,u.name,u.email,u.role,u.verified,u.active);}
    }
}
