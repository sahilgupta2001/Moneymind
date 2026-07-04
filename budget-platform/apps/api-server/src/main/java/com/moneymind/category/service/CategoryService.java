package com.moneymind.category.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.category.dto.CategoryRequest;
import com.moneymind.category.dto.CategoryResponse;
import com.moneymind.category.entity.Category;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(Long userId) {
        return categoryRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse get(Long userId, Long categoryId) {
        return CategoryResponse.from(findOwned(userId, categoryId));
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest request) {
        if (categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(userId, request.type(), request.name())) {
            throw new BusinessException("A category with this name already exists", HttpStatus.CONFLICT);
        }
        validateParent(userId, null, request);
        Category category = Category.builder()
                .userId(userId)
                .parentId(request.parentId())
                .name(request.name())
                .type(request.type())
                .color(request.color())
                .icon(request.icon())
                .gstRate(request.gstRate())
                .hsnSac(request.hsnSac())
                .deductionSection(request.deductionSection())
                .build();
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long userId, Long categoryId, CategoryRequest request) {
        Category category = findOwned(userId, categoryId);
        if (categoryRepository.existsByUserIdAndTypeAndNameIgnoreCaseAndIdNot(
                userId, request.type(), request.name(), categoryId)) {
            throw new BusinessException("A category with this name already exists", HttpStatus.CONFLICT);
        }
        if (category.getType() != request.type() && categoryRepository.existsByParentId(categoryId)) {
            throw new BusinessException("Cannot change the type of a category that has sub-categories", HttpStatus.CONFLICT);
        }
        validateParent(userId, categoryId, request);
        category.setName(request.name());
        category.setType(request.type());
        category.setParentId(request.parentId());
        category.setColor(request.color());
        category.setIcon(request.icon());
        category.setGstRate(request.gstRate());
        category.setHsnSac(request.hsnSac());
        category.setDeductionSection(request.deductionSection());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse setArchived(Long userId, Long categoryId, boolean archived) {
        Category category = findOwned(userId, categoryId);
        category.setArchived(archived);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void delete(Long userId, Long categoryId) {
        Category category = findOwned(userId, categoryId);
        if (categoryRepository.existsByParentId(categoryId)) {
            throw new BusinessException("Delete or reassign sub-categories first", HttpStatus.CONFLICT);
        }
        if (transactionRepository.existsByCategoryId(categoryId)) {
            throw new BusinessException(
                    "This category is used by transactions; archive it instead of deleting", HttpStatus.CONFLICT);
        }
        categoryRepository.delete(category);
    }

    private void validateParent(Long userId, Long categoryId, CategoryRequest request) {
        Long parentId = request.parentId();
        if (parentId == null) {
            return;
        }
        if (parentId.equals(categoryId)) {
            throw new BusinessException("A category cannot be its own parent", HttpStatus.BAD_REQUEST);
        }
        Category parent = categoryRepository.findByIdAndUserId(parentId, userId)
                .orElseThrow(() -> new BusinessException("Parent category not found", HttpStatus.BAD_REQUEST));
        if (parent.getType() != request.type()) {
            throw new BusinessException("Parent category must have the same type", HttpStatus.BAD_REQUEST);
        }
        if (parent.getParentId() != null) {
            throw new BusinessException("Categories can only be nested one level deep", HttpStatus.BAD_REQUEST);
        }
    }

    private Category findOwned(Long userId, Long categoryId) {
        return categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", categoryId));
    }
}
