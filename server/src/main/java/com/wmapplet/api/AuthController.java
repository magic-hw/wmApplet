package com.wmapplet.api;

import com.wmapplet.identity.AuthService;
import com.wmapplet.identity.Role;
import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth = new AuthService();

    public AuthController() {
        auth.register("demo-merchant", "demo123456", Role.MERCHANT_ADMIN,
                UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
        auth.register("demo-platform", "demo123456", Role.PLATFORM_ADMIN, null);
        auth.register("demo-rider", "demo123456", Role.RIDER, null);
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        var result = auth.login(request.username(), request.password());
        if (result == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid username or password");
        return new LoginResponse(result.token(), result.actor().role().name(), result.actor().merchantId());
    }

    public record LoginRequest(String username, String password) {}
    public record LoginResponse(String token, String role, UUID merchantId) {}
}
