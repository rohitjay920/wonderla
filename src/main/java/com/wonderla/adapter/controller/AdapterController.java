package com.wonderla.adapter.controller;

import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.response.CommonResponse;
import com.wonderla.adapter.service.AdapterService;
import com.wonderla.adapter.utils.EntityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/adapter")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Adapter Controller", description = "API for handling booking requests")
public class AdapterController {

    private final AdapterService adapterService;

    /**
     * Adds new booking details by accepting a map of booking data.
     * <p>
     * Endpoint: <strong>POST /api/v1/transform</strong>
     * </p>
     *
     * <h3>Headers:</h3>
     * <ul>
     *   <li><strong>X-API-KEY</strong>: Required API key for authentication.</li>
     * </ul>
     *
     * <h3>Request Body:</h3>
     * A JSON object containing a map of booking entries.
     * Each entry in the map must be a key-value pair where:
     * <ul>
     *   <li><strong>Key</strong> - A unique identifier (e.g., string ID)</li>
     *   <li><strong>Value</strong> - A {@link BookingDetails} object containing the booking information</li>
     * </ul>
     *
     * <pre>
     *  {
     *   "1": {
     *     "postObj": {
     *       "totalPersonCount": 6,
     *       "visitDate": "2025-06-10",
     *       "branchId": "2",
     *       "name": "Sambath",
     *       "mobileNo": "1111111111",
     *       "emailId": "sambath@tarkasoft.com",
     *       "giftName": "",
     *       "giftEmail": "",
     *       "giftMobile": "",
     *       "pinCode": "560045",
     *       "collectedAmount": "8086.28",
     *       "totalMealAmount": 2445,
     *       "totalTransAmount": 0,
     *       "totalTax": "1455.52",
     *       "dayCode": "1",
     *       "DiscAmount": 0,
     *       "VouDiscAmount": 0,
     *       "appliedCouponIntCode": "",
     *       "appliedCouponCode": "",
     *       "selectedPkgIntCode": "0",
     *       "gstnNo": "",
     *       "uiCessAmount": 0,
     *       "sessionId": "e73ed61b-4369-11f0-bdab-0a6f4060c159",
     *       "finYear": "20252026",
     *       "uiGrandTotal": 12034,
     *       "modbookingId": "",
     *       "oldBookingGrandTotal": 0,
     *       "gateway": "",
     *       "taxType": "GST",
     *       "isMultiCatgCoupon": "0",
     *       "enteredCreditNoteNumber": "",
     *       "UTM_SOURCE": "Wonderla_fromDesktop",
     *       "kiosk": "No",
     *       "partial_refund_amt": "0",
     *       "parRefMiscAmt": 0,
     *       "modification_status": "",
     *       "is_refunded": "",
     *       "refund_amount": "",
     *       "misc_ch": ""
     *     },
     *     "selectedCatgObj": {
     *       "1": {
     *         "productID": "4206",
     *         "batchVariantID": "4206",
     *         "qty": 2,
     *         "row_rate": 2608.48,
     *         "base_rate": 1304.24,
     *         "ref_catg_cd": "1",
     *         "inventory_qty": 0,
     *         "ft_flag": 0
     *       },
     *       "2": {
     *         "productID": "5189",
     *         "batchVariantID": "5189",
     *         "qty": 2,
     *         "row_rate": 4173.56,
     *         "base_rate": 2086.78,
     *         "ref_catg_cd": "5",
     *         "inventory_qty": 250,
     *         "ft_flag": 1
     *       },
     *       "3": {
     *         "productID": "6285",
     *         "batchVariantID": "6285",
     *         "qty": 1,
     *         "row_rate": 1304.24,
     *         "base_rate": 1304.24,
     *         "ref_catg_cd": "1",
     *         "inventory_qty": 0,
     *         "ft_flag": 0
     *       },
     *       "4": {
     *         "productID": "6286",
     *         "batchVariantID": "6286",
     *         "qty": 1,
     *         "row_rate": 0,
     *         "base_rate": 0,
     *         "ref_catg_cd": "1",
     *         "inventory_qty": 0,
     *         "ft_flag": 0
     *       }
     *     },
     *     "mealObj": {
     *       "1": {
     *         "bundleId": 0,
     *         "bundleProductID": 0,
     *         "ProductId": 0,
     *         "meal_qty": 0,
     *         "tot_meal_amt": 0
     *       },
     *       "2": {
     *         "bundleId": 0,
     *         "bundleProductID": 0,
     *         "ProductId": 987,
     *         "meal_qty": 2,
     *         "tot_meal_amt": 798
     *       }
     *     },
     *     "payment_details": {
     *       "gateway": "PAYTM",
     *       "statusCode": "1",
     *       "gateway_response": "",
     *       "payment_mode": "CC"
     *     }
     *   }
     *   }
     *  </pre>
     *
     * @param bookingDetails A map where each entry has a String key and a {@link BookingDetails} value.
     * @return {@link ResponseEntity}<?> The transformed responseFromTarget generated by the adapter service.
     * @see BookingDetails
     * @see com.wonderla.adapter.service.AdapterService#transform(Map)
     */
    @Operation(
            summary = "Add Booking Details",
            description = "Accepts booking details and processes them for transformation",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Map of bookingId and BookingDetails object",
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = BookingDetails.class)
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Booking processed successfully"),
                    @ApiResponse(responseCode = "400", description = "Invalid input", content = @Content),
                    @ApiResponse(responseCode = "500", description = "Internal server error", content = @Content)
            }
    )
    @PostMapping
    public ResponseEntity<Map<String, Object>> addBookingDetails(@RequestBody Map<String, BookingDetails> bookingDetails) {
        log.info("[Post / addBookingDetails]  bookingId : {}", EntityUtils.getBookingId(bookingDetails));
        return adapterService.transform(bookingDetails);
    }

}
