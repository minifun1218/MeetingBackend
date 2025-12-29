package org.cgdi.cgdimeeting.exceptions;


import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// @ResponseStatus 注解让 Spring MVC 返回一个 HTTP 500 Internal Server Error 状态码
@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class LiveKitRoomCreationException extends RuntimeException {

    public LiveKitRoomCreationException(String message, Throwable cause) {
        super(message, cause);
    }
}