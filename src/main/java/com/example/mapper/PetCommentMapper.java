package com.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.model.PetComment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PetCommentMapper extends BaseMapper<PetComment> {
}
