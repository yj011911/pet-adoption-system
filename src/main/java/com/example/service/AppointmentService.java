package com.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.AppointmentMapper;
import com.example.mapper.PetMapper;
import com.example.model.Appointment;
import com.example.model.Pet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 到店看宠预约服务
 * 状态机：0-待确认 → 1-已确认 / 2-已拒绝；0/1 可被用户取消为 3-已取消
 */
@Service
public class AppointmentService {

    @Autowired
    private AppointmentMapper appointmentMapper;

    @Autowired
    private PetMapper petMapper;

    @Autowired
    private NotificationService notificationService;

    /**
     * 用户发起看宠预约
     */
    @Transactional
    public Appointment createAppointment(String username, Integer petId, LocalDate visitDate,
                                         String timeSlot, String phone, String remark) {
        Pet pet = petMapper.selectById(petId);
        if (pet == null) {
            throw new IllegalArgumentException("宠物不存在！");
        }
        if (pet.getPetAdoptionStatus() != null && pet.getPetAdoptionStatus() == 2) {
            throw new IllegalArgumentException("该宠物已被领养，无法预约看宠！");
        }
        if (visitDate == null) {
            throw new IllegalArgumentException("请选择预约日期！");
        }
        if (visitDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("预约日期不能早于今天！");
        }
        if (timeSlot == null || timeSlot.trim().isEmpty()) {
            throw new IllegalArgumentException("请选择预约时间段！");
        }

        // 同一用户对同一宠物只允许一个进行中（待确认/已确认）的预约
        LambdaQueryWrapper<Appointment> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.eq(Appointment::getPetId, petId)
                .eq(Appointment::getUsername, username)
                .in(Appointment::getStatus, 0, 1);
        if (appointmentMapper.selectCount(existWrapper) > 0) {
            throw new IllegalArgumentException("您已预约过该宠物，请勿重复预约！");
        }

        Appointment appointment = new Appointment();
        appointment.setPetId(petId);
        appointment.setUsername(username);
        appointment.setVisitDate(visitDate);
        appointment.setTimeSlot(timeSlot.trim());
        appointment.setPhone(phone);
        appointment.setRemark(remark);
        appointment.setStatus(0);
        appointment.setCreateTime(LocalDateTime.now());
        appointmentMapper.insert(appointment);

        // 通知管理员有新预约
        try {
            notificationService.notifyNewAppointment(username, pet.getName(), appointment.getId());
        } catch (Exception e) {
            // 通知失败不影响预约流程
        }
        return appointment;
    }

    /**
     * 用户取消自己的预约（待确认/已确认均可取消）
     */
    @Transactional
    public Appointment cancelAppointment(Integer id, String username) {
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) {
            throw new IllegalArgumentException("预约记录不存在！");
        }
        if (!appointment.getUsername().equals(username)) {
            throw new IllegalArgumentException("只能取消自己的预约！");
        }
        if (appointment.getStatus() != 0 && appointment.getStatus() != 1) {
            throw new IllegalArgumentException("该预约已处理（当前状态：" + statusName(appointment.getStatus()) + "），无法取消！");
        }
        appointment.setStatus(3);
        appointmentMapper.updateById(appointment);
        return appointment;
    }

    /**
     * 管理员处理预约（状态机：仅待确认(0)可流转为 已确认(1)/已拒绝(2)）
     */
    @Transactional
    public Appointment reviewAppointment(Integer id, Integer status, String reviewer, String reviewComment) {
        if (status == null || (status != 1 && status != 2)) {
            throw new IllegalArgumentException("处理状态不合法，只能为 1-确认 或 2-拒绝！");
        }
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) {
            throw new IllegalArgumentException("预约记录不存在！");
        }
        if (appointment.getStatus() != 0) {
            throw new IllegalArgumentException("该预约已处理（当前状态：" + statusName(appointment.getStatus()) + "），不能重复处理！");
        }
        appointment.setStatus(status);
        appointment.setReviewer(reviewer);
        appointment.setReviewComment(reviewComment);
        appointment.setReviewTime(LocalDateTime.now());
        appointmentMapper.updateById(appointment);

        // 通知预约人处理结果
        Pet pet = petMapper.selectById(appointment.getPetId());
        String petName = pet != null ? pet.getName() : "未知宠物";
        try {
            notificationService.notifyAppointmentReview(appointment.getUsername(), petName, status, appointment.getId());
        } catch (Exception e) {
            // 通知失败不影响处理流程
        }
        return appointment;
    }

    /**
     * 查询当前用户的所有预约（附带宠物信息）
     */
    public List<Map<String, Object>> getMyAppointments(String username) {
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Appointment::getUsername, username)
               .orderByDesc(Appointment::getCreateTime);
        return buildItems(appointmentMapper.selectList(wrapper));
    }

    /**
     * 管理员分页查询所有预约（可按状态筛选，附带宠物信息）
     */
    public Page<Map<String, Object>> getAdminAppointments(int pageNum, int pageSize, Integer status) {
        Page<Appointment> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Appointment::getStatus, status);
        }
        // 待确认优先，其余按创建时间倒序
        wrapper.last("ORDER BY (status = 0) DESC, create_time DESC");
        Page<Appointment> appointmentPage = appointmentMapper.selectPage(page, wrapper);

        Page<Map<String, Object>> resultPage = new Page<>(pageNum, pageSize, appointmentPage.getTotal());
        resultPage.setRecords(buildItems(appointmentPage.getRecords()));
        return resultPage;
    }

    /**
     * 待确认预约数量（管理端角标）
     */
    public Long countPending() {
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Appointment::getStatus, 0);
        return appointmentMapper.selectCount(wrapper);
    }

    /**
     * 组装预约展示数据：附带宠物名称/种类/图片（宠物可能已被删除）
     */
    private List<Map<String, Object>> buildItems(List<Appointment> appointments) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Appointment a : appointments) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", a.getId());
            item.put("petId", a.getPetId());
            item.put("username", a.getUsername());
            item.put("visitDate", a.getVisitDate() != null ? a.getVisitDate().toString() : null);
            item.put("timeSlot", a.getTimeSlot());
            item.put("phone", a.getPhone());
            item.put("remark", a.getRemark());
            item.put("status", a.getStatus());
            item.put("reviewer", a.getReviewer());
            item.put("reviewComment", a.getReviewComment());
            item.put("reviewTime", a.getReviewTime());
            item.put("createTime", a.getCreateTime());

            Pet pet = petMapper.selectById(a.getPetId());
            if (pet != null) {
                item.put("petName", pet.getName());
                item.put("petSpecies", pet.getSpecies());
                item.put("petImage", pet.getImage());
            } else {
                item.put("petName", "已删除");
                item.put("petSpecies", "-");
                item.put("petImage", null);
            }
            result.add(item);
        }
        return result;
    }

    /**
     * 预约状态码转中文名称
     */
    private String statusName(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "待确认";
            case 1: return "已确认";
            case 2: return "已拒绝";
            case 3: return "已取消";
            default: return "未知";
        }
    }
}
