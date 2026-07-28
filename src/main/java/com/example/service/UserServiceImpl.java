package com.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.AdoptionMapper;
import com.example.mapper.FavoriteMapper;
import com.example.mapper.PetCommentMapper;
import com.example.mapper.PetMapper;
import com.example.mapper.UserMapper;
import com.example.model.Adoption;
import com.example.model.Favorite;
import com.example.model.Pet;
import com.example.model.PetComment;
import com.example.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AdoptionMapper adoptionMapper;

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private PetCommentMapper petCommentMapper;

    @Autowired
    private PetMapper petMapper;

    @Override
    public Page<User> getAllUsers(int pageNum, int pageSize) {
        Page<User> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(User::getCreateTime);
        Page<User> result = userMapper.selectPage(page, wrapper);
        // 脱敏：将密码设置为 null
        for (User user : result.getRecords()) {
            user.setPassword(null);
        }
        return result;
    }

    @Override
    public void setUserStatus(String username, Integer status) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);

        if (user == null) {
            throw new IllegalArgumentException("用户不存在：" + username);
        }

        // 不允许禁用管理员账号
        if (user.getRole() != null && user.getRole() == 1) {
            throw new IllegalArgumentException("不能禁用管理员账号");
        }

        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Override
    public void deleteUser(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);

        if (user == null) {
            throw new IllegalArgumentException("用户不存在：" + username);
        }

        // 不允许删除管理员账号
        if (user.getRole() != null && user.getRole() == 1) {
            throw new IllegalArgumentException("不能删除管理员账号");
        }

        // 先删除用户的收藏记录
        LambdaQueryWrapper<Favorite> favWrapper = new LambdaQueryWrapper<>();
        favWrapper.eq(Favorite::getUsername, username);
        favoriteMapper.delete(favWrapper);

        // 再删除用户的评论记录
        LambdaQueryWrapper<PetComment> commentWrapper = new LambdaQueryWrapper<>();
        commentWrapper.eq(PetComment::getUsername, username);
        petCommentMapper.delete(commentWrapper);

        // 最后删除用户
        userMapper.deleteById(user.getId());
    }

    @Override
    public List<Map<String, Object>> getUserAdoptions(String username) {
        // 查询该用户的所有领养记录
        LambdaQueryWrapper<Adoption> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Adoption::getApplicantUsername, username);
        wrapper.orderByDesc(Adoption::getCreateTime);
        List<Adoption> adoptions = adoptionMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Adoption adoption : adoptions) {
            Map<String, Object> map = new HashMap<>();

            // 查询宠物名称
            Pet pet = petMapper.selectById(adoption.getPetId());
            String petName = (pet != null) ? pet.getName() : "未知宠物";

            map.put("petName", petName);
            map.put("status", adoption.getStatus());
            map.put("createTime", adoption.getCreateTime());
            result.add(map);
        }
        return result;
    }

    @Override
    public long countUsers() {
        return userMapper.selectCount(null);
    }

    @Override
    public List<User> getAdminUsers() {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getRole, 1);
        return userMapper.selectList(wrapper);
    }
}
