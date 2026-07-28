<template>
  <div class="discover-feed">
    <!-- ========== 发帖卡片 ========== -->
    <div class="publish-card">
      <div class="publish-header">
        <span class="publish-title">✨ 分享新鲜事</span>
        <div class="type-switch">
          <button
            :class="['type-btn', { active: newPost.type === 0 }]"
            @click="newPost.type = 0"
          >📸 日常分享</button>
          <button
            :class="['type-btn', { active: newPost.type === 1 }]"
            @click="newPost.type = 1"
          >🆘 求助</button>
        </div>
      </div>
      <textarea
        v-model="newPost.content"
        class="publish-textarea"
        :placeholder="newPost.type === 0 ? '分享你和毛孩子的日常时光…' : '描述一下你遇到的问题，大家来帮你…'"
        maxlength="1000"
        rows="3"
      ></textarea>
      <div class="publish-images" v-if="newPost.images.length > 0">
        <div v-for="(img, idx) in newPost.images" :key="idx" class="publish-img-item">
          <img :src="img" alt="预览图" @click="previewImage = img" />
          <button class="img-remove-btn" @click="newPost.images.splice(idx, 1)">×</button>
        </div>
      </div>
      <div class="publish-footer">
        <div class="publish-tools">
          <label class="img-upload-btn" :class="{ disabled: newPost.images.length >= 9 || uploadingImage }">
            🖼️ 添加图片
            <input
              type="file"
              accept="image/*"
              multiple
              :disabled="newPost.images.length >= 9 || uploadingImage"
              @change="handleImageSelect"
            />
          </label>
          <span class="img-count" v-if="newPost.images.length > 0">{{ newPost.images.length }}/9</span>
          <span class="uploading-tip" v-if="uploadingImage">上传中…</span>
        </div>
        <div class="publish-actions">
          <span class="char-count" :class="{ warn: newPost.content.length > 900 }">{{ newPost.content.length }}/1000</span>
          <button class="publish-btn" :disabled="publishing || !newPost.content.trim()" @click="publishPost">
            {{ publishing ? '发布中…' : '发布' }}
          </button>
        </div>
      </div>
    </div>

    <!-- ========== 筛选栏 ========== -->
    <div class="feed-filters">
      <div class="filter-tabs">
        <button :class="['filter-tab', { active: filterType === null }]" @click="changeFilter(null)">全部</button>
        <button :class="['filter-tab', { active: filterType === 0 }]" @click="changeFilter(0)">📸 日常分享</button>
        <button :class="['filter-tab', { active: filterType === 1 }]" @click="changeFilter(1)">🆘 求助</button>
      </div>
      <div class="feed-search">
        <input
          v-model="searchKeyword"
          class="feed-search-input"
          type="text"
          placeholder="🔍 搜帖子内容/作者"
          @keyup.enter="doSearch"
        />
        <button v-if="activeKeyword" class="feed-search-clear" @click="clearSearch">×</button>
        <button class="feed-search-btn" @click="doSearch">搜索</button>
      </div>
      <div class="sort-tabs">
        <button :class="['sort-tab', { active: sortBy === 'latest' }]" @click="changeSort('latest')">最新</button>
        <button :class="['sort-tab', { active: sortBy === 'hot' }]" @click="changeSort('hot')">最热</button>
      </div>
    </div>

    <!-- ========== 帖子流 ========== -->
    <div v-if="loading && posts.length === 0" class="feed-loading">
      <SkeletonLoader v-for="i in 3" :key="i" type="card" />
    </div>
    <div v-else-if="posts.length === 0" class="feed-empty">
      <div class="empty-icon">🐾</div>
      <p>还没有帖子，来发布第一条吧～</p>
    </div>
    <div v-else class="post-list">
      <div v-for="post in posts" :key="post.id" :id="'post-' + post.id" :class="['post-card', { highlighted: highlightPostId === post.id }]">
        <!-- 帖子头部 -->
        <div class="post-header">
          <div class="post-author">
            <img v-if="post.avatar" :src="post.avatar" class="author-avatar" alt="头像" />
            <div v-else class="author-avatar author-avatar-placeholder">{{ (post.nickname || post.username || '?').charAt(0) }}</div>
            <div class="author-info">
              <span class="author-name">{{ post.nickname || post.username }}</span>
              <span class="post-time">{{ formatTime(post.createTime) }}</span>
            </div>
          </div>
          <span :class="['post-type-badge', post.type === 1 ? 'help' : 'share']">
            {{ post.type === 1 ? '🆘 求助' : '📸 日常' }}
          </span>
        </div>

        <!-- 正文 -->
        <p class="post-content">{{ post.content }}</p>

        <!-- 图片九宫格 -->
        <div v-if="post.images && post.images.length > 0" :class="['post-images', gridClass(post.images.length)]">
          <img
            v-for="(img, idx) in post.images"
            :key="idx"
            :src="img"
            class="post-img"
            alt="帖子图片"
            loading="lazy"
            @click="previewImage = img"
          />
        </div>

        <!-- 操作栏 -->
        <div class="post-actions">
          <button :class="['action-btn', { liked: post.likedByMe }]" @click="toggleLike(post)">
            {{ post.likedByMe ? '❤️' : '🤍' }} {{ post.likeCount || 0 }}
          </button>
          <button class="action-btn" @click="toggleComments(post)">
            💬 {{ post.commentCount || 0 }}
          </button>
          <button class="action-btn" @click="reportTarget(0, post.id)">
            ⚠️ 举报
          </button>
          <button v-if="post.username === currentUsername" class="action-btn danger" @click="removePost(post)">
            🗑️ 删除
          </button>
        </div>

        <!-- 评论区 -->
        <div v-if="expandedPostId === post.id" class="comment-section">
          <div v-if="loadingComments" class="comment-loading">加载评论中…</div>
          <template v-else>
            <div v-if="comments.length === 0" class="comment-empty">暂无评论，快来抢沙发～</div>
            <div v-for="c in comments" :key="c.id" class="comment-item">
              <div class="comment-main">
                <span class="comment-author">{{ c.username }}</span>
                <span class="comment-content" v-html="renderMention(c.content)"></span>
              </div>
              <div class="comment-meta">
                <span class="comment-time">{{ formatTime(c.createTime) }}</span>
                <button v-if="c.username === currentUsername" class="comment-del-btn" @click="removeComment(post, c)">删除</button>
                <button v-else class="comment-report-btn" @click="reportTarget(1, c.id)">举报</button>
              </div>
            </div>
          </template>
          <div class="comment-input-row">
            <input
              v-model="newComment"
              class="comment-input"
              placeholder="说点什么…（@用户名 可提醒 TA）"
              maxlength="500"
              @keyup.enter="submitComment(post)"
            />
            <button class="comment-submit-btn" :disabled="!newComment.trim() || submittingComment" @click="submitComment(post)">发送</button>
          </div>
        </div>
      </div>

      <!-- 加载更多 -->
      <div class="load-more-wrap">
        <button v-if="hasMore" class="load-more-btn" :disabled="loading" @click="loadMore">
          {{ loading ? '加载中…' : '加载更多' }}
        </button>
        <span v-else class="no-more-tip">— 没有更多了 —</span>
      </div>
    </div>

    <!-- ========== 图片放大预览 ========== -->
    <div v-if="previewImage" class="img-preview-overlay" @click="previewImage = null">
      <img :src="previewImage" class="img-preview-full" alt="预览大图" />
    </div>
  </div>
