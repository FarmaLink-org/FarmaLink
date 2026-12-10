package com.farmalink.organization.infrastructure.adapter.out.config;

import com.farmalink.organization.domain.port.out.ServiceInfoPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ServiceInfoConfigAdapter implements ServiceInfoPort {

    private final String serviceName;
    private final String version;
    private final String environment;

    public ServiceInfoConfigAdapter(
            @Value("${app.service.name}") String serviceName,
            @Value("${app.service.version}") String version,
            @Value("${app.service.environment}") String environment
    ) {
        this.serviceName = serviceName;
        this.version = version;
        this.environment = environment;
    }

    @Override
    public String getServiceName() {
        return serviceName;
    }

    @Override
    public String getVersion() {
        return version;
    }

    @Override
    public String getEnvironment() {
        return environment;
    }
}