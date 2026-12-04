package br.com.uniproof.integration.brasilapi;

/**
 * BrasilAPI could not answer (still rate limited, server error or network failure after the
 * retries). A CNPJ or CEP that does not exist is not an error: the lookup returns empty.
 */
public class BrasilApiException extends RuntimeException {

    public BrasilApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