</template>

<script setup>
import { ref, inject, onMounted, onUnmounted, nextTick } from 'vue'
import { useUserStore } from '../stores/user'
import { postApi } from '../api'
import { onNotification } from '../services/websocket'
import SkeletonLoader from './SkeletonLoader.vue'

const userStore = useUserStore()
const showToast = inject('showToast')
const showConfirm = inject('showConfirm')
const showPrompt = inject('showPrompt')

const currentUsername = userStore.username

// ==================== 发帖 ====================
const newPost = ref({ type: 0, content: '', images: [] })
const publishing = ref(false)
const uploadingImage = ref(false)

async function handleImageSelect(e) {
  const files = Array.from(e.target.files || [])
  e.target.value = ''
  if (files.length === 0) return

  const remaining = 9 - newPost.value.images.length
  if (files.length > remaining) {
    showToast(`最多还能上传 ${remaining} 张图片`, 'warning')
    files.splice(remaining)
  }

  uploadingImage.value = true
  try {
    for (const file of files) {
      // 上传前预检大小，避免白白上传后被后端拒绝
      if (file.size > 5 * 1024 * 1024) {
        showToast(`「${file.name}」超过 5MB，请压缩后再上传`, 'warning')
        continue
      }
      const res = await postApi.uploadImage(file)
      if (res.data.code === 200) {
        newPost.value.images.push(res.data.data)
      }
    }
  } catch {
    // 拦截器已提示
  } finally {
    uploadingImage.value = false
  }
}

