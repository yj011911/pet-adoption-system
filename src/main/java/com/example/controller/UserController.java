package com.example.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.security.JwtUtil;
import com.example.Result;
import com.example.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import com.example.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@Tag(name = "用户模块", description = "用户个人中心")
public class UserController {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${upload.path}")
    private String uploadPath;

    @GetMapping("/profile")
    @Operation(summary = "获取当前用户信息")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回用户个人信息",
                    content = @Content(schema = @Schema(implementation = Result.class))),
            @ApiResponse(responseCode = "500", description = "用户不存在")
    })
    public Result<Map<String, Object>> getProfile(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        if (user == null) return Result.error("用户不存在");

        Map<String, Object> profile = new HashMap<>();
        profile.put("username", user.getUsername());
        profile.put("nickname", user.getNickname());
        profile.put("avatar", user.getAvatar());
        profile.put("phone", user.getPhone());
        profile.put("email", user.getEmail());
        profile.put("bio", user.getBio());
        profile.put("role", user.getRole());
        profile.put("createTime", user.getCreateTime());
        return Result.success(profile);
    }

    @PutMapping("/profile")
    @Operation(summary = "更新个人信息")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "个人信息已更新",
                    content = @Content(schema = @Schema(implementation = Result.class))),
            @ApiResponse(responseCode = "500", description = "用户不存在")
    })
    public Result<String> updateProfile(@RequestBody Map<String, String> data, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        if (user == null) return Result.error("用户不存在");

        if (data.containsKey("nickname")) user.setNickname(data.get("nickname"));
        if (data.containsKey("phone")) user.setPhone(data.get("phone"));
        if (data.containsKey("email")) user.setEmail(data.get("email"));
        if (data.containsKey("bio")) user.setBio(data.get("bio"));

        userMapper.updateById(user);
        return Result.success("个人信息已更新");
    }

    @PostMapping("/avatar")
    @Operation(summary = "上传头像")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "上传成功，返回头像路径",
                    content = @Content(schema = @Schema(implementation = Result.class))),
            @ApiResponse(responseCode = "500", description = "文件为空 / 文件过大 / 格式不支持")
    })
    public Result<String> uploadAvatar(@Parameter(description = "头像文件") @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return Result.error("请选择头像文件");

        // 1. 文件大小限制（2MB）
        if (file.getSize() > 2 * 1024 * 1024) {
            return Result.error("头像大小不能超过 2MB");
        }

        // 2. MIME 类型白名单校验
        String contentType = file.getContentType();
        List<String> allowedTypes = List.of(
                "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"
        );
        if (contentType == null || !allowedTypes.contains(contentType.toLowerCase())) {
            return Result.error("仅支持 JPG、PNG、GIF、WEBP 格式的图片");
        }

        // 3. 扩展名白名单校验（防止路径穿越）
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
        if (!destDir.exists()) destDir.mkdirs();

        try {
            file.transferTo(new File(destDir.getAbsolutePath() + File.separator + fileName));
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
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
        // WEBP: 52 49 46 46
        if (header[0] == 0x52 && header[1] == 0x49 && header[2] == 0x46 && header[3] == 0x46) return true;
        return false;
    }

    @PutMapping("/avatar")
    @Operation(summary = "保存头像路径到用户信息")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "头像已更新",
                    content = @Content(schema = @Schema(implementation = Result.class))),
            @ApiResponse(responseCode = "500", description = "头像路径为空 / 用户不存在")
    })
    public Result<String> saveAvatar(@RequestBody Map<String, String> data, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        String avatarUrl = data.get("avatar");
        if (avatarUrl == null || avatarUrl.isEmpty()) return Result.error("头像路径不能为空");

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        if (user == null) return Result.error("用户不存在");

        user.setAvatar(avatarUrl);
        userMapper.updateById(user);
        return Result.success("头像已更新");
    }
}
