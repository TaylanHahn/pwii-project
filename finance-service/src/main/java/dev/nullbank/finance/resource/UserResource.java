package dev.nullbank.finance.resource;

import dev.nullbank.finance.resource.dto.FinanceDtos.UserProfileResponse;
import dev.nullbank.finance.service.AuthService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed("USER")
public class UserResource {

    @Inject
    AuthService authService;

    @Inject
    JsonWebToken jwt;

    @GET
    @Path("/me")
    public UserProfileResponse me() {
        Long userId = Long.parseLong(jwt.getSubject());
        return authService.getProfile(userId);
    }
}