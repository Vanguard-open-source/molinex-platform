package com.molinex.platform.reporting.interfaces.rest;
import org.springframework.security.access.prepost.PreAuthorize;
import com.molinex.platform.reporting.application.queryservices.ReportingQueryService;
import com.molinex.platform.reporting.domain.model.queries.*;
import com.molinex.platform.reporting.interfaces.rest.resources.*;
import com.molinex.platform.reporting.interfaces.rest.transform.ReportingResourceAssembler;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import lombok.RequiredArgsConstructor;
import java.time.LocalDate;

@RestController @RequiredArgsConstructor
@RequestMapping(value="/api/v1/reports",produces=MediaType.APPLICATION_JSON_VALUE)
@Tag(name="Reporting and analytics")
@ApiResponse(responseCode="400",description="Invalid dates or report parameters",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class),examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Report start date must not follow end date\"}")))
@ApiResponse(responseCode="500",description="Unexpected server failure",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class),examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"The operation could not be completed\"}")))
@PreAuthorize("hasRole('ADMINISTRATOR')")
public class ReportingController {
    private final ReportingQueryService queries;
    @PreAuthorize("hasRole('ADMINISTRATOR') and @reportingSubscriptionAccess.dashboard()")
    @GetMapping("/summary") @Operation(summary="Operational summary")
    @ApiResponse(responseCode="200",description="Summary of the selected UTC date range",content=@Content(schema=@Schema(implementation=OperationalSummaryResource.class)))
    public OperationalSummaryResource getOperationalSummary(
        @Parameter(example="2026-11-01") @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start,
        @Parameter(example="2026-11-30") @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ReportingResourceAssembler.toResource(queries.handle(new GetOperationalSummaryQuery(start,end)));
    }
    @PreAuthorize("hasRole('ADMINISTRATOR') and @reportingSubscriptionAccess.reports()")
    @GetMapping("/production") @Operation(summary="Production, quality and waste report")
    @ApiResponse(responseCode="200",description="Production and quality rows",content=@Content(schema=@Schema(implementation=ReportResource.class)))
    public ReportResource getProductionReport(
        @Parameter(example="2026-11-01") @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start,
        @Parameter(example="2026-11-30") @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ReportingResourceAssembler.toResource(queries.handle(new GenerateProductionReportQuery(start,end)));
    }
    @PreAuthorize("hasRole('ADMINISTRATOR') and @reportingSubscriptionAccess.reports()")
    @GetMapping("/maintenance") @Operation(summary="Maintenance activity and downtime report")
    @ApiResponse(responseCode="200",description="Maintenance rows",content=@Content(schema=@Schema(implementation=ReportResource.class)))
    public ReportResource getMaintenanceReport(
        @Parameter(example="2026-11-01") @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start,
        @Parameter(example="2026-11-30") @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ReportingResourceAssembler.toResource(queries.handle(new GenerateMaintenanceReportQuery(start,end)));
    }
    @PreAuthorize("hasRole('ADMINISTRATOR') and @reportingSubscriptionAccess.trends()")
    @GetMapping("/trends") @Operation(summary="Metric observations over time")
    @ApiResponse(responseCode="200",description="Chronological metric values",content=@Content(schema=@Schema(implementation=OperationalTrendResource.class)))
    public OperationalTrendResource getOperationalTrend(
        @Parameter(example="temperature") @RequestParam String indicator,
        @Parameter(example="2026-11-01") @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start,
        @Parameter(example="2026-11-30") @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end,
        @RequestParam(required=false) String unit,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ReportingResourceAssembler.toResource(queries.handle(new GetOperationalTrendQuery(indicator,start,end,unit)));
    }
}
