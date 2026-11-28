package com.farmalink.identity.application.service;

import com.farmalink.identity.domain.model.AuthenticatedUser;
import com.farmalink.identity.domain.port.in.AuthenticateUserUseCase;
import com.farmalink.identity.domain.port.out.ActiveDirectoryPort;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class IdentityAuthService implements AuthenticateUserUseCase {

    private record DemoAccount(
            String email,
            String username,
            String password,
            String fullName,
            String role,
            String tenantId
    ) {}

    private static final List<DemoAccount> ACCOUNTS = List.of(
            new DemoAccount(
                    "farmacia@farmalink.local",
                    "botica.central",
                    "Farma2026!",
                    "Valeria Andrade · Boticas Salud Central",
                    "PHARMACY",
                    "PHARM-001"
            ),
            new DemoAccount(
                    "rrhh@empresa.local",
                    "nomina.andina",
                    "Empresa2026!",
                    "Carlos Zambrano · RR.HH. Andina Corporativa",
                    "COMPANY",
                    "COMP-001"
            ),
            new DemoAccount(
                    "admin@farmalink.local",
                    "admin.plataforma",
                    "Admin2026!",
                    "Vanessa Heredia · Administración FarmaLink",
                    "ADMIN",
                    "SYS-ADMIN"
            )
    );

    private final ActiveDirectoryPort activeDirectoryPort;
    private record RegisteredAccount(String email, String passwordHash, String fullName, String role, String tenantId) {}

    private final Map<String, RegisteredAccount> registeredAccounts = new ConcurrentHashMap<>();
    private final Map<String, AuthenticatedUser> activeSessions = new ConcurrentHashMap<>();

    public IdentityAuthService(ActiveDirectoryPort activeDirectoryPort) {
        this.activeDirectoryPort = activeDirectoryPort;
    }

    @Override
    public AuthenticatedUser login(
            String identifier,
            String password,
            boolean useActiveDirectory,
            String requestedRole
    ) {
        if (identifier == null || identifier.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Credenciales obligatorias");
        }

        String cleanId = identifier.trim().toLowerCase();

        RegisteredAccount registered = registeredAccounts.get(cleanId);
        if (registered != null) {
            if (!passwordMatches(password, registered.passwordHash())) throw new SecurityException("Invalid credentials");
            return createSession(registered.email(), registered.fullName(), registered.role(), registered.tenantId(), "LOCAL_IDENTITY");
        }

        Optional<DemoAccount> matched = ACCOUNTS.stream()
                .filter(acc -> acc.email().equalsIgnoreCase(cleanId) || acc.username().equalsIgnoreCase(cleanId))
                .findFirst();

        if (matched.isPresent()) {
            DemoAccount acc = matched.get();
            if (!acc.password().equals(password)) {
                throw new SecurityException("Invalid password");
            }
            return createSession(
                    acc.username(),
                    acc.fullName(),
                    acc.role(),
                    acc.tenantId(),
                    useActiveDirectory ? "ACTIVE_DIRECTORY (" + activeDirectoryPort.getDirectoryDomain() + ")" : "LOCAL_IDENTITY"
            );
        }

        // Soporte de autenticación corporativa simulada vía Active Directory para usuarios del dominio
        if (useActiveDirectory && cleanId.contains("@")) {
            String normalizedRole = normalizeRole(requestedRole);
            String domainPart = cleanId.substring(cleanId.indexOf('@') + 1);
            String displayName = cleanId.substring(0, cleanId.indexOf('@')).replace('.', ' ');
            return createSession(
                    cleanId,
                    capitalizeWords(displayName) + " (" + domainPart + ")",
                    normalizedRole,
                    "AD-" + normalizedRole,
                    "ACTIVE_DIRECTORY (" + domainPart + ")"
            );
        }

        throw new SecurityException("User not found or not authorized");
    }


    public AuthenticatedUser register(String fullName, String email, String password, String role, String organizationName) {
        if (fullName == null || fullName.isBlank() || email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || password == null || password.length() < 8) {
            throw new IllegalArgumentException("Enter a valid name and email. Password must contain at least 8 characters.");
        }
        String cleanEmail = email.trim().toLowerCase();
        if (registeredAccounts.containsKey(cleanEmail) || ACCOUNTS.stream().anyMatch(a -> a.email().equalsIgnoreCase(cleanEmail))) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        String normalizedRole = normalizeRole(role);
        if (!normalizedRole.equals("COMPANY") && !normalizedRole.equals("PHARMACY")) normalizedRole = "COMPANY";
        String tenantId = (normalizedRole.equals("PHARMACY") ? "PHARM-" : "COMP-") + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String displayName = fullName.trim() + (organizationName == null || organizationName.isBlank() ? "" : " · " + organizationName.trim());
        RegisteredAccount account = new RegisteredAccount(cleanEmail, hash(password), displayName, normalizedRole, tenantId);
        registeredAccounts.put(cleanEmail, account);
        return createSession(cleanEmail, displayName, normalizedRole, tenantId, "LOCAL_IDENTITY");
    }

    private String hash(String value) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec(value.toCharArray(), salt, 120_000, 256);
            byte[] derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(derived);
        } catch (Exception ex) { throw new IllegalStateException("Password hashing unavailable", ex); }
    }

    private boolean passwordMatches(String value, String stored) {
        try {
            String[] parts = stored.split(":", 2);
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expected = Base64.getDecoder().decode(parts[1]);
            PBEKeySpec spec = new PBEKeySpec(value.toCharArray(), salt, 120_000, expected.length * 8);
            byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return java.security.MessageDigest.isEqual(expected, actual);
        } catch (Exception ex) { return false; }
    }

    @Override
    public Optional<AuthenticatedUser> validateToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String raw = token.startsWith("Bearer ") ? token.substring(7).trim() : token.trim();
        AuthenticatedUser session = activeSessions.get(raw);
        if (session == null) {
            return Optional.empty();
        }
        if (Instant.now().isAfter(session.expiresAt())) {
            activeSessions.remove(raw);
            return Optional.empty();
        }
        return Optional.of(session);
    }

    @Override
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        String raw = token.startsWith("Bearer ") ? token.substring(7).trim() : token.trim();
        activeSessions.remove(raw);
    }

    private AuthenticatedUser createSession(
            String username,
            String fullName,
            String role,
            String tenantId,
            String authSource
    ) {
        Instant now = Instant.now();
        Instant exp = now.plus(8, ChronoUnit.HOURS);
        String payload = username + "|" + role + "|" + tenantId + "|" + UUID.randomUUID();
        String token = "fl_tok_" + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));

        AuthenticatedUser user = new AuthenticatedUser(
                token,
                username,
                fullName,
                role,
                tenantId,
                authSource,
                exp
        );
        activeSessions.put(token, user);
        return user;
    }

    private String normalizeRole(String role) {
        if (role == null) return "COMPANY";
        return switch (role.trim().toUpperCase()) {
            case "PHARMACY", "FARMACIA" -> "PHARMACY";
            case "ADMIN", "ADMINISTRADOR" -> "ADMIN";
            default -> "COMPANY";
        };
    }

    private String capitalizeWords(String input) {
        String[] parts = input.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isBlank()) {
                sb.append(Character.toUpperCase(p.charAt(0)))
                        .append(p.substring(1).toLowerCase())
                        .append(" ");
            }
        }
        return sb.toString().trim();
    }
}