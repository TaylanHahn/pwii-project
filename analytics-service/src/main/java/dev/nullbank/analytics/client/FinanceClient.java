package dev.nullbank.analytics.client;

import dev.nullbank.analytics.resource.dto.AnalyticsDtos.SubscriptionClientDto;
import dev.nullbank.analytics.resource.dto.AnalyticsDtos.SummaryClientDto;
import dev.nullbank.analytics.resource.dto.AnalyticsDtos.TransactionClientDto;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.annotation.RegisterClientHeaders;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.List;

/* Interface do REST Client para conversar com o finance-service.
O @RegisterClientHeaders junto com propagateHeaders=Authorization repassa o JWT do usuário nas chamadas internas */
@RegisterRestClient(configKey = "finance-api")
@RegisterClientHeaders
@Produces(MediaType.APPLICATION_JSON)
public interface FinanceClient {

    @GET
    @Path("/subscriptions/me")
    SubscriptionClientDto getMySubscription();

    @GET
    @Path("/finance/summary")
    SummaryClientDto getSummary();

    @GET
    @Path("/transactions")
    List<TransactionClientDto> getTransactions();
}