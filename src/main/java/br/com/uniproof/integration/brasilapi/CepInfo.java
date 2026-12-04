package br.com.uniproof.integration.brasilapi;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Address of a CEP as BrasilAPI returns it ({@code GET /cep/v2/{cep}}). */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CepInfo {

    /** Digits only */
    private String cep;
    /** UF, e.g. SP */
    private String state;
    private String city;
    private String neighborhood;
    private String street;
}
