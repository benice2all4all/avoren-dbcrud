package com.avoren.ddl.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.avoren.ddl.DdlImportJob;
import com.avoren.ddl.DdlImportRequest;
import com.avoren.ddl.service.DdlImportService;

@RestController
@RequestMapping("/api/admin/ddl-imports")
@PreAuthorize("@authorizationService.canAccessAdminApi(authentication)")
public class DdlImportController {

    private final DdlImportService ddlImportService;

    public DdlImportController(DdlImportService ddlImportService) {
        this.ddlImportService = ddlImportService;
    }

    @GetMapping
    public List<DdlImportJob> jobs() {
        return ddlImportService.jobs();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DdlImportJob submit(@RequestBody DdlImportRequest request) {
        return ddlImportService.submit(request);
    }
}
