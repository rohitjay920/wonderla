package com.wonderla.adapter.controller;

import com.wonderla.adapter.data.dto.request.LoginRequest;
import com.wonderla.adapter.data.dto.response.CommonResponse;
import com.wonderla.adapter.utils.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth/")
@Tag(name = "Whitelisted Controller", description = "All the whitelisted APIs are listed here")
public class AuthController {

    private final Environment environment;

    @Operation(summary = "Login a user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User logged in successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = CommonResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content)
    })
    @PostMapping("/login")
    public ResponseEntity<CommonResponse> login(@RequestBody LoginRequest loginRequest) {
        if (environment.getProperty("user.username").equals(loginRequest.getUsername()) && environment.getProperty("user.password").equals(loginRequest.getPassword())) {
            return ResponseUtil.getOkResponse(environment.getProperty("api.key"));
        }
        return ResponseUtil.getBadRequestResponse("Invalid Credentials");

    }
}
