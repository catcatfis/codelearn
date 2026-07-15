package com.cupk.codelearn.module.category.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.module.category.entity.CourseCategory;
import com.cupk.codelearn.module.category.mapper.CourseCategoryMapper;
import com.cupk.codelearn.module.category.service.CourseCategoryService;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseCategoryServiceImpl extends ServiceImpl<CourseCategoryMapper, CourseCategory>
        implements CourseCategoryService {

    private final CourseMapper courseMapper;

    @Override
    public List<CourseCategory> listAll() {
        return list(new LambdaQueryWrapper<CourseCategory>()
                .orderByAsc(CourseCategory::getSortOrder));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseCategory add(String categoryName, Integer sortOrder) {
        CourseCategory category = new CourseCategory();
        category.setCategoryName(categoryName);
        category.setSortOrder(sortOrder != null ? sortOrder : 0);
        save(category);
        return category;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseCategory update(CourseCategory category) {
        CourseCategory existing = getById(category.getId());
        if (existing == null) {
            throw new RuntimeException("分类不存在");
        }
        String oldName = existing.getCategoryName();
        existing.setCategoryName(category.getCategoryName());
        existing.setSortOrder(category.getSortOrder() != null ? category.getSortOrder() : existing.getSortOrder());
        updateById(existing);

        // 同步更新所有使用该分类名称的课程
        if (!oldName.equals(category.getCategoryName())) {
            List<Course> courses = courseMapper.selectList(
                    new LambdaQueryWrapper<Course>().eq(Course::getCategory, oldName));
            for (Course c : courses) {
                c.setCategory(category.getCategoryName());
                courseMapper.updateById(c);
            }
        }
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        CourseCategory category = getById(id);
        if (category == null) {
            throw new RuntimeException("分类不存在");
        }
        // 检查是否有课程使用该分类
        long count = courseMapper.selectCount(
                new LambdaQueryWrapper<Course>().eq(Course::getCategory, category.getCategoryName()));
        if (count > 0) {
            throw new RuntimeException("该分类下有 " + count + " 门课程，无法删除");
        }
        removeById(id);
    }
}
