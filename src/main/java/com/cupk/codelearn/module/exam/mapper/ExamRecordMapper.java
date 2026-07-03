package com.cupk.codelearn.module.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cupk.codelearn.module.exam.entity.ExamRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 考试记录 Mapper
 */
@Mapper
public interface ExamRecordMapper extends BaseMapper<ExamRecord> {
}
