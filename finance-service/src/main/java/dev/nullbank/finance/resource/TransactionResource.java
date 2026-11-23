package dev.nullbank.finance.resource;

import dev.nullbank.finance.resource.dto.FinanceDtos.TransactionRequest;
import dev.nullbank.finance.resource.dto.FinanceDtos.TransactionResponse;
import dev.nullbank.finance.service.TransactionService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.List;

@Path("/transactions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("USER")
public class TransactionResource {

    @Inject
    TransactionService transactionService;

    @Inject
    JsonWebToken jwt;

    @GET
    public List<TransactionResponse> list() {
        Long userId = Long.parseLong(jwt.getSubject());
        return transactionService.listByUser(userId);
    }

    @POST
    public Response create(@Valid TransactionRequest request) {
        Long userId = Long.parseLong(jwt.getSubject());
        TransactionResponse created = transactionService.create(userId, request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    public TransactionResponse update(@PathParam("id") Long id, @Valid TransactionRequest request) {
        Long userId = Long.parseLong(jwt.getSubject());
        return transactionService.update(userId, id, request);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        Long userId = Long.parseLong(jwt.getSubject());
        transactionService.delete(userId, id);
        return Response.noContent().build();
    }
}