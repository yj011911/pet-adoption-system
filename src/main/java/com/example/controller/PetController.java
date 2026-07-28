package com.example.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.security.JwtUtil;
import com.example.Result;
import com.example.service.NotificationService;
import com.example.service.PetService;
import com.example.service.OperationLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import com.example.model.Adoption;
import com.example.model.OperationLog;
import com.example.model.Pet;
import com.example.model.PetImage;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.PathVariable;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

//import java.util.Arrays;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/pets") // 统一的路径前缀
@Tag(name = "宠物管理模块", description = "负责宠物的增删改查及搜索")
public class PetController {
    // 模拟数据库里的数据
//    private static final List<Pet> PET_DB = Arrays.asList(
//            new Pet(1,"Buddy",90),
//            new Pet(2,"Kitty",75),
//            new Pet(3,"Charlie",85),
//            new Pet(4,"Angel",95)
//    );

    @Autowired
    private PetService petService; //注入Service

    @Autowired
    private JwtUtil jwtUtil; // 注入 JWT 工具类

    @Autowired
    private OperationLogService operationLogService;

    @Autowired
    private NotificationService notificationService;

    @Value ( "${upload.path}" )
    private String uploadPath;

    //========================== 管理员接口（必须放在前面） ==========================

    @GetMapping("/admin/adoptions")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "获取所有领养申请（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回所有领养申请列表"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<List<Adoption>> getAllAdoptions(){
        return Result.success(petService.getAllAdoptions ());
    }

