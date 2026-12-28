package com.penuel.finance.category;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.penuel.finance.common.CurrentUserId;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@CurrentUserId Long userId, 
    @RequestBody @Valid CreateCategoryRequest request) {
        Category category = categoryService.create(userId, request.name(), request.monthlyBudget());
        return CategoryResponse.from(category);
    }

    @GetMapping("/{id}")
    public CategoryResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return CategoryResponse.from(categoryService.get(id, userId));
    }

    @GetMapping
    public List<CategoryResponse> list(@CurrentUserId Long userId) {
        return categoryService.listForUser(userId).stream().map(CategoryResponse::from).toList();
    }


    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rename(@CurrentUserId Long userId, @PathVariable Long id, 
    @RequestBody @Valid RenameCategoryRequest request) {
        categoryService.rename(id, userId, request.name());
    }

    @PutMapping("/{id}/budget")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setBudget(@CurrentUserId Long userId, @PathVariable Long id,
            @RequestBody @Valid SetBudgetRequest request) {
        categoryService.setBudget(id, userId, request.monthlyBudget());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long id) {
        categoryService.delete(id, userId);
    }

}

