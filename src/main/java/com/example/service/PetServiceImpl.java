package com.example.service;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.AdoptionMapper;
import com.example.mapper.FavoriteMapper;
import com.example.mapper.PetMapper;
import com.example.mapper.SpeciesMapper;
import com.example.mapper.UserMapper;
import com.example.model.Favorite;
import com.example.model.Species;
import jakarta.servlet.http.HttpServletResponse;
import com.example.model.Adoption;
import com.example.model.Pet;
import com.example.model.PetImage;
import com.example.model.User;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service // 标记为Service层组件
public class PetServiceImpl implements PetService {
    @Autowired
    private PetMapper petMapper;

    @Autowired
    private AdoptionMapper adoptionMapper;

    @Autowired
    private com.example.mapper.PetImageMapper petImageMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SpeciesMapper speciesMapper;

    @Autowired
    private EmailService emailService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private FavoriteMapper favoriteMapper;

    /** 全文搜索开关：true 时用 MySQL ngram 全文索引，关闭或关键词过短时回退 LIKE */
    @org.springframework.beans.factory.annotation.Value("${app.search.fulltext:false}")
    private boolean fulltextEnabled;

    /**
     * 宠物关键词搜索：优先走 MATCH(name, species) 全文索引（ngram 分词，最小 2 字），
     * 否则回退 name/species 双字段 LIKE
     */
    private void applyKeyword(LambdaQueryWrapper<Pet> wrapper, String keyword) {
        String kw = keyword.trim();
        if (fulltextEnabled && kw.codePointCount(0, kw.length()) >= 2) {
            wrapper.apply("MATCH(name, species) AGAINST({0})", kw);
        } else {
            wrapper.and(w -> w.like(Pet::getName, kw).or().like(Pet::getSpecies, kw));
        }
    }

    /**
     * 通知所有收藏该宠物的用户状态变化（排除触发人自己，失败不影响主流程）
     */
    private void notifyFavoriteUsers(Pet pet, String excludeUsername, String statusText) {
        try {
            LambdaQueryWrapper<Favorite> favWrapper = new LambdaQueryWrapper<>();
            favWrapper.eq(Favorite::getPetId, pet.getId());
            List<Favorite> favorites = favoriteMapper.selectList(favWrapper);
            for (Favorite favorite : favorites) {
                if (favorite.getUsername().equals(excludeUsername)) {
                    continue;
                }
                notificationService.notifyFavoritePetStatus(favorite.getUsername(), pet.getName(), pet.getId(), statusText);
            }
        } catch (Exception e) {
            // 通知失败不影响主流程
        }
    }

    // 实现分页查询
    @Override
    public Page<Pet> getPetsByPage(int pageNum, int pageSize){
        // 创建一个分页对象 第 pageNum 页，每页 pageSize 条数据
        Page<Pet> page =new Page<> ( pageNum, pageSize );

        // 调用 MP 的分页查询方法
        Page<Pet> result = petMapper.selectPage(page, null);
        populateSpeciesNames(result.getRecords());
        return result;
    }

    @Override
    public List<Pet> searchPets(String name, String healthStatus) {
        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<> ();

        // 1.如果名字不为空，则添加全文检索（名字+种类，回退模糊查询）
        if(name != null && !name.isEmpty ()){
            applyKeyword(wrapper, name);
        }

        // 2.如果健康状态不为空，则添加精确匹配
        if(healthStatus != null && !healthStatus.isEmpty()){
            wrapper.eq(Pet::getHealthStatus, healthStatus );
        }

        //3.按健康状态排序（优秀 > 良好 > 一般 > 较差）
        wrapper.last("ORDER BY FIELD(health_status, '优秀', '良好', '一般', '较差')");

        List<Pet> pets = petMapper.selectList(wrapper);
        populateSpeciesNames(pets);
        return pets;
    }

