package com.farmalink.identity.domain.port.out;

public interface ServiceInfoPort {
    String getServiceName();
    String getVersion();
    String getEnvironment();
}