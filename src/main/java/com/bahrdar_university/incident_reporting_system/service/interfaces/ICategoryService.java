package com.bahrdar_university.incident_reporting_system.service.interfaces;

import com.bahrdar_university.incident_reporting_system.dto.CategoryDtos.CategoryDto;
import com.bahrdar_university.incident_reporting_system.dto.CategoryDtos.CategoryRequest;

import java.util.List;

public interface ICategoryService {
    List<CategoryDto> list(boolean includeInactive);
    CategoryDto create(CategoryRequest r);
    CategoryDto update(Long id, CategoryRequest r);
    void delete(Long id);
}
