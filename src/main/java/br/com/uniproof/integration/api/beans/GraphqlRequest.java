package br.com.uniproof.integration.api.beans;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/** Body of a {@code POST /graphql} call. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GraphqlRequest {

    private String query;
    private Map<String, Object> variables;
}
