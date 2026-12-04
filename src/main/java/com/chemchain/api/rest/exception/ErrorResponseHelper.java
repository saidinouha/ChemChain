package com.chemchain.api.rest.exception;

import com.chemchain.api.rest.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

/**
 * Shared builder for consistent JSON error responses across JAX-RS exception mappers.
 */
final class ErrorResponseHelper {

    private ErrorResponseHelper() {
    }

    static Response build(Response.Status status, String message, UriInfo uriInfo) {
        String path = uriInfo != null && uriInfo.getRequestUri() != null
                ? uriInfo.getRequestUri().getPath()
                : "";
        ErrorResponse body = new ErrorResponse(
                status.getStatusCode(),
                status.getReasonPhrase(),
                message,
                path);
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(body)
                .build();
    }
}
