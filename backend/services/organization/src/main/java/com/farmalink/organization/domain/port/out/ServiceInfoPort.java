package com.farmalink.organization.domain.port.out;

public interface ServiceInfoPort {
    String getServiceName();
    String getVersion();
    String getEnvironment();
}