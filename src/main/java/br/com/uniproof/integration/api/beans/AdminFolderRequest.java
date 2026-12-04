package br.com.uniproof.integration.api.beans;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of the admin folder routes. Creating needs {@code ownerType} ({@code Company} or
 * {@code User}), {@code ownerId} and {@code name}, plus {@code parentId} for a subfolder;
 * updating takes only {@code name} and {@code description}. The API clears the description
 * when it is left out of an update.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminFolderRequest {
    private String ownerType;
    private Long ownerId;
    private String parentId;
    private String name;
    private String description;
}
