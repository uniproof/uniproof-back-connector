package br.com.uniproof.integration.api.client;

import br.com.uniproof.integration.api.beans.AdminFolder;
import br.com.uniproof.integration.api.beans.AdminFolderAddress;
import br.com.uniproof.integration.api.beans.AdminFolderAddressRequest;
import br.com.uniproof.integration.api.beans.AdminFolderRequest;
import br.com.uniproof.integration.api.beans.Blockchain;
import br.com.uniproof.integration.api.beans.Waf;
import br.com.uniproof.integration.api.config.UniproofClientConfig;
import feign.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@FeignClient(name = "admin", url = "${uniproof.api.restUrl}", configuration = UniproofClientConfig.class)
public interface UniproofAdminClient {

    @PostMapping(value = "/api/admin/ips", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Waf> attachIpsToWaf(
            @RequestBody Waf body,
            @RequestHeader("X-Company-Token") String notaryToken);


    @RequestMapping(method = RequestMethod.GET, value = "/api/blockchain/pendent?limit={limit}")
    List<Blockchain> getLotItemsToRegister(
            @RequestHeader("X-Company-Token") String notaryToken,
            @PathVariable("limit") Integer limit
    );

    @RequestMapping(method = RequestMethod.GET, value = "/api/blockchain/confirm?limit={limit}")
    List<Blockchain> getLotItemsToConfirm(
            @RequestHeader("X-Company-Token") String notaryToken,
            @PathVariable("limit") Integer limit
    );

    @RequestMapping(method = RequestMethod.GET, value = "/api/blockchain/registered?limit={limit}")
    List<Blockchain> getLotItemsToRecheck(
            @RequestHeader("X-Company-Token") String notaryToken,
            @PathVariable("limit") Integer limit
    );


    @RequestMapping(method = RequestMethod.PUT, value = "/api/blockchain/{lotItemId}")
    Response putLotItemBlockchainData(
            @PathVariable("lotItemId") String lotItemId,
            @RequestBody() Blockchain blockchain,
            @RequestHeader("X-Company-Token") String notaryToken
    );

    /**
     * Folders of one level, ordered by name: the root ones when {@code parentId} is null. Every
     * filter is optional; the API caps {@code limit} at its page size (100 by default) and uses
     * 10 when it is missing.
     */
    @GetMapping(value = "/api/admin/folders", produces = MediaType.APPLICATION_JSON_VALUE)
    List<AdminFolder> listFolders(
            @RequestParam(value = "ownerType", required = false) String ownerType,
            @RequestParam(value = "ownerId", required = false) Long ownerId,
            @RequestParam(value = "parentId", required = false) String parentId,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "limit", required = false) Integer limit,
            @RequestParam(value = "offset", required = false) Integer offset,
            @RequestHeader("X-Company-Token") String adminToken);

    /** One folder with its owner, its invoice address and its subfolders. */
    @GetMapping(value = "/api/admin/folders/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    AdminFolder getFolder(
            @PathVariable("id") String id,
            @RequestHeader("X-Company-Token") String adminToken);

    @PostMapping(value = "/api/admin/folders", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    AdminFolder createFolder(
            @RequestBody AdminFolderRequest body,
            @RequestHeader("X-Company-Token") String adminToken);

    @PutMapping(value = "/api/admin/folders/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    AdminFolder updateFolder(
            @PathVariable("id") String id,
            @RequestBody AdminFolderRequest body,
            @RequestHeader("X-Company-Token") String adminToken);

    /** Creates the invoice address of a folder that has none (422 when it already has one). */
    @PostMapping(value = "/api/admin/folders/{id}/address", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    AdminFolderAddress createFolderAddress(
            @PathVariable("id") String id,
            @RequestBody AdminFolderAddressRequest body,
            @RequestHeader("X-Company-Token") String adminToken);

    /** Replaces every field of the invoice address of a folder. */
    @PutMapping(value = "/api/admin/folders/{id}/address/{addressId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    AdminFolderAddress updateFolderAddress(
            @PathVariable("id") String id,
            @PathVariable("addressId") Long addressId,
            @RequestBody AdminFolderAddressRequest body,
            @RequestHeader("X-Company-Token") String adminToken);

}
