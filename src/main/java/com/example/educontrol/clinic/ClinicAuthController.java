package com.example.educontrol.clinic;

import java.security.MessageDigest;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class ClinicAuthController {
    private final UserAccountRepository users;

    public ClinicAuthController(UserAccountRepository users) { this.users = users; }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginRequest body, HttpServletRequest request) {
        String username = body.username() == null ? "" : body.username().trim();
        UserAccount user = users.findById(username).orElse(null);
        boolean valid = false;
        if (user != null && body.password() != null) {
            String[] parts = user.getPasswordHash().split("\\$");
            if (parts.length == 4 && "pbkdf2".equals(parts[0])) {
                String actual = ClinicApiConfiguration.passwordHash(body.password(), parts[2], Integer.parseInt(parts[1]));
                valid = MessageDigest.isEqual(actual.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        parts[3].getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        if (!valid) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário ou senha inválidos");
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) oldSession.invalidate();
        HttpSession session = request.getSession(true);
        session.setAttribute("clinicUser", user.getUsername());
        session.setAttribute("clinicDisplayName", user.getDisplayName());
        String token = ClinicApiConfiguration.newCsrfToken();
        session.setAttribute("csrfToken", token);
        return Map.of("username", user.getUsername(), "name", user.getDisplayName(), "csrfToken", token);
    }

    @GetMapping("/me")
    public Map<String, String> me(HttpSession session) {
        return Map.of("username", (String) session.getAttribute("clinicUser"),
                "name", (String) session.getAttribute("clinicDisplayName"),
                "csrfToken", (String) session.getAttribute("csrfToken"));
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return Map.of("message", "Sessão encerrada");
    }

    public record LoginRequest(String username, String password) {}
}
