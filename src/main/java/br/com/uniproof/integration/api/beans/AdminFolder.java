package br.com.uniproof.integration.api.beans;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * A client folder as the admin routes ({@code /api/admin/folders}) return it. {@code owner},
 * {@code address} and {@code children} come only when reading one folder; the list and the
 * update bring the folder fields alone.
 */
@Data
@NoArgsConstructor
public class AdminFolder {
    private String id;
    private Long sequentialId;
    private String ownerType;
    private Long ownerId;
    private String parentId;
    private String name;
    private String description;
    private AdminFolderOwner owner;
    private AdminFolderAddress address;
    private List<AdminFolder> children;
    private String createdAt;
    private String updatedAt;
}
