package com.wonderla.adapter.data.dto.response;

import lombok.*;
import org.springframework.http.HttpStatus;

@Data
@Builder
@RequiredArgsConstructor
@AllArgsConstructor
public class CommonResponse {
    private HttpStatus httpStatus;
    private int statusCode;
    private Object data;
}
