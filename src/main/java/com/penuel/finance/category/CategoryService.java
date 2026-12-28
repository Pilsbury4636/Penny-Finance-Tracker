package com.penuel.finance.category;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.NotFoundException;
import com.penuel.finance.transactions.TransactionRepository;
import com.penuel.finance.users.User;
import com.penuel.finance.users.UserRepository;

@Service
public class CategoryService {

    private final UserRepository users;
    private final CategoryRepository categories;
    private final TransactionRepository transactions;

    public CategoryService(UserRepository users, CategoryRepository categories, TransactionRepository transactions) {
        this.users = users;
        this.categories = categories;
        this.transactions = transactions;
    }

    @Transactional(readOnly = true)
    public List<Category> listForUser(Long userId) {
        if (!users.existsById(userId)) {
            throw new NotFoundException("User not found");
        }
        return categories.findByUserIdOrderByNameAsc(userId);
    }

    @Transactional(readOnly = true)
    public Category get(Long id, Long userId) {
        return categories.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Category not found"));
    }

    @Transactional
    public Category create(Long userId, String name, BigDecimal monthlyBudget) {
        User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        String trimmedName = name != null ? name.trim() : null;
        if (trimmedName == null || trimmedName.isEmpty()) {
            throw new IllegalArgumentException("Category name is required");
        }
        if (categories.existsByUserIdAndNameIgnoreCase(userId, trimmedName)) {
            throw new ConflictException("You already have a category named " + trimmedName);
        }
        return categories.save(new Category(user, trimmedName, monthlyBudget));
    }

    @Transactional
    public void rename(Long id, Long userId, String newName) {
        Category category = get(id, userId);
        String trimmedName = newName != null ? newName.trim() : null;
        if (trimmedName == null || trimmedName.isEmpty()) {
            throw new IllegalArgumentException("Category name is required");
        }
        categories.findByUserIdAndNameIgnoreCase(userId, trimmedName)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ConflictException("You already have a category named " + trimmedName);
                });
        category.setName(trimmedName);
    }

    /** Null takes the budget away. */
    @Transactional
    public void setBudget(Long id, Long userId, BigDecimal monthlyBudget) {
        get(id, userId).setMonthlyBudget(monthlyBudget);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Category category = get(id, userId);
        if (transactions.existsByCategoryId(id)) {
            throw new ConflictException("Category is used by transactions");
        }
        categories.delete(category);
    }
}