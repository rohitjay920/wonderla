package com.wonderla.adapter.controller;

import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.CancelBooking;
import com.wonderla.adapter.service.AdapterService;
import com.wonderla.adapter.utils.EntityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v2/adapter")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Adapter Controller V2", description = "API for handling booking requests V2")
public class AdapterControllerV2 {

    @Qualifier("adapterServiceImplV2")
    private final AdapterService adapterService;

    @Operation(
            summary = "Add Booking Details V2",
            description = "Accepts booking details and processes them for transformation",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Map of bookingId and BookingDetails object",
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = BookingDetails.class)
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Booking processed successfully"),
                    @ApiResponse(responseCode = "400", description = "Invalid input", content = @Content),
                    @ApiResponse(responseCode = "500", description = "Internal server error", content = @Content)
            }
    )
    @PostMapping
    public ResponseEntity<Map<String, Object>> addBookingDetails(@RequestBody Map<String, BookingDetails> bookingDetails) {
        log.info("[Post / addBookingDetails]  bookingId : {}", EntityUtils.getBookingId(bookingDetails));
        return adapterService.transform(bookingDetails);
    }

    @Operation(
            summary = "Cancel Booking Details",
            description = "Cancels an existing booking and returns the response with status and bookingId.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Booking cancelled successfully",
                            content = @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = Map.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid booking data",
                            content = @Content),
                    @ApiResponse(responseCode = "500", description = "Internal server error",
                            content = @Content)
            }
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Map of CancelBooking objects with unique keys",
            required = true,
            content = @Content(schema = @Schema(implementation = CancelBooking.class))
    )
    @PutMapping
    public ResponseEntity<Map<String, Object>> cancelBookingDetails(@RequestBody Map<String, CancelBooking> cancelBooking) {
        log.info("[Put / cancelBookingDetails] Cancel Booking Id : {}", EntityUtils.getCancelBookingId(cancelBooking));
        return adapterService.cancelBookingDetails(cancelBooking);
    }
}
