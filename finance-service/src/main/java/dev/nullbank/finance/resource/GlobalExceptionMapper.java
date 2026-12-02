package dev.nullbank.finance.resource;

import dev.nullbank.finance.resource.dto.FinanceDtos.ErrorResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

// O @Provider registra esse mapper no JAX-RS para interceptar exceções dos endpoints e devolver um JSON com o status HTTP certo
@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class);

    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof ApiException apiEx) {
            LOG.warnf("Regra de negócio Finance [%d]: %s", apiEx.getStatus(), apiEx.getMessage());
            return buildResponse(apiEx.getStatus(), apiEx.getMessage());
        }

        if (exception instanceof ConstraintViolationException validationEx) {
            String message = validationEx.getConstraintViolations().stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining("; "));
            LOG.warnf("Erro de validação Finance [400]: %s", message);
            return buildResponse(Response.Status.BAD_REQUEST.getStatusCode(), message);
        }

        if (exception instanceof WebApplicationException webEx) {
            int status = webEx.getResponse().getStatus();
            return buildResponse(status, webEx.getMessage());
        }

        LOG.error("Erro inesperado no Finance Service", exception);
        return buildResponse(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),
                "Erro interno no serviço financeiro.");
    }

    private Response buildResponse(int status, String message) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(status, message, LocalDateTime.now()))
                .build();
    }
}
