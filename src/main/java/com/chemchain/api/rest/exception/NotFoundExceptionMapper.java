package com.chemchain.api.rest.exception;

import com.chemchain.service.exception.NotFoundException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Maps domain {@link NotFoundException} to HTTP 404 Not Found.
 */
@Provider
public class NotFoundExceptionMapper implements ExceptionMapper<NotFoundException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(NotFoundException ex) {
        return ErrorResponseHelper.build(Response.Status.NOT_FOUND, ex.getMessage(), uriInfo);
    }
}
