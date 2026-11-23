package dev.nullbank.finance.resource;

import dev.nullbank.finance.resource.dto.FinanceDtos.SubscriptionRequest;
import dev.nullbank.finance.resource.dto.FinanceDtos.SubscriptionResponse;
import dev.nullbank.finance.service.SubscriptionService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/subscriptions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("USER")
public class SubscriptionResource {

    @Inject
    SubscriptionService subscriptionService;

    @Inject
    JsonWebToken jwt;

    @GET
    @Path("/me")
    public SubscriptionResponse getMySubscription() {
        Long userId = Long.parseLong(jwt.getSubject());
        return subscriptionService.getMySubscription(userId);
    }

    @POST
    public SubscriptionResponse changeSubscription(@Valid SubscriptionRequest request) {
        Long userId = Long.parseLong(jwt.getSubject());
        return subscriptionService.changeSubscription(userId, request);
    }
}