async function publishPost() {
  if (!newPost.value.content.trim()) return
  publishing.value = true
  try {
    const res = await postApi.create(newPost.value.type, newPost.value.content, newPost.value.images)
    if (res.data.code === 200) {
      showToast('发布成功！', 'success')
      newPost.value = { type: 0, content: '', images: [] }
      refresh()
    }
  } catch {
    // 拦截器已提示
  } finally {
    publishing.value = false
  }
}

// ==================== 帖子流 ====================
const posts = ref([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = 10
const hasMore = ref(true)
const filterType = ref(null)
const sortBy = ref('latest')
const searchKeyword = ref('')      // 输入框内容
const activeKeyword = ref('')      // 已生效的搜索词

async function loadFeed(append = false) {
  loading.value = true
  try {
    const res = await postApi.feed(pageNum.value, pageSize, filterType.value, sortBy.value, activeKeyword.value || null)
    if (res.data.code === 200) {
      const page = res.data.data
      const records = page.records || []
      posts.value = append ? [...posts.value, ...records] : records
      hasMore.value = posts.value.length < (page.total || 0)
    }
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function refresh() {
  pageNum.value = 1
  expandedPostId.value = null
  loadFeed(false)
}

function loadMore() {
  pageNum.value++
  loadFeed(true)
}

function changeFilter(type) {
  filterType.value = type
  refresh()
}

function changeSort(sort) {
  sortBy.value = sort
  refresh()
}

function doSearch() {
  activeKeyword.value = searchKeyword.value.trim()
  refresh()
}

function clearSearch() {
  searchKeyword.value = ''
  activeKeyword.value = ''
  refresh()
}

// ==================== 点赞 ====================
async function toggleLike(post) {
  try {
    const res = await postApi.toggleLike(post.id)
    if (res.data.code === 200) {
      const liked = res.data.data
      post.likedByMe = liked
      post.likeCount = Math.max(0, (post.likeCount || 0) + (liked ? 1 : -1))
    }
  } catch {
    // 拦截器已提示
  }
}

// ==================== 评论 ====================
const expandedPostId = ref(null)
const comments = ref([])
const loadingComments = ref(false)
const newComment = ref('')
const submittingComment = ref(false)

async function toggleComments(post) {
  if (expandedPostId.value === post.id) {
    expandedPostId.value = null
    return
  }
  expandedPostId.value = post.id
  newComment.value = ''
  loadingComments.value = true
  try {
    const res = await postApi.comments(post.id)
    if (res.data.code === 200) {
      comments.value = res.data.data || []
    }
  } catch {
    comments.value = []
  } finally {
    loadingComments.value = false
  }
}

async function submitComment(post) {
  if (!newComment.value.trim() || submittingComment.value) return
  submittingComment.value = true
  try {
    const res = await postApi.addComment(post.id, newComment.value)
    if (res.data.code === 200) {
      comments.value.push(res.data.data)
      post.commentCount = (post.commentCount || 0) + 1
      newComment.value = ''
    }
  } catch {
    // 拦截器已提示
  } finally {
    submittingComment.value = false
  }
}

async function removeComment(post, comment) {
  const ok = await showConfirm('确定要删除这条评论吗？', '🗑️')
  if (!ok) return
  try {
    const res = await postApi.deleteComment(comment.id)
    if (res.data.code === 200) {
      comments.value = comments.value.filter(c => c.id !== comment.id)
      post.commentCount = Math.max(0, (post.commentCount || 0) - 1)
      showToast('评论已删除', 'success')
    }
  } catch {
    // 拦截器已提示
  }
}

// ==================== 删帖 / 举报 ====================
async function removePost(post) {
  const ok = await showConfirm('确定要删除这条帖子吗？删除后点赞和评论也会一并清除。', '🗑️')
  if (!ok) return
  try {
    const res = await postApi.delete(post.id)
    if (res.data.code === 200) {
      posts.value = posts.value.filter(p => p.id !== post.id)
      if (expandedPostId.value === post.id) expandedPostId.value = null
      showToast('帖子已删除', 'success')
    }
  } catch {
    // 拦截器已提示
  }
}

async function reportTarget(targetType, targetId) {
  const { confirmed, text } = await showPrompt(
    '举报' + (targetType === 0 ? '帖子' : '评论') + '：请描述举报原因（选填，200 字以内）',
    '⚠️',
    '如：垃圾广告、不实信息、辱骂攻击…'
  )
  if (!confirmed) return
  try {
    const res = await postApi.report(targetType, targetId, text ? text.slice(0, 200) : '')
    if (res.data.code === 200) {
      showToast('举报已提交，感谢你的反馈', 'success')
    }
  } catch {
    // 拦截器已提示（重复举报等 400 提示）
  }
}

// ==================== 工具 ====================
const previewImage = ref(null)

function gridClass(count) {
  if (count === 1) return 'grid-1'
  if (count === 2 || count === 4) return 'grid-2'
  return 'grid-3'
}

/** 转义 HTML 后高亮评论中的 @用户名（与后端 MENTION_PATTERN 一致） */
function renderMention(content) {
  if (!content) return ''
  const escaped = content
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
  return escaped.replace(/@([A-Za-z0-9_\u4e00-\u9fa5]{1,50})/g, '<span class="mention">@$1</span>')
}

function formatTime(time) {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = (now - date) / 1000
  if (diff < 60) return '刚刚'
  if (diff < 3600) return Math.floor(diff / 60) + ' 分钟前'
  if (diff < 86400) return Math.floor(diff / 3600) + ' 小时前'
  if (diff < 86400 * 7) return Math.floor(diff / 86400) + ' 天前'
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

onMounted(() => {
  loadFeed(false)
  // 收到帖子评论/@提醒通知时，实时更新列表中的评论数，无需刷新页面
  unsubNotif = onNotification('user', (data) => {
    if (data.type !== 'POST_COMMENT' && data.type !== 'POST_MENTION') return
    const postId = data.postId || data.refId
    if (!postId) return
    const post = posts.value.find(p => p.id === postId)
    if (post) {
      post.commentCount = (post.commentCount || 0) + 1
      // 评论区正展开时同步拉取新评论
      if (expandedPostId.value === postId) {
        postApi.comments(postId).then(res => {
          if (res.data.code === 200) comments.value = res.data.data || []
        }).catch(() => {})
      }
    }
  })
})

onUnmounted(() => {
  if (unsubNotif) unsubNotif()
})

// ==================== 通知跳转定位 ====================
let unsubNotif = null
const highlightPostId = ref(null)

async function locatePost(postId) {
  if (!postId) return
  // 重置筛选到全部+最新并清空搜索词，确保目标帖子在列表里
  filterType.value = null
  sortBy.value = 'latest'
  searchKeyword.value = ''
  activeKeyword.value = ''
  pageNum.value = 1
  expandedPostId.value = null
  await loadFeed(false)
  await nextTick()
  const post = posts.value.find(p => p.id === postId)
  const el = document.getElementById('post-' + postId)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'center' })
    highlightPostId.value = postId
    setTimeout(() => { highlightPostId.value = null }, 2500)
    // 自动展开评论区，直接看到新评论
    if (post) toggleComments(post)
  } else {
    showToast('帖子不在当前列表中，可能已被删除', 'warning')
  }
}

defineExpose({ locatePost })
</script>

<style scoped>
.discover-feed {
  max-width: 960px;
  margin: 0 auto;
}

/* ========== 发帖卡片 ========== */
.publish-card {
  background: #fff;
  border-radius: 14px;
  padding: 18px 20px;
  margin-bottom: 18px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.06);
}

.publish-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  flex-wrap: wrap;
  gap: 8px;
}

