
package com.stoki.backend.exception;

import com.stoki.backend.dto.ApiErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Manejar errores de solicitudes HTTP
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> manejarErrorHTTP(
            ResponseStatusException ex,
            HttpServletRequest request) {

        int codigo = ex.getStatusCode().value();

        HttpStatus status = HttpStatus.resolve(codigo);

        String estado = status != null
                ? status.getReasonPhrase()
                : "ERROR";

        ApiErrorResponse respuesta = new ApiErrorResponse(
                LocalDateTime.now(),
                codigo,
                estado,
                ex.getReason() != null
                        ? ex.getReason()
                        : "Error en la solicitud",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(respuesta);
    }

    // Manejar errores de validación de campos
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> manejarValidacion(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        String mensaje = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error ->
                        error.getField() + ": " +
                                error.getDefaultMessage())
                .findFirst()
                .orElse("Los datos enviados no son válidos");

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                mensaje,
                request
        );
    }

    // Manejar errores de parámetros
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> manejarRestricciones(
            ConstraintViolationException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Uno o más parámetros no cumplen las validaciones",
                request
        );
    }

    // Manejar JSON incorrecto
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> manejarJSON(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "El formato JSON enviado no es válido",
                request
        );
    }

    // Manejar registros duplicados o restricciones de base de datos
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> manejarIntegridad(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "La operación no se pudo completar por una restricción de datos",
                request
        );
    }

    // Manejar errores inesperados
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> manejarErrorGeneral(
            Exception ex,
            HttpServletRequest request) {

        logger.error(
                "Error inesperado en la ruta {}",
                request.getRequestURI(),
                ex
        );

        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno en el servidor",
                request
        );
    }

    // Construir respuesta uniforme
    private ResponseEntity<ApiErrorResponse> construirRespuesta(
            HttpStatus status,
            String mensaje,
            HttpServletRequest request) {

        ApiErrorResponse respuesta = new ApiErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                mensaje,
                request.getRequestURI()
        );

        return ResponseEntity
                .status(status)
                .body(respuesta);
    }
}
