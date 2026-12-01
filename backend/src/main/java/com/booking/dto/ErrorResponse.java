package com.booking.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

// The JSON body returned for every error. fieldErrors is left out when it is null.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(int status, String error, String message,Map<String, String> fieldErrors) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, null);
    }
}