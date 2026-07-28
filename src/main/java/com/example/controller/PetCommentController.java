package com.example.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.Result;
import com.example.mapper.AdoptionMapper;
import com.example.mapper.PetCommentMapper;
import com.example.mapper.PetMapper;
import com.example.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import com.example.model.Adoption;
import com.example.model.Pet;
import com.example.model.PetComment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/comments")
@Tag(name = "评论模块", description = "宠物评论留言功能")
public class PetCommentController {

    @Autowired
    private PetCommentMapper commentMapper;

    @Autowired
    private PetMapper petMapper;

    @Autowired
    private AdoptionMapper adoptionMapper;

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "获取所有评论（管理员分页）")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回分页评论列表（含宠物名称）")
    })
    public Result<Page<Map<String, Object>>> getAllComments(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "20") @RequestParam(defaultValue = "20") int pageSize) {
        Page<PetComment> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PetComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(PetComment::getCreateTime);
        Page<PetComment> commentPage = commentMapper.selectPage(page, wrapper);

        // 转换为带宠物名称的 Map 列表
        List<Map<String, Object>> records = new ArrayList<>();
        for (PetComment c : commentPage.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("petId", c.getPetId());
            item.put("username", c.getUsername());
            item.put("content", c.getContent());
            item.put("createTime", c.getCreateTime());
            Pet pet = petMapper.selectById(c.getPetId());
            item.put("petName", pet != null ? pet.getName() : "已删除");
            records.add(item);
        }

        Page<Map<String, Object>> resultPage = new Page<>(pageNum, pageSize, commentPage.getTotal());
        resultPage.setRecords(records);
        return Result.success(resultPage);
    }

    @DeleteMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "管理员删除评论")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "评论已删除"),
            @ApiResponse(responseCode = "500", description = "评论不存在")
    })
    public Result<String> adminDeleteComment(@Parameter(description = "评论 ID", example = "1") @PathVariable Integer id) {
        PetComment comment = commentMapper.selectById(id);
        if (comment == null) {
            return Result.error("评论不存在");
        }
        commentMapper.deleteById(id);
        return Result.success("评论已删除");
    }

    @GetMapping("/pet/{petId}")
    @Operation(summary = "获取宠物的所有评论")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回该宠物的所有评论")
    })
    public Result<List<Map<String, Object>>> getPetComments(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer petId) {
        LambdaQueryWrapper<PetComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PetComment::getPetId, petId).orderByDesc(PetComment::getCreateTime);
        List<PetComment> comments = commentMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (PetComment c : comments) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("username", c.getUsername());
            item.put("content", c.getContent());
            item.put("createTime", c.getCreateTime());
            result.add(item);
        }
        return Result.success(result);
    }

    @PostMapping("/pet/{petId}")
    @Operation(summary = "发表评论")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "评论成功"),
            @ApiResponse(responseCode = "500", description = "评论内容为空 / 超过500字")
    })
    public Result<String> addComment(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer petId,
                                     @RequestBody Map<String, String> data,
                                     HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        String content = data.get("content");

        if (content == null || content.trim().isEmpty()) {
            return Result.error("评论内容不能为空");
        }
        if (content.length() > 500) {
            return Result.error("评论内容不能超过500字");
        }

        PetComment comment = new PetComment();
        comment.setPetId(petId);
        comment.setUsername(username);
        comment.setContent(content.trim());
        commentMapper.insert(comment);

        // 若该宠物已被领养，通知领养人有新留言（自己留言不通知）
        try {
            LambdaQueryWrapper<Adoption> adoptWrapper = new LambdaQueryWrapper<>();
            adoptWrapper.eq(Adoption::getPetId, petId)
                        .eq(Adoption::getStatus, 1)
                        .orderByDesc(Adoption::getReviewTime)
                        .last("LIMIT 1");
            Adoption adoption = adoptionMapper.selectOne(adoptWrapper);
            if (adoption != null && !adoption.getApplicantUsername().equals(username)) {
                Pet pet = petMapper.selectById(petId);
                String petName = pet != null ? pet.getName() : "Pet#" + petId;
                notificationService.notifyPetComment(adoption.getApplicantUsername(), username, petName, petId);
            }
        } catch (Exception e) {
            // 通知失败不影响评论主流程
        }
        return Result.success("评论成功");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除自己的评论")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "评论已删除"),
            @ApiResponse(responseCode = "500", description = "评论不存在 / 只能删除自己的评论")
    })
    public Result<String> deleteComment(@Parameter(description = "评论 ID", example = "1") @PathVariable Integer id, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        PetComment comment = commentMapper.selectById(id);

        if (comment == null) {
            return Result.error("评论不存在");
        }
        if (!comment.getUsername().equals(username)) {
            return Result.error("只能删除自己的评论");
        }

        commentMapper.deleteById(id);
        return Result.success("评论已删除");
    }
}
