package com.elif0luna.supportticket.service.impl;

import com.elif0luna.supportticket.dto.category.CreateCategoryRequest;
import com.elif0luna.supportticket.dto.category.CategoryResponse;
import com.elif0luna.supportticket.service.CategoryService;
import org.springframework.stereotype.Service;
import com.elif0luna.supportticket.repository.CategoryRepository;
import com.elif0luna.supportticket.exception.CategoryAlreadyExistsException;
import com.elif0luna.supportticket.model.Category;
import com.elif0luna.supportticket.exception.ResourceNotFoundException;
import java.util.List;
import com.elif0luna.supportticket.dto.category.UpdateCategoryRequest;
import com.elif0luna.supportticket.dto.category.UpdateCategoryStatusRequest;
import com.elif0luna.supportticket.mapper.CategoryMapper;


@Service
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public CategoryServiceImpl(CategoryRepository categoryRepository, CategoryMapper categoryMapper) {
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
    }

    private Category findCategoryOrThrow(Long id){
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    @Override
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        request.setName(request.getName().trim());
        if(categoryRepository.existsByNameIgnoreCase(request.getName())) {
            throw new CategoryAlreadyExistsException("Category already exists with name: " + request.getName());
        }
        Category category = categoryMapper.toEntity(request);
        Category savedCategory = categoryRepository.save(category);
        return categoryMapper.toResponse(savedCategory);
    }

    @Override
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(category -> categoryMapper.toResponse(category))
                .toList();
    }

    @Override
    public CategoryResponse getCategoryById(Long id) {
        Category category = findCategoryOrThrow(id);
        return categoryMapper.toResponse(category);
    }

    @Override
    public CategoryResponse updateCategoryById(Long id, UpdateCategoryRequest request) {
        Category category = findCategoryOrThrow(id);
        request.setName(request.getName().trim());
        if(!category.getName().equalsIgnoreCase(request.getName()) && categoryRepository.existsByNameIgnoreCase(request.getName())) {
            throw new CategoryAlreadyExistsException("Category already exists with name: " + request.getName());
        }
        categoryMapper.toEntity(category, request);
        Category updatedCategory = categoryRepository.save(category);
        return categoryMapper.toResponse(updatedCategory);
    }

    @Override
    public CategoryResponse updateCategoryStatusById(Long id, UpdateCategoryStatusRequest request) {
        Category category = findCategoryOrThrow(id);
        categoryMapper.toEntity(category, request);
        Category updatedCategory = categoryRepository.save(category);
        return categoryMapper.toResponse(updatedCategory);
    }

    
}
