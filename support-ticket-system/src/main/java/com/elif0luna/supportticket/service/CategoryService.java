package com.elif0luna.supportticket.service;

import com.elif0luna.supportticket.dto.category.CreateCategoryRequest;
import com.elif0luna.supportticket.dto.category.CategoryResponse;
import java.util.List;
import com.elif0luna.supportticket.dto.category.UpdateCategoryRequest;
import com.elif0luna.supportticket.dto.category.UpdateCategoryStatusRequest;

public interface CategoryService {
    CategoryResponse createCategory(CreateCategoryRequest request);
    List<CategoryResponse> getAllCategories();
    CategoryResponse getCategoryById(Long id);
    CategoryResponse updateCategoryById(Long id, UpdateCategoryRequest request);
    CategoryResponse updateCategoryStatusById(Long id, UpdateCategoryStatusRequest request);
}
