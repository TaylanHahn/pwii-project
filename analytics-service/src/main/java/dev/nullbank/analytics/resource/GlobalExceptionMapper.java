package dev.nullbank.analytics.resource;

import dev.nullbank.analytics.resource.dto.AnalyticsDtos.ErrorResponse;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;

@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class);

    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof ApiException apiEx) {
            LOG.warnf("Regra/Resiliência Analytics [%d]: %s", apiEx.getStatus(), apiEx.getMessage());
            return buildResponse(apiEx.getStatus(), apiEx.getMessage());
        }

        if (exception instanceof WebApplicationException webEx) {
            int status = webEx.getResponse().getStatus();
            return buildResponse(status, webEx.getMessage());
        }

        LOG.error("Erro inesperado no Analytics Service", exception);
        return buildResponse(500, "Erro interno no serviço de relatórios.");
    }

    private Response buildResponse(int status, String message) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(status, message, LocalDateTime.now()))
                .build();
    }
}