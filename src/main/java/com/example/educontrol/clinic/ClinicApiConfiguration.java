package com.example.educontrol.clinic;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ClinicApiConfiguration implements WebMvcConfigurer {
    private final UserAccountRepository users;

    public ClinicApiConfiguration(UserAccountRepository users) {
        this.users = users;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ClinicSessionInterceptor(users)).addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login");
    }

    static String passwordHash(String password, String saltHex, int rounds) {
        try {
            byte[] salt = HexFormat.of().parseHex(saltHex);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, rounds, 256);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return HexFormat.of().formatHex(hash);
        } catch (Exception exception) {
            throw new IllegalStateException("Falha ao validar credencial", exception);
        }
    }

    static String newPasswordHash(String password) {
        byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        return "pbkdf2$210000$" + saltHex + "$" + passwordHash(password, saltHex, 210000);
    }

    private static class ClinicSessionInterceptor implements HandlerInterceptor {
        private final UserAccountRepository users;

        private ClinicSessionInterceptor(UserAccountRepository users) {
            this.users = users;
        }

        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                throws Exception {
            HttpSession session = request.getSession(false);
            if (session == null || session.getAttribute("eduUser") == null) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Faça login para continuar");
                return false;
            }
            UserAccount user = users.findById((String) session.getAttribute("eduUser")).orElse(null);
            if (user == null || !user.isActive()) {
                session.invalidate();
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Faça login para continuar");
                return false;
            }
            session.setAttribute("eduDisplayName", user.getDisplayName());
            session.setAttribute("eduRole", user.getRole());
            session.setAttribute("eduClassrooms", user.getClassrooms() == null ? "" : user.getClassrooms());
            if (!HttpMethod.GET.matches(request.getMethod()) && !HttpMethod.HEAD.matches(request.getMethod())) {
                String expected = (String) session.getAttribute("csrfToken");
                String received = request.getHeader("X-CSRF-TOKEN");
                if (expected == null || received == null || !MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8))) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Token de segurança ausente ou inválido");
                    return false;
                }
            }
            return true;
        }
    }

    static String newCsrfToken() { return UUID.randomUUID().toString(); }
}
