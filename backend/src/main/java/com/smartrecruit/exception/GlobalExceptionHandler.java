package com.smartrecruit.exception;

import com.smartrecruit.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.LinkedHashMap;
import java.util.Map;

// Traduit chaque exception en réponse JSON avec le bon code HTTP
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 422 : DTO invalide (@Valid)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> dtoInvalide(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> details = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> details.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return reponse(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ECHOUEE", "Données invalides", details, req);
    }

    // 422 : paramètre absent, mal typé ou corps illisible
    @ExceptionHandler({
            MissingServletRequestPartException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class,
            HandlerMethodValidationException.class,
            ConstraintViolationException.class
    })
    public ResponseEntity<ApiError> requeteInvalide(Exception ex, HttpServletRequest req) {
        String message = ex instanceof MethodArgumentTypeMismatchException m
                ? "Valeur invalide pour le paramètre '" + m.getName() + "'"
                : ex instanceof HttpMessageNotReadableException
                ? "Corps JSON illisible ou mal formé"
                : ex.getMessage();
        return reponse(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ECHOUEE", message, null, req);
    }

    // 413 : fichier de plus de 5 Mo
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> fichierTropGros(MaxUploadSizeExceededException ex, HttpServletRequest req) {
        return reponse(HttpStatus.PAYLOAD_TOO_LARGE, "FICHIER_TROP_VOLUMINEUX", "Le CV ne doit pas dépasser 5 Mo", null, req);
    }

    // 404, 400, 422, 503, 504… : erreurs métier
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> metier(BusinessException ex, HttpServletRequest req) {
        return reponse(ex.getStatus(), ex.getErrorCode(), ex.getMessage(), null, req);
    }

    // 409 : contrainte de la base violée
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> conflit(DataIntegrityViolationException ex, HttpServletRequest req) {
        return reponse(HttpStatus.CONFLICT, "CONFLIT_DONNEES", "Opération refusée par une contrainte de la base", null, req);
    }

    // Autres erreurs Spring (404 route inconnue, 405…) puis 500 en dernier recours
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> autre(Exception ex, HttpServletRequest req) {
        if (ex instanceof ErrorResponse er) {
            HttpStatus status = HttpStatus.valueOf(er.getStatusCode().value());
            return reponse(status, "ERREUR_HTTP", ex.getMessage(), null, req);
        }
        log.error("Erreur inattendue sur {}", req.getRequestURI(), ex);
        return reponse(HttpStatus.INTERNAL_SERVER_ERROR, "ERREUR_INTERNE", "Erreur interne du serveur", null, req);
    }

    private ResponseEntity<ApiError> reponse(HttpStatus status, String code, String message,
                                             Map<String, String> details, HttpServletRequest req) {
        return ResponseEntity.status(status).body(ApiError.of(status, code, message, details, req.getRequestURI()));
    }
}
