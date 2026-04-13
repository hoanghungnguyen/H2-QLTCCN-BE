package com.finance.quanlytccn.dto.response;

import com.finance.quanlytccn.domain.enums.CategoryType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CategoryResponse {
    private Long id;
    private String name;
    private CategoryType type;
    private String icon;
    private String color;
    private Boolean isSystem; // true if user_id is null
}
