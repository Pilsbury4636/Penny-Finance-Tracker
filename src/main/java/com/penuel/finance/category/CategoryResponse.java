package com.penuel.finance.category;

import java.math.BigDecimal;

public record CategoryResponse(Long id, String name, BigDecimal monthlyBudget) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getMonthlyBudget());
    }
}