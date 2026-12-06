package com.unoesc.analisecredito.exception;

/**
 * Exceção lançada quando uma regra de negócio do domínio de crédito é violada.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
