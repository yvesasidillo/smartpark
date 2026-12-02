package com.smartpark.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;

public record ErrorResponse(Instant timestamp, int status, String error, String message, String path,
                            @JsonInclude(JsonInclude.Include.NON_NULL) Map<String, String> details) {

    public static ErrorResponse of(Clock clock, HttpStatus status, String message, String path,
                                   Map<String, String> details) {
        return new ErrorResponse(clock.instant(), status.value(), status.getReasonPhrase(), message, path, details);
    }
}
