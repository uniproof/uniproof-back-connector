package br.com.uniproof.integration.api.beans;

import lombok.Data;
import lombok.NoArgsConstructor;

/** The invoice address of a folder, as the admin folder routes return it. */
@Data
@NoArgsConstructor
public class AdminFolderAddress {
    private Long id;
    private String zipCode;
    private String address;
    private String number;
    private String district;
    private String complement;
    private String email;
    private City city;
    private String createdAt;
    private String updatedAt;
}
