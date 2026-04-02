package com.wonderla.adapter.controller;

import com.wonderla.adapter.data.db.model.LogsEntity;
import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.request.LogByFilterRequest;
import com.wonderla.adapter.data.dto.response.CommonResponse;
import com.wonderla.adapter.service.LogsService;
import com.wonderla.adapter.utils.EntityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/logs")
@Tag(name = "Log Controller", description = "Endpoints to save, filter, sync, and retrieve logs")
@Slf4j
public class LogsController {

    private final LogsService logsService;

    @Operation(
            summary = "Save a new booking log",
            description = "Takes booking details and stores them in logs",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Booking details map",
                    required = true,
                    content = @Content(schema = @Schema(implementation = LogsEntity.class))
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Log created successfully"),
                    @ApiResponse(responseCode = "400", description = "Bad request", content = @Content)
            }
    )
    @PostMapping
    public ResponseEntity<CommonResponse> save(@RequestBody Map<String, BookingDetails> bookingDetails) {
        log.info("[POST / save] BookingId : {}", EntityUtils.getBookingId(bookingDetails));
        return logsService.save(bookingDetails);
    }

    @Operation(
            summary = "Get logs with filters",
            description = "Filters logs based on status, responseFromTarget JSON, error responseFromTarget, sort order, and date range",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Filter parameters",
                    content = @Content(schema = @Schema(implementation = LogByFilterRequest.class))
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Logs fetched successfully"),
                    @ApiResponse(responseCode = "400", description = "Bad request", content = @Content)
            }
    )
    @PostMapping("/filter")
    public ResponseEntity<CommonResponse> getAllLogsBasedOnFilter(@RequestBody(required = false) LogByFilterRequest logByFilterRequest, @RequestParam(defaultValue = "0", required = false) int pageNo, @RequestParam(defaultValue = "10", required = false) int pageSize) {
        log.info("[GET /getAllLogsBasedOnFilter] Filter : {}", logByFilterRequest);
        return logsService.getAllLogsBasedOnFilter(logByFilterRequest, pageNo, pageSize);
    }

    @Operation(
            summary = "Sync failed log data",
            description = "Triggers sync for unsynced or failed log entries",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Sync operation completed"),
                    @ApiResponse(responseCode = "400", description = "Sync failed", content = @Content)
            }
    )
    @PutMapping
    public ResponseEntity<CommonResponse> syncData() {
        log.info("[PUT /syncData] Triggering syncData operation");
        return logsService.syncData();
    }

    @Operation(
            summary = "Get log by Request ID",
            description = "Fetch a single log entry by request ID",
            parameters = {
                    @Parameter(name = "id", description = "Request ID", required = true)
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "Log found"),
                    @ApiResponse(responseCode = "404", description = "Log not found", content = @Content)
            }
    )
    @GetMapping("{id}")
    public ResponseEntity<CommonResponse> getByReqIdID(@PathVariable String id) {
        log.info("[GET /getByReqIdID] Fetching log by ReqID : {}", id);
        return logsService.getByReqIdID(id);
    }

}
