package com.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.model.HealthCheckup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;

@Mapper
public interface HealthCheckupMapper extends BaseMapper<HealthCheckup> {

    @Select("SELECT h.*, p.name as pet_name FROM health_checkups h " +
            "JOIN pets p ON h.pet_id = p.id " +
            "WHERE h.reminder_sent = 0 " +
            "AND h.next_date <= CURDATE() " +
            "AND p.deleted = 0")
    List<HealthCheckup> selectDueReminders();

    @Update("UPDATE health_checkups SET reminder_sent = 1 WHERE id = #{id}")
    int markReminderSent(@Param("id") Integer id);
}
