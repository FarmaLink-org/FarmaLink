package com.farmalink.identity.application.service;

import com.farmalink.identity.domain.model.AuthenticatedUser;
import com.farmalink.identity.domain.port.in.AuthenticateUserUseCase;
import com.farmalink.identity.domain.port.out.AccessTokenPort;
import com.farmalink.identity.domain.port.out.ActiveDirectoryPort;
import com.farmalink.identity.domain.port.out.DirectoryAuthenticationPort;
import com.farmalink.identity.infrastructure.adapter.out.persistence.RoleEntity;
import com.farmalink.identity.infrastructure.adapter.out.persistence.RoleRepository;
import com.farmalink.identity.infrastructure.adapter.out.persistence.UserEntity;
import com.farmalink.identity.infrastructure.adapter.out.persistence.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdentityAuthService implements AuthenticateUserUseCase {

    private final ActiveDirectoryPort activeDirectoryPort;
    private final DirectoryAuthenticationPort directoryAuthenticationPort;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AccessTokenPort accessTokenPort;
    private final Map<String, AuthenticatedUser> activeSessions = new ConcurrentHashMap<>();

    public IdentityAuthService(
            ActiveDirectoryPort activeDirectoryPort,
            DirectoryAuthenticationPort directoryAuthenticationPort,
            UserRepository userRepository,
            RoleRepository roleRepository,
            AccessTokenPort accessTokenPort
    ) {
        this.activeDirectoryPort = activeDirectoryPort;
        this.directoryAuthenticationPort = directoryAuthenticationPort;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.accessTokenPort = accessTokenPort;
    }

    @Override
    @Transactional
    public AuthenticatedUser login(
            String identifier,
            String password,
            boolean useActiveDirectory,
            String requestedRole
    ) {
        if (identifier == null || identifier.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Credenciales obligatorias");
        }

        String cleanId = identifier.trim().toLowerCase(Locale.ROOT);

        if (useActiveDirectory) {
            if (!activeDirectoryPort.isDirectoryEnabled()) {
                throw new SecurityException("Active Directory authentication is disabled");
            }

            DirectoryAuthenticationPort.DirectoryAuthResult adResult =
                    directoryAuthenticationPort.authenticate(identifier.trim(), password);

            String resolvedRole = resolveRoleFromDirectory(adResult.mappedRoles(), requestedRole);
            RoleEntity roleEntity = roleRepository.findByCodeIgnoreCase(resolvedRole)
                    .orElseThrow(() -> new IllegalStateException("Role not configured: " + resolvedRole));

            String principal = adResult.principalName() != null && !adResult.principalName().isBlank()
                    ? adResult.principalName().trim().toLowerCase(Locale.ROOT)
                    : cleanId;
            String domain = activeDirectoryPort.getDirectoryDomain();
            String email = principal.contains("@")
                    ? principal
                    : (domain != null && !domain.isBlank() ? principal + "@" + domain.trim().toLowerCase(Locale.ROOT) : principal + "@local");
            String baseUsername = email.contains("@")
                    ? email.substring(0, email.indexOf('@')).replaceAll("[^a-z0-9._-]", "")
                    : email.replaceAll("[^a-z0-9._-]", "");
            if (baseUsername.isBlank()) {
                baseUsername = "ad_user";
            }

            final String usernameLookup = baseUsername;
            UserEntity user = userRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase(email, usernameLookup)
                    .orElseGet(() -> {
                        String uniqueUsername = userRepository.existsByUsernameIgnoreCase(usernameLookup)
                                ? usernameLookup + "_" + UUID.randomUUID().toString().substring(0, 6)
                                : usernameLookup;
                        UserEntity newUser = new UserEntity();
                        newUser.setId(UUID.randomUUID());
                        newUser.setUsername(uniqueUsername);
                        newUser.setEmail(email);
                        newUser.setPasswordHash(hash(UUID.randomUUID().toString()));
                        newUser.setFullName(
                                adResult.displayName() != null && !adResult.displayName().isBlank()
                                        ? adResult.displayName()
                                        : capitalizeWords(usernameLookup.replace('.', ' '))
                        );
                        newUser.setOrganizationId("00000000-0000-0000-0000-000000000001");
                        newUser.setAuthProvider("AD");
                        newUser.setActive(true);
                        newUser.setRoles(Set.of(roleEntity));
                        return userRepository.save(newUser);
                    });

            if (!user.isActive()) {
                throw new SecurityException("User account is inactive");
            }

            String source = "ACTIVE_DIRECTORY (" + activeDirectoryPort.getDirectoryDomain() + ")";
            return createSession(
                    user.getEmail(),
                    user.getFullName(),
                    resolvedRole,
                    user.getOrganizationId(),
                    source
            );
        }

        Optional<UserEntity> found = userRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase(cleanId, cleanId);
        if (found.isPresent()) {
            UserEntity user = found.get();
            if (!user.isActive()) {
                throw new SecurityException("User account is inactive");
            }
            String primaryRole = user.getRoles().stream()
                    .map(RoleEntity::getCode)
                    .findFirst()
                    .orElse("COMPANY");

            if (!passwordMatches(password, user.getPasswordHash())) {
                throw new SecurityException("Invalid password");
            }

            return createSession(
                    user.getEmail(),
                    user.getFullName(),
                    primaryRole,
                    user.getOrganizationId(),
                    "LOCAL_IDENTITY"
            );
        }

        throw new SecurityException("User not found or not authorized");
    }

    @Transactional
    public AuthenticatedUser register(String fullName, String email, String password, String role, String organizationName) {
        if (fullName == null || fullName.isBlank()
                || email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || password == null || password.length() < 8) {
            throw new IllegalArgumentException("Enter a valid name and email. Password must contain at least 8 characters.");
        }
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        String normalizedRole = normalizeRole(role);
        if (!normalizedRole.equals("COMPANY") && !normalizedRole.equals("PHARMACY")) {
            normalizedRole = "COMPANY";
        }

        RoleEntity roleEntity = roleRepository.findByCodeIgnoreCase(normalizedRole)
                .orElseThrow(() -> new IllegalStateException("Role not configured: " + role));

        String baseUsername = cleanEmail.substring(0, cleanEmail.indexOf('@')).replaceAll("[^a-z0-9._-]", "");
        if (baseUsername.isBlank()) {
            baseUsername = "user";
        }
        String uniqueUsername = userRepository.existsByUsernameIgnoreCase(baseUsername)
                ? baseUsername + "_" + UUID.randomUUID().toString().substring(0, 6)
                : baseUsername;

        String orgId = UUID.randomUUID().toString();
        String displayName = fullName.trim()
                + (organizationName == null || organizationName.isBlank() ? "" : " - " + organizationName.trim());

        UserEntity entity = new UserEntity();
        entity.setId(UUID.randomUUID());
        entity.setUsername(uniqueUsername);
        entity.setEmail(cleanEmail);
        entity.setPasswordHash(hash(password));
        entity.setFullName(displayName);
        entity.setOrganizationId(orgId);
        entity.setAuthProvider("LOCAL");
        entity.setActive(true);
        entity.setRoles(Set.of(roleEntity));

        userRepository.save(entity);
        return createSession(cleanEmail, displayName, normalizedRole, orgId, "LOCAL_IDENTITY");
    }

    private String resolveRoleFromDirectory(List<String> mappedRoles, String requestedRole) {
        if (mappedRoles != null && !mappedRoles.isEmpty()) {
            if (requestedRole != null && !requestedRole.isBlank()) {
                String normalizedReq = normalizeRole(requestedRole);
                if (mappedRoles.contains(normalizedReq)) {
                    return normalizedReq;
                }
            }
            if (mappedRoles.contains("ADMIN")) {
                return "ADMIN";
            }
            if (mappedRoles.contains("COMPANY")) {
                return "COMPANY";
            }
            return mappedRoles.get(0);
        }
        return normalizeRole(requestedRole);
    }

    private String hash(String value) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec(value.toCharArray(), salt, 120_000, 256);
            byte[] derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(derived);
        } catch (Exception ex) {
            throw new IllegalStateException("Password hashing unavailable", ex);
        }
    }

    private boolean passwordMatches(String value, String stored) {
        if (stored == null || !stored.contains(":")) {
            return false;
        }
        try {
            String[] parts = stored.split(":", 2);
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expected = Base64.getDecoder().decode(parts[1]);
            PBEKeySpec spec = new PBEKeySpec(value.toCharArray(), salt, 120_000, expected.length * 8);
            byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception ex) {
            return false;
        }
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
        String token;
        Instant exp;
        if (accessTokenPort != null) {
            // El token del login es un JWT firmado (RS256): los demás servicios lo validan con el JWKS de Identity.
            AccessTokenPort.IssuedAccessToken issued = accessTokenPort.issue(username, List.of(role), tenantId);
            token = issued.value();
            exp = issued.expiresAt();
        } else {
            Instant now = Instant.now();
            exp = now.plus(8, ChronoUnit.HOURS);
            String payload = username + "|" + role + "|" + tenantId + "|" + UUID.randomUUID();
            token = "fl_tok_" + Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        }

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
        return switch (role.trim().toUpperCase(Locale.ROOT)) {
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
                        .append(p.substring(1).toLowerCase(Locale.ROOT))
                        .append(" ");
            }
        }
        return sb.toString().trim();
    }
}