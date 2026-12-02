package dev.nullbank.analytics.resource;

import dev.nullbank.analytics.resource.dto.AnalyticsDtos.ReportSnapshotResponse;
import dev.nullbank.analytics.service.AnalyticsService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.List;

/* Protegido com @RolesAllowed("USER") usando a mesma publicKey.pem do finance-service. O userId vem direto do JWT para garantir que cada usuário só gere e consulte os próprios relatórios */
@Path("/analytics/reports")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("USER")
public class AnalyticsResource {

    @Inject
    AnalyticsService analyticsService;

    @Inject
    JsonWebToken jwt;

    @POST
    public Response generateReport() {
        Long userId = Long.parseLong(jwt.getSubject());
        ReportSnapshotResponse report = analyticsService.generateReport(userId);
        return Response.status(Response.Status.CREATED).entity(report).build();
    }

    @GET
    public List<ReportSnapshotResponse> listReports() {
        Long userId = Long.parseLong(jwt.getSubject());
        return analyticsService.listHistory(userId);
    }
}