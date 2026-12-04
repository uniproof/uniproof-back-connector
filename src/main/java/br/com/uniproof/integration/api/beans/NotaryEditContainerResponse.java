package br.com.uniproof.integration.api.beans;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Response of the {@code notaryEditContainer} GraphQL mutation. */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class NotaryEditContainerResponse {

    private Payload data;
    private List<GraphqlError> errors;

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Payload {
        private Container notaryEditContainer;
    }
}
