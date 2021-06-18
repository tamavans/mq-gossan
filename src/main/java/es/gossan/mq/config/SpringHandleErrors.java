package es.gossan.mq.config;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import es.gossan.mq.core.exceptions.http.UnprocessableEntity;

@ControllerAdvice
public class SpringHandleErrors extends ResponseEntityExceptionHandler {

    @ExceptionHandler(value = { UnprocessableEntity.class })
    protected ResponseEntity<Object> handleRuleError(RuntimeException ex, WebRequest request) {
        return handleExceptionInternal(ex, ex.getMessage(), new HttpHeaders(), HttpStatus.UNPROCESSABLE_ENTITY, request);
    }

}