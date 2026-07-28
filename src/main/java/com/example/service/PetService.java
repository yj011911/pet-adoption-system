package com.example.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import com.example.model.Adoption;
import com.example.model.Pet;
import com.example.model.PetImage;
import java.util.List;
import java.util.Map;

public interface PetService {
    // 新增分页查询方法
    Page<Pet> getPetsByPage(int pageNum,int pageSize);

    // 新增查询宠物方法（条件查询）
    List<Pet> searchPets(String name, String healthStatus);

    /**
     * 增强搜索：支持种类、年龄范围、健康状态、排序
     */
    List<Pet> advancedSearch(String name, String species, Integer minAge, Integer maxAge,
                             String healthStatus, String sortBy);

    /**
     * 获取所有宠物品种（从 pets 表去重查询）
     */
    List<Map<String, Object>> getSpeciesList();
    List<Pet> getAllPets();
    Pet getPetById(Integer id);
    void addPet(Pet pet);
    void updatePet(Pet pet);
    void deletePet(Integer id);

    void applyForAdoption(Integer petId, String username, String applyReason);

    Adoption reviewAdoption(Integer adoptionId, Integer status, String reviewer, String reviewComment);

    /**
     * 用户取消自己的待审核领养申请
     */
    Adoption cancelAdoption(Integer adoptionId, String username);

    List<Adoption> getAllAdoptions();

    /**
     * 查询当前用户的所有领养申请（附带宠物信息）
     */
    List<Map<String, Object>> getMyAdoptions(String username);

    /**
     * 查询当前用户已成功领养的宠物列表（附带领养时间）
     */
    List<Map<String, Object>> getMyPets(String username);

    /**
     * 管理员数据统计
     */
    Map<String, Object> getAdminStats();

    /**
     * 导出宠物和领养数据到 Excel
     */
    void exportToExcel(HttpServletResponse response);

    /**
     * 获取已软删除的宠物列表（回收站）
     */
    List<Pet> getDeletedPets();

    /**
     * 恢复已删除的宠物
     */
    void restorePet(Integer id);

    /**
     * 永久删除宠物（物理删除）
     */
    void permanentDeletePet(Integer id);

    /**
     * 获取宠物的所有图片
     */
    java.util.List<PetImage> getPetImages(Integer petId);

    /**
     * 添加宠物图片
     */
    PetImage addPetImage(Integer petId, String imageUrl);

    /**
     * 删除宠物图片
     */
    void removePetImage(Integer imageId);

    /**
     * 获取所有宠物的领养状态（petId -> status: 0待审核 1已通过）
     * 仅返回有待审核或已通过领养的宠物
     */
    Map<Integer, Integer> getAdoptionStatuses();

    /**
     * 获取领养申请的时间线进度
     */
    List<Map<String, Object>> getAdoptionTimeline(Integer adoptionId, String username);

    /**
     * 批量删除宠物（软删除）
     */
    int batchDeletePets(List<Integer> ids);

    /**
     * 批量审核领养申请（逐条走状态机，返回实际审核成功数）
     */
    int batchReviewAdoptions(List<Integer> ids, Integer status, String reviewer);
}
