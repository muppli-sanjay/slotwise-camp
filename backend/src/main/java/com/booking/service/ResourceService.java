package com.booking.service;

import com.booking.dto.CreateResourceRequest;
import com.booking.exception.NotFoundException;
import com.booking.model.Resource;
import com.booking.repository.ResourceRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ResourceService {

    private final ResourceRepository resourceRepository;

    public ResourceService(ResourceRepository resourceRepository) {
        this.resourceRepository = resourceRepository;
    }

    public List<Resource> findAll(boolean activeOnly) {
        return activeOnly ? resourceRepository.findAllActive() : resourceRepository.findAll();
    }

    public Resource getById(int resourceId) {
        return resourceRepository.findById(resourceId)
                .orElseThrow(() -> new NotFoundException("Resource " + resourceId + " not found"));
    }

    public Resource create(CreateResourceRequest request) {
        boolean active = request.active() == null || request.active();
        return resourceRepository.insert(new Resource(0, request.name().trim(), request.type(), request.capacity(), active));
    }

    public Resource setActive(int resourceId, boolean active) {
        if (!resourceRepository.setActive(resourceId, active)) {
            throw new NotFoundException("Resource " + resourceId + " not found");
        }
        return getById(resourceId);
    }
}