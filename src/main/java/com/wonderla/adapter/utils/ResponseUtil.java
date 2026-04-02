package com.wonderla.adapter.utils;

import com.wonderla.adapter.data.dto.response.CommonResponse;
import lombok.experimental.UtilityClass;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@UtilityClass
public class ResponseUtil {

    private static CommonResponse initApiResponse() {
        return new CommonResponse();
    }

    public static ResponseEntity<CommonResponse> getCreatedResponse(Object response) {
        CommonResponse responseStructure = initApiResponse();
        responseStructure.setHttpStatus(HttpStatus.CREATED);
        responseStructure.setStatusCode(HttpStatus.CREATED.value());
        responseStructure.setData(response);
        return ResponseEntity.status(responseStructure.getStatusCode()).body(responseStructure);
    }

    public static ResponseEntity<CommonResponse> getAcceptedResponse(Object response) {
        CommonResponse responseStructure = initApiResponse();
        responseStructure.setStatusCode(HttpStatus.ACCEPTED.value());
        responseStructure.setHttpStatus(HttpStatus.ACCEPTED);
        responseStructure.setData(response);
        return ResponseEntity.status(responseStructure.getStatusCode()).body(responseStructure);
    }

    public static ResponseEntity<CommonResponse> getBadRequestResponse(Object response) {
        CommonResponse responseStructure = initApiResponse();
        responseStructure.setHttpStatus(HttpStatus.BAD_REQUEST);
        responseStructure.setStatusCode(HttpStatus.BAD_REQUEST.value());
        responseStructure.setData(response);
        return ResponseEntity.status(responseStructure.getStatusCode()).body(responseStructure);
    }

    public static ResponseEntity<CommonResponse> getOkResponse(Object response) {
        CommonResponse responseStructure = initApiResponse();
        responseStructure.setHttpStatus(HttpStatus.OK);
        responseStructure.setStatusCode(HttpStatus.OK.value());
        responseStructure.setData(response);
        return ResponseEntity.status(responseStructure.getStatusCode()).body(responseStructure);
    }

    public static ResponseEntity<CommonResponse> getConflictResponse(Object response) {
        CommonResponse responseStructure = initApiResponse();
        responseStructure.setHttpStatus(HttpStatus.CONFLICT);
        responseStructure.setStatusCode(HttpStatus.CONFLICT.value());
        responseStructure.setData(response);
        return ResponseEntity.status(responseStructure.getStatusCode()).body(responseStructure);
    }

    public static ResponseEntity<CommonResponse> getNoContentResponse(Object response) {
        CommonResponse responseStructure = initApiResponse();
        responseStructure.setHttpStatus(HttpStatus.NO_CONTENT);
        responseStructure.setStatusCode(HttpStatus.NO_CONTENT.value());
        responseStructure.setData(response);
        return ResponseEntity.status(responseStructure.getStatusCode()).body(responseStructure);
    }
}
