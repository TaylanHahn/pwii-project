package dev.nullbank.finance.resource;

import dev.nullbank.finance.resource.dto.FinanceDtos.ErrorResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionMapperTest {

    private final GlobalExceptionMapper mapper = new GlobalExceptionMapper();

    @Test
    void deveMapearApiExceptionComStatusEMensagem() {
        Response response = mapper.toResponse(new ApiException(409, "E-mail já cadastrado."));

        assertEquals(409, response.getStatus());
        ErrorResponse body = assertInstanceOf(ErrorResponse.class, response.getEntity());
        assertEquals(409, body.status());
        assertEquals("E-mail já cadastrado.", body.error());
    }

    @Test
    void deveMapearErroDeValidacaoParaBadRequest() {
        @SuppressWarnings("unchecked")
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        when(violation.getMessage()).thenReturn("O e-mail é obrigatório");

        Response response = mapper.toResponse(new ConstraintViolationException(Set.of(violation)));

        assertEquals(400, response.getStatus());
        ErrorResponse body = assertInstanceOf(ErrorResponse.class, response.getEntity());
        assertEquals("O e-mail é obrigatório", body.error());
    }

    @Test
    void deveMapearErroInesperadoPara500() {
        Response response = mapper.toResponse(new RuntimeException("Falha inesperada"));

        assertEquals(500, response.getStatus());
        ErrorResponse body = assertInstanceOf(ErrorResponse.class, response.getEntity());
        assertEquals(500, body.status());
    }
}
