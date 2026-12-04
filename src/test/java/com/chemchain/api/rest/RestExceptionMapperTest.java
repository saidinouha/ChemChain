package com.chemchain.api.rest;

import com.chemchain.api.rest.dto.ErrorResponse;
import com.chemchain.api.rest.exception.ConflictExceptionMapper;
import com.chemchain.api.rest.exception.GenericExceptionMapper;
import com.chemchain.api.rest.exception.NotFoundExceptionMapper;
import com.chemchain.api.rest.exception.ValidationExceptionMapper;
import com.chemchain.service.exception.ConflictException;
import com.chemchain.service.exception.NotFoundException;
import com.chemchain.service.exception.ValidationException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RestExceptionMapperTest {

    @Test
    void mapsDomainAndUnexpectedExceptionsWithoutLeakingInternals() {
        Response notFound = new NotFoundExceptionMapper()
                .toResponse(new NotFoundException("Sample missing"));
        assertEquals(404, notFound.getStatus());
        assertEquals("Sample missing", ((ErrorResponse) notFound.getEntity()).getMessage());

        Response badRequest = new ValidationExceptionMapper()
                .toResponse(new ValidationException("Invalid CAS number"));
        assertEquals(400, badRequest.getStatus());
        assertEquals("Invalid CAS number", ((ErrorResponse) badRequest.getEntity()).getMessage());

        Response conflict = new ConflictExceptionMapper()
                .toResponse(new ConflictException("Duplicate sample code"));
        assertEquals(409, conflict.getStatus());
        assertEquals("Duplicate sample code", ((ErrorResponse) conflict.getEntity()).getMessage());

        Response internal = new GenericExceptionMapper()
                .toResponse(new RuntimeException("SQL syntax leak SELECT * FROM secret"));
        assertEquals(500, internal.getStatus());
        ErrorResponse body = (ErrorResponse) internal.getEntity();
        assertNotNull(body.getTimestamp());
        assertFalse(body.getMessage().contains("SQL"));
        assertFalse(body.getMessage().contains("SELECT"));
    }
}
