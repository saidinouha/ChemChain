package com.chemchain.api.rest.exception;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Ensures standard JAX-RS HTTP errors (such as 404 route not found or 405 method not allowed)
 * return structured JSON rather than default server HTML.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(WebApplicationException ex) {
        int code = ex.getResponse() != null ? ex.getResponse().getStatus() : 500;
        Response.Status status = Response.Status.fromStatusCode(code);
        if (status == null) {
            status = Response.Status.INTERNAL_SERVER_ERROR;
        }
        String message = status == Response.Status.INTERNAL_SERVER_ERROR
                ? "An unexpected internal server error occurred."
                : status.getReasonPhrase();
        return ErrorResponseHelper.build(status, message, uriInfo);
    }
}
