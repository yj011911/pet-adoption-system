package com.example.controller;

import com.example.Result;
import com.example.model.Species;
import com.example.service.SpeciesService;
import com.example.service.OperationLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/species")
@Tag(name = "品种字典模块", description = "宠物品种的增删改查")
public class SpeciesController {

    @Autowired
    private SpeciesService speciesService;

    @Autowired
    private OperationLogService operationLogService;

    @GetMapping
    @Operation(summary = "获取所有品种")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回所有品种列表")
    })
    public Result<List<Species>> listAll() {
        return Result.success(speciesService.listAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "新增品种（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "添加成功"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Void> add(@RequestBody Species species, HttpServletRequest request) {
        speciesService.add(species);
        String operator = (String) request.getAttribute("username");
        operationLogService.log(operator, "ADD_SPECIES", "新增品种：" + species.getName());
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "更新品种（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "更新成功"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Void> update(@RequestBody Species species, HttpServletRequest request) {
        speciesService.update(species);
        String operator = (String) request.getAttribute("username");
        operationLogService.log(operator, "UPDATE_SPECIES", "更新品种 ID=" + species.getId());
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除品种（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "删除成功"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Void> delete(@Parameter(description = "品种 ID", example = "1") @PathVariable Integer id, HttpServletRequest request) {
        speciesService.delete(id);
        String operator = (String) request.getAttribute("username");
        operationLogService.log(operator, "DELETE_SPECIES", "删除品种 ID=" + id);
        return Result.success();
    }
}
