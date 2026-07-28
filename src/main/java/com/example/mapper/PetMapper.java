package com.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.model.Pet;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface PetMapper extends BaseMapper<Pet> {

    @Select("SELECT * FROM pets WHERE deleted = 1 ORDER BY id DESC")
    List<Pet> selectDeletedList();

    @Update("UPDATE pets SET deleted = 0 WHERE id = #{id} AND deleted = 1")
    int restoreById(@Param("id") Integer id);

    @Delete("DELETE FROM pets WHERE id = #{id} AND deleted = 1")
    int physicalDeleteById(@Param("id") Integer id);
}
