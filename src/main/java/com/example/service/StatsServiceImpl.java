package com.example.service;

import com.example.mapper.AdoptionMapper;
import com.example.mapper.PetMapper;
import com.example.mapper.PostCommentMapper;
import com.example.mapper.PostMapper;
import com.example.mapper.UserMapper;
import com.example.model.Adoption;
import com.example.model.Pet;
import com.example.model.Post;
import com.example.model.PostComment;
import com.example.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatsServiceImpl implements StatsService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MM-dd");

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PetMapper petMapper;

    @Autowired
    private AdoptionMapper adoptionMapper;

    @Autowired
    private PostMapper postMapper;

    @Autowired
    private PostCommentMapper postCommentMapper;

    @Override
    public Map<String, Object> getDashboard() {
        List<User> users = userMapper.selectList(null);
        List<Pet> pets = petMapper.selectList(null);
        List<Adoption> adoptions = adoptionMapper.selectList(null);
        List<Post> posts = postMapper.selectList(null);
        List<PostComment> comments = postCommentMapper.selectList(null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", buildSummary(users, pets, adoptions, posts, comments));
        result.put("trend30d", buildTrend30d(users, adoptions, posts));
        result.put("petSpecies", buildPetSpecies(pets));
        result.put("adoptionStatus", buildAdoptionStatus(adoptions));
        result.put("postTypes", buildPostTypes(posts));
        result.put("hotPosts", buildHotPosts(posts));
        result.put("activeUsers", buildActiveUsers(posts, comments));
        return result;
    }

    /** 指标卡：总量 + 今日新增 */
    private Map<String, Object> buildSummary(List<User> users, List<Pet> pets, List<Adoption> adoptions,
                                             List<Post> posts, List<PostComment> comments) {
        // 已通过领养的宠物（petId 去重），待领养 = 总数 - 已领养
        Set<Integer> adoptedPetIds = adoptions.stream()
                .filter(a -> a.getStatus() != null && a.getStatus() == 1)
                .map(Adoption::getPetId)
                .collect(Collectors.toSet());
        long approvedAdoptions = adoptions.stream()
                .filter(a -> a.getStatus() != null && a.getStatus() == 1)
                .count();

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        long todayNewUsers = users.stream()
                .filter(u -> u.getCreateTime() != null && !u.getCreateTime().isBefore(todayStart))
                .count();
        long todayNewPosts = posts.stream()
                .filter(p -> p.getCreateTime() != null && !p.getCreateTime().isBefore(todayStart))
                .count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalUsers", users.size());
        summary.put("totalPets", pets.size());
        summary.put("availablePets", pets.size() - adoptedPetIds.size());
        summary.put("approvedAdoptions", approvedAdoptions);
        summary.put("totalPosts", posts.size());
        summary.put("totalComments", comments.size());
        summary.put("todayNewUsers", todayNewUsers);
        summary.put("todayNewPosts", todayNewPosts);
        return summary;
    }

    /** 近 30 天逐日趋势（缺失日期补 0） */
    private List<Map<String, Object>> buildTrend30d(List<User> users, List<Adoption> adoptions, List<Post> posts) {
        LocalDate start = LocalDate.now().minusDays(29);

        Map<LocalDate, Long> userByDay = countByDay(users, User::getCreateTime, start);
        Map<LocalDate, Long> adoptionByDay = countByDay(adoptions, Adoption::getCreateTime, start);
        Map<LocalDate, Long> postByDay = countByDay(posts, Post::getCreateTime, start);

        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            LocalDate day = start.plusDays(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", day.format(DATE_FMT));
            item.put("newUsers", userByDay.getOrDefault(day, 0L));
            item.put("newAdoptions", adoptionByDay.getOrDefault(day, 0L));
            item.put("newPosts", postByDay.getOrDefault(day, 0L));
            trend.add(item);
        }
        return trend;
    }

    private <T> Map<LocalDate, Long> countByDay(List<T> list, Function<T, LocalDateTime> timeGetter, LocalDate start) {
        return list.stream()
                .filter(x -> timeGetter.apply(x) != null && !timeGetter.apply(x).toLocalDate().isBefore(start))
                .collect(Collectors.groupingBy(x -> timeGetter.apply(x).toLocalDate(), Collectors.counting()));
    }

    /** 宠物种类分布（饼图），按数量降序 */
    private List<Map<String, Object>> buildPetSpecies(List<Pet> pets) {
        Map<String, Long> speciesMap = new LinkedHashMap<>();
        for (Pet pet : pets) {
            String name = (pet.getSpecies() != null && !pet.getSpecies().isEmpty()) ? pet.getSpecies() : "其他";
            speciesMap.merge(name, 1L, Long::sum);
        }
        return speciesMap.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", e.getKey());
                    item.put("value", e.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    /** 领养申请状态分布：0-待审核，1-已通过，2-已拒绝，3-已取消 */
    private List<Map<String, Object>> buildAdoptionStatus(List<Adoption> adoptions) {
        String[] labels = {"待审核", "已通过", "已拒绝", "已取消"};
        List<Map<String, Object>> list = new ArrayList<>();
        for (int s = 0; s < labels.length; s++) {
            final int status = s;
            long count = adoptions.stream()
                    .filter(a -> a.getStatus() != null && a.getStatus() == status)
                    .count();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", labels[s]);
            item.put("value", count);
            list.add(item);
        }
        return list;
    }

    /** 帖子分类占比：0-日常分享，1-求助 */
    private List<Map<String, Object>> buildPostTypes(List<Post> posts) {
        long share = posts.stream().filter(p -> p.getType() != null && p.getType() == 0).count();
        long help = posts.stream().filter(p -> p.getType() != null && p.getType() == 1).count();
        List<Map<String, Object>> list = new ArrayList<>();
        Map<String, Object> shareItem = new LinkedHashMap<>();
        shareItem.put("name", "日常分享");
        shareItem.put("value", share);
        list.add(shareItem);
        Map<String, Object> helpItem = new LinkedHashMap<>();
        helpItem.put("name", "求助");
        helpItem.put("value", help);
        list.add(helpItem);
        return list;
    }

    /** 热门帖子 TOP5：按点赞+评论合计降序 */
    private List<Map<String, Object>> buildHotPosts(List<Post> posts) {
        return posts.stream()
                .sorted((a, b) -> Integer.compare(hotScore(b), hotScore(a)))
                .limit(5)
                .map(p -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", p.getId());
                    item.put("username", p.getUsername());
                    item.put("content", summary(p.getContent()));
                    item.put("likeCount", p.getLikeCount() == null ? 0 : p.getLikeCount());
                    item.put("commentCount", p.getCommentCount() == null ? 0 : p.getCommentCount());
                    return item;
                })
                .collect(Collectors.toList());
    }

    private int hotScore(Post p) {
        return (p.getLikeCount() == null ? 0 : p.getLikeCount())
                + (p.getCommentCount() == null ? 0 : p.getCommentCount());
    }

    /** 活跃用户 TOP5：发帖数 + 评论数合计降序 */
    private List<Map<String, Object>> buildActiveUsers(List<Post> posts, List<PostComment> comments) {
        Map<String, Long> postCountMap = posts.stream()
                .filter(p -> p.getUsername() != null)
                .collect(Collectors.groupingBy(Post::getUsername, Collectors.counting()));
        Map<String, Long> commentCountMap = comments.stream()
                .filter(c -> c.getUsername() != null)
                .collect(Collectors.groupingBy(PostComment::getUsername, Collectors.counting()));

        Set<String> allUsers = new LinkedHashSet<>();
        allUsers.addAll(postCountMap.keySet());
        allUsers.addAll(commentCountMap.keySet());

        return allUsers.stream()
                .map(name -> {
                    long postCount = postCountMap.getOrDefault(name, 0L);
                    long commentCount = commentCountMap.getOrDefault(name, 0L);
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("username", name);
                    item.put("postCount", postCount);
                    item.put("commentCount", commentCount);
                    item.put("total", postCount + commentCount);
                    return item;
                })
                .sorted((a, b) -> Long.compare((Long) b.get("total"), (Long) a.get("total")))
                .limit(5)
                .collect(Collectors.toList());
    }

    private String summary(String content) {
        if (content == null) return "";
        return content.length() > 30 ? content.substring(0, 30) + "..." : content;
    }
}