    @GetMapping("/admin/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "管理员数据统计")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回宠物总数、种类分布、领养统计"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Map<String, Object>> getAdminStats(){
        return Result.success(petService.getAdminStats());
    }

    @GetMapping("/admin/export")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "导出数据到 Excel（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回 Excel 文件流"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public void exportData(HttpServletResponse response, HttpServletRequest request) {
        String operator = (String) request.getAttribute("username");
        operationLogService.log(operator, "EXPORT_DATA", "导出宠物和领养数据");
        petService.exportToExcel(response);
    }

    @GetMapping("/admin/logs")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "查看操作日志（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回分页操作日志"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Page<OperationLog>> getOperationLogs(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(operationLogService.getLogsByPage(pageNum, pageSize));
    }

    @GetMapping("/admin/recycle-bin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "查看回收站（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回回收站中的宠物列表"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<List<Pet>> getDeletedPets() {
        return Result.success(petService.getDeletedPets());
    }

    @PutMapping("/admin/recycle-bin/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "恢复已删除的宠物（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "宠物已恢复"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "宠物不存在或未被删除")
    })
    public Result<String> restorePet(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer id, HttpServletRequest request) {
        try {
            petService.restorePet(id);
            Pet pet = petService.getPetById(id);
            String petName = (pet != null) ? pet.getName() : "ID=" + id;
            String operator = (String) request.getAttribute("username");
            operationLogService.log(operator, "RESTORE_PET", "恢复宠物：" + petName);
            return Result.success("宠物已恢复：" + petName);
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/admin/recycle-bin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "永久删除宠物（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "宠物已永久删除"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "业务错误（如记录不存在）")
    })
    public Result<String> permanentDeletePet(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer id, HttpServletRequest request) {
        try {
            petService.permanentDeletePet(id);
            String operator = (String) request.getAttribute("username");
            operationLogService.log(operator, "PERMANENT_DELETE_PET", "永久删除宠物 ID=" + id);
            return Result.success("宠物已永久删除");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/admin/adoptions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "处理领养申请（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "领养申请已审核"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "领养申请不存在")
    })
    public Result<Adoption> reviewAdoption(@Parameter(description = "申请 ID", example = "1") @PathVariable Integer id, @RequestBody Map<String, Object> data, HttpServletRequest request){
        Integer status = (data.get("status") instanceof Number) ? ((Number) data.get("status")).intValue() : null;
        String comment = (String) data.get("comment");
        String operator = (String) request.getAttribute("username");
        Adoption updateAdoption = petService.reviewAdoption ( id, status, operator, comment );
        // 通知用户审核结果
        Pet pet = petService.getPetById(updateAdoption.getPetId());
        String petName = (pet != null) ? pet.getName() : "ID:" + updateAdoption.getPetId();
        notificationService.notifyAdoptionReview(updateAdoption.getApplicantUsername(), petName, status, id);
        String statusName = (status == 1) ? "通过" : "拒绝";
        operationLogService.log(operator, "REVIEW_ADOPTION", "审核领养申请 #" + id + "：" + statusName);
        return Result.success(updateAdoption);
    }

    @PostMapping("/upload")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "上传宠物图片（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "上传成功，返回图片路径"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "上传失败（文件过大/格式不支持）")
    })
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file){
        if (file.isEmpty()) {
            return Result.error("请选择要上传的图片");
        }

        // 1. 文件大小限制（5MB）
        long maxSize = 5 * 1024 * 1024;
        if (file.getSize() > maxSize) {
            return Result.error("文件大小不能超过 5MB");
        }

        // 2. MIME 类型白名单校验
        String contentType = file.getContentType();
        List<String> allowedTypes = List.of(
                "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"
        );
        if (contentType == null || !allowedTypes.contains(contentType.toLowerCase())) {
            return Result.error("仅支持 JPG、PNG、GIF、WEBP 格式的图片");
        }

        // 3. 扩展名校验（防止路径穿越，只允许安全的图片扩展名）
        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
        }
        List<String> allowedExts = List.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
        if (!allowedExts.contains(ext)) {
            return Result.error("文件扩展名不合法");
        }

        // 4. 文件头魔数校验（防止伪造扩展名的恶意文件）
        try {
            byte[] header = new byte[8];
            file.getInputStream().read(header);
            if (!isImageMagicBytes(header)) {
                return Result.error("文件内容与图片格式不匹配");
            }
        } catch (IOException e) {
            return Result.error("文件读取失败");
        }

        // 5. 生成安全的随机文件名（UUID），避免使用原始文件名
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;

        File destDir = new File(uploadPath);
        if (!destDir.exists()) {
            destDir.mkdirs();
        }

        try {
            file.transferTo(new File(destDir.getAbsolutePath() + File.separator + fileName));
        } catch (IOException e) {
            return Result.error("文件上传失败：" + e.getMessage());
        }

        String imageUrl = "/images/" + fileName;
        return Result.success(imageUrl);
    }

    /**
     * 校验文件头魔数是否为图片格式
     */
    private boolean isImageMagicBytes(byte[] header) {
        if (header.length < 4) return false;
        // JPEG: FF D8 FF
        if (header[0] == (byte) 0xFF && header[1] == (byte) 0xD8 && header[2] == (byte) 0xFF) return true;
        // PNG: 89 50 4E 47
        if (header[0] == (byte) 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47) return true;
        // GIF: 47 49 46 38
        if (header[0] == 0x47 && header[1] == 0x49 && header[2] == 0x46 && header[3] == 0x38) return true;
        // WEBP: 52 49 46 46 ... 57 45 42 50
        if (header[0] == 0x52 && header[1] == 0x49 && header[2] == 0x46 && header[3] == 0x46) return true;
        return false;
    }

    @PostMapping("/admin/batch-delete")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "批量删除宠物")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "批量删除成功，返回删除数量"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "业务错误（如记录不存在）")
    })
    public Result<String> batchDeletePets(@RequestBody List<Integer> ids, HttpServletRequest request) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的宠物");
        }
        int count = petService.batchDeletePets(ids);
        String operator = (String) request.getAttribute("username");
        operationLogService.log(operator, "BATCH_DELETE_PETS", "批量删除宠物，数量：" + count + "，IDs：" + ids);
        return Result.success("成功删除 " + count + " 只宠物");
    }

    @PostMapping("/admin/batch-review")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "批量审核领养申请")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "批量审核成功，返回审核数量"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "业务错误（如记录不存在）")
    })
    public Result<String> batchReviewAdoptions(@RequestBody Map<String, Object> data, HttpServletRequest request) {
        @SuppressWarnings("unchecked")
        List<Number> rawIds = (List<Number>) data.get("ids");
        Integer status = (Integer) data.get("status");
        if (rawIds == null || rawIds.isEmpty()) {
            return Result.error("请选择要审核的申请");
        }
        if (status == null || (status != 1 && status != 2)) {
            return Result.error("审核状态不合法");
        }
        List<Integer> ids = rawIds.stream().map(Number::intValue).collect(java.util.stream.Collectors.toList());
        String operator = (String) request.getAttribute("username");
        int count = petService.batchReviewAdoptions(ids, status, operator);
        String statusName = (status == 1) ? "通过" : "拒绝";
        operationLogService.log(operator, "BATCH_REVIEW_ADOPTIONS", "批量" + statusName + "领养申请，数量：" + count);
        return Result.success("成功" + statusName + " " + count + " 条申请");
    }



    // ============================== 用户接口（必须放在最后） ==========================
    // 新增：添加一直新宠物
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "添加新宠物")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "添加成功"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "宠物名字已存在")
    })
    public Result<Void> addPet(@RequestBody @Valid Pet pet, HttpServletRequest request){
        petService.addPet (pet);
        String operator = (String) request.getAttribute("username");
        operationLogService.log(operator, "ADD_PET", "添加宠物：" + pet.getName());
        return Result.success();
    }

    // 根据 ID 删除宠物
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除宠物")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "删除成功（软删除）"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "业务错误（如记录不存在）")
    })
    public Result<Void> deletePet(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer id, HttpServletRequest request) {
        Pet pet = petService.getPetById(id);
        petService.deletePet ( id );
        String operator = (String) request.getAttribute("username");
        String petName = (pet != null) ? pet.getName() : "ID=" + id;
        operationLogService.log(operator, "DELETE_PET", "删除宠物：" + petName);
        return Result.success();
    }

    // 更新宠物信息
    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "更新宠物信息")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "更新成功"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "业务错误（如记录不存在）")
    })
    public Result<Void> updatePet(@RequestBody Pet pet, HttpServletRequest request){
        petService.updatePet (pet);
        String operator = (String) request.getAttribute("username");
        operationLogService.log(operator, "EDIT_PET", "编辑宠物：" + pet.getName());
        return Result.success();
    }

    @GetMapping("/list")
    @Operation(summary = "获取所有宠物")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回所有宠物列表"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<List<Pet>> getAllPets(){
        // selectList(null) 表示查询所有，不添加任何条件
        return Result.success(petService.getAllPets ());

