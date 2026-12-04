package com.chemchain.api.rest.exception;

import com.chemchain.service.exception.ValidationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Maps domain {@link ValidationException} to HTTP 400 Bad Request.
 */
@Provider
public class ValidationExceptionMapper implements ExceptionMapper<ValidationException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ValidationException ex) {
        return ErrorResponseHelper.build(Response.Status.BAD_REQUEST, ex.getMessage(), uriInfo);
    }
}
