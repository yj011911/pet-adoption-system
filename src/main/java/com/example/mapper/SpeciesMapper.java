package com.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.model.Species;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SpeciesMapper extends BaseMapper<Species> {
}
