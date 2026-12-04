package com.chemchain.api.rest.resource;

import com.chemchain.api.rest.dto.AlertResponse;
import com.chemchain.api.rest.dto.DtoMapper;
import com.chemchain.api.rest.dto.ResolveAlertRequest;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import com.chemchain.service.AlertService;
import com.chemchain.service.exception.ValidationException;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

/**
 * REST resource exposing integrity alert queries and resolution workflows.
 */
@Path("/alerts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AlertResource {

    private final AlertService alertService;

    @Inject
    public AlertResource(AlertService alertService) {
        this.alertService = alertService;
    }

    @GET
    public List<AlertResponse> listAlerts(@QueryParam("severity") String severityParam,
                                          @QueryParam("alertType") String alertTypeParam,
                                          @QueryParam("resolved") String resolvedParam) {
        AlertSeverity severity = QueryParamParser.parseEnum(severityParam, AlertSeverity.class, "severity");
        AlertType alertType = QueryParamParser.parseEnum(alertTypeParam, AlertType.class, "alertType");
        Boolean resolved = QueryParamParser.parseBoolean(resolvedParam, "resolved");

        return alertService.getAlerts(severity, alertType, resolved).stream()
                .map(DtoMapper::toAlertResponse)
                .toList();
    }

    @GET
    @Path("/{id}")
    public AlertResponse getAlert(@PathParam("id") long id) {
        return DtoMapper.toAlertResponse(alertService.getAlertById(id));
    }

    @GET
    @Path("/samples/{sampleId}")
    public List<AlertResponse> getAlertsBySample(@PathParam("sampleId") long sampleId) {
        return alertService.getAlertsBySample(sampleId).stream()
                .map(DtoMapper::toAlertResponse)
                .toList();
    }

    @PUT
    @Path("/{id}/resolve")
    public AlertResponse resolveAlert(@PathParam("id") long id, ResolveAlertRequest request) {
        if (request == null) {
            throw new ValidationException("Resolve alert request body is required");
        }
        IntegrityAlert resolved = alertService.resolveAlert(id, request.getResolvedBy());
        return DtoMapper.toAlertResponse(resolved);
    }
}
