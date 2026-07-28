package com.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.model.Vaccination;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface VaccinationMapper extends BaseMapper<Vaccination> {

    @Select("SELECT v.*, p.name as pet_name FROM vaccinations v " +
            "JOIN pets p ON v.pet_id = p.id " +
            "WHERE v.next_date IS NOT NULL " +
            "AND v.next_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 7 DAY) " +
            "AND p.deleted = 0")
    List<Vaccination> selectExpiringSoon();
}
