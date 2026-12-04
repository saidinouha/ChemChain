package com.chemchain.api.rest.resource;

import com.chemchain.api.rest.dto.CustodyEventResponse;
import com.chemchain.api.rest.dto.DtoMapper;
import com.chemchain.api.rest.dto.TransferRequest;
import com.chemchain.model.CustodyEvent;
import com.chemchain.service.CustodyService;
import com.chemchain.service.exception.ValidationException;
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
 * REST resource exposing sample chain-of-custody history and facility transfer operations.
 */
@Path("/custody")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CustodyResource {

    private final CustodyService custodyService;

    @Inject
    public CustodyResource(CustodyService custodyService) {
        this.custodyService = custodyService;
    }

    @GET
    @Path("/samples/{sampleId}")
    public List<CustodyEventResponse> getCustodyHistory(@PathParam("sampleId") long sampleId) {
        return custodyService.getCustodyHistory(sampleId).stream()
                .map(DtoMapper::toCustodyEventResponse)
                .toList();
    }

    @POST
    @Path("/transfers")
    public Response transferSample(TransferRequest request, @Context UriInfo uriInfo) {
        if (request == null) {
            throw new ValidationException("Transfer request body is required");
        }
        if (request.getSampleId() == null) {
            throw new ValidationException("sampleId is required");
        }
        if (request.getToFacilityId() == null) {
            throw new ValidationException("toFacilityId is required");
        }
        boolean sealIntact = request.getSealIntact() == null || request.getSealIntact();

        CustodyEvent event = custodyService.transferSample(
                request.getSampleId(),
                request.getToFacilityId(),
                request.getHandlerName(),
                request.getActionType(),
                request.getSealNumber(),
                sealIntact,
                request.getNotes());

        URI location = uriInfo.getBaseUriBuilder()
                .path("custody")
                .path("samples")
                .path(String.valueOf(event.getSampleId()))
                .build();
        return Response.created(location)
                .entity(DtoMapper.toCustodyEventResponse(event))
                .build();
    }
}
