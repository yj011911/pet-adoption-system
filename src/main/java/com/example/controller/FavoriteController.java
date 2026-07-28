package com.example.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.Result;
import com.example.mapper.FavoriteMapper;
import com.example.service.PetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import com.example.model.Favorite;
import com.example.model.Pet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/favorites")
@Tag(name = "收藏模块", description = "用户收藏宠物功能")
public class FavoriteController {

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private PetService petService;

    @PostMapping("/{petId}")
    @Operation(summary = "收藏/取消收藏宠物（切换）")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回 {favorited: true/false}")
    })
    public Result<Map<String, Object>> toggleFavorite(@Parameter(description = "宠物 ID", example = "1") @PathVariable Integer petId, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");

        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUsername, username).eq(Favorite::getPetId, petId);
        Favorite existing = favoriteMapper.selectOne(wrapper);

        Map<String, Object> result = new HashMap<>();
        if (existing != null) {
            favoriteMapper.deleteById(existing.getId());
            result.put("favorited", false);
            return Result.success(result);
        } else {
            Favorite fav = new Favorite();
            fav.setUsername(username);
            fav.setPetId(petId);
            favoriteMapper.insert(fav);
            result.put("favorited", true);
            return Result.success(result);
        }
    }

    @GetMapping
    @Operation(summary = "获取我的收藏列表")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回收藏列表（含宠物信息）")
    })
    public Result<List<Map<String, Object>>> getMyFavorites(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");

        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUsername, username).orderByDesc(Favorite::getCreateTime);
        List<Favorite> favorites = favoriteMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Favorite fav : favorites) {
            Pet pet = petService.getPetById(fav.getPetId());
            if (pet == null) continue; // 跳过已删除的宠物
            Map<String, Object> item = new HashMap<>();
            item.put("favoriteId", fav.getId());
            item.put("petId", pet.getId());
            item.put("petName", pet.getName());
            item.put("petSpecies", pet.getSpecies());
            item.put("petAge", pet.getAge());
            item.put("petGender", pet.getGender());
            item.put("petHealthStatus", pet.getHealthStatus());
            item.put("petImage", pet.getImage());
            item.put("createTime", fav.getCreateTime());
            result.add(item);
        }
        return Result.success(result);
    }

    @GetMapping("/status")
    @Operation(summary = "获取当前用户的所有收藏宠物ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回当前用户所有收藏宠物的 ID 集合")
    })
    public Result<Set<Integer>> getFavoriteIds(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUsername, username);
        List<Favorite> favorites = favoriteMapper.selectList(wrapper);
        Set<Integer> ids = favorites.stream().map(Favorite::getPetId).collect(Collectors.toSet());
        return Result.success(ids);
    }
}
