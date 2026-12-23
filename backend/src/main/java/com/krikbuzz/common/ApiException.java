package com.krikbuzz.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** A failure with a known HTTP status. Spring renders it as application/problem+json. */
public class ApiException extends ErrorResponseException {
    public ApiException(HttpStatus status, String detail) {
        super(status, ProblemDetail.forStatusAndDetail(status, detail), null);
    }
}
