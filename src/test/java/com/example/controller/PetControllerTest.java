package com.example.controller;

import com.example.security.JwtUtil;
import com.example.service.NotificationService;
import com.example.service.OperationLogService;
import com.example.service.PetService;
import com.example.model.Pet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("宠物控制器集成测试")
class PetControllerTest {

    @Mock
    private PetService petService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private OperationLogService operationLogService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PetController petController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(petController).build();
    }

    // ======================== 获取宠物列表测试 ========================

    @Test
    @DisplayName("获取宠物列表 - 返回多条宠物数据")
    void getAllPetsReturnsList() throws Exception {
        Pet pet1 = new Pet(1, "旺财", "良好", 3, "公", "狗", "/images/wangcai.jpg", 0, 0);
        Pet pet2 = new Pet(2, "咪咪", "优秀", 2, "母", "猫", "/images/mimi.jpg", 0, 0);

        when(petService.getAllPets()).thenReturn(List.of(pet1, pet2));

        mockMvc.perform(get("/pets/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].name").value("旺财"))
                .andExpect(jsonPath("$.data[0].species").value("狗"))
                .andExpect(jsonPath("$.data[0].healthStatus").value("良好"))
                .andExpect(jsonPath("$.data[1].name").value("咪咪"))
                .andExpect(jsonPath("$.data[1].species").value("猫"))
                .andExpect(jsonPath("$.data[1].healthStatus").value("优秀"));

        verify(petService).getAllPets();
    }

    // ======================== 根据 ID 查询宠物测试 ========================

    @Test
    @DisplayName("根据 ID 查询宠物 - 存在的宠物返回详情")
    void getPetByIdExisting() throws Exception {
        Pet pet = new Pet(1, "旺财", "良好", 3, "公", "狗", "/images/wangcai.jpg", 0, 0);

        when(petService.getPetById(1)).thenReturn(pet);

        mockMvc.perform(get("/pets/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isNotEmpty())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.name").value("旺财"))
                .andExpect(jsonPath("$.data.healthStatus").value("良好"))
                .andExpect(jsonPath("$.data.age").value(3))
                .andExpect(jsonPath("$.data.gender").value("公"))
                .andExpect(jsonPath("$.data.species").value("狗"));

        verify(petService).getPetById(1);
    }

    @Test
    @DisplayName("根据 ID 查询宠物 - 不存在的宠物返回错误码")
    void getPetByIdNotFound() throws Exception {
        when(petService.getPetById(999)).thenReturn(null);

        mockMvc.perform(get("/pets/999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("查无此宠，ID：999"))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(petService).getPetById(999);
    }

    // ======================== 搜索宠物测试 ========================

    @Test
    @DisplayName("搜索宠物 - 按名字模糊搜索返回匹配结果")
    void searchPetsByName() throws Exception {
        Pet pet = new Pet(1, "旺财", "良好", 3, "公", "狗", "/images/wangcai.jpg", 0, 0);

        when(petService.searchPets("旺", null)).thenReturn(List.of(pet));

        mockMvc.perform(get("/pets/search")
                        .param("name", "旺"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("旺财"));

        verify(petService).searchPets("旺", null);
    }

    // ======================== 管理员添加宠物测试 ========================

    @Test
    @DisplayName("管理员添加宠物 - standalone 模式下 @PreAuthorize 不生效，直接添加成功")
    void addPetAsAdmin() throws Exception {
        String petJson = "{\"name\":\"大黄\",\"healthStatus\":\"良好\",\"age\":2,\"gender\":\"公\",\"species\":\"狗\",\"image\":\"/images/dahuang.jpg\"}";

        doNothing().when(petService).addPet(any(Pet.class));

        mockMvc.perform(post("/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(petJson)
                        .requestAttr("username", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("操作成功"));

        // 验证 petService.addPet 被调用，且操作日志被记录
        verify(petService).addPet(any(Pet.class));
        verify(operationLogService).log(eq("admin"), eq("ADD_PET"), anyString());
    }
}
