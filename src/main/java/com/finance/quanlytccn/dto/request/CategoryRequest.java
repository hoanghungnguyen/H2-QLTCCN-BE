package com.finance.quanlytccn.dto.request;

import com.finance.quanlytccn.domain.enums.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CategoryRequest {
    @NotBlank(message = "Tên danh mục không được để trống")
    private String name;

    @NotNull(message = "Loại danh mục không được để trống")
    private CategoryType type;

    private String icon;

    private String color;
}
