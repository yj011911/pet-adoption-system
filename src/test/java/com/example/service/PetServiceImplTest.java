package com.example.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.mapper.AdoptionMapper;
import com.example.mapper.PetImageMapper;
import com.example.mapper.PetMapper;
import com.example.model.Adoption;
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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * PetServiceImpl 单元测试
 * 使用 Mockito 模拟 PetMapper / AdoptionMapper / PetImageMapper，不依赖真实数据库
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("宠物服务测试 - PetServiceImpl")
class PetServiceImplTest {

    @Mock
    private PetMapper petMapper;

    @Mock
    private AdoptionMapper adoptionMapper;

    @Mock
    private PetImageMapper petImageMapper;

    @InjectMocks
    private PetServiceImpl petService;

    private Pet testPet;
    private Adoption testAdoption;

    @BeforeEach
    void setUp() {
        // 初始化 MyBatis-Plus 的 Lambda 缓存，避免在纯 Mockito 环境下使用 LambdaQueryWrapper 时报错
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Pet.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Adoption.class);
        // 构造测试用宠物对象
        testPet = new Pet();
        testPet.setId(1);
        testPet.setName("旺财");
        testPet.setHealthStatus("良好");
        testPet.setAge(3);
        testPet.setGender("公");
        testPet.setSpecies("狗");
        testPet.setImage("/images/wangcai.jpg");
        testPet.setDeleted(0);

