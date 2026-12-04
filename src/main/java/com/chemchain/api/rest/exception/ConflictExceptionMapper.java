package com.chemchain.api.rest.exception;

import com.chemchain.service.exception.ConflictException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Maps domain {@link ConflictException} to HTTP 409 Conflict.
 */
@Provider
public class ConflictExceptionMapper implements ExceptionMapper<ConflictException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ConflictException ex) {
        return ErrorResponseHelper.build(Response.Status.CONFLICT, ex.getMessage(), uriInfo);
    }
}
