package io.github.feraskha99.jobspur;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(ApplicationStore.NotFound.class)
    ProblemDetail notFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Diese Bewerbung existiert nicht mehr.");
    }

    @ExceptionHandler(ApplicationStore.StaleRevision.class)
    ProblemDetail stale() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Diese Bewerbung wurde inzwischen geändert. Bitte neu laden.");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ProblemDetail conflict() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Zu diesem Zeitpunkt ist bereits ein Gespräch geplant. Wähle eine andere Uhrzeit.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .filter(error -> "AssertTrue".equals(error.getCode()))
                .map(error -> error.getDefaultMessage())
                .findFirst().orElse("Bitte prüfe die Pflichtfelder und die Länge der Eingaben.");
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
    }
}
