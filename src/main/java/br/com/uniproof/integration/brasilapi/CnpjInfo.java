package br.com.uniproof.integration.brasilapi;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Public registration of a CNPJ (Receita Federal open data) as BrasilAPI returns it
 * ({@code GET /cnpj/v1/{cnpj}}). Only the fields useful to the integrations are mapped.
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CnpjInfo {

    private String cnpj;
    @JsonProperty("razao_social")
    private String razaoSocial;
    @JsonProperty("nome_fantasia")
    private String nomeFantasia;
    /** e.g. ATIVA, BAIXADA, INAPTA */
    @JsonProperty("descricao_situacao_cadastral")
    private String situacaoCadastral;
    /** e.g. RUA, AVENIDA */
    @JsonProperty("descricao_tipo_de_logradouro")
    private String tipoLogradouro;
    private String logradouro;
    private String numero;
    private String complemento;
    private String bairro;
    private String municipio;
    /** IBGE city code; the same number as {@code uniproof_api.cities.id} */
    @JsonProperty("codigo_municipio_ibge")
    private Long codigoMunicipioIbge;
    private String uf;
    /** Digits only */
    private String cep;
    private String email;
    @JsonProperty("ddd_telefone_1")
    private String telefone;

    /** Street with its type, e.g. "RUA PARANA" (the API keeps them apart). */
    public String getEndereco() {
        String rua = logradouro == null ? "" : logradouro.trim();
        if (rua.isEmpty()) {
            return null;
        }
        String tipo = tipoLogradouro == null ? "" : tipoLogradouro.trim();
        if (tipo.isEmpty() || rua.toUpperCase().startsWith(tipo.toUpperCase() + " ")) {
            return rua;
        }
        return tipo + " " + rua;
    }
}