.publish-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.type-switch {
  display: flex;
  gap: 8px;
}

.type-btn {
  padding: 5px 14px;
  border: 1px solid #e0e0e0;
  border-radius: 20px;
  background: #fff;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
  color: #666;
}

.type-btn.active {
  background: #667eea;
  border-color: #667eea;
  color: #fff;
}

.publish-textarea {
  width: 100%;
  border: 1px solid #e8e8e8;
  border-radius: 10px;
  padding: 12px 14px;
  font-size: 14px;
  resize: vertical;
  min-height: 76px;
  box-sizing: border-box;
  font-family: inherit;
  outline: none;
  transition: border-color 0.2s;
}

.publish-textarea:focus {
  border-color: #667eea;
}

.publish-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.publish-img-item {
  position: relative;
  width: 84px;
  height: 84px;
}

.publish-img-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 8px;
  cursor: zoom-in;
}

.img-remove-btn {
  position: absolute;
  top: -6px;
  right: -6px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  border: none;
  background: rgba(0, 0, 0, 0.65);
  color: #fff;
  font-size: 13px;
  line-height: 1;
  cursor: pointer;
}

.publish-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
  flex-wrap: wrap;
  gap: 8px;
}

.publish-tools {
  display: flex;
  align-items: center;
  gap: 10px;
}

