package br.com.uniproof.integration.api.service;

import br.com.uniproof.integration.api.beans.AdminFolder;
import br.com.uniproof.integration.api.beans.AdminFolderAddress;
import br.com.uniproof.integration.api.beans.AdminFolderAddressRequest;
import br.com.uniproof.integration.api.beans.AdminFolderRequest;
import br.com.uniproof.integration.api.client.UniproofAdminClient;
import br.com.uniproof.integration.api.config.UniproofApiConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Folders of any client through the admin routes ({@code /api/admin/folders}), so the service
 * user does not have to be a member of each client company. The calls go with the admin
 * company token ({@code uniproof.api.admin}); the API also requires the service user to be an
 * admin member of that company.
 */
@Service
public class UniproofApiAdminFolderService {

    public static final String OWNER_COMPANY = "Company";
    public static final String OWNER_USER = "User";

    /** Page size of {@link #listAllFolders}: the API default cap ({@code MAX_PAGE_SIZE}). */
    static final int PAGE_SIZE = 100;

    /** Stops a runaway listing (100 pages of 100 folders on one level). */
    static final int MAX_PAGES = 100;

    @Autowired
    UniproofAdminClient adminClient;

    @Autowired
    UniproofApiConfig apiConfig;

    /** One page of the folders of a level (root ones when {@code parentId} is null), by name. */
    public List<AdminFolder> listFolders(String ownerType, Long ownerId, String parentId, String name,
                                         Integer limit, Integer offset) {
        return adminClient.listFolders(ownerType, ownerId, parentId, name, limit, offset, adminToken());
    }

    /**
     * Every folder of one level of an owner, the root ones when {@code parentId} is null. Pages
     * until a short page, a page with nothing new or {@link #MAX_PAGES}.
     */
    public List<AdminFolder> listAllFolders(String ownerType, Long ownerId, String parentId) {
        List<AdminFolder> all = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            List<AdminFolder> folders = adminClient.listFolders(ownerType, ownerId, parentId, null,
                    PAGE_SIZE, page * PAGE_SIZE, adminToken());
            if (folders == null) {
                break;
            }
            boolean added = false;
            for (AdminFolder folder : folders) {
                if (seen.add(folder.getId())) {
                    all.add(folder);
                    added = true;
                }
            }
            if (folders.size() < PAGE_SIZE || !added) {
                break;
            }
        }
        return all;
    }

    /** The root folders of a company. */
    public List<AdminFolder> listCompanyRootFolders(Long companyId) {
        return listAllFolders(OWNER_COMPANY, companyId, null);
    }

    /** The folder with its owner, invoice address and subfolders. */
    public AdminFolder getFolder(String id) {
        return adminClient.getFolder(id, adminToken());
    }

    /** Creates a folder of the owner, at the root when {@code parentId} is null. */
    public AdminFolder createFolder(String ownerType, Long ownerId, String parentId, String name, String description) {
        AdminFolderRequest body = AdminFolderRequest.builder()
                .ownerType(ownerType)
                .ownerId(ownerId)
                .parentId(parentId)
                .name(name)
                .description(description)
                .build();
        return adminClient.createFolder(body, adminToken());
    }

    /** Creates a folder at the root of a company. */
    public AdminFolder createCompanyRootFolder(Long companyId, String name, String description) {
        return createFolder(OWNER_COMPANY, companyId, null, name, description);
    }

    /** Changes name and description; a null description clears it. */
    public AdminFolder updateFolder(String id, String name, String description) {
        AdminFolderRequest body = AdminFolderRequest.builder().name(name).description(description).build();
        return adminClient.updateFolder(id, body, adminToken());
    }

    public AdminFolderAddress createFolderAddress(String folderId, AdminFolderAddressRequest address) {
        return adminClient.createFolderAddress(folderId, address, adminToken());
    }

    public AdminFolderAddress updateFolderAddress(String folderId, Long addressId, AdminFolderAddressRequest address) {
        return adminClient.updateFolderAddress(folderId, addressId, address, adminToken());
    }

    /**
     * Creates the invoice address when the folder has none, otherwise replaces it. The folder
     * must come from {@link #getFolder}: the list and the update do not bring the address.
     */
    public AdminFolderAddress saveFolderAddress(AdminFolder folder, AdminFolderAddressRequest address) {
        AdminFolderAddress current = folder.getAddress();
        if (current == null || current.getId() == null) {
            return createFolderAddress(folder.getId(), address);
        }
        return updateFolderAddress(folder.getId(), current.getId(), address);
    }

    private String adminToken() {
        return apiConfig.getAdmin();
    }
}
