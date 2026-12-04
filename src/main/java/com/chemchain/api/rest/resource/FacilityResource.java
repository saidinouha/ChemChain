package com.chemchain.api.rest.resource;

import com.chemchain.api.rest.dto.DtoMapper;
import com.chemchain.api.rest.dto.FacilityDto;
import com.chemchain.model.Facility;
import com.chemchain.service.FacilityService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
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
 * REST resource exposing CRUD operations for {@link Facility} entities.
 */
@Path("/facilities")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class FacilityResource {

    private final FacilityService facilityService;

    @Inject
    public FacilityResource(FacilityService facilityService) {
        this.facilityService = facilityService;
    }

    @GET
    public List<FacilityDto> listFacilities() {
        return facilityService.getAllFacilities().stream()
                .map(DtoMapper::toFacilityDto)
                .toList();
    }

    @GET
    @Path("/{id}")
    public FacilityDto getFacility(@PathParam("id") long id) {
        return DtoMapper.toFacilityDto(facilityService.getFacilityById(id));
    }

    @POST
    public Response createFacility(FacilityDto request, @Context UriInfo uriInfo) {
        Facility created = facilityService.createFacility(DtoMapper.toFacilityEntity(request));
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.getId())).build();
        return Response.created(location)
                .entity(DtoMapper.toFacilityDto(created))
                .build();
    }

    @PUT
    @Path("/{id}")
    public FacilityDto updateFacility(@PathParam("id") long id, FacilityDto request) {
        Facility updated = facilityService.updateFacility(id, DtoMapper.toFacilityEntity(request));
        return DtoMapper.toFacilityDto(updated);
    }

    @DELETE
    @Path("/{id}")
    public Response deleteFacility(@PathParam("id") long id) {
        facilityService.deleteFacility(id);
        return Response.noContent().build();
    }
}
