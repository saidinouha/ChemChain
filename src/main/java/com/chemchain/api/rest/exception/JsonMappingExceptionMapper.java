package com.chemchain.api.rest.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Maps JSON field/enum binding errors to structured HTTP 400 JSON responses.
 */
@Provider
public class JsonMappingExceptionMapper implements ExceptionMapper<JsonMappingException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(JsonMappingException ex) {
        String message = "Invalid request payload format";
        if (ex instanceof InvalidFormatException invalidEx && !invalidEx.getPath().isEmpty()) {
            String field = invalidEx.getPath().get(invalidEx.getPath().size() - 1).getFieldName();
            if (field != null) {
                message = "Invalid value for field '" + field + "'";
            }
        }
        return ErrorResponseHelper.build(Response.Status.BAD_REQUEST, message, uriInfo);
    }
}