    @Override
    public List<Pet> advancedSearch(String name, String species, Integer minAge, Integer maxAge,
                                     String healthStatus, String sortBy) {
        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<>();

        if (name != null && !name.isEmpty()) {
            applyKeyword(wrapper, name);
        }
        if (species != null && !species.isEmpty()) {
            wrapper.eq(Pet::getSpecies, species);
        }
        if (minAge != null) {
            wrapper.ge(Pet::getAge, minAge);
        }
        if (maxAge != null) {
            wrapper.le(Pet::getAge, maxAge);
        }
        if (healthStatus != null && !healthStatus.isEmpty()) {
            wrapper.eq(Pet::getHealthStatus, healthStatus);
        }

        // 排序：健康状态使用 FIELD() 自定义顺序
        if ("health_desc".equals(sortBy)) {
            wrapper.last("ORDER BY FIELD(health_status, '优秀', '良好', '一般', '较差')");
        } else if ("health_asc".equals(sortBy)) {
            wrapper.last("ORDER BY FIELD(health_status, '较差', '一般', '良好', '优秀')");
        } else if ("age_desc".equals(sortBy)) {
            wrapper.orderByDesc(Pet::getAge);
        } else if ("age_asc".equals(sortBy)) {
            wrapper.orderByAsc(Pet::getAge);
        } else if ("name_asc".equals(sortBy)) {
            wrapper.orderByAsc(Pet::getName);
        } else {
            wrapper.orderByDesc(Pet::getId); // 默认按ID降序（最新添加的在前）
        }

        List<Pet> pets = petMapper.selectList(wrapper);
        populateSpeciesNames(pets);
        return pets;
    }

