
package com.farmalink.identity.application.service;

import com.farmalink.identity.domain.model.AuthenticatedUser;
import com.farmalink.identity.domain.port.out.AccessTokenPort;
import com.farmalink.identity.domain.port.out.ActiveDirectoryPort;
import com.farmalink.identity.infrastructure.adapter.out.persistence.RoleEntity;
import com.farmalink.identity.infrastructure.adapter.out.persistence.RoleRepository;
import com.farmalink.identity.infrastructure.adapter.out.persistence.UserEntity;
import com.farmalink.identity.infrastructure.adapter.out.persistence.UserRepository;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.farmalink.identity.domain.port.out.DirectoryAuthenticationPort;
import java.util.List;
import org.mockito.ArgumentMatchers;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdentityAuthServiceTest {

    @Mock
    private ActiveDirectoryPort activeDirectoryPort;

    @Mock
    private DirectoryAuthenticationPort directoryAuthenticationPort;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private IdentityAuthService service;

    @Test
    void shouldRejectEmptyCredentials() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.login("", "", false, null)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectInactiveUser() {
        UserEntity user = new UserEntity();
        user.setActive(false);

        when(userRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase(
                "user@example.com", "user@example.com"
        )).thenReturn(Optional.of(user));

        assertThrows(
                SecurityException.class,
                () -> service.login("user@example.com", "password123", false, null)
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {
        UserEntity user = new UserEntity();
        user.setActive(true);
        user.setPasswordHash("invalid-hash");

        when(userRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase(
                "user@example.com", "user@example.com"
        )).thenReturn(Optional.of(user));

        assertThrows(
                SecurityException.class,
                () -> service.login("user@example.com", "wrong-password", false, null)
        );
    }

    @Test
    void shouldRegisterAndLoginLocalUser() {
        RoleEntity role = new RoleEntity();
        role.setCode("COMPANY");
        role.setName("Company");

        when(userRepository.existsByEmailIgnoreCase("user@example.com"))
                .thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("user"))
                .thenReturn(false);
        when(roleRepository.findByCodeIgnoreCase("COMPANY"))
                .thenReturn(Optional.of(role));

        AuthenticatedUser registered = service.register(
                "Test User",
                "user@example.com",
                "password123",
                "COMPANY",
                "Test Organization"
        );

        assertNotNull(registered.token());

        var captor = org.mockito.ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());

        UserEntity savedUser = captor.getValue();

        when(userRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase(
                "user@example.com", "user@example.com"
        )).thenReturn(Optional.of(savedUser));

        AuthenticatedUser loggedIn = service.login(
                "USER@example.com",
                "password123",
                false,
                null
        );

        assertNotNull(loggedIn.token());
        assertEquals("user@example.com", loggedIn.username());
        assertEquals("COMPANY", loggedIn.role());
        assertEquals("LOCAL_IDENTITY", loggedIn.authSource());
    }

    @Test
    void shouldValidateAndLogoutSession() {
        var adResult = mock(DirectoryAuthenticationPort.DirectoryAuthResult.class);
        when(adResult.mappedRoles()).thenReturn(List.of("PHARMACY"));
        when(adResult.principalName()).thenReturn("person@example.com");
        when(adResult.displayName()).thenReturn("Person Example");

        when(activeDirectoryPort.isDirectoryEnabled()).thenReturn(true);
        when(activeDirectoryPort.getDirectoryDomain()).thenReturn("corp.farmalink.local");
        when(directoryAuthenticationPort.authenticate("person@example.com", "password123"))
                .thenReturn(adResult);
        when(roleRepository.findByCodeIgnoreCase("PHARMACY"))
                .thenReturn(Optional.of(mock(RoleEntity.class)));
        when(userRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase("person@example.com", "person"))
                .thenReturn(Optional.empty());
        when(userRepository.existsByUsernameIgnoreCase("person")).thenReturn(false);
        when(userRepository.save(ArgumentMatchers.any(UserEntity.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        AuthenticatedUser user = service.login("person@example.com", "password123", true, "PHARMACY");

        assertEquals("PHARMACY", user.role());
        assertTrue(user.authSource().startsWith("ACTIVE_DIRECTORY"));
        assertTrue(service.validateToken(user.token()).isPresent());

        service.logout(user.token());

        assertTrue(service.validateToken(user.token()).isEmpty());
    }

    @Test
    void shouldRejectActiveDirectoryLoginWhenDirectoryIsDisabled() {
        when(activeDirectoryPort.isDirectoryEnabled()).thenReturn(false);

        assertThrows(
                SecurityException.class,
                () -> service.login("person@example.com", "password123", true, "PHARMACY")
        );

        verifyNoInteractions(directoryAuthenticationPort);
    }

    @Test
    void shouldIssueSignedAccessTokenWhenAccessTokenPortIsConfigured() {
        AccessTokenPort accessTokenPort = mock(AccessTokenPort.class);
        java.time.Instant expiresAt = java.time.Instant.now().plusSeconds(900);
        when(accessTokenPort.issue(eq("person@example.com"), eq(List.of("COMPANY")), anyString()))
                .thenReturn(new AccessTokenPort.IssuedAccessToken("signed.jwt.token", expiresAt));
        when(userRepository.existsByEmailIgnoreCase("person@example.com")).thenReturn(false);
        when(roleRepository.findByCodeIgnoreCase("COMPANY")).thenReturn(Optional.of(mock(RoleEntity.class)));

        IdentityAuthService withJwt = new IdentityAuthService(
                activeDirectoryPort,
                directoryAuthenticationPort,
                userRepository,
                roleRepository,
                accessTokenPort
        );

        AuthenticatedUser user = withJwt.register(
                "Person Example", "person@example.com", "password123", "COMPANY", "Example Corp"
        );

        assertEquals("signed.jwt.token", user.token());
        assertEquals(expiresAt, user.expiresAt());
        assertEquals("COMPANY", user.role());
        assertTrue(withJwt.validateToken("Bearer signed.jwt.token").isPresent());
    }

}
