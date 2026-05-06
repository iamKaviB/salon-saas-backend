package com.salonsaas.shared.exception;

import org.springframework.http.HttpStatus;

public class TenantMismatchException extends BusinessException {

    public TenantMismatchException() {
        super("Access denied: resource belongs to a different tenant", HttpStatus.FORBIDDEN);
    }
}
