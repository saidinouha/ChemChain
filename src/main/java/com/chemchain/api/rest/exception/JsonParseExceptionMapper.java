package com.chemchain.api.rest.exception;

import com.fasterxml.jackson.core.JsonParseException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Maps malformed JSON syntax errors to structured HTTP 400 JSON responses.
 */
@Provider
public class JsonParseExceptionMapper implements ExceptionMapper<JsonParseException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(JsonParseException ex) {
        return ErrorResponseHelper.build(
                Response.Status.BAD_REQUEST,
                "Malformed JSON request payload",
                uriInfo);
    }
}
