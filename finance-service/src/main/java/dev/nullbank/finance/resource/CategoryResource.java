package dev.nullbank.finance.resource;

import dev.nullbank.finance.resource.dto.FinanceDtos.CategoryRequest;
import dev.nullbank.finance.resource.dto.FinanceDtos.CategoryResponse;
import dev.nullbank.finance.service.CategoryService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.List;

/* O @RolesAllowed("USER") trava toda a classe para exigir JWT válido com o papel USER. O ID do user vem do jwt.getSubject() para ninguém mexer nos dados de outra conta */
@Path("/categories")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("USER")
public class CategoryResource {

    @Inject
    CategoryService categoryService;

    @Inject
    JsonWebToken jwt;

    @GET
    public List<CategoryResponse> list() {
        Long userId = Long.parseLong(jwt.getSubject());
        return categoryService.listByUser(userId);
    }

    @POST
    public Response create(@Valid CategoryRequest request) {
        Long userId = Long.parseLong(jwt.getSubject());
        CategoryResponse created = categoryService.create(userId, request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    public CategoryResponse update(@PathParam("id") Long id, @Valid CategoryRequest request) {
        Long userId = Long.parseLong(jwt.getSubject());
        return categoryService.update(userId, id, request);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        Long userId = Long.parseLong(jwt.getSubject());
        categoryService.delete(userId, id);
        return Response.noContent().build();
    }
}