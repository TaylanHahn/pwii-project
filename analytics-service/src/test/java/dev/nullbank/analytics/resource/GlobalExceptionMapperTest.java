package dev.nullbank.analytics.resource;

import dev.nullbank.analytics.resource.dto.AnalyticsDtos.ErrorResponse;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionMapperTest {

    private final GlobalExceptionMapper mapper = new GlobalExceptionMapper();

    @Test
    void deveMapearApiExceptionParaRespostaPadronizada() {
        Response response = mapper.toResponse(new ApiException(403, "Plano FREE bloqueado."));

        assertEquals(403, response.getStatus());
        ErrorResponse body = assertInstanceOf(ErrorResponse.class, response.getEntity());
        assertEquals(403, body.status());
        assertEquals("Plano FREE bloqueado.", body.error());
    }

    @Test
    void deveMapearErroInesperadoPara500() {
        Response response = mapper.toResponse(new RuntimeException("Erro inesperado"));

        assertEquals(500, response.getStatus());
        ErrorResponse body = assertInstanceOf(ErrorResponse.class, response.getEntity());
        assertEquals(500, body.status());
    }
}
