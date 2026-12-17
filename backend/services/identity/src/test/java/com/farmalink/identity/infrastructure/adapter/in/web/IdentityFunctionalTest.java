
package com.farmalink.identity.infrastructure.adapter.in.web;

import com.farmalink.identity.domain.port.in.AuthenticateUserUseCase;
import com.farmalink.identity.domain.port.in.GetAuthProvidersUseCase;
import com.farmalink.identity.domain.port.in.GetAuthProvidersUseCase.AuthProvidersInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import com.farmalink.identity.security.IdentitySecurityConfig;

@WebMvcTest({
    AuthController.class,
    AuthProviderController.class
})
@Import(IdentitySecurityConfig.class)      
class IdentityFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private AuthenticateUserUseCase authenticateUserUseCase;

    @MockBean
    private GetAuthProvidersUseCase getAuthProvidersUseCase;

    @Test
    void loginWithEmptyCredentialsReturnsBadRequest() throws Exception {
        when(authenticateUserUseCase.login(
            eq(""),
            eq(""),
            eq(false),
            isNull()
        )).thenThrow(new IllegalArgumentException("Credenciales obligatorias"));

        mockMvc.perform(post("/api/v1/identity/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "identifier": "",
                      "password": "",
                      "useActiveDirectory": false,
                      "requestedRole": null
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Credenciales obligatorias"));
    }

    @Test
    void invalidSessionReturnsUnauthorized() throws Exception {
        when(authenticateUserUseCase.validateToken(any()))
            .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/identity/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void logoutReturnsLoggedOutStatus() throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/logout"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("LOGGED_OUT"));

        verify(authenticateUserUseCase).logout(null);
    }

    @Test
    void authProvidersEndpointReturnsProviderInformation() throws Exception {
        when(getAuthProvidersUseCase.getProviders())
            .thenReturn(new AuthProvidersInfo(
                false,
                "corp.farmalink.local",
                "LDAP_OIDC",
                List.of("PHARMACY", "COMPANY", "ADMIN")
            ));

        mockMvc.perform(get("/api/v1/identity/auth/providers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.activeDirectoryEnabled").value(false))
            .andExpect(jsonPath("$.providerType").value("LDAP_OIDC"))
            .andExpect(jsonPath("$.roles.length()").value(3));
    }
}
