package br.com.uniproof.integration.api.beans;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Invoice address of a folder for the admin routes. Every field but {@code complement} and
 * {@code email} is required; {@code zipCode} has 8 digits without a mask and {@code cityId} is
 * the IBGE code, which the API checks against the zip code. An update replaces every field.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminFolderAddressRequest {
    private Long cityId;
    private String zipCode;
    private String address;
    private String number;
    private String district;
    private String complement;
    private String email;
}
