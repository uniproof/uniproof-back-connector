package br.com.uniproof.integration.api.beans;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Owner of a container as GraphQL returns it ({@code owner { id type }}). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContainerOwnerRef {

    private String id;
    /** e.g. {@code Company}, {@code Role} */
    private String type;
}
