package com.finance.quanlytccn.service;

import com.finance.quanlytccn.domain.entity.Category;
import com.finance.quanlytccn.domain.entity.User;
import com.finance.quanlytccn.domain.enums.CategoryType;
import com.finance.quanlytccn.dto.request.CategoryRequest;
import com.finance.quanlytccn.dto.response.CategoryResponse;
import com.finance.quanlytccn.repository.CategoryRepository;
import com.finance.quanlytccn.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Tài khoản không tồn tại"));
    }

    public List<CategoryResponse> getAllMyCategories() {
        User user = getCurrentUser();
        List<Category> categories = categoryRepository.findByUserIdOrSystemDefaults(user.getId());
        return categories.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<CategoryResponse> getMyCategoriesByType(CategoryType type) {
        User user = getCurrentUser();
        List<Category> categories = categoryRepository.findByUserIdOrSystemDefaults(user.getId());
        return categories.stream()
                .filter(cat -> cat.getType() == type)
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        User user = getCurrentUser();
        
        Category category = new Category();
        category.setUser(user);
        category.setName(request.getName());
        category.setType(request.getType());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());

        Category savedCategory = categoryRepository.save(category);
        return mapToResponse(savedCategory);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = getCategoryByIdAndOwnership(id);

        category.setName(request.getName());
        category.setType(request.getType());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());

        Category updatedCategory = categoryRepository.save(category);
        return mapToResponse(updatedCategory);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = getCategoryByIdAndOwnership(id);
        categoryRepository.delete(category);
    }

    private Category getCategoryByIdAndOwnership(Long categoryId) {
        User user = getCurrentUser();
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy danh mục"));
        
        if (category.getUser() == null || !category.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Bạn không có quyền sửa/xóa danh mục mặc định của hệ thống");
        }
        return category;
    }

    private CategoryResponse mapToResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .type(category.getType())
                .icon(category.getIcon())
                .color(category.getColor())
                .isSystem(category.getUser() == null)
                .build();
    }
}
