package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.evaluation.dto.CategoryRequest;
import com.evaluation.dto.CategoryResponse;
import com.evaluation.entity.Category;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Category CRUD (ADMIN only at the controller level).
 * Business rules:
 * - a category belongs to one term; names are unique within that term
 * - a category that already has applications cannot be deleted
 * - caps and weights are stored here in the DATABASE, never hard-coded
 */
@Service
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final EvaluationTermMapper termMapper;

    public CategoryService(CategoryMapper categoryMapper, EvaluationTermMapper termMapper) {
        this.categoryMapper = categoryMapper;
        this.termMapper = termMapper;
    }

    public List<CategoryResponse> list(Long termId) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSortOrder)
                .orderByAsc(Category::getId);
        if (termId != null) {
            wrapper.eq(Category::getTermId, termId);
        }
        List<Category> categories = categoryMapper.selectList(wrapper);
        if (categories.isEmpty()) {
            return List.of();
        }
        Set<Long> termIds = categories.stream()
                .map(Category::getTermId).collect(Collectors.toSet());
        Map<Long, EvaluationTerm> terms = termMapper.selectBatchIds(termIds).stream()
                .collect(Collectors.toMap(EvaluationTerm::getId, t -> t));
        return categories.stream()
                .map(c -> new CategoryResponse(c.getId(), c.getTermId(),
                        termLabel(terms.get(c.getTermId())),
                        c.getName(), c.getDescription(), c.getPointsCap(),
                        c.getWeight(), c.getSortOrder()))
                .toList();
    }

    public void create(CategoryRequest request) {
        requireTermExists(request.getTermId());
        ensureNameUnique(request.getName(), request.getTermId(), null);

        Category category = new Category();
        category.setTermId(request.getTermId());
        category.setName(request.getName());
        category.setDescription(request.getDescription());
        category.setPointsCap(request.getPointsCap());
        category.setWeight(request.getWeight());
        category.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        categoryMapper.insert(category);
    }

    public void update(Long id, CategoryRequest request) {
        getOrThrow(id);
        requireTermExists(request.getTermId());
        ensureNameUnique(request.getName(), request.getTermId(), id);

        // updateById skips nulls (e.g. an empty description) - set all columns.
        LambdaUpdateWrapper<Category> wrapper = new LambdaUpdateWrapper<Category>()
                .eq(Category::getId, id)
                .set(Category::getTermId, request.getTermId())
                .set(Category::getName, request.getName())
                .set(Category::getDescription, request.getDescription())
                .set(Category::getPointsCap, request.getPointsCap())
                .set(Category::getWeight, request.getWeight())
                .set(Category::getSortOrder, request.getSortOrder() == null ? 0 : request.getSortOrder());
        categoryMapper.update(null, wrapper);
    }

    public void delete(Long id) {
        getOrThrow(id);
        long applications = categoryMapper.countApplications(id);
        if (applications > 0) {
            throw new BusinessException(2304, "Cannot delete this category: applications use it");
        }
        categoryMapper.deleteById(id);
    }

    private Category getOrThrow(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(2302, "Category not found");
        }
        return category;
    }

    private void requireTermExists(Long termId) {
        if (termMapper.selectById(termId) == null) {
            throw new BusinessException(2303, "Evaluation term not found");
        }
    }

    private void ensureNameUnique(String name, Long termId, Long selfId) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<Category>()
                .eq(Category::getTermId, termId)
                .eq(Category::getName, name);
        if (selfId != null) {
            wrapper.ne(Category::getId, selfId);
        }
        if (categoryMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(2301, "A category with this name already exists in the term");
        }
    }

    private String termLabel(EvaluationTerm term) {
        return term == null ? null : term.getAcademicYear() + " semester " + term.getSemester();
    }
}
