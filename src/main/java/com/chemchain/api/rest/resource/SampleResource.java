package com.chemchain.api.rest.resource;

import com.chemchain.api.rest.dto.DtoMapper;
import com.chemchain.api.rest.dto.SampleRequest;
import com.chemchain.api.rest.dto.SampleResponse;
import com.chemchain.integration.xml.SampleManifestService;
import com.chemchain.integration.xml.model.SampleManifest;
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.SampleStatus;
import com.chemchain.service.SampleService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

/**
 * REST resource exposing chemical sample CRUD and filtering endpoints.
 */
@Path("/samples")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SampleResource {

    private final SampleService sampleService;
    private final SampleManifestService manifestService;

    @Inject
    public SampleResource(SampleService sampleService, SampleManifestService manifestService) {
        this.sampleService = sampleService;
        this.manifestService = manifestService;
    }

    @GET
    public List<SampleResponse> listSamples(@QueryParam("status") String statusParam,
                                            @QueryParam("hazardClass") String hazardParam,
                                            @QueryParam("facilityId") Long facilityId,
                                            @QueryParam("q") String searchTerm) {
        SampleStatus status = QueryParamParser.parseEnum(statusParam, SampleStatus.class, "status");
        HazardClass hazardClass = QueryParamParser.parseEnum(hazardParam, HazardClass.class, "hazardClass");
        return sampleService.listSamples(status, hazardClass, facilityId, searchTerm).stream()
                .map(DtoMapper::toSampleResponse)
                .toList();
    }

    @GET
    @Path("/{id}")
    public SampleResponse getSample(@PathParam("id") long id) {
        return DtoMapper.toSampleResponse(sampleService.getSampleById(id));
    }

    @GET
    @Path("/code/{sampleCode}")
    public SampleResponse getSampleByCode(@PathParam("sampleCode") String sampleCode) {
        return DtoMapper.toSampleResponse(sampleService.getSampleByCode(sampleCode));
    }

    @GET
    @Path("/{id}/manifest")
    @Produces(MediaType.APPLICATION_XML)
    public Response getSampleManifestXml(@PathParam("id") long id) {
        SampleManifest manifest = manifestService.generateManifest(id);
        String xml = manifestService.marshalToXml(manifest);
        return Response.ok(xml, MediaType.APPLICATION_XML_TYPE).build();
    }

    @POST
    public Response createSample(SampleRequest request, @Context UriInfo uriInfo) {
        ChemicalSample entity = DtoMapper.toSampleEntity(request);
        boolean withInitialCustody = hasText(request.getHandlerName()) || hasText(request.getSealNumber());
        ChemicalSample created = withInitialCustody
                ? sampleService.registerSample(entity, request.getHandlerName(), request.getSealNumber(), request.getNotes())
                : sampleService.createSample(entity);

        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.getId())).build();
        return Response.created(location)
                .entity(DtoMapper.toSampleResponse(created))
                .build();
    }

    @PUT
    @Path("/{id}")
    public SampleResponse updateSample(@PathParam("id") long id, SampleRequest request) {
        ChemicalSample updated = sampleService.updateSample(id, DtoMapper.toSampleEntity(request));
        return DtoMapper.toSampleResponse(updated);
    }

    @DELETE
    @Path("/{id}")
    public Response deleteSample(@PathParam("id") long id) {
        sampleService.deleteSample(id);
        return Response.noContent().build();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