.img-upload-btn {
  display: inline-block;
  padding: 6px 14px;
  border: 1px dashed #b8b8d8;
  border-radius: 8px;
  font-size: 13px;
  color: #667eea;
  cursor: pointer;
  transition: all 0.2s;
}

.img-upload-btn:hover:not(.disabled) {
  background: #f4f4ff;
}

.img-upload-btn.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.img-upload-btn input {
  display: none;
}

.img-count,
.uploading-tip {
  font-size: 12px;
  color: #999;
}

.publish-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.char-count {
  font-size: 12px;
  color: #aaa;
}

.char-count.warn {
  color: #e6a23c;
}

.publish-btn {
  padding: 8px 26px;
  border: none;
  border-radius: 20px;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: opacity 0.2s;
}

.publish-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* ========== 筛选栏 ========== */
.feed-filters {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  flex-wrap: wrap;
  gap: 8px;
}

.filter-tabs,
.sort-tabs {
  display: flex;
  gap: 6px;
}

.feed-search {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
  min-width: 200px;
  max-width: 320px;
}

.feed-search-input {
  flex: 1;
  padding: 7px 12px;
  border: 1px solid #e0e0e0;
  border-radius: 18px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.feed-search-input:focus {
  border-color: #667eea;
}

.feed-search-btn {
  padding: 6px 14px;
  border: none;
  border-radius: 18px;
  background: #667eea;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
  white-space: nowrap;
}

.feed-search-clear {
  border: none;
  background: #eee;
  color: #888;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
  flex-shrink: 0;
}

.filter-tab,
.sort-tab {
  padding: 6px 14px;
  border: none;
  border-radius: 18px;
  background: #fff;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
  transition: all 0.2s;
}

.filter-tab.active,
.sort-tab.active {
  background: #667eea;
  color: #fff;
}

/* ========== 帖子卡片 ========== */
.feed-loading {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.feed-empty {
  text-align: center;
  padding: 60px 0;
  color: #999;
}

.empty-icon {
  font-size: 42px;
  margin-bottom: 10px;
}

/* 双列瀑布流：卡片按列填充，窄屏回落单列 */
.post-list {
  columns: 2;
  column-gap: 14px;
}

.post-card {
  background: #fff;
  border-radius: 14px;
  padding: 16px 20px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.06);
  break-inside: avoid;
  margin-bottom: 14px;
  transition: box-shadow 0.4s ease, background 0.4s ease;
}

.post-card.highlighted {
  background: #fff8ec;
  box-shadow: 0 0 0 2px #f0a35e;
}

.post-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.post-author {
  display: flex;
  align-items: center;
  gap: 10px;
}

.author-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
}

.author-avatar-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  font-size: 16px;
  font-weight: 600;
}

