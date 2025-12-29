package org.cgdi.cgdimeeting.exceptions;


import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateRoomNameException extends RuntimeException {
    public DuplicateRoomNameException(String message) {
        super(message);
    }
}