//        return PET_DB;
    }

    // 新增：根据 ID 查询单个宠物
    @GetMapping("/{id}")
    @Operation(summary = "根据 ID 查询宠物")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回宠物详情"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "500", description = "查无此宠")
    })
    public Result<Pet> getPetById(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer id){
        // selectById 会自动去数据库查ID
        Pet pet = petService.getPetById ( id );
        if(pet != null){
            return Result.success(pet);
        }else{
            return Result.error("查无此宠，ID：" +  id);
        }

        // 使用 Stream API 快速查找
//        return PET_DB.stream()
//                .filter(pet -> pet.getId().equals(id))
//                .findFirst()
//                .orElse(null);
    }

    @GetMapping("/page")
    @Operation(summary = "分页查询")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回分页宠物列表"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Page<Pet>> getPetsByPage(@Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum, @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "2") int pageSize ){
        return Result.success(petService.getPetsByPage ( pageNum, pageSize));
    }

    @GetMapping("/search")
    @Operation(summary = "搜索")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回搜索结果"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<List<Pet>> searchPets(@Parameter(description = "宠物名字（模糊搜索）") @RequestParam(required = false) String name, @Parameter(description = "健康状态：优秀/良好/一般/较差") @RequestParam(required = false) String healthStatus){
        return Result.success(petService.searchPets ( name, healthStatus));
    }

    @GetMapping("/search/advanced")
    @Operation(summary = "增强搜索（多条件筛选+排序）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回多条件筛选结果"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<List<Pet>> advancedSearch(
            @Parameter(description = "宠物名字（模糊搜索）") @RequestParam(required = false) String name,
            @Parameter(description = "品种名称") @RequestParam(required = false) String species,
            @Parameter(description = "最小年龄") @RequestParam(required = false) Integer minAge,
            @Parameter(description = "最大年龄") @RequestParam(required = false) Integer maxAge,
            @Parameter(description = "健康状态：优秀/良好/一般/较差") @RequestParam(required = false) String healthStatus,
            @Parameter(description = "排序方式：health_desc / health_asc / age_desc / age_asc / name_asc") @RequestParam(required = false, defaultValue = "") String sortBy) {
        return Result.success(petService.advancedSearch(name, species, minAge, maxAge, healthStatus, sortBy));
    }

    @GetMapping("/species")
    @Operation(summary = "获取所有宠物品种")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回所有品种列表（含 ID、名称、分类）"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<List<Map<String, Object>>> getSpeciesList() {
        return Result.success(petService.getSpeciesList());
    }

    @GetMapping("/{id}/images")
    @Operation(summary = "获取宠物的所有图片")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回宠物的所有图片"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<List<PetImage>> getPetImages(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer id) {
        return Result.success(petService.getPetImages(id));
    }

    @PostMapping("/{id}/images")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "添加宠物图片")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "添加图片成功"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "业务错误（如记录不存在）")
    })
    public Result<PetImage> addPetImage(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer id, @RequestBody Map<String, String> data) {
        String imageUrl = data.get("imageUrl");
        if (imageUrl == null || imageUrl.isEmpty()) {
            return Result.error("图片路径不能为空");
        }
        return Result.success(petService.addPetImage(id, imageUrl));
    }

    @DeleteMapping("/images/{imageId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除宠物图片")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "删除图片成功"),
        @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
        @ApiResponse(responseCode = "500", description = "业务错误（如记录不存在）")
    })
    public Result<String> removePetImage(@Parameter(description = "图片 ID", example = "1") @PathVariable Integer imageId) {
        petService.removePetImage(imageId);
        return Result.success("图片已删除");
    }

    @PostMapping("/{id}/apply")
    @Operation(summary = "申请领养宠物")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "申请成功"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "500", description = "宠物不存在/已被领养/已申请过")
    })
    public Result<Void> applyAdoption(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer id,
                                      @RequestBody(required = false) Map<String, String> body,
                                      HttpServletRequest request) {
        // 从请求属性中获取用户名 （需要在拦截器里把解析出的 username 存进去）
        String username = (String) request.getAttribute("username");
        String applyReason = (body != null) ? body.get("reason") : null;
        petService.applyForAdoption ( id, username, applyReason );
        // 获取宠物名称用于通知
        Pet pet = petService.getPetById(id);
        String petName = (pet != null) ? pet.getName() : "ID:" + id;
        notificationService.notifyNewAdoption(username, petName, null);
        return Result.success();
    }

    @GetMapping("/my-adoptions")
    @Operation(summary = "查询我的领养申请")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回我的领养申请列表（含宠物信息）"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<List<Map<String, Object>>> getMyAdoptions(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(petService.getMyAdoptions(username));
    }

    @GetMapping("/my-pets")
    @Operation(summary = "查询我已领养的宠物")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回我已成功领养的宠物列表（含领养时间）"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期")
    })
    public Result<List<Map<String, Object>>> getMyPets(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(petService.getMyPets(username));
    }

    @PutMapping("/my-adoptions/{id}/cancel")
    @Operation(summary = "取消我的领养申请（仅待审核状态可取消）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "取消成功"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "500", description = "申请不存在/非本人申请/已处理")
    })
    public Result<Adoption> cancelAdoption(@Parameter(description = "申请 ID", example = "1") @PathVariable Integer id, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Adoption adoption = petService.cancelAdoption(id, username);
        operationLogService.log(username, "CANCEL_ADOPTION", "取消领养申请 #" + id);
        return Result.success(adoption);
    }

    @GetMapping("/adoption-statuses")
    @Operation(summary = "获取所有宠物的领养状态")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回宠物ID到领养状态的映射"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Map<Integer, Integer>> getAdoptionStatuses() {
        return Result.success(petService.getAdoptionStatuses());
    }

    @GetMapping("/my-adoptions/{id}/timeline")
    @Operation(summary = "获取领养申请的时间线进度")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回领养申请的时间线步骤"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "500", description = "无权查看此领养申请")
    })
    public Result<List<Map<String, Object>>> getAdoptionTimeline(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer id, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(petService.getAdoptionTimeline(id, username));
    }

}
