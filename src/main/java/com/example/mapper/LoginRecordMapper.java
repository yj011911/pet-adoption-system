package com.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.model.LoginRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LoginRecordMapper extends BaseMapper<LoginRecord> {
}