    @Override
    @Cacheable(value = "petSpeciesList", unless = "#result.isEmpty()")
    public List<Map<String, Object>> getSpeciesList() {
        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Pet::getSpecies)
               .isNotNull(Pet::getSpecies)
               .ne(Pet::getSpecies, "")
               .groupBy(Pet::getSpecies);
        List<Pet> pets = petMapper.selectList(wrapper);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Pet pet : pets) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", pet.getSpecies());
            result.add(item);
        }
        return result;
    }

    @Override
    public List<Pet> getAllPets(){
        List<Pet> pets = petMapper.selectList(null);
        populateSpeciesNames(pets);
        return pets;
    }

    @Override
    public Pet getPetById(Integer id){
        Pet pet = petMapper.selectById(id);
        if (pet != null) {
            populateSpeciesNames(java.util.Collections.singletonList(pet));
        }
        return pet;
    }

    @Override
    @CacheEvict(value = "petSpeciesList", allEntries = true)
    public void addPet(Pet pet) {
        // 业务逻辑：检查名字是否重复
        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<> ();
        wrapper.eq(Pet::getName,pet.getName ());
        if(petMapper.selectCount ( wrapper ) > 0 ){
            throw new IllegalArgumentException ("宠物名字已存在：" + pet.getName ());
        }
        petMapper.insert ( pet );
    }

    @Override
    @CacheEvict(value = "petSpeciesList", allEntries = true)
    public void updatePet(Pet pet) {
        petMapper.updateById ( pet );
    }

    @Override
    @CacheEvict(value = "petSpeciesList", allEntries = true)
    public void deletePet(Integer id) {
        petMapper.deleteById ( id );
    }

    /**
     *申请领养宠物
     *@param petId 宠物ID
     * @param username 申请人（从 Token 中获取）
     * @param applyReason 申请留言（可选）
     */
    @Override
    @Transactional
    public void applyForAdoption(Integer petId, String username, String applyReason){
        // 1.检查宠物是否存在
        Pet pet = petMapper.selectById(petId);
        if(pet == null){
            throw new IllegalArgumentException("宠物不存在！");
        }

        // 2.物理锁检查：宠物必须处于“可领养(0)”状态
        if (pet.getPetAdoptionStatus() != null && pet.getPetAdoptionStatus() != 0) {
            throw new IllegalArgumentException("该宠物已被领养或正在审核中，无法重复申请！");
        }

        // 3.兼容检查：该宠物是否已有待审核或已通过的领养申请
        LambdaQueryWrapper<Adoption> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.eq(Adoption::getPetId, petId)
                .in(Adoption::getStatus, 0, 1); // 待审核(0) 或 已通过(1)
        Long existCount = adoptionMapper.selectCount(existWrapper);
        if(existCount > 0){
            throw new IllegalArgumentException("该宠物已被领养或正在审核中，无法重复申请！");
        }

        // 4.检查当前用户是否已申请过该宠物（含被拒绝后的重新申请）
        LambdaQueryWrapper<Adoption> userWrapper = new LambdaQueryWrapper<>();
        userWrapper.eq(Adoption::getPetId, petId)
                .eq(Adoption::getApplicantUsername, username)
                .in(Adoption::getStatus, 0, 1);
        Long userCount = adoptionMapper.selectCount(userWrapper);
        if(userCount > 0){
            throw new IllegalArgumentException("您已经申请过该宠物，请勿重复申请！");
        }

        // 5.创建领养记录
        Adoption adoption = new Adoption();
        adoption.setPetId(petId);
        adoption.setApplicantUsername(username);
        adoption.setStatus(0); // 0-待审核
        adoption.setApplyReason(applyReason);
        adoptionMapper.insert(adoption);

        // 6.宠物锁定为“申请中”状态
        pet.setPetAdoptionStatus(1); // 1-申请中
        petMapper.updateById(pet);

        // 通知收藏者：该宠物已进入领养申请流程
        notifyFavoriteUsers(pet, username, "已被申请领养，正在审核中");

        // 通知所有管理员有新的领养申请
        try {
            List<User> admins = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, 1)
            );
            for (User admin : admins) {
                if (admin.getEmail() != null) {
                    emailService.sendTextMail(admin.getEmail(),
                        "🔔 新领养申请提醒",
                        "用户 " + username + " 对「" + pet.getName() + "」提交了领养申请，请登录系统审核。");
                }
            }
        } catch (Exception e) {
            // 邮件发送失败不影响申请流程
        }
    }

    /**
     * 管理员审核领养申请（状态机：仅待审核(0)可流转为 通过(1)/拒绝(2)）
     * 审核通过时自动拒绝同一宠物的其他待审核申请并通知申请人
     * @param adoptionId 申请ID
     * @param status 新状态（1-审核通过 2-审核未通过）
     * @param reviewer 审核人用户名
     * @param reviewComment 审核意见（可选）
     */
    @Override
    @Transactional
    public Adoption reviewAdoption(Integer adoptionId, Integer status, String reviewer, String reviewComment){
        if (status == null || (status != 1 && status != 2)) {
            throw new IllegalArgumentException("审核状态不合法，只能为 1-通过 或 2-拒绝！");
        }
        Adoption adoption = adoptionMapper.selectById ( adoptionId );
        if(adoption == null){
            throw new IllegalArgumentException("领养申请不存在！");
        }
        if (adoption.getStatus() != 0) {
            throw new IllegalArgumentException("该申请已处理（当前状态：" + adoptionStatusName(adoption.getStatus()) + "），不能重复审核！");
        }
        adoption.setStatus ( status );
        adoption.setReviewer ( reviewer );
        adoption.setReviewComment ( reviewComment );
        adoption.setReviewTime ( LocalDateTime.now() );
        adoptionMapper.updateById ( adoption );

        Pet pet = petMapper.selectById(adoption.getPetId());
        String petName = pet != null ? pet.getName() : "未知宠物";

        // 审核通过：同一宠物的其他待审核申请自动拒绝，形成闭环
        if (status == 1) {
            // 宠物锁定为“已领养”
            if (pet != null) {
                pet.setPetAdoptionStatus(2); // 2-已领养
                petMapper.updateById(pet);
                // 通知收藏者：该宠物已被正式领养
                notifyFavoriteUsers(pet, adoption.getApplicantUsername(), "已被正式领养");
            }
            LambdaQueryWrapper<Adoption> othersWrapper = new LambdaQueryWrapper<>();
            othersWrapper.eq(Adoption::getPetId, adoption.getPetId())
                         .eq(Adoption::getStatus, 0)
                         .ne(Adoption::getId, adoption.getId());
            List<Adoption> others = adoptionMapper.selectList(othersWrapper);
            for (Adoption other : others) {
                other.setStatus(2);
                other.setReviewer(reviewer);
                other.setReviewComment("很抱歉，该宠物已被其他申请人领养");
                other.setReviewTime(LocalDateTime.now());
                adoptionMapper.updateById(other);
                try {
                    notificationService.notifyAdoptionReview(other.getApplicantUsername(), petName, 2, other.getId());
                } catch (Exception e) {
                    // 通知失败不影响审核流程
                }
            }
        }

        // 审核拒绝：若该宠物已无其他活跃申请，释放物理锁回“可领养”
        if (status == 2 && pet != null) {
            releaseAdoptionLockIfIdle(pet);
        }

        // 发送邮件通知申请人
        try {
            User applicant = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, adoption.getApplicantUsername())
            );
            if (applicant != null && applicant.getEmail() != null) {
                emailService.sendHtmlMail(applicant.getEmail(),
                    "领养申请状态更新 - " + petName,
                    emailService.buildAdoptionStatusEmail(applicant.getUsername(), petName, status));
            }
        } catch (Exception e) {
            // 邮件发送失败不影响审核流程
        }

        return adoption;
    }

    /**
     * 用户取消自己的待审核领养申请（状态机：仅待审核(0)可流转为 已取消(3)）
     */
    @Override
    @Transactional
    public Adoption cancelAdoption(Integer adoptionId, String username) {
        Adoption adoption = adoptionMapper.selectById(adoptionId);
        if (adoption == null) {
            throw new IllegalArgumentException("领养申请不存在！");
        }
        if (!adoption.getApplicantUsername().equals(username)) {
            throw new IllegalArgumentException("只能取消自己的领养申请！");
        }
        if (adoption.getStatus() != 0) {
            throw new IllegalArgumentException("该申请已处理（当前状态：" + adoptionStatusName(adoption.getStatus()) + "），无法取消！");
        }
        adoption.setStatus(3);
        adoptionMapper.updateById(adoption);

        // 若该宠物已无其他活跃申请，释放物理锁回“可领养”
        Pet pet = petMapper.selectById(adoption.getPetId());
        if (pet != null) {
            releaseAdoptionLockIfIdle(pet);
        }
        return adoption;
    }

    /**
     * 若宠物已无待审核(0)/已通过(1)的领养申请，将物理锁释放回“可领养(0)”
     */
    private void releaseAdoptionLockIfIdle(Pet pet) {
        LambdaQueryWrapper<Adoption> activeWrapper = new LambdaQueryWrapper<>();
        activeWrapper.eq(Adoption::getPetId, pet.getId())
                     .in(Adoption::getStatus, 0, 1);
        Long activeCount = adoptionMapper.selectCount(activeWrapper);
        if (activeCount == 0) {
            pet.setPetAdoptionStatus(0); // 0-可领养
            petMapper.updateById(pet);
            // 通知收藏者：该宠物重新开放领养
            notifyFavoriteUsers(pet, null, "重新开放领养啦，手快有手慢无");
        }
    }

    /**
     * 领养状态码转中文名称
     */
    private String adoptionStatusName(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "待审核";
            case 1: return "已通过";
            case 2: return "已拒绝";
            case 3: return "已取消";
            default: return "未知";
        }
    }

    /**
     * 获取所有领养申请（仅限管理员）
     */
    @Override
    public List<Adoption> getAllAdoptions(){
        return adoptionMapper.selectList ( null );
    }

    /**
     * 查询当前用户的所有领养申请（附带宠物信息）
     */
    @Override
    public List<Map<String, Object>> getMyAdoptions(String username) {
        // 1. 查询该用户的所有领养申请，按创建时间倒序
        LambdaQueryWrapper<Adoption> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Adoption::getApplicantUsername, username)
               .orderByDesc(Adoption::getCreateTime);
        List<Adoption> adoptions = adoptionMapper.selectList(wrapper);

        // 2. 组装结果，附带宠物信息
        List<Map<String, Object>> result = new ArrayList<>();
        for (Adoption adoption : adoptions) {
            Map<String, Object> item = new HashMap<>();
            item.put("adoptionId", adoption.getId());
            item.put("petId", adoption.getPetId());
            item.put("status", adoption.getStatus());
            item.put("createTime", adoption.getCreateTime());
            item.put("applyReason", adoption.getApplyReason());
            item.put("reviewer", adoption.getReviewer());
            item.put("reviewComment", adoption.getReviewComment());
            item.put("reviewTime", adoption.getReviewTime());

            // 查询关联的宠物信息（宠物可能已被删除）
            Pet pet = petMapper.selectById(adoption.getPetId());
            if (pet != null) {
                populateSpeciesNames(java.util.Collections.singletonList(pet));
                item.put("petName", pet.getName());
                item.put("petSpecies", pet.getSpecies());
                item.put("petImage", pet.getImage());
                item.put("petGender", pet.getGender());
                item.put("petAge", pet.getAge());
            } else {
                item.put("petName", "已删除");
                item.put("petSpecies", "-");
                item.put("petImage", null);
                item.put("petGender", "-");
                item.put("petAge", "-");
            }
            result.add(item);
        }
        return result;
    }

    /**
     * 查询当前用户已成功领养的宠物列表（附带领养时间）
     */
    @Override
    public List<Map<String, Object>> getMyPets(String username) {
        // 1. 查询该用户已通过(1)的领养申请，按审核时间倒序
        LambdaQueryWrapper<Adoption> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Adoption::getApplicantUsername, username)
               .eq(Adoption::getStatus, 1)
               .orderByDesc(Adoption::getReviewTime);
        List<Adoption> adoptions = adoptionMapper.selectList(wrapper);

        // 2. 组装结果：完整宠物对象 + 领养信息（宠物可能已被删除，跳过）
        List<Map<String, Object>> result = new ArrayList<>();
        for (Adoption adoption : adoptions) {
            Pet pet = petMapper.selectById(adoption.getPetId());
            if (pet == null) {
                continue;
            }
            populateSpeciesNames(java.util.Collections.singletonList(pet));
            Map<String, Object> item = new HashMap<>();
            item.put("pet", pet);
            item.put("adoptionId", adoption.getId());
            item.put("applyTime", adoption.getCreateTime());
            item.put("adoptTime", adoption.getReviewTime());
            result.add(item);
        }
        return result;
    }

    /**
     * 管理员数据统计
     */
    @Override
    public Map<String, Object> getAdminStats() {
        Map<String, Object> stats = new HashMap<>();

        // 1. 宠物总数
        List<Pet> allPets = petMapper.selectList(null);
        stats.put("totalPets", allPets.size());

        // 2. 种类分布（直接从 pets.species 字段统计）
        Map<String, Long> speciesMap = new java.util.LinkedHashMap<>();
        for (Pet pet : allPets) {
            String speciesName = (pet.getSpecies() != null && !pet.getSpecies().isEmpty())
                    ? pet.getSpecies() : "其他";
            speciesMap.merge(speciesName, 1L, Long::sum);
        }
        List<Map<String, Object>> speciesDistribution = new ArrayList<>();
        for (Map.Entry<String, Long> entry : speciesMap.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("species", entry.getKey());
            item.put("count", entry.getValue());
            speciesDistribution.add(item);
        }
        // 按数量降序排列
        speciesDistribution.sort((a, b) -> Long.compare((Long) b.get("count"), (Long) a.get("count")));
        stats.put("speciesDistribution", speciesDistribution);

        // 3. 领养统计
        List<Adoption> allAdoptions = adoptionMapper.selectList(null);
        Map<String, Object> adoptionStats = new HashMap<>();
        adoptionStats.put("total", allAdoptions.size());
        adoptionStats.put("pending", allAdoptions.stream().filter(a -> a.getStatus() != null && a.getStatus() == 0).count());
        adoptionStats.put("approved", allAdoptions.stream().filter(a -> a.getStatus() != null && a.getStatus() == 1).count());
        adoptionStats.put("rejected", allAdoptions.stream().filter(a -> a.getStatus() != null && a.getStatus() == 2).count());
        stats.put("adoptionStats", adoptionStats);

        return stats;
    }

    /**
     * 导出宠物和领养数据到 Excel
     */
    @Override
    public void exportToExcel(HttpServletResponse response) {
        try (Workbook workbook = new XSSFWorkbook()) {
            // ===== 表头样式 =====
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 12);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            // ===== Sheet 1: 宠物列表 =====
            Sheet petSheet = workbook.createSheet("宠物列表");
            String[] petHeaders = {"ID", "名字", "种类", "性别", "健康状态", "年龄", "图片路径"};
            Row petHeaderRow = petSheet.createRow(0);
            for (int i = 0; i < petHeaders.length; i++) {
                Cell cell = petHeaderRow.createCell(i);
                cell.setCellValue(petHeaders[i]);
                cell.setCellStyle(headerStyle);
                petSheet.setColumnWidth(i, 5000);
            }

            List<Pet> allPets = petMapper.selectList(null);
            populateSpeciesNames(allPets);
            for (int i = 0; i < allPets.size(); i++) {
                Pet pet = allPets.get(i);
                Row row = petSheet.createRow(i + 1);
                row.createCell(0).setCellValue(pet.getId());
                row.createCell(1).setCellValue(pet.getName() != null ? pet.getName() : "");
                row.createCell(2).setCellValue(pet.getSpecies() != null ? pet.getSpecies() : "");
                row.createCell(3).setCellValue(pet.getGender() != null ? pet.getGender() : "");
                row.createCell(4).setCellValue(pet.getHealthStatus() != null ? pet.getHealthStatus() : "");
                row.createCell(5).setCellValue(pet.getAge());
                row.createCell(6).setCellValue(pet.getImage() != null ? pet.getImage() : "");
            }

            // ===== Sheet 2: 领养记录 =====
            Sheet adoptionSheet = workbook.createSheet("领养记录");
            String[] adoptHeaders = {"ID", "宠物ID", "宠物名字", "申请人", "状态", "申请时间"};
            Row adoptHeaderRow = adoptionSheet.createRow(0);
            for (int i = 0; i < adoptHeaders.length; i++) {
                Cell cell = adoptHeaderRow.createCell(i);
                cell.setCellValue(adoptHeaders[i]);
                cell.setCellStyle(headerStyle);
                adoptionSheet.setColumnWidth(i, 5000);
            }

            List<Adoption> allAdoptions = adoptionMapper.selectList(null);
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String[] statusNames = {"待审核", "已通过", "已拒绝"};

            for (int i = 0; i < allAdoptions.size(); i++) {
                Adoption adoption = allAdoptions.get(i);
                Row row = adoptionSheet.createRow(i + 1);
                row.createCell(0).setCellValue(adoption.getId());
                row.createCell(1).setCellValue(adoption.getPetId());

                Pet pet = petMapper.selectById(adoption.getPetId());
                row.createCell(2).setCellValue(pet != null ? pet.getName() : "已删除");
                row.createCell(3).setCellValue(adoption.getApplicantUsername() != null ? adoption.getApplicantUsername() : "");

                int status = adoption.getStatus() != null ? adoption.getStatus() : 0;
                row.createCell(4).setCellValue(status >= 0 && status < statusNames.length ? statusNames[status] : "未知");
                row.createCell(5).setCellValue(adoption.getCreateTime() != null ? adoption.getCreateTime().format(dtf) : "");
            }

            // ===== 输出到响应 =====
            String fileName = URLEncoder.encode("宠物管理系统数据.xlsx", StandardCharsets.UTF_8);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=" + fileName);

            try (OutputStream out = response.getOutputStream()) {
                workbook.write(out);
                out.flush();
            }
        } catch (Exception e) {
            throw new RuntimeException("导出 Excel 失败：" + e.getMessage(), e);
        }
    }

    @Override
    public List<Pet> getDeletedPets() {
        List<Pet> pets = petMapper.selectDeletedList();
        populateSpeciesNames(pets);
        return pets;
    }

    @Override
    public void restorePet(Integer id) {
        int rows = petMapper.restoreById(id);
        if (rows == 0) {
            throw new IllegalArgumentException("宠物不存在或未被删除");
        }
    }

    @Override
    public void permanentDeletePet(Integer id) {
        int rows = petMapper.physicalDeleteById(id);
        if (rows == 0) {
            throw new IllegalArgumentException("宠物不存在或未被删除");
        }
    }

    @Override
    public List<PetImage> getPetImages(Integer petId) {
        LambdaQueryWrapper<PetImage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PetImage::getPetId, petId)
               .orderByAsc(PetImage::getSortOrder);
        return petImageMapper.selectList(wrapper);
    }

    @Override
    public PetImage addPetImage(Integer petId, String imageUrl) {
        // 获取当前最大排序号
        LambdaQueryWrapper<PetImage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PetImage::getPetId, petId)
               .orderByDesc(PetImage::getSortOrder)
               .last("LIMIT 1");
        PetImage lastImage = petImageMapper.selectOne(wrapper);
        int nextSort = (lastImage != null && lastImage.getSortOrder() != null) ? lastImage.getSortOrder() + 1 : 0;

        PetImage petImage = new PetImage();
        petImage.setPetId(petId);
        petImage.setImageUrl(imageUrl);
        petImage.setSortOrder(nextSort);
        petImageMapper.insert(petImage);
        return petImage;
    }

    @Override
    public void removePetImage(Integer imageId) {
        petImageMapper.deleteById(imageId);
    }

    @Override
    public Map<Integer, Integer> getAdoptionStatuses() {
        // 查询所有待审核(0)和已通过(1)的领养记录
        LambdaQueryWrapper<Adoption> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Adoption::getStatus, 0, 1);
        List<Adoption> adoptions = adoptionMapper.selectList(wrapper);

        Map<Integer, Integer> statusMap = new HashMap<>();
        for (Adoption a : adoptions) {
            // 如果有多个申请，优先保留已通过的(1)
            Integer existing = statusMap.get(a.getPetId());
            if (existing == null || a.getStatus() > existing) {
                statusMap.put(a.getPetId(), a.getStatus());
            }
        }
        return statusMap;
    }

    @Override
    public List<Map<String, Object>> getAdoptionTimeline(Integer adoptionId, String username) {
        Adoption adoption = adoptionMapper.selectById(adoptionId);
        if (adoption == null) {
            throw new IllegalArgumentException("领养申请不存在");
        }
        // 只能查看自己的领养申请
        if (!adoption.getApplicantUsername().equals(username)) {
            throw new IllegalArgumentException("无权查看此领养申请");
        }

        Pet pet = petMapper.selectById(adoption.getPetId());
        String petName = (pet != null) ? pet.getName() : "已删除的宠物";

        List<Map<String, Object>> timeline = new ArrayList<>();

        // 第一步：提交申请
        Map<String, Object> step1 = new HashMap<>();
        step1.put("step", "提交申请");
        step1.put("description", "您提交了领养「" + petName + "」的申请");
        step1.put("time", adoption.getCreateTime());
        step1.put("completed", true);
        timeline.add(step1);

        // 第二步：管理员审核 / 用户取消
        Map<String, Object> step2 = new HashMap<>();
        if (adoption.getStatus() == 3) {
            step2.put("step", "已取消");
            step2.put("description", "您已取消该领养申请");
            step2.put("time", null);
            step2.put("completed", true);
        } else {
            step2.put("step", "管理员审核");
            if (adoption.getStatus() == 0) {
                step2.put("description", "等待管理员审核中...");
                step2.put("time", null);
                step2.put("completed", false);
            } else {
                String desc = adoption.getStatus() == 1 ? "管理员已通过您的领养申请" : "管理员拒绝了您的领养申请";
                if (adoption.getReviewComment() != null && !adoption.getReviewComment().isEmpty()) {
                    desc += "（审核意见：" + adoption.getReviewComment() + "）";
                }
                step2.put("description", desc);
                step2.put("time", adoption.getReviewTime());
                step2.put("completed", true);
            }
        }
        timeline.add(step2);

        // 第三步：领养完成（仅通过时显示）
        if (adoption.getStatus() == 1) {
            Map<String, Object> step3 = new HashMap<>();
            step3.put("step", "领养完成");
            step3.put("description", "恭喜！您已成功领养「" + petName + "」");
            step3.put("time", adoption.getReviewTime());
            step3.put("completed", true);
            timeline.add(step3);
        }

        return timeline;
    }

    @Override
    public int batchDeletePets(List<Integer> ids) {
        return petMapper.deleteBatchIds(ids);
    }

    @Override
    @Transactional
    public int batchReviewAdoptions(List<Integer> ids, Integer status, String reviewer) {
        // 逐条走单条审核状态机（含通过后自动拒绝同宠物其他申请），跳过已处理的申请
        int count = 0;
        for (Integer id : ids) {
            try {
                reviewAdoption(id, status, reviewer, null);
                count++;
            } catch (IllegalArgumentException e) {
                // 已处理/不存在的申请跳过，不中断批量流程
            }
        }
        return count;
    }

    /**
     * 历史方法：曾经根据 speciesId 从 species_dict 查询名称。
     * 现在 species 直接存储为文本字段，无需额外填充。
     */
    private void populateSpeciesNames(List<Pet> pets) {
        // no-op: species 已作为文本字段持久化在 pets 表中
    }

}
