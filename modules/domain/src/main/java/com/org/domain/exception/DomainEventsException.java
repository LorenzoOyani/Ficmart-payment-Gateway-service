package com.org.domain.exception;

import com.org.domain.enums.ErrorCode;
import lombok.Getter;

@Getter
public class DomainEventsException extends RuntimeException {

    private final ErrorCode errorCode;

    public DomainEventsException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public DomainEventsException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public static DomainEventsException of(ErrorCode errorCode, String s) {
        return new DomainEventsException(errorCode, s);
    }
}
