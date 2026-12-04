package br.com.uniproof.integration.api.beans;

import lombok.Data;
import lombok.NoArgsConstructor;

/** The company or user that owns a folder, as the admin folder routes return it. */
@Data
@NoArgsConstructor
public class AdminFolderOwner {
    private Long id;
    private String type;
    private String name;
}
