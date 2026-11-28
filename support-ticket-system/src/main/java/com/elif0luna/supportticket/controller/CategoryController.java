package com.elif0luna.supportticket.controller;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.dto.category.CategoryResponse;
import com.elif0luna.supportticket.dto.category.CreateCategoryRequest;
import com.elif0luna.supportticket.service.CategoryService;
import com.elif0luna.supportticket.util.ResponseUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import com.elif0luna.supportticket.dto.category.UpdateCategoryRequest;
import com.elif0luna.supportticket.dto.category.UpdateCategoryStatusRequest;



@RestController
@RequestMapping("/categories")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        super();
        this.categoryService = categoryService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(@Valid @RequestBody CreateCategoryRequest request){
        CategoryResponse response = categoryService.createCategory(request);
        return ResponseUtils.getResponse(HttpStatus.CREATED, "Category created successfully", response);

    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getAllCategories(){
        List<CategoryResponse> response = categoryService.getAllCategories();
        return ResponseUtils.getResponse(HttpStatus.OK, "Category fetched successfully", response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> getCategoryById(@PathVariable Long id){
        CategoryResponse response = categoryService.getCategoryById(id);
        return ResponseUtils.getResponse(HttpStatus.OK, "Category fetched successfully", response);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(@PathVariable Long id, @Valid @RequestBody UpdateCategoryRequest request){
        CategoryResponse response = categoryService.updateCategoryById(id, request);
        return ResponseUtils.getResponse(HttpStatus.OK, "Category updated successfully", response);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategoryStatus(@PathVariable Long id, @Valid @RequestBody UpdateCategoryStatusRequest request){
        CategoryResponse response = categoryService.updateCategoryStatusById(id, request);
        return ResponseUtils.getResponse(HttpStatus.OK, "Category updated successfully", response);
    }
}
