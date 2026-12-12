package com.farmalink.identity.domain.port.out;

import java.util.List;

public interface DirectoryAuthenticationPort {

    DirectoryAuthResult authenticate(String username, String password);

    record DirectoryAuthResult(
            boolean authenticated,
            String principalName,
            String displayName,
            List<String> mappedRoles
    ) {
    }
}