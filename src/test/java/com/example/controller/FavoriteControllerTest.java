package com.example.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.mapper.FavoriteMapper;
import com.example.service.PetService;
import com.example.model.Favorite;
import com.example.model.Pet;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * FavoriteController 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("收藏控制器测试")
class FavoriteControllerTest {

    @Mock private FavoriteMapper favoriteMapper;
    @Mock private PetService petService;

    @InjectMocks
    private FavoriteController favoriteController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Favorite.class);
        mockMvc = MockMvcBuilders.standaloneSetup(favoriteController).build();
    }

    // ======================== toggleFavorite() ========================

    @Nested
    @DisplayName("toggleFavorite() - 切换收藏")
    class ToggleFavoriteTests {

        @Test
        @DisplayName("未收藏 → 创建收藏记录返回 favorited=true")
        void toggle_notFavorited_createsFavorite() throws Exception {
            when(favoriteMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
            when(favoriteMapper.insert(any(Favorite.class))).thenReturn(1);

            mockMvc.perform(post("/favorites/1")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.favorited").value(true));

            verify(favoriteMapper).insert(argThat((Favorite f) ->
                    "user1".equals(f.getUsername()) && f.getPetId() == 1));
        }

        @Test
        @DisplayName("已收藏 → 取消收藏返回 favorited=false")
        void toggle_alreadyFavorited_removesFavorite() throws Exception {
            Favorite existing = new Favorite();
            existing.setId(10);
            existing.setUsername("user1");
            existing.setPetId(1);

            when(favoriteMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);
            when(favoriteMapper.deleteById(10)).thenReturn(1);

            mockMvc.perform(post("/favorites/1")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.favorited").value(false));

            verify(favoriteMapper).deleteById(10);
        }
    }

    // ======================== getMyFavorites() ========================

    @Nested
    @DisplayName("getMyFavorites() - 收藏列表")
    class GetMyFavoritesTests {

        @Test
        @DisplayName("有收藏 → 返回含宠物详情的列表")
        void hasFavorites_returnsWithPetDetails() throws Exception {
            Favorite fav = new Favorite();
            fav.setId(1);
            fav.setPetId(10);
            fav.setUsername("user1");

            Pet pet = new Pet();
            pet.setId(10);
            pet.setName("旺财");
            pet.setSpecies("狗");
            pet.setAge(3);
            pet.setGender("公");
            pet.setHealthStatus("良好");
            pet.setImage("/images/wangcai.jpg");

            when(favoriteMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of(fav));
            when(petService.getPetById(10)).thenReturn(pet);

            mockMvc.perform(get("/favorites")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data[0].petName").value("旺财"))
                    .andExpect(jsonPath("$.data[0].petSpecies").value("狗"))
                    .andExpect(jsonPath("$.data[0].petHealthStatus").value("良好"));
        }

        @Test
        @DisplayName("宠物已删除 → 跳过该条收藏")
        void petDeleted_skipIt() throws Exception {
            Favorite fav = new Favorite();
            fav.setId(1);
            fav.setPetId(999);
            fav.setUsername("user1");

            when(favoriteMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of(fav));
            when(petService.getPetById(999)).thenReturn(null);

            mockMvc.perform(get("/favorites")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }

    // ======================== getFavoriteIds() ========================

    @Nested
    @DisplayName("getFavoriteIds() - 收藏 ID 集合")
    class GetFavoriteIdsTests {

        @Test
        @DisplayName("有收藏 → 返回 ID 集合")
        void hasFavorites_returnsIdSet() throws Exception {
            Favorite f1 = new Favorite();
            f1.setPetId(1);
            Favorite f2 = new Favorite();
            f2.setPetId(3);
            Favorite f3 = new Favorite();
            f3.setPetId(3); // 重复 ID

            when(favoriteMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of(f1, f2, f3));

            mockMvc.perform(get("/favorites/status")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(2)); // 去重后为 2
        }

        @Test
        @DisplayName("无收藏 → 返回空集合")
        void noFavorites_returnsEmptySet() throws Exception {
            when(favoriteMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of());

            mockMvc.perform(get("/favorites/status")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }
}
