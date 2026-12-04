package com.chemchain.api.rest;

import com.chemchain.api.rest.exception.ConflictExceptionMapper;
import com.chemchain.api.rest.exception.GenericExceptionMapper;
import com.chemchain.api.rest.exception.JsonMappingExceptionMapper;
import com.chemchain.api.rest.exception.JsonParseExceptionMapper;
import com.chemchain.api.rest.exception.NotFoundExceptionMapper;
import com.chemchain.api.rest.exception.ValidationExceptionMapper;
import com.chemchain.api.rest.exception.WebApplicationExceptionMapper;
import com.chemchain.api.rest.resource.AlertResource;
import com.chemchain.api.rest.resource.CustodyResource;
import com.chemchain.api.rest.resource.FacilityResource;
import com.chemchain.api.rest.resource.ReadingResource;
import com.chemchain.api.rest.resource.SampleResource;
import com.chemchain.integration.xml.SampleManifestService;
import com.chemchain.service.AlertService;
import com.chemchain.service.CustodyService;
import com.chemchain.service.FacilityService;
import com.chemchain.service.IntegrityMonitoringService;
import com.chemchain.service.SampleService;
import org.glassfish.jersey.internal.inject.AbstractBinder;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;

/**
 * Jersey JAX-RS application configuration registering REST resources, JSON serialization,
 * centralized exception mappers, and service bindings.
 */
public class RestApplicationConfig extends ResourceConfig {

    public RestApplicationConfig(FacilityService facilityService,
                                 SampleService sampleService,
                                 CustodyService custodyService,
                                 IntegrityMonitoringService monitoringService,
                                 AlertService alertService,
                                 SampleManifestService manifestService) {
        property(ServerProperties.WADL_FEATURE_DISABLE, true);

        register(JacksonFeature.withoutExceptionMappers());
        register(JacksonObjectMapperProvider.class);

        register(new AbstractBinder() {
            @Override
            protected void configure() {
                bind(facilityService).to(FacilityService.class);
                bind(sampleService).to(SampleService.class);
                bind(custodyService).to(CustodyService.class);
                bind(monitoringService).to(IntegrityMonitoringService.class);
                bind(alertService).to(AlertService.class);
                bind(manifestService).to(SampleManifestService.class);
            }
        });

        // REST resources
        register(FacilityResource.class);
        register(SampleResource.class);
        register(CustodyResource.class);
        register(ReadingResource.class);
        register(AlertResource.class);

        // Centralized exception mappers
        register(NotFoundExceptionMapper.class);
        register(ValidationExceptionMapper.class);
        register(ConflictExceptionMapper.class);
        register(JsonParseExceptionMapper.class);
        register(JsonMappingExceptionMapper.class);
        register(WebApplicationExceptionMapper.class);
        register(GenericExceptionMapper.class);
    }
}
