package com.bahrdar_university.incident_reporting_system.service.impl;

import com.bahrdar_university.incident_reporting_system.dto.CategoryDtos.CategoryDto;
import com.bahrdar_university.incident_reporting_system.dto.CategoryDtos.CategoryRequest;
import com.bahrdar_university.incident_reporting_system.entity.IncidentCategory;
import com.bahrdar_university.incident_reporting_system.exception.ApiException;
import com.bahrdar_university.incident_reporting_system.repository.CategoryRepository;
import com.bahrdar_university.incident_reporting_system.repository.IncidentRepository;
import com.bahrdar_university.incident_reporting_system.service.interfaces.ICategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService implements ICategoryService {

    private final CategoryRepository categories;
    private final IncidentRepository incidents;

    public CategoryService(CategoryRepository categories, IncidentRepository incidents) {
        this.categories = categories;
        this.incidents = incidents;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> list(boolean includeInactive) {
        List<IncidentCategory> list = includeInactive ? categories.findAllByOrderByNameAsc()
                : categories.findByActiveTrueOrderByNameAsc();
        return list.stream().map(c -> toDto(c, includeInactive)).toList();
    }

    @Transactional
    public CategoryDto create(CategoryRequest r) {
        String name = r.name().trim();
        if (categories.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("A category with this name already exists.");
        }
        IncidentCategory c = new IncidentCategory();
        c.setName(name);
        c.setDescription(blankToNull(r.description()));
        c.setActive(r.active() == null || r.active());
        return toDto(categories.save(c), true);
    }

    @Transactional
    public CategoryDto update(Long id, CategoryRequest r) {
        IncidentCategory c = find(id);
        String name = r.name().trim();
        if (categories.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw ApiException.conflict("A category with this name already exists.");
        }
        c.setName(name);
        c.setDescription(blankToNull(r.description()));
        if (r.active() != null) {
            c.setActive(r.active());
        }
        return toDto(categories.save(c), true);
    }

    @Transactional
    public void delete(Long id) {
        IncidentCategory c = find(id);
        if (incidents.countByCategoryId(id) > 0) {
            throw ApiException.conflict("This category is used by existing incidents. Deactivate it instead.");
        }
        categories.delete(c);
    }

    private IncidentCategory find(Long id) {
        return categories.findById(id).orElseThrow(() -> ApiException.notFound("Category not found."));
    }

    private CategoryDto toDto(IncidentCategory c, boolean withCount) {
        return new CategoryDto(c.getId(), c.getName(), c.getDescription(), c.isActive(),
                withCount ? incidents.countByCategoryId(c.getId()) : 0);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
