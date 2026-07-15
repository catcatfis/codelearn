package com.cupk.codelearn.module.category.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cupk.codelearn.module.category.entity.CourseCategory;

import java.util.List;

public interface CourseCategoryService extends IService<CourseCategory> {

    /**
     * 获取所有分类，按排序号升序
     */
    List<CourseCategory> listAll();

    /**
     * 新增分类
     */
    CourseCategory add(String categoryName, Integer sortOrder);

    /**
     * 更新分类
     */
    CourseCategory update(CourseCategory category);

    /**
     * 删除分类
     */
    void delete(Long id);
}
