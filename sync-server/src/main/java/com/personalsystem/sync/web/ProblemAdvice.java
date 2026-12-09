package com.personalsystem.sync.web;

import com.personalsystem.sync.domain.InvalidRequest;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** A request that breaks the contract becomes an RFC 9457 problem. */
@RestControllerAdvice
class ProblemAdvice {
    @ExceptionHandler(InvalidRequest.class)
    ProblemDetail invalid(InvalidRequest e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setType(URI.create("https://homeserver/problems/invalid-request"));
        problem.setTitle("The request breaks the sync contract");
        return problem;
    }
}