.author-info {
  display: flex;
  flex-direction: column;
}

.author-name {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.post-time {
  font-size: 12px;
  color: #aaa;
}

.post-type-badge {
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
}

.post-type-badge.share {
  background: #eef2ff;
  color: #667eea;
}

.post-type-badge.help {
  background: #fff1f0;
  color: #f56c6c;
}

.post-content {
  font-size: 14px;
  color: #333;
  line-height: 1.7;
  margin: 0 0 10px;
  white-space: pre-wrap;
  word-break: break-word;
}

/* 图片网格 */
.post-images {
  display: grid;
  gap: 6px;
  margin-bottom: 10px;
}

.post-images.grid-1 {
  grid-template-columns: minmax(0, 320px);
}

.post-images.grid-2 {
  grid-template-columns: repeat(2, 1fr);
  max-width: 440px;
}

.post-images.grid-3 {
  grid-template-columns: repeat(3, 1fr);
  max-width: 480px;
}

.post-img {
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
  border-radius: 8px;
  cursor: zoom-in;
  background: #f5f5f5;
}

.post-images.grid-1 .post-img {
  aspect-ratio: auto;
  max-height: 380px;
}

/* 操作栏 */
.post-actions {
  display: flex;
  gap: 8px;
  border-top: 1px solid #f2f2f2;
  padding-top: 10px;
}

.action-btn {
  padding: 5px 14px;
  border: none;
  border-radius: 16px;
  background: transparent;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  transition: background 0.2s;
}

.action-btn:hover {
  background: #f5f5fa;
}

.action-btn.liked {
  color: #f56c6c;
}

.action-btn.danger:hover {
  background: #fff1f0;
  color: #f56c6c;
}

/* ========== 评论区 ========== */
.comment-section {
  margin-top: 10px;
  background: #fafafc;
  border-radius: 10px;
  padding: 12px 14px;
}

.comment-loading,
.comment-empty {
  font-size: 13px;
  color: #999;
  text-align: center;
  padding: 8px 0;
}

.comment-item {
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
}

.comment-item:last-of-type {
  border-bottom: none;
}

.comment-main {
  font-size: 13px;
  line-height: 1.6;
}

.comment-author {
  font-weight: 600;
  color: #667eea;
  margin-right: 8px;
}

.comment-content {
  color: #333;
  word-break: break-word;
}

.comment-content :deep(.mention) {
  color: #667eea;
  font-weight: 600;
}

.comment-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 3px;
}

.comment-time {
  font-size: 11px;
  color: #bbb;
}

.comment-del-btn,
.comment-report-btn {
  border: none;
  background: none;
  font-size: 11px;
  color: #999;
  cursor: pointer;
  padding: 0;
}

.comment-del-btn:hover {
  color: #f56c6c;
}

.comment-report-btn:hover {
  color: #e6a23c;
}

.comment-input-row {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.comment-input {
  flex: 1;
  border: 1px solid #e5e5e5;
  border-radius: 18px;
  padding: 8px 14px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.comment-input:focus {
  border-color: #667eea;
}

.comment-submit-btn {
  padding: 6px 18px;
  border: none;
  border-radius: 18px;
  background: #667eea;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
}

.comment-submit-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* ========== 加载更多 ========== */
.load-more-wrap {
  column-span: all;
  text-align: center;
  padding: 12px 0 20px;
}

.load-more-btn {
  padding: 8px 32px;
  border: 1px solid #dcdcf0;
  border-radius: 20px;
  background: #fff;
  color: #667eea;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.load-more-btn:hover:not(:disabled) {
  background: #f4f4ff;
}

.load-more-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.no-more-tip {
  font-size: 12px;
  color: #bbb;
}

/* ========== 图片预览 ========== */
.img-preview-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.82);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
  cursor: zoom-out;
}

.img-preview-full {
  max-width: 92vw;
  max-height: 90vh;
  border-radius: 6px;
  object-fit: contain;
}

/* 移动端适配 */
@media (max-width: 600px) {
  .post-list {
    columns: 1;
  }

  .publish-card,
  .post-card {
    padding: 14px;
    border-radius: 10px;
  }

  .feed-filters {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
