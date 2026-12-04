package com.chemchain.api.rest.resource;

import com.chemchain.api.rest.dto.DtoMapper;
import com.chemchain.api.rest.dto.ReadingRequest;
import com.chemchain.api.rest.dto.ReadingResponse;
import com.chemchain.model.IntegrityReading;
import com.chemchain.service.IntegrityMonitoringService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

/**
 * REST resource exposing environmental and seal integrity readings.
 */
@Path("/readings")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ReadingResource {

    private final IntegrityMonitoringService monitoringService;

    @Inject
    public ReadingResource(IntegrityMonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GET
    public List<ReadingResponse> listAllReadings() {
        return monitoringService.getAllReadings().stream()
                .map(DtoMapper::toReadingResponse)
                .toList();
    }

    @GET
    @Path("/samples/{sampleId}")
    public List<ReadingResponse> getReadingsBySample(@PathParam("sampleId") long sampleId) {
        return monitoringService.getReadingsForSample(sampleId).stream()
                .map(DtoMapper::toReadingResponse)
                .toList();
    }

    @POST
    public Response submitReading(ReadingRequest request, @Context UriInfo uriInfo) {
        IntegrityReading saved = monitoringService.recordReading(DtoMapper.toReadingEntity(request));
        URI location = uriInfo.getBaseUriBuilder()
                .path("readings")
                .path("samples")
                .path(String.valueOf(saved.getSampleId()))
                .build();
        return Response.created(location)
                .entity(DtoMapper.toReadingResponse(saved))
                .build();
    }
}
