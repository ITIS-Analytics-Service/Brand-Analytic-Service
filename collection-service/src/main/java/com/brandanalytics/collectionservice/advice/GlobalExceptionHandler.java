package com.brandanalytics.collectionservice.advice;

import com.brandanalytics.collectionservice.exceptions.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserConfigNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserConfigNotFoundException(UserConfigNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.NOT_FOUND.value(),
                        Instant.now())
                );
    }

    @ExceptionHandler(KeywordsDuplicateException.class)
    public ResponseEntity<ErrorResponse> handleKeywordsDuplicateException(KeywordsDuplicateException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.BAD_REQUEST.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(UserBrandNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserBrandNotFoundException(UserBrandNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.NOT_FOUND.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(ExclusionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleExclusionNotFoundException(ExclusionNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.NOT_FOUND.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(ExclusionAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleExclusionAlreadyExists(ExclusionAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.CONFLICT.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(MonitoringNotActiveException.class)
    public ResponseEntity<ErrorResponse> handleMonitoringNotActiveException(MonitoringNotActiveException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.CONFLICT.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(MonitoringKeywordsNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleMonitoringKeywordsNotFoundException(MonitoringKeywordsNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.BAD_REQUEST.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(MonitoringSourcesNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleMonitoringSourcesNotFoundException(MonitoringSourcesNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.BAD_REQUEST.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(ActiveCollectionJobAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleActiveCollectionJobAlreadyExistsException(ActiveCollectionJobAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.CONFLICT.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(InvalidCollectionPeriodException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCollectionPeriodException(
            InvalidCollectionPeriodException ex
    ) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.BAD_REQUEST.value(),
                        Instant.now()
                ));
    }

    @ExceptionHandler(UserCollectionJobNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserCollectionJobNotFound(
            UserCollectionJobNotFoundException ex
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(
                        ex.getMessage(),
                        HttpStatus.NOT_FOUND.value(),
                        Instant.now()
                ));
    }

}

