package com.booking.controller;

import com.booking.dto.CreateResourceRequest;
import com.booking.dto.UpdateStatusRequest;
import com.booking.model.Resource;
import com.booking.service.ResourceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @GetMapping
    public List<Resource> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return resourceService.findAll(activeOnly);
    }

    @GetMapping("/{id}")
    public Resource get(@PathVariable int id) {
        return resourceService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Resource create(@Valid @RequestBody CreateResourceRequest request) {
        return resourceService.create(request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Resource updateStatus(@PathVariable int id,@Valid @RequestBody UpdateStatusRequest request) {
        return resourceService.setActive(id, request.active());
    }
}