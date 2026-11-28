package com.elif0luna.supportticket.mapper;

import org.springframework.stereotype.Component;
import com.elif0luna.supportticket.model.Category;
import com.elif0luna.supportticket.dto.category.CategoryResponse;
import com.elif0luna.supportticket.dto.category.CreateCategoryRequest;
import com.elif0luna.supportticket.dto.category.UpdateCategoryRequest;
import com.elif0luna.supportticket.dto.category.UpdateCategoryStatusRequest;

@Component 
public class CategoryMapper {
    public CategoryResponse toResponse(Category category) {
        CategoryResponse response = new CategoryResponse();
        response.setId(category.getId());
        response.setName(category.getName());
        response.setActive(category.getActive());
        return response;
    }
    public Category toEntity(CreateCategoryRequest request) {
        Category category = new Category();
        category.setName(request.getName());
        return category;
    }
    public void toEntity(Category category, UpdateCategoryRequest request) {
        category.setName(request.getName());
    }
    public void toEntity(Category category, UpdateCategoryStatusRequest request) {
        category.setActive(request.getStatus());
    }
}
