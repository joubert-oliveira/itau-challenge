package com.example.people.interfaces.rest.error;

import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.DomainException;
import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.domain.shared.NotFoundException;
import com.example.people.domain.shared.UnprocessableReferenceException;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte exceções em {@code application/problem+json} (ADR 0009). O tipo da
 * exceção de domínio define o status; o {@code code} vai no corpo.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    static final String MALFORMED_REQUEST = "MALFORMED_REQUEST";
    static final String INTERNAL_ERROR = "INTERNAL_ERROR";
    private static final URI ABOUT_BLANK = URI.create("about:blank");

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(InvalidFieldException.class)
    ResponseEntity<Object> handleInvalidField(InvalidFieldException exception, WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, exception, request);
        problem.setProperty("field", exception.field());
        return ResponseEntity.of(problem).build();
    }

    /** Referência a recurso inexistente, como um departmentId sem registro (ADR 0012). */
    @ExceptionHandler(UnprocessableReferenceException.class)
    ResponseEntity<Object> handleUnprocessableReference(UnprocessableReferenceException exception,
            WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.UNPROCESSABLE_CONTENT, exception, request);
        problem.setProperty("field", exception.field());
        return ResponseEntity.of(problem).build();
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<Object> handleNotFound(NotFoundException exception, WebRequest request) {
        return ResponseEntity.of(problem(HttpStatus.NOT_FOUND, exception, request)).build();
    }

    @ExceptionHandler(AlreadyExistsException.class)
    ResponseEntity<Object> handleAlreadyExists(AlreadyExistsException exception, WebRequest request) {
        return ResponseEntity.of(problem(HttpStatus.CONFLICT, exception, request)).build();
    }

    /** Erro inesperado: loga só o tipo e a pilha; o cliente não vê detalhe interno. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception exception, WebRequest request) {
        LOG.error("Unexpected error: {}", exception.getClass().getName(), exception);
        return ResponseEntity.of(problem(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR,
                "An unexpected error occurred.", request)).build();
    }

    /** JSON inválido ou campo com tipo errado (inclusive UUID inválido no corpo). */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return malformed("The request body is not valid JSON or has a field with the wrong type.", request);
    }

    /** Parâmetro de caminho ou de query com tipo errado (ex.: id que não é UUID). */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String name = exception.getPropertyName() == null ? "parameter" : exception.getPropertyName();
        return malformed(name + " has an invalid format.", request);
    }

    private ResponseEntity<Object> malformed(String detail, WebRequest request) {
        return ResponseEntity.of(problem(HttpStatus.BAD_REQUEST, MALFORMED_REQUEST, detail, request)).build();
    }

    private static ProblemDetail problem(HttpStatus status, DomainException exception, WebRequest request) {
        return problem(status, exception.code(), exception.getMessage(), request);
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(ABOUT_BLANK);
        problem.setProperty("code", code);
        if (request instanceof ServletWebRequest servletRequest) {
            problem.setInstance(URI.create(servletRequest.getRequest().getRequestURI()));
        }
        return problem;
    }
}
