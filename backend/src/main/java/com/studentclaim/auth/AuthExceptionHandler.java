package com.studentclaim.auth;

import com.studentclaim.auth.AuthDtos.ErrorBody;
import com.studentclaim.auth.AuthDtos.ErrorResponse;
import com.studentclaim.auth.AuthDtos.FieldIssue;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = {
    "com.studentclaim.auth",
    "com.studentclaim.profile",
    "com.studentclaim.scholarships",
    "com.studentclaim.matching"
})
public class AuthExceptionHandler {

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<ErrorResponse> handleAuthException(AuthException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ErrorResponse(new ErrorBody(ex.getCode(), ex.getMessage(), List.of())));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldIssue> details = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> new FieldIssue(err.getField(), err.getDefaultMessage()))
                .toList();
        String message = details.isEmpty() ? "Invalid request." : details.get(0).issue();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(new ErrorBody("VALIDATION_ERROR", message, details)));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(new ErrorBody(
                        "INVALID_JSON", "Request body must be valid JSON.", List.of())));
    }
}