        // 构造测试用领养记录
        testAdoption = new Adoption();
        testAdoption.setId(100);
        testAdoption.setPetId(1);
        testAdoption.setApplicantUsername("user1");
        testAdoption.setStatus(0);
    }

    // ==================== addPet() 添加宠物 ====================

    @Nested
    @DisplayName("addPet() - 添加宠物")
    class AddPetTests {

        @Test
        @DisplayName("合法宠物数据 → 插入成功")
        void addPet_validPet_insertsSuccessfully() {
            // 模拟：名字不重复，selectCount 返回 0
            when(petMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(petMapper.insert(any(Pet.class))).thenReturn(1);

            assertDoesNotThrow(() -> petService.addPet(testPet));

            // 验证先查重、再插入
            verify(petMapper).selectCount(any(LambdaQueryWrapper.class));
            verify(petMapper).insert(testPet);
        }

        @Test
        @DisplayName("名字重复 → 抛出 IllegalArgumentException")
        void addPet_duplicateName_throwsException() {
            // 模拟：已存在同名宠物，selectCount 返回 1
            when(petMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> petService.addPet(testPet));

            assertTrue(ex.getMessage().contains(testPet.getName()));
            // 验证没有执行插入
            verify(petMapper, never()).insert(any(Pet.class));
        }
    }

    // ==================== deletePet() 删除宠物 ====================

    @Nested
    @DisplayName("deletePet() - 删除宠物")
    class DeletePetTests {

        @Test
        @DisplayName("传入有效 ID → 调用 deleteById 删除")
        void deletePet_validId_callsDeleteById() {
            when(petMapper.deleteById(1)).thenReturn(1);

            petService.deletePet(1);

            verify(petMapper).deleteById(1);
        }
    }

    // ==================== searchPets() 搜索宠物 ====================

    @Nested
    @DisplayName("searchPets() - 搜索宠物")
    class SearchPetsTests {

        private List<Pet> mockResult;

        @BeforeEach
        void setUpSearch() {
            Pet pet1 = new Pet();
            pet1.setId(1);
            pet1.setName("旺财");
            pet1.setHealthStatus("优秀");

            Pet pet2 = new Pet();
            pet2.setId(2);
            pet2.setName("小白");
            pet2.setHealthStatus("良好");

            mockResult = Arrays.asList(pet1, pet2);
        }

        @Test
        @DisplayName("仅按名字搜索 → 返回匹配结果")
        void searchPets_byNameOnly_returnsResults() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(mockResult);

            List<Pet> result = petService.searchPets("旺", null);

            assertNotNull(result);
            assertEquals(2, result.size());
            verify(petMapper).selectList(any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("仅按最小健康值搜索 → 返回匹配结果")
        void searchPets_byMinHealthOnly_returnsResults() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(mockResult);

            List<Pet> result = petService.searchPets(null, "一般");

            assertNotNull(result);
            assertEquals(2, result.size());
            verify(petMapper).selectList(any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("同时按名字和健康值搜索 → 返回匹配结果")
        void searchPets_byNameAndMinHealth_returnsResults() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(mockResult.get(0)));

            List<Pet> result = petService.searchPets("旺", "良好");

            assertNotNull(result);
            assertEquals(1, result.size());
            assertEquals("旺财", result.get(0).getName());
        }

        @Test
        @DisplayName("无条件搜索（两个参数都为 null） → 返回所有宠物")
        void searchPets_noConditions_returnsAll() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(mockResult);

            List<Pet> result = petService.searchPets(null, null);

            assertNotNull(result);
            assertEquals(2, result.size());
            verify(petMapper).selectList(any(LambdaQueryWrapper.class));
        }
    }

    // ==================== advancedSearch() 高级搜索 ====================

    @Nested
    @DisplayName("advancedSearch() - 高级搜索")
    class AdvancedSearchTests {

        private List<Pet> mockResult;

        @BeforeEach
        void setUpAdvSearch() {
            Pet pet1 = new Pet();
            pet1.setId(1);
            pet1.setName("旺财");
            pet1.setSpecies("狗");
            pet1.setAge(3);
            pet1.setHealthStatus("优秀");

            Pet pet2 = new Pet();
            pet2.setId(2);
            pet2.setName("小白");
            pet2.setSpecies("猫");
            pet2.setAge(5);
            pet2.setHealthStatus("良好");

            mockResult = Arrays.asList(pet1, pet2);
        }

        @Test
        @DisplayName("传入所有参数 → 返回过滤后的结果")
        void advancedSearch_allParams_returnsFiltered() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(mockResult.get(0)));

            List<Pet> result = petService.advancedSearch(
                    "旺", "狗", 1, 5, "一般", "health_desc");

            assertNotNull(result);
            assertEquals(1, result.size());
            assertEquals("旺财", result.get(0).getName());
        }

        @Test
        @DisplayName("sortBy = 'health_desc' → 按健康值降序排列")
        void advancedSearch_sortByHealthDesc_returnsSorted() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(mockResult);

            List<Pet> result = petService.advancedSearch(
                    null, null, null, null, null, "health_desc");

            assertNotNull(result);
            assertEquals(2, result.size());
            verify(petMapper).selectList(any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("sortBy = 'name_asc' → 按名字升序排列")
        void advancedSearch_sortByNameAsc_returnsSorted() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(mockResult);

            List<Pet> result = petService.advancedSearch(
                    null, null, null, null, null, "name_asc");

            assertNotNull(result);
            assertEquals(2, result.size());
            verify(petMapper).selectList(any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("默认排序（sortBy 为空字符串） → 按 ID 降序")
        void advancedSearch_defaultSort_returnsByIdDesc() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(mockResult);

            List<Pet> result = petService.advancedSearch(
                    null, null, null, null, null, "");

            assertNotNull(result);
            assertEquals(2, result.size());
            verify(petMapper).selectList(any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("sortBy = null → 走默认排序（按 ID 降序）")
        void advancedSearch_nullSort_returnsByIdDesc() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(mockResult);

            List<Pet> result = petService.advancedSearch(
                    null, null, null, null, null, null);

            assertNotNull(result);
            assertEquals(2, result.size());
        }
    }

    // ==================== applyForAdoption() 申请领养 ====================

    @Nested
    @DisplayName("applyForAdoption() - 申请领养")
    class ApplyForAdoptionTests {

        @Test
        @DisplayName("合法申请 → 创建领养记录")
        void apply_validApplication_createsAdoptionRecord() {
            // 1. 宠物存在
            when(petMapper.selectById(1)).thenReturn(testPet);
            // 2. 该宠物无待审核/已通过申请；3. 该用户未申请过
            when(adoptionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 0L);
            when(adoptionMapper.insert(any(Adoption.class))).thenReturn(1);

            assertDoesNotThrow(() -> petService.applyForAdoption(1, "user1", "家里有院子"));

            // 验证插入了领养记录，且状态为 0（待审核）
            verify(adoptionMapper).insert((Adoption) argThat((Adoption adoption) ->
                    adoption.getPetId().equals(1)
                    && "user1".equals(adoption.getApplicantUsername())
                    && adoption.getStatus() == 0
            ));
        }

        @Test
        @DisplayName("宠物不存在 → 抛出 IllegalArgumentException")
        void apply_petNotFound_throwsException() {
            when(petMapper.selectById(999)).thenReturn(null);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> petService.applyForAdoption(999, "user1", null));

            assertTrue(ex.getMessage().contains("不存在"));
            // 不应有后续的 selectCount / insert 调用
            verify(adoptionMapper, never()).selectCount(any());
            verify(adoptionMapper, never()).insert((Adoption) any());
        }

        @Test
        @DisplayName("宠物已有待审核/已通过领养申请 → 抛出 IllegalArgumentException")
        void apply_petAlreadyHasPendingAdoption_throwsException() {
            when(petMapper.selectById(1)).thenReturn(testPet);
            // 第一次 selectCount（检查宠物是否已有待审核/已通过）返回 1
            when(adoptionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> petService.applyForAdoption(1, "user2", null));

            assertTrue(ex.getMessage().contains("已被领养") || ex.getMessage().contains("审核中"));
            verify(adoptionMapper, never()).insert((Adoption) any());
        }

        @Test
        @DisplayName("用户已申请过该宠物 → 抛出 IllegalArgumentException")
        void apply_userAlreadyApplied_throwsException() {
            when(petMapper.selectById(1)).thenReturn(testPet);
            // 第一次 selectCount（宠物无其他待审核申请）返回 0
            // 第二次 selectCount（该用户已申请过）返回 1
            when(adoptionMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 1L);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> petService.applyForAdoption(1, "user1", null));

            assertTrue(ex.getMessage().contains("已经申请过") || ex.getMessage().contains("重复申请"));
            verify(adoptionMapper, never()).insert((Adoption) any());
        }
    }

    // ==================== reviewAdoption() 审核领养 ====================

    @Nested
    @DisplayName("reviewAdoption() - 审核领养")
    class ReviewAdoptionTests {

        @Test
        @DisplayName("合法审核 → 更新状态并返回领养记录")
        void review_validReview_updatesStatus() {
            when(adoptionMapper.selectById(100)).thenReturn(testAdoption);
            when(adoptionMapper.updateById(any(Adoption.class))).thenReturn(1);

            // 审核通过 (status = 1)
            Adoption result = petService.reviewAdoption(100, 1, "admin", "条件符合");

            assertNotNull(result);
            assertEquals(1, result.getStatus());
            assertEquals("admin", result.getReviewer());
            assertNotNull(result.getReviewTime());
            verify(adoptionMapper).updateById((Adoption) argThat((Adoption adoption) ->
                    adoption.getStatus().equals(1)
            ));
        }

        @Test
        @DisplayName("审核拒绝 → 更新状态为 2")
        void review_reject_updatesStatusTo2() {
            when(adoptionMapper.selectById(100)).thenReturn(testAdoption);
            when(adoptionMapper.updateById(any(Adoption.class))).thenReturn(1);

            Adoption result = petService.reviewAdoption(100, 2, "admin", "不符合领养条件");

            assertNotNull(result);
            assertEquals(2, result.getStatus());
        }

        @Test
        @DisplayName("重复审核已处理的申请 → 抛出 IllegalArgumentException")
        void review_alreadyProcessed_throwsException() {
            testAdoption.setStatus(1); // 已通过
            when(adoptionMapper.selectById(100)).thenReturn(testAdoption);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> petService.reviewAdoption(100, 2, "admin", null));

            assertTrue(ex.getMessage().contains("已处理"));
            verify(adoptionMapper, never()).updateById((Adoption) any());
        }

        @Test
        @DisplayName("审核状态不合法 → 抛出 IllegalArgumentException")
        void review_invalidStatus_throwsException() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> petService.reviewAdoption(100, 5, "admin", null));

            assertTrue(ex.getMessage().contains("不合法"));
            verify(adoptionMapper, never()).updateById((Adoption) any());
        }

        @Test
        @DisplayName("审核通过 → 同宠物其他待审核申请自动拒绝")
        void review_approve_autoRejectsOtherPendingApplications() {
            Adoption other = new Adoption();
            other.setId(101);
            other.setPetId(1);
            other.setApplicantUsername("user2");
            other.setStatus(0);

            when(adoptionMapper.selectById(100)).thenReturn(testAdoption);
            when(adoptionMapper.updateById(any(Adoption.class))).thenReturn(1);
            when(adoptionMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(Collections.singletonList(other));

            petService.reviewAdoption(100, 1, "admin", null);

            // 主申请 + 被联动拒绝的申请共两次更新
            verify(adoptionMapper, times(2)).updateById((Adoption) any());
            assertEquals(2, other.getStatus());
            assertNotNull(other.getReviewComment());
        }

        @Test
        @DisplayName("领养申请不存在 → 抛出 IllegalArgumentException")
        void review_adoptionNotFound_throwsException() {
            when(adoptionMapper.selectById(999)).thenReturn(null);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> petService.reviewAdoption(999, 1, "admin", null));

            assertTrue(ex.getMessage().contains("不存在"));
            verify(adoptionMapper, never()).updateById((Adoption) any());
        }
    }

    // ==================== getSpeciesList() 获取种类列表 ====================

    @Nested
    @DisplayName("getSpeciesList() - 获取种类列表")
    class GetSpeciesListTests {

        @Test
        @DisplayName("返回去重且排序后的种类列表")
        void getSpeciesList_returnsDistinctSortedSpecies() {
            // 模拟 GROUP BY 后的数据库返回（每种一条）
            Pet dog = new Pet();
            dog.setSpecies("狗");
            Pet cat = new Pet();
            cat.setSpecies("猫");
            Pet bird = new Pet();
            bird.setSpecies("鸟");

            when(petMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(Arrays.asList(bird, cat, dog));

            List<Map<String, Object>> species = petService.getSpeciesList();

            assertNotNull(species);
            assertEquals(3, species.size());
            // 验证返回的 Map 包含 name 字段
            assertEquals("鸟", species.get(0).get("name"));
            assertEquals("猫", species.get(1).get("name"));
            assertEquals("狗", species.get(2).get("name"));
        }

        @Test
        @DisplayName("无宠物数据 → 返回空列表")
        void getSpeciesList_emptyData_returnsEmptyList() {
            when(petMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(Collections.emptyList());

            List<Map<String, Object>> species = petService.getSpeciesList();

            assertNotNull(species);
            assertTrue(species.isEmpty());
        }
    }
}
