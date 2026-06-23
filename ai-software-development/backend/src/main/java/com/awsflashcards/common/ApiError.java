package com.awsflashcards.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

public record ApiError(
        String status,
        ErrorBody error
) {
    public static ApiError of(String code, String message) {
        return new ApiError("error", new ErrorBody(code, message, null));
    }

    public static ApiError of(String code, String message, List<FieldError> fieldErrors) {
        return new ApiError("error", new ErrorBody(code, message, fieldErrors));
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ErrorBody(String code, String message, List<FieldError> fieldErrors) {}

    public record FieldError(String field, String message) {}
}
