package com.chemchain.api.rest.exception;

import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Catch-all mapper converting unexpected server errors to HTTP 500 without leaking internals.
 */
@Provider
public class GenericExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOGGER = LoggerFactory.getLogger(GenericExceptionMapper.class);

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable ex) {
        LOGGER.error("Unhandled exception in REST API", ex);
        return ErrorResponseHelper.build(
                Response.Status.INTERNAL_SERVER_ERROR,
                "An unexpected internal server error occurred.",
                uriInfo);
    }
}
