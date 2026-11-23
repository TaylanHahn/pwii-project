package dev.nullbank.finance.resource;

import dev.nullbank.finance.resource.dto.FinanceDtos.SummaryResponse;
import dev.nullbank.finance.service.TransactionService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/finance/summary")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed("USER")
public class FinanceSummaryResource {

    @Inject
    TransactionService transactionService;

    @Inject
    JsonWebToken jwt;

    @GET
    public SummaryResponse getSummary() {
        Long userId = Long.parseLong(jwt.getSubject());
        return transactionService.getSummary(userId);
    }
}