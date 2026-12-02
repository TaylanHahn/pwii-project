package dev.nullbank.finance.resource;

import dev.nullbank.finance.resource.dto.FinanceDtos.*;
import dev.nullbank.finance.service.AuthService;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    AuthService authService;

    /* Como o usuário ainda não tem token JWT nessa etapa, as rotas de cadastro e login ficam abertas com @PermitAll no Quarkus Security */
    @POST
    @Path("/register")
    @PermitAll
    public Response register(@Valid RegisterRequest request) {
        UserProfileResponse created = authService.register(request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @POST
    @Path("/login")
    @PermitAll
    public Response login(@Valid LoginRequest request) {
        AuthResponse auth = authService.login(request);
        return Response.ok(auth).build();
    }
}