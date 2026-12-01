package com.farmalink.identity.domain.port.out;

import java.util.List;

public interface ActiveDirectoryPort {
    boolean isDirectoryEnabled();
    String getDirectoryDomain();
    String getProviderType();
    List<String> getSupportedRoles();
}