<template>
  <div class="user-home">
    <!-- ========== 顶部导航栏 ========== -->
    <nav class="navbar">
      <div class="nav-brand">
        <span class="brand-icon">🐾</span>
        <span class="brand-text">宠物管理系统</span>
      </div>
      <!-- 汉堡菜单按钮（移动端） -->
      <button class="nav-hamburger" @click="showMobileNav = !showMobileNav" title="菜单">
        <span class="hamburger-bar"></span>
        <span class="hamburger-bar"></span>
        <span class="hamburger-bar"></span>
      </button>
      <div :class="['nav-tabs', { 'nav-tabs-open': showMobileNav }]">
        <button
          :class="['nav-tab-btn', { active: activeTab === 'pets' }]"
          @click="activeTab = 'pets'; showMobileNav = false"
        >
          🐶 宠物列表
        </button>
        <button
          :class="['nav-tab-btn', { active: activeTab === 'discover' }]"
          @click="activeTab = 'discover'; showMobileNav = false"
        >
          🌍 发现
        </button>
        <button
          :class="['nav-tab-btn', { active: activeTab === 'adoptions' }]"
          @click="activeTab = 'adoptions'; loadMyAdoptions(); loadMyAppointments(); showMobileNav = false"
        >
          📋 我的领养
        </button>
        <button
          :class="['nav-tab-btn', { active: activeTab === 'mypets' }]"
          @click="activeTab = 'mypets'; loadMyPets(); showMobileNav = false"
        >
          🏠 我的宠物
        </button>
        <button
          :class="['nav-tab-btn', { active: activeTab === 'profile' }]"
          @click="activeTab = 'profile'; loadProfile(); showMobileNav = false"
        >
          👤 个人中心
        </button>
        <button
          :class="['nav-tab-btn', { active: activeTab === 'favorites' }]"
          @click="activeTab = 'favorites'; loadFavorites(); showMobileNav = false"
        >
          ❤ 我的收藏
        </button>
      </div>
      <div class="nav-actions">
        <NotificationBell type="user" @navigate="handleNotifNavigate" />
        <div class="user-greeting">
          <img
            v-if="profile.avatar"
            :src="profile.avatar"
            class="nav-avatar"
            alt="头像"
          />
          <div v-else class="nav-avatar-placeholder">
            {{ (profile.nickname || profile.username || '用')[0] }}
          </div>
          <span class="greeting-text">你好，{{ profile.nickname || profile.username || '用户' }}</span>
        </div>
        <button class="btn-outline btn-sm" @click="showChangePassword = true">修改密码</button>
        <button class="btn-outline btn-sm btn-logout" @click="handleLogout">退出登录</button>
      </div>
    </nav>

    <!-- ========== 系统公告 ========== -->
    <div v-if="announcements.length > 0 && showAnnouncements" class="announcement-banner">
      <div class="announcement-banner-header">
        <span class="announcement-banner-title">📢 系统公告</span>
        <button class="announcement-close" @click="showAnnouncements = false">&times;</button>
      </div>
      <div class="announcement-banner-list">
        <div v-for="a in announcements" :key="a.id" class="announcement-banner-item">
          <strong>{{ a.title }}</strong>
          <span class="announcement-banner-content">{{ a.content }}</span>
        </div>
      </div>
    </div>

    <!-- ========== 宠物列表 Tab ========== -->
    <div v-if="activeTab === 'pets'" class="content-area">
      <!-- 高级搜索栏 -->
      <div class="search-panel">
        <div class="search-row">
          <div class="search-field">
            <label class="search-label">宠物名称</label>
            <input
              v-model="searchForm.name"
              type="text"
              class="form-input"
              placeholder="输入名称搜索..."
              @keyup.enter="searchPets"
            />
          </div>
          <div class="search-field">
            <label class="search-label">种类</label>
            <select v-model="searchForm.species" class="form-input">
              <option value="">全部种类</option>
              <option v-for="s in speciesList" :key="s.name" :value="s.name">{{ s.name }}</option>
            </select>
          </div>
          <div class="search-field search-field-range">
            <label class="search-label">年龄范围</label>
            <div class="range-inputs">
              <input
                v-model.number="searchForm.minAge"
                type="number"
                class="form-input range-input"
                placeholder="最小"
                min="0"
              />
              <span class="range-sep">—</span>
              <input
                v-model.number="searchForm.maxAge"
                type="number"
                class="form-input range-input"
                placeholder="最大"
                min="0"
              />
            </div>
          </div>
          <div class="search-field">
            <label class="search-label">健康状态</label>
            <select v-model="searchForm.healthStatus" class="form-input">
              <option value="">全部状态</option>
              <option value="优秀">优秀</option>
              <option value="良好">良好</option>
              <option value="一般">一般</option>
              <option value="较差">较差</option>
            </select>
          </div>
          <div class="search-field">
            <label class="search-label">排序方式</label>
            <select v-model="searchForm.sortBy" class="form-input">
              <option value="">默认排序</option>
              <option value="name_asc">名称 A-Z</option>
              <option value="name_desc">名称 Z-A</option>
              <option value="age_asc">年龄从小到大</option>
              <option value="age_desc">年龄从大到小</option>
              <option value="health_desc">健康状态（好→差）</option>
              <option value="health_asc">健康状态（差→好）</option>
            </select>
          </div>
        </div>
        <div class="search-actions">
          <button class="btn-primary" @click="searchPets">🔍 搜索</button>
          <button class="btn-outline" @click="resetSearch">↻ 重置</button>
        </div>
      </div>

      <!-- 宠物卡片网格 -->
      <div v-if="loading" class="pet-grid">
        <SkeletonLoader v-for="i in 6" :key="i" type="card" />
      </div>
      <div v-else-if="pets.length === 0">
        <EmptyState type="pets" title="暂无宠物信息" description="还没有添加任何宠物，快去添加第一只吧" action-text="去看看" @action="activeTab = 'pets'" />
      </div>
      <div v-else class="pet-grid">
        <div
          v-for="pet in pets"
          :key="pet.id"
          class="pet-card"
          @click="openDetail(pet)"
        >
          <div class="pet-image">
            <button class="fav-btn" :class="{ favorited: favoriteIds.has(pet.id) }" @click.stop="toggleFavorite(pet.id)" :title="favoriteIds.has(pet.id) ? '取消收藏' : '收藏'">
              {{ favoriteIds.has(pet.id) ? '❤️' : '🤍' }}
            </button>
            <img v-if="pet.image" :src="pet.image" :alt="pet.name" />
            <div v-else class="no-image">🐾</div>
          </div>
          <div class="pet-info">
            <h3 class="pet-name">{{ pet.name }}</h3>
            <div class="pet-meta">
              <span class="species-tag">{{ pet.species || '未知' }}</span>
              <span class="age-tag">{{ pet.age }}岁</span>
              <span :class="['gender-tag', genderClass(pet.gender)]">
                {{ pet.gender || '未知' }}
              </span>
            </div>
            <div class="pet-health-badge">
              <span class="health-badge" :class="statusClass(pet.healthStatus)">{{ pet.healthStatus }}</span>
            </div>
            <!-- 领养状态/按钮 -->
            <div v-if="getAdoptionLabel(pet.id)" class="adoption-status-label" :class="adoptionStatuses[pet.id] === 1 ? 'adopted' : 'pending'">
              {{ getAdoptionLabel(pet.id) }}
            </div>
            <button
              v-else
              class="btn-success btn-sm adopt-btn"
              @click.stop="applyAdoption(pet)"
            >
              申请领养
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 发现社区 Tab ========== -->
    <div v-if="activeTab === 'discover'" class="content-area">
      <DiscoverFeed ref="discoverRef" />
    </div>

    <!-- ========== 我的领养 Tab ========== -->
    <div v-if="activeTab === 'adoptions'" class="content-area">
      <h2 class="section-title">我的领养记录</h2>
      <div v-if="loadingAdoptions" class="skeleton-adoptions">
        <SkeletonLoader v-for="i in 5" :key="i" type="table-row" :cols="6" />
      </div>
      <div v-else-if="myAdoptions.length === 0">
        <EmptyState type="adoptions" title="暂无领养申请" description="还没有提交过领养申请，去宠物列表看看有没有心仪的毛孩子吧" action-text="浏览宠物" @action="activeTab = 'pets'" />
      </div>
      <div v-else class="adoption-table-wrapper">
        <table class="data-table">
          <thead>
            <tr>
              <th>申请编号</th>
              <th>宠物名称</th>
              <th>宠物种类</th>
              <th>申请时间</th>
              <th>状态</th>
              <th>审核意见</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="a in myAdoptions" :key="a.adoptionId">
              <td>#{{ a.adoptionId }}</td>
              <td>{{ a.petName || '-' }}</td>
              <td>{{ a.petSpecies || '-' }}</td>
              <td>{{ formatTime(a.createTime) }}</td>
              <td>
                <span :class="['status-badge', adoptionStatusClass(a.status)]">
                  {{ adoptionStatusText(a.status) }}
                </span>
              </td>
              <td class="review-comment-cell" :title="a.reviewComment || ''">{{ a.reviewComment || '-' }}</td>
              <td>
                <button class="btn-outline btn-sm" @click="showTimeline(a.adoptionId)">查看进度</button>
                <button v-if="a.status === 0" class="btn-outline btn-sm cancel-adoption-btn" @click="cancelAdoption(a)">取消申请</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <h2 class="section-title appointment-title">我的看宠预约</h2>
      <div v-if="loadingAppointments" class="skeleton-adoptions">
        <SkeletonLoader v-for="i in 3" :key="i" type="table-row" :cols="6" />
      </div>
      <div v-else-if="myAppointments.length === 0" class="no-appointments">暂无看宠预约，可在宠物详情中点击「预约看宠」到店探望心仪的毛孩子</div>
      <div v-else class="adoption-table-wrapper">
        <table class="data-table">
          <thead>
            <tr>
              <th>宠物</th>
              <th>到店日期</th>
              <th>时间段</th>
              <th>联系电话</th>
              <th>状态</th>
              <th>处理意见</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="ap in myAppointments" :key="ap.id">
              <td>{{ ap.petName || '-' }}<span v-if="ap.petSpecies" class="appt-species">（{{ ap.petSpecies }}）</span></td>
              <td>{{ ap.visitDate }}</td>
              <td>{{ ap.timeSlot }}</td>
              <td>{{ ap.phone || '-' }}</td>
              <td>
                <span :class="['status-badge', appointmentStatusClass(ap.status)]">
                  {{ appointmentStatusText(ap.status) }}
                </span>
              </td>
              <td class="review-comment-cell" :title="ap.reviewComment || ''">{{ ap.reviewComment || '-' }}</td>
              <td>
                <button v-if="ap.status === 0 || ap.status === 1" class="btn-outline btn-sm cancel-adoption-btn" @click="cancelAppointment(ap)">取消预约</button>
                <span v-else>-</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ========== 我的宠物 Tab ========== -->
    <div v-if="activeTab === 'mypets'" class="content-area">
      <h2 class="section-title">我的宠物</h2>
      <div v-if="loadingMyPets" class="pet-grid">
        <SkeletonLoader v-for="i in 3" :key="i" type="card" />
      </div>
      <div v-else-if="myPets.length === 0">
        <EmptyState type="pets" title="还没有属于你的宠物" description="领养申请通过后，毛孩子就会出现在这里" action-text="去领养" @action="activeTab = 'pets'" />
      </div>
      <div v-else class="pet-grid">
        <div
          v-for="item in myPets"
          :key="item.adoptionId"
          class="pet-card"
          @click="openDetail(item.pet)"
        >
          <div class="pet-image">
            <img v-if="item.pet.image" :src="item.pet.image" :alt="item.pet.name" />
            <div v-else class="no-image">🐾</div>
          </div>
          <div class="pet-info">
            <h3 class="pet-name">{{ item.pet.name }}</h3>
            <div class="pet-meta">
              <span class="species-tag">{{ item.pet.species || '未知' }}</span>
              <span class="age-tag">{{ item.pet.age }}岁</span>
              <span :class="['gender-tag', genderClass(item.pet.gender)]">
                {{ item.pet.gender || '未知' }}
              </span>
            </div>
            <div class="pet-health-badge">
              <span class="health-badge" :class="statusClass(item.pet.healthStatus)">{{ item.pet.healthStatus }}</span>
            </div>
            <div class="my-pet-adopt-time">🏠 领养于 {{ formatTime(item.adoptTime) }}</div>
            <button class="btn-primary btn-sm my-pet-health-btn" @click.stop="openDetail(item.pet)">
              🩺 查看健康档案
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 个人中心 Tab ========== -->
    <div v-if="activeTab === 'profile'" class="content-area">
      <h2 class="section-title">个人中心</h2>
      <div class="profile-layout">
        <!-- 头像区域 -->
        <div class="profile-avatar-section card">
          <div class="avatar-wrapper">
            <img
              v-if="profile.avatar"
              :src="profile.avatar"
              class="profile-avatar-img"
              alt="头像"
            />
            <div v-else class="profile-avatar-placeholder">
              {{ (profile.nickname || profile.username || '用')[0] }}
            </div>
            <div class="avatar-overlay" @click="triggerAvatarUpload">
              <span>更换头像</span>
            </div>
          </div>
          <input
            ref="avatarInput"
            type="file"
            accept="image/*"
            style="display: none"
            @change="handleAvatarUpload"
          />
          <p class="avatar-hint">点击头像上传新图片</p>
          <div class="profile-role-badge">
            {{ profile.role === 'ADMIN' ? '管理员' : '普通用户' }}
          </div>
          <p class="profile-join-date">
            注册时间：{{ profile.createTime ? formatTime(profile.createTime) : '-' }}
          </p>
        </div>

        <!-- 个人信息表单 -->
        <div class="profile-form-section card">
          <h3 class="form-section-title">基本信息</h3>
          <div class="form-group">
            <label>用户名</label>
            <input
              :value="profile.username"
              type="text"
              class="form-input"
              disabled
            />
          </div>
          <div class="form-group">
            <label>昵称</label>
            <input
              v-model="profileForm.nickname"
              type="text"
              class="form-input"
              placeholder="请输入昵称"
            />
          </div>
          <div class="form-group">
            <label>手机号</label>
            <div class="phone-display-row">
              <span class="phone-display-value" :class="{ 'no-phone': !profile.phone }">
                {{ profile.phone || '未绑定' }}
              </span>
              <button
                v-if="!profile.phone"
                class="btn-primary btn-sm"
                @click="showBindPhone = true"
              >
                绑定手机号
              </button>
              <template v-else>
                <button class="btn-outline btn-sm" @click="showChangePhone = true">修改</button>
                <button
                  v-if="!profile.phoneVerified"
                  class="btn-outline btn-sm"
                  @click="showVerifyPhone = true"
                >
                  去验证
                </button>
                <span v-else class="phone-verified-badge">✓ 已验证</span>
              </template>
            </div>
          </div>
          <div class="form-group">
            <label>邮箱</label>
            <input
              v-model="profileForm.email"
              type="email"
              class="form-input"
              placeholder="请输入邮箱"
            />
          </div>
          <div class="form-group">
            <label>个人简介</label>
            <textarea
              v-model="profileForm.bio"
              class="form-input profile-bio"
              placeholder="介绍一下自己吧..."
              rows="4"
            ></textarea>
          </div>
          <div class="form-actions">
            <button
              class="btn-primary"
              :disabled="savingProfile"
              @click="saveProfile"
            >
              {{ savingProfile ? '保存中...' : '💾 保存修改' }}
            </button>
          </div>
        </div>
      </div>

      <!-- 安全中心：最近登录记录 -->
      <div class="security-section card">
        <div class="security-header">
          <h3 class="form-section-title">🔒 安全中心</h3>
          <span class="security-hint">修改密码后，所有已登录设备将自动下线</span>
        </div>
        <h4 class="security-subtitle">最近登录记录</h4>
        <div v-if="loadingLoginHistory" class="security-loading">加载中...</div>
        <table v-else-if="loginRecords.length" class="login-history-table">
          <thead>
            <tr>
              <th>时间</th>
              <th>IP 地址</th>
              <th>结果</th>
              <th>详情</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in loginRecords" :key="r.id">
              <td>{{ formatTime(r.createTime) }}</td>
              <td>{{ r.ip || '-' }}</td>
              <td>
                <span :class="['login-result-badge', r.success === 1 ? 'ok' : 'fail']">
                  {{ r.success === 1 ? '成功' : '失败' }}
                </span>
              </td>
              <td class="login-detail">{{ r.detail || '-' }}</td>
            </tr>
          </tbody>
        </table>
        <div v-else class="security-loading">暂无登录记录</div>
      </div>
    </div>

    <!-- ========== 我的收藏 ========== -->
    <div v-if="activeTab === 'favorites'" class="content-area">
      <h2 class="section-title">我的收藏</h2>
      <div v-if="loadingFavorites" class="pet-grid">
        <SkeletonLoader v-for="i in 4" :key="i" type="card" />
      </div>
      <div v-else-if="favoritePets.length === 0">
        <EmptyState type="favorites" title="还没有收藏任何宠物" description="点击宠物卡片上的爱心按钮即可收藏" action-text="去逛逛" @action="activeTab = 'pets'" />
      </div>
      <div v-else class="pet-grid">
        <div v-for="pet in favoritePets" :key="pet.petId" class="pet-card" @click="openDetail({ id: pet.petId, name: pet.petName, species: pet.petSpecies, age: pet.petAge, gender: pet.petGender, healthStatus: pet.petHealthStatus, image: pet.petImage })">
          <div class="pet-image">
            <img v-if="pet.petImage" :src="pet.petImage" :alt="pet.petName" />
            <div v-else class="no-image">🐾</div>
            <button class="fav-btn favorited" @click.stop="toggleFavorite(pet.petId)">❤️</button>
          </div>
          <div class="pet-info">
            <h3 class="pet-name">{{ pet.petName }}</h3>
            <div class="pet-meta">
              <span class="species-tag">{{ pet.petSpecies || '未知' }}</span>
              <span class="age-tag">{{ pet.petAge }}岁</span>
            </div>
            <div class="pet-health-badge">
              <span class="health-badge" :class="statusClass(pet.petHealthStatus)">{{ pet.petHealthStatus }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 宠物详情弹窗 ========== -->
    <div v-if="detailPet" class="modal-overlay" @click.self="detailPet = null">
      <div class="modal-content detail-modal">
        <button class="modal-close" @click="detailPet = null">&times;</button>

        <!-- 图片轮播 -->
        <div v-if="loadingDetailImages" class="carousel carousel-skeleton">
          <div class="skeleton-image large shimmer"></div>
        </div>
        <div v-else class="carousel">
          <div class="carousel-track">
            <div
              v-for="(img, idx) in carouselImages"
              :key="img.id || idx"
              v-show="idx === carouselIndex"
              class="carousel-slide"
            >
              <img :src="img.imageUrl" :alt="detailPet.name + ' 图片' + (idx + 1)" />
            </div>
            <div v-if="carouselImages.length === 0" class="carousel-slide carousel-placeholder">
              <div class="no-image large">🐾</div>
              <p>暂无图片</p>
            </div>
          </div>
          <button
            v-if="carouselImages.length > 1"
            class="carousel-btn carousel-prev"
            @click="prevSlide"
          >
            ‹
          </button>
          <button
            v-if="carouselImages.length > 1"
            class="carousel-btn carousel-next"
            @click="nextSlide"
          >
            ›
          </button>
          <div v-if="carouselImages.length > 1" class="carousel-dots">
            <span
              v-for="(img, idx) in carouselImages"
              :key="'dot-' + idx"
              :class="['carousel-dot', { active: idx === carouselIndex }]"
              @click="carouselIndex = idx"
            ></span>
          </div>
        </div>

        <!-- 宠物信息 -->
        <div class="detail-info">
          <h2 class="detail-pet-name">{{ detailPet.name }}</h2>
          <div class="detail-meta">
            <div class="meta-row">
              <span class="meta-label">种类</span>
              <span class="meta-value">{{ detailPet.species || '未知' }}</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">年龄</span>
              <span class="meta-value">{{ detailPet.age }} 岁</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">性别</span>
              <span class="meta-value">{{ detailPet.gender || '未知' }}</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">健康状态</span>
              <span class="meta-value">
                <span class="health-badge" :class="statusClass(detailPet.healthStatus)">{{ detailPet.healthStatus }}</span>
              </span>
            </div>
          </div>
          <div class="detail-health-badge">
            <span class="health-badge large" :class="statusClass(detailPet.healthStatus)">{{ detailPet.healthStatus }}</span>
          </div>

          <!-- 健康档案 -->
          <div class="health-records-section">
            <h4 class="health-records-title">📋 健康档案</h4>

            <!-- 统计卡片 -->
            <div v-if="healthSummary" class="health-summary-cards">
              <div class="health-stat-card">
                <div class="stat-number">{{ healthSummary.vaccinationCount || 0 }}</div>
                <div class="stat-label">疫苗接种</div>
              </div>
              <div class="health-stat-card">
                <div class="stat-number">{{ healthSummary.medicalRecordCount || 0 }}</div>
                <div class="stat-label">病历记录</div>
              </div>
              <div class="health-stat-card">
                <div class="stat-number">{{ healthSummary.checkupCount || 0 }}</div>
                <div class="stat-label">体检次数</div>
              </div>
              <div class="health-stat-card">
                <div class="stat-number" :class="{ 'stat-danger': healthSummary.overdueAlerts > 0 }">{{ healthSummary.overdueAlerts || 0 }}</div>
                <div class="stat-label">逾期提醒</div>
              </div>
            </div>

            <!-- Tab 切换 -->
            <div class="health-tab-bar">
              <button :class="['health-tab-btn', { active: healthTab === 'timeline' }]" @click="healthTab = 'timeline'">时间线</button>
              <button :class="['health-tab-btn', { active: healthTab === 'vaccine' }]" @click="healthTab = 'vaccine'">疫苗记录</button>
              <button :class="['health-tab-btn', { active: healthTab === 'medical' }]" @click="healthTab = 'medical'">病历记录</button>
              <button :class="['health-tab-btn', { active: healthTab === 'checkup' }]" @click="healthTab = 'checkup'">体检记录</button>
              <button :class="['health-tab-btn', { active: healthTab === 'metrics' }]" @click="healthTab = 'metrics'">健康指标</button>
            </div>

            <!-- 时间线 -->
            <div v-if="healthTab === 'timeline' && healthSummary && healthSummary.timeline">
              <div v-for="(item, idx) in healthSummary.timeline" :key="idx" class="timeline-item">
                <div :class="['timeline-dot', item.level || 'normal']"></div>
                <div class="timeline-content">
                  <h4>{{ item.title }}</h4>
                  <p>{{ item.description }}</p>
                  <span class="timeline-time">{{ item.date }}</span>
                </div>
              </div>
              <div v-if="!healthSummary.timeline.length" class="no-comments">暂无健康事件记录</div>
            </div>

            <!-- 疫苗记录 -->
            <div v-if="healthTab === 'vaccine' && healthSummary && healthSummary.vaccinations">
              <div v-for="v in healthSummary.vaccinations" :key="v.id" class="record-card">
                <div class="record-header">
                  <strong>{{ v.name }}</strong>
                  <span v-if="v.overdue" class="overdue-badge">已逾期</span>
                </div>
                <p>接种日期：{{ v.date || '-' }}</p>
                <p v-if="v.nextDate">下次接种：{{ v.nextDate }}</p>
                <p v-if="v.notes">备注：{{ v.notes }}</p>
              </div>
              <div v-if="!healthSummary.vaccinations.length" class="no-comments">暂无疫苗记录</div>
            </div>

            <!-- 病历记录 -->
            <div v-if="healthTab === 'medical' && healthSummary && healthSummary.medicalRecords">
              <div v-for="m in healthSummary.medicalRecords" :key="m.id" class="record-card">
                <div class="record-header">
                  <strong>{{ m.diagnosis || m.title }}</strong>
                  <span class="timeline-time">{{ m.date }}</span>
                </div>
                <p v-if="m.symptoms">症状：{{ m.symptoms }}</p>
                <p v-if="m.treatment">治疗方案：{{ m.treatment }}</p>
                <p v-if="m.notes">备注：{{ m.notes }}</p>
              </div>
              <div v-if="!healthSummary.medicalRecords.length" class="no-comments">暂无病历记录</div>
            </div>

            <!-- 体检记录 -->
            <div v-if="healthTab === 'checkup' && healthSummary && healthSummary.checkups">
              <div v-for="c in healthSummary.checkups" :key="c.id" class="record-card">
                <div class="record-header">
                  <strong>{{ c.name || '定期体检' }}</strong>
                  <span v-if="c.overdue" class="overdue-badge">已逾期</span>
                </div>
                <p>日期：{{ c.date || '-' }}</p>
                <p v-if="c.result">结果：{{ c.result }}</p>
                <p v-if="c.notes">备注：{{ c.notes }}</p>
              </div>
              <div v-if="!healthSummary.checkups.length" class="no-comments">暂无体检记录</div>
            </div>

            <!-- 健康指标 -->
            <div v-if="healthTab === 'metrics' && healthSummary && healthSummary.metrics">
              <div v-for="mt in healthSummary.metrics" :key="mt.id" class="record-card">
                <div class="record-header">
                  <strong>{{ mt.name }}</strong>
                  <span class="timeline-time">{{ mt.date }}</span>
                </div>
                <p>数值：{{ mt.value }} {{ mt.unit || '' }}</p>
                <p v-if="mt.notes">备注：{{ mt.notes }}</p>
              </div>
              <div v-if="!healthSummary.metrics.length" class="no-comments">暂无健康指标记录</div>
            </div>

            <!-- 无数据提示 -->
            <div v-if="!healthSummary" class="no-comments">健康档案加载中...</div>
          </div>

          <!-- 评论区 -->
          <div class="comments-section">
            <h4>💬 评论留言</h4>
            <div class="comment-input">
              <input v-model="newComment" type="text" placeholder="写点什么吧..." maxlength="500" @keyup.enter="submitComment" />
              <button class="btn-primary btn-sm" @click="submitComment" :disabled="!newComment.trim()">发送</button>
            </div>
            <div class="comment-list">
              <div v-if="petComments.length === 0" class="no-comments">暂无评论，来抢沙发吧~</div>
              <div v-for="c in petComments" :key="c.id" class="comment-item">
                <div class="comment-header">
                  <span class="comment-user">{{ c.username }}</span>
                  <span class="comment-time">{{ formatTime(c.createTime) }}</span>
                  <button v-if="c.username === userStore.username" class="comment-delete" @click="deleteComment(c.id)">&times;</button>
                </div>
                <p class="comment-text">{{ c.content }}</p>
              </div>
            </div>
          </div>
          <!-- 领养状态/按钮（详情弹窗） -->
          <div v-if="getAdoptionLabel(detailPet.id)" class="adoption-status-label large" :class="adoptionStatuses[detailPet.id] === 1 ? 'adopted' : 'pending'">
            {{ getAdoptionLabel(detailPet.id) }}
          </div>
          <button
            v-else
            class="btn-success adopt-btn large"
            @click="applyAdoption(detailPet)"
          >
            🐾 申请领养
          </button>
          <button
            v-if="detailPet.petAdoptionStatus !== 2"
            class="btn-outline appointment-btn large"
            @click="openAppointmentModal(detailPet)"
          >
            📅 预约看宠
          </button>
        </div>
      </div>
    </div>

    <!-- ========== 领养进度弹窗 ========== -->
    <div v-if="showTimelineModal" class="modal-overlay" @click.self="showTimelineModal = false">
      <div class="modal-content timeline-modal">
        <button class="modal-close" @click="showTimelineModal = false">&times;</button>
        <h2 class="modal-title">领养进度</h2>
        <div class="timeline">
          <div v-for="(step, idx) in timelineSteps" :key="idx" class="timeline-item" :class="{ completed: step.completed, pending: !step.completed }">
            <div class="timeline-dot">{{ step.completed ? '✓' : (idx + 1) }}</div>
            <div class="timeline-content">
              <h4>{{ step.step }}</h4>
              <p>{{ step.description }}</p>
              <span v-if="step.time" class="timeline-time">{{ formatTime(step.time) }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 预约看宠弹窗 ========== -->
    <div v-if="showAppointmentModal" class="modal-overlay" @click.self="showAppointmentModal = false">
      <div class="modal-content password-modal">
        <button class="modal-close" @click="showAppointmentModal = false">&times;</button>
        <h2 class="modal-title">预约看宠 · {{ appointmentPet?.name }}</h2>
        <div class="form-group">
          <label>到店日期</label>
          <input v-model="appointmentForm.visitDate" type="date" class="form-input" :min="todayStr" />
        </div>
        <div class="form-group">
          <label>时间段</label>
          <select v-model="appointmentForm.timeSlot" class="form-input">
            <option value="上午 10:00-12:00">上午 10:00-12:00</option>
            <option value="下午 14:00-17:00">下午 14:00-17:00</option>
            <option value="晚上 18:00-20:00">晚上 18:00-20:00</option>
          </select>
        </div>
        <div class="form-group">
          <label>联系电话</label>
          <input v-model="appointmentForm.phone" type="text" class="form-input" maxlength="20" placeholder="方便店员联系你的电话（选填）" />
        </div>
        <div class="form-group">
          <label>备注留言</label>
          <textarea v-model="appointmentForm.remark" class="form-input" rows="3" maxlength="300" placeholder="想了解的事项（选填）"></textarea>
        </div>
        <div class="modal-actions">
          <button class="btn-outline" @click="showAppointmentModal = false">取消</button>
          <button class="btn-primary" :disabled="!appointmentForm.visitDate || submittingAppointment" @click="submitAppointment">{{ submittingAppointment ? '提交中...' : '提交预约' }}</button>
        </div>
      </div>
    </div>

    <!-- ========== 修改密码弹窗 ========== -->
    <div v-if="showChangePassword" class="modal-overlay" @click.self="showChangePassword = false">
      <div class="modal-content password-modal">
        <button class="modal-close" @click="showChangePassword = false">&times;</button>
        <h2 class="modal-title">修改密码</h2>
        <div class="form-group">
          <label>原密码</label>
          <input v-model="pwd.oldPassword" type="password" class="form-input" placeholder="请输入原密码" />
        </div>
        <div class="form-group">
          <label>新密码</label>
          <input v-model="pwd.newPassword" type="password" class="form-input" placeholder="至少8位，含大小写字母和数字" />
          <div v-if="pwd.newPassword" class="pwd-strength">
            <div class="pwd-strength-bar">
              <div class="pwd-strength-fill" :class="changePwdStrengthClass"></div>
            </div>
            <span class="pwd-strength-text" :class="changePwdStrengthClass">{{ changePwdStrengthText }}</span>
          </div>
          <div class="pwd-requirements">
            <span :class="{ met: pwd.newPassword.length >= 8 }">✓ 至少8位</span>
            <span :class="{ met: /[A-Z]/.test(pwd.newPassword) }">✓ 大写字母</span>
            <span :class="{ met: /[a-z]/.test(pwd.newPassword) }">✓ 小写字母</span>
            <span :class="{ met: /\d/.test(pwd.newPassword) }">✓ 数字</span>
          </div>
        </div>
        <div class="form-group">
          <label>确认新密码</label>
          <input v-model="pwd.confirmPassword" type="password" class="form-input" placeholder="再次输入新密码" />
        </div>
        <div class="modal-actions">
          <button class="btn-outline" @click="showChangePassword = false">取消</button>
          <button class="btn-primary" :disabled="changingPwd" @click="changePassword">
            {{ changingPwd ? '提交中...' : '确认修改' }}
          </button>
        </div>
      </div>
    </div>

    <!-- ========== 绑定手机号弹窗 ========== -->
    <div v-if="showBindPhone" class="modal-overlay" @click.self="showBindPhone = false">
      <div class="modal-content password-modal">
        <button class="modal-close" @click="showBindPhone = false; resetPhoneForm('bind')">&times;</button>
        <h2 class="modal-title">绑定手机号</h2>
        <div class="form-group">
          <label>手机号</label>
          <div class="phone-row">
            <input v-model="bindPhoneNumber" type="text" placeholder="请输入手机号" maxlength="11" class="form-input" />
            <button
              type="button"
              class="btn-sms"
              :disabled="bindSmsCooldown > 0 || !bindPhoneNumber || bindPhoneNumber.length < 11"
              @click="sendPhoneSms('bind')"
            >
              {{ bindSmsCooldown > 0 ? bindSmsCooldown + 's' : '获取验证码' }}
            </button>
          </div>
        </div>
        <div class="form-group" v-if="bindPhoneNumber && bindPhoneNumber.length >= 11">
          <label>短信验证码</label>
          <input v-model="bindSmsCode" type="text" placeholder="请输入6位验证码" maxlength="6" class="form-input" />
        </div>
        <div class="modal-actions">
          <button class="btn-outline" @click="showBindPhone = false; resetPhoneForm('bind')">取消</button>
          <button class="btn-primary" :disabled="!bindSmsCode" @click="submitBindPhone">确认绑定</button>
        </div>
      </div>
    </div>

    <!-- ========== 修改手机号弹窗 ========== -->
    <div v-if="showChangePhone" class="modal-overlay" @click.self="showChangePhone = false">
      <div class="modal-content password-modal">
        <button class="modal-close" @click="showChangePhone = false; resetPhoneForm('change')">&times;</button>
        <h2 class="modal-title">修改手机号</h2>
        <div v-if="!changeStep2">
          <p class="phone-modal-hint">第一步：验证当前手机号 {{ profile.phone }}</p>
          <div class="form-group">
            <label>验证码</label>
            <div class="phone-row">
              <input v-model="changeOldCode" type="text" placeholder="请输入验证码" maxlength="6" class="form-input" />
              <button
                type="button"
                class="btn-sms"
                :disabled="changeOldCooldown > 0"
                @click="sendPhoneSms('change_old')"
              >
                {{ changeOldCooldown > 0 ? changeOldCooldown + 's' : '发送验证码' }}
              </button>
            </div>
          </div>
          <div class="modal-actions">
            <button class="btn-outline" @click="showChangePhone = false; resetPhoneForm('change')">取消</button>
            <button class="btn-primary" :disabled="!changeOldCode" @click="verifyOldPhone">下一步</button>
          </div>
        </div>
        <div v-else>
          <p class="phone-modal-hint">第二步：绑定新手机号</p>
          <div class="form-group">
            <label>新手机号</label>
            <div class="phone-row">
              <input v-model="changeNewPhone" type="text" placeholder="请输入新手机号" maxlength="11" class="form-input" />
              <button
                type="button"
                class="btn-sms"
                :disabled="changeNewCooldown > 0 || !changeNewPhone || changeNewPhone.length < 11"
                @click="sendPhoneSms('change_new')"
              >
                {{ changeNewCooldown > 0 ? changeNewCooldown + 's' : '获取验证码' }}
              </button>
            </div>
          </div>
          <div class="form-group" v-if="changeNewPhone && changeNewPhone.length >= 11">
            <label>验证码</label>
            <input v-model="changeNewCode" type="text" placeholder="请输入验证码" maxlength="6" class="form-input" />
          </div>
          <div class="modal-actions">
            <button class="btn-outline" @click="showChangePhone = false; resetPhoneForm('change')">取消</button>
            <button class="btn-primary" :disabled="!changeNewCode" @click="submitChangePhone">确认修改</button>
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 验证手机号弹窗 ========== -->
    <div v-if="showVerifyPhone" class="modal-overlay" @click.self="showVerifyPhone = false">
      <div class="modal-content password-modal">
        <button class="modal-close" @click="showVerifyPhone = false; resetPhoneForm('verify')">&times;</button>
        <h2 class="modal-title">验证手机号</h2>
        <p class="phone-modal-hint">向 {{ profile.phone }} 发送验证码以完成验证</p>
        <div class="form-group">
          <label>验证码</label>
          <div class="phone-row">
            <input v-model="verifyPhoneCode" type="text" placeholder="请输入验证码" maxlength="6" class="form-input" />
            <button
              type="button"
              class="btn-sms"
              :disabled="verifyCooldown > 0"
              @click="sendPhoneSms('verify')"
            >
              {{ verifyCooldown > 0 ? verifyCooldown + 's' : '发送验证码' }}
            </button>
          </div>
        </div>
        <div class="modal-actions">
          <button class="btn-outline" @click="showVerifyPhone = false; resetPhoneForm('verify')">取消</button>
          <button class="btn-primary" :disabled="!verifyPhoneCode" @click="submitVerifyPhone">确认验证</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, inject, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { petApi, authApi, userApi, smsApi, favoriteApi, commentApi, announcementApi, healthApi, appointmentApi } from '../api'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import EmptyState from '../components/EmptyState.vue'
import DiscoverFeed from '../components/DiscoverFeed.vue'
import NotificationBell from '../components/NotificationBell.vue'

const router = useRouter()
const userStore = useUserStore()
const showToast = inject('showToast')
const showConfirm = inject('showConfirm')
const showPrompt = inject('showPrompt')

// 移动端导航栏
const showMobileNav = ref(false)

// ==================== 标签页 ====================
const activeTab = ref('pets')

// ==================== 宠物列表 ====================
const pets = ref([])
const loading = ref(false)
const speciesList = ref([])
const adoptionStatuses = ref({}) // petId -> status (0 待审核 1 已通过)

// ==================== 收藏 ====================
const favoriteIds = ref(new Set())
const favoritePets = ref([])
const loadingFavorites = ref(false)

const searchForm = ref({
  name: '',
  species: '',
  minAge: null,
  maxAge: null,
  healthStatus: '',
  sortBy: ''
})

// ==================== 宠物详情 & 轮播 ====================
const detailPet = ref(null)
const carouselImages = ref([])
const carouselIndex = ref(0)
const loadingDetailImages = ref(false)

// ==================== 健康档案 ====================
const healthSummary = ref(null)
const healthTab = ref('timeline')  // 'timeline', 'vaccine', 'medical', 'checkup', 'metrics'

// ==================== 评论 ====================
const petComments = ref([])
const newComment = ref('')

// ==================== 我的领养 ====================
const myAdoptions = ref([])
const loadingAdoptions = ref(false)

// ==================== 看宠预约 ====================
const myAppointments = ref([])
const loadingAppointments = ref(false)
const showAppointmentModal = ref(false)
const appointmentPet = ref(null)
const submittingAppointment = ref(false)
const todayStr = (() => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
})()
const appointmentForm = ref({ visitDate: '', timeSlot: '上午 10:00-12:00', phone: '', remark: '' })

// ==================== 我的宠物 ====================
const myPets = ref([])
const loadingMyPets = ref(false)

// ==================== 领养进度 ====================
const showTimelineModal = ref(false)
const timelineSteps = ref([])

async function showTimeline(adoptionId) {
  try {
    const res = await petApi.adoptionTimeline(adoptionId)
    if (res.data.code === 200) {
      timelineSteps.value = res.data.data || []
      showTimelineModal.value = true
    } else {
      showToast(res.data.message || '获取进度失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '获取进度失败', 'error')
  }
}

// ==================== 系统公告 ====================
const announcements = ref([])
const showAnnouncements = ref(true)

async function loadAnnouncements() {
  try {
    const res = await announcementApi.published()
    if (res.data.code === 200) {
      announcements.value = res.data.data || []
    }
  } catch (e) {
    // 公告加载失败不影响正常使用
  }
}

// ==================== 个人中心 ====================
const profile = ref({
  username: '',
  nickname: '',
  avatar: '',
  phone: '',
  email: '',
  bio: '',
  role: '',
  createTime: null
})
const profileForm = ref({
  nickname: '',
  phone: '',
  email: '',
  bio: ''
})
const savingProfile = ref(false)
const avatarInput = ref(null)

// ==================== 安全中心：登录记录 ====================
const loginRecords = ref([])
const loadingLoginHistory = ref(false)

async function loadLoginHistory() {
  loadingLoginHistory.value = true
  try {
    const res = await authApi.loginHistory()
    if (res.data.code === 200) {
      loginRecords.value = res.data.data || []
    }
  } catch (e) {
    // 登录记录加载失败不弹窗，不影响个人中心其他内容
  } finally {
    loadingLoginHistory.value = false
  }
}

// ==================== 修改密码 ====================
const showChangePassword = ref(false)
const changingPwd = ref(false)
const pwd = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

// ==================== 手机号管理 ====================
const showBindPhone = ref(false)
const showChangePhone = ref(false)
const showVerifyPhone = ref(false)
// 绑定
const bindPhoneNumber = ref('')
const bindSmsCode = ref('')
const bindSmsCooldown = ref(0)
// 修改
const changeStep2 = ref(false)
const changeOldCode = ref('')
const changeOldCooldown = ref(0)
const changeNewPhone = ref('')
const changeNewCode = ref('')
const changeNewCooldown = ref(0)
// 验证
const verifyPhoneCode = ref('')
const verifyCooldown = ref(0)

// 修改密码的强度计算
const changePwdStrength = computed(() => {
  const p = pwd.value.newPassword
  if (!p) return -1
  let score = 0
  if (p.length >= 8) score++
  if (p.length >= 12) score++
  if (/[A-Z]/.test(p)) score++
  if (/[a-z]/.test(p)) score++
  if (/\d/.test(p)) score++
  if (/[^A-Za-z0-9]/.test(p)) score++
  if (score <= 2) return 0
  if (score <= 4) return 1
  return 2
})
const changePwdStrengthText = computed(() => ['弱', '中', '强'][changePwdStrength.value] || '')
const changePwdStrengthClass = computed(() => ['weak', 'medium', 'strong'][changePwdStrength.value] || '')

// ==================== 加载宠物列表 ====================
async function loadPets() {
  loading.value = true
  try {
    const res = await petApi.advancedSearch({})
    if (res.data.code === 200) {
      pets.value = res.data.data || []
    }
    await loadAdoptionStatuses()
    await loadFavoriteIds()
  } catch (e) {
    showToast('加载宠物列表失败', 'error')
  } finally {
    loading.value = false
  }
}

// ==================== 收藏功能 ====================
async function loadFavoriteIds() {
  try {
    const res = await favoriteApi.status()
    if (res.data.code === 200) {
      favoriteIds.value = new Set(res.data.data || [])
    }
  } catch (e) { /* 静默 */ }
}

async function toggleFavorite(petId) {
  try {
    const res = await favoriteApi.toggle(petId)
    if (res.data.code === 200) {
      const isFav = res.data.data.favorited
      const newSet = new Set(favoriteIds.value)
      if (isFav) { newSet.add(petId) } else { newSet.delete(petId) }
      favoriteIds.value = newSet
      showToast(isFav ? '已收藏' : '已取消收藏', 'success')
    }
  } catch (e) {
    showToast('操作失败', 'error')
  }
}

async function loadFavorites() {
  loadingFavorites.value = true
  try {
    const res = await favoriteApi.list()
    if (res.data.code === 200) {
      favoritePets.value = res.data.data || []
    }
  } catch (e) {
    showToast('加载收藏列表失败', 'error')
  } finally {
    loadingFavorites.value = false
  }
}

// ==================== 加载领养状态 ====================
async function loadAdoptionStatuses() {
  try {
    const res = await petApi.adoptionStatuses()
    if (res.data.code === 200) {
      adoptionStatuses.value = res.data.data || {}
    }
  } catch (e) {
    // 静默处理
  }
}

// 获取宠物的领养状态文本
function getAdoptionLabel(petId) {
  const status = adoptionStatuses.value[petId]
  if (status === 1) return '已被领养'
  if (status === 0) return '审核中'
  return null
}

// ==================== 加载种类列表 ====================
async function loadSpecies() {
  try {
    const res = await petApi.species()
    if (res.data.code === 200) {
      // 后端返回 [{id, name, category}] 格式，直接存为对象列表
      speciesList.value = res.data.data || []
    }
  } catch (e) {
    // 静默处理，不影响主要功能
  }
}

// ==================== 搜索宠物 ====================
async function searchPets() {
  loading.value = true
  try {
    const params = {}
    if (searchForm.value.name) params.name = searchForm.value.name
    if (searchForm.value.species) params.species = searchForm.value.species
    if (searchForm.value.minAge != null && searchForm.value.minAge !== '') params.minAge = searchForm.value.minAge
    if (searchForm.value.maxAge != null && searchForm.value.maxAge !== '') params.maxAge = searchForm.value.maxAge
    if (searchForm.value.healthStatus) params.healthStatus = searchForm.value.healthStatus
    if (searchForm.value.sortBy) params.sortBy = searchForm.value.sortBy

    const res = await petApi.advancedSearch(params)
    if (res.data.code === 200) {
      pets.value = res.data.data || []
    }
    await loadAdoptionStatuses()
    await loadFavoriteIds()
  } catch (e) {
    showToast('搜索失败', 'error')
  } finally {
    loading.value = false
  }
}

// ==================== 重置搜索 ====================
function resetSearch() {
  searchForm.value = {
    name: '',
    species: '',
    minAge: null,
    maxAge: null,
    healthStatus: '',
    sortBy: ''
  }
  loadPets()
}

// ==================== 健康档案加载 ====================
async function loadHealthSummary(petId) {
  try {
    const res = await healthApi.getSummary(petId)
    if (res.data.code === 200) {
      healthSummary.value = res.data.data
    }
  } catch (e) {
    console.error('加载健康档案失败:', e)
    healthSummary.value = null
  }
}

// ==================== 打开详情 & 加载图片轮播 ====================
async function openDetail(pet) {
  detailPet.value = pet
  carouselIndex.value = 0
  carouselImages.value = []
  loadingDetailImages.value = true
  healthTab.value = 'timeline'
  loadHealthSummary(pet.id)
  try {
    const res = await petApi.getImages(pet.id)
    if (res.data.code === 200 && res.data.data && res.data.data.length > 0) {
      carouselImages.value = res.data.data.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
    } else if (pet.image) {
      // 回退：如果 pet_images 表为空，使用宠物的主图
      carouselImages.value = [{ imageUrl: pet.image, sortOrder: 0 }]
    }
  } catch (e) {
    // 图片加载失败时，也尝试使用主图
    if (pet.image) {
      carouselImages.value = [{ imageUrl: pet.image, sortOrder: 0 }]
    }
  } finally {
    loadingDetailImages.value = false
  }
  loadComments(pet.id)
}

// ==================== 通知点击跳转定位 ====================
const discoverRef = ref(null)

async function openDetailById(petId) {
  try {
    const res = await petApi.getById(petId)
    if (res.data.code === 200 && res.data.data) {
      openDetail(res.data.data)
    }
  } catch {
    // 拦截器已提示
  }
}

async function handleNotifNavigate(n) {
  switch (n.type) {
    case 'POST_COMMENT':
    case 'POST_MENTION':
      // 定位到发现页对应帖子并展开评论
      activeTab.value = 'discover'
      await nextTick()
      discoverRef.value?.locatePost(n.postId || n.refId)
      break
    case 'PET_COMMENT':
    case 'FAVORITE_UPDATE':
      // 直接打开宠物详情弹窗（含评论区）
      if (n.petId || n.refId) openDetailById(n.petId || n.refId)
      break
    case 'ADOPTION_REVIEW':
      activeTab.value = 'adoptions'
      loadMyAdoptions()
      loadMyAppointments()
      break
    case 'APPOINTMENT_REVIEW':
      activeTab.value = 'adoptions'
      loadMyAdoptions()
      loadMyAppointments()
      break
    case 'CHECKUP_DUE':
      activeTab.value = 'mypets'
      loadMyPets()
      break
    case 'ANNOUNCEMENT':
      // 回到宠物列表页顶部的公告横幅
      activeTab.value = 'pets'
      showAnnouncements.value = true
      loadAnnouncements()
      await nextTick()
      window.scrollTo({ top: 0, behavior: 'smooth' })
      break
  }
}

// ==================== 轮播控制 ====================
function prevSlide() {
  if (carouselImages.value.length === 0) return
  carouselIndex.value = (carouselIndex.value - 1 + carouselImages.value.length) % carouselImages.value.length
}

function nextSlide() {
  if (carouselImages.value.length === 0) return
  carouselIndex.value = (carouselIndex.value + 1) % carouselImages.value.length
}

// ==================== 评论功能 ====================
async function loadComments(petId) {
  try {
    const res = await commentApi.getByPet(petId)
    if (res.data.code === 200) {
      petComments.value = res.data.data || []
    }
  } catch (e) { /* 静默 */ }
}

async function submitComment() {
  if (!newComment.value.trim()) return
  try {
    const res = await commentApi.add(detailPet.value.id, newComment.value.trim())
    if (res.data.code === 200) {
      showToast('评论成功', 'success')
      newComment.value = ''
      await loadComments(detailPet.value.id)
    } else {
      showToast(res.data.message || '评论失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '评论失败', 'error')
  }
}

async function deleteComment(id) {
  try {
    const res = await commentApi.delete(id)
    if (res.data.code === 200) {
      showToast('评论已删除', 'success')
      await loadComments(detailPet.value.id)
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

// ==================== 申请领养 ====================
async function applyAdoption(pet) {
  const result = await showPrompt(`确定要申请领养「${pet.name}」吗？`, '🐾', '给管理员留言（可选），如：家里有院子、有养宠经验…')
  if (!result || !result.confirmed) return
  try {
    const res = await petApi.applyAdoption(pet.id, result.text)
    if (res.data.code === 200) {
      showToast('领养申请已提交', 'success')
      await loadAdoptionStatuses()
    } else {
      showToast(res.data.message || '申请失败', 'error')
    }
  } catch (e) {
    const msg = e.response?.data?.message || '申请失败'
    showToast(msg, 'error')
  }
}

// ==================== 加载我的领养 ====================
async function loadMyAdoptions() {
  loadingAdoptions.value = true
  try {
    const res = await petApi.myAdoptions()
    if (res.data.code === 200) {
      myAdoptions.value = res.data.data || []
    }
  } catch (e) {
    showToast('加载领养记录失败', 'error')
  } finally {
    loadingAdoptions.value = false
  }
}

// ==================== 看宠预约 ====================
function openAppointmentModal(pet) {
  appointmentPet.value = pet
  appointmentForm.value = { visitDate: '', timeSlot: '上午 10:00-12:00', phone: profile.value.phone || '', remark: '' }
  showAppointmentModal.value = true
}

async function submitAppointment() {
  if (!appointmentForm.value.visitDate) {
    showToast('请选择到店日期', 'error')
    return
  }
  submittingAppointment.value = true
  try {
    const f = appointmentForm.value
    const res = await appointmentApi.create(appointmentPet.value.id, f.visitDate, f.timeSlot, f.phone, f.remark)
    if (res.data.code === 200) {
      showToast('预约已提交，等待管理员确认', 'success')
      showAppointmentModal.value = false
    } else {
      showToast(res.data.message || '预约失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '预约失败', 'error')
  } finally {
    submittingAppointment.value = false
  }
}

async function loadMyAppointments() {
  loadingAppointments.value = true
  try {
    const res = await appointmentApi.my()
    if (res.data.code === 200) {
      myAppointments.value = res.data.data || []
    }
  } catch (e) {
    showToast('加载预约记录失败', 'error')
  } finally {
    loadingAppointments.value = false
  }
}

async function cancelAppointment(ap) {
  const confirmed = await showConfirm(`确定要取消对「${ap.petName}」的看宠预约吗？`)
  if (!confirmed) return
  try {
    const res = await appointmentApi.cancel(ap.id)
    if (res.data.code === 200) {
      showToast('预约已取消', 'success')
      loadMyAppointments()
    } else {
      showToast(res.data.message || '取消失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '取消失败', 'error')
  }
}

function appointmentStatusText(status) {
  return { 0: '待确认', 1: '已确认', 2: '已拒绝', 3: '已取消' }[status] || '未知'
}

function appointmentStatusClass(status) {
  return { 0: 'pending', 1: 'approved', 2: 'rejected', 3: 'cancelled' }[status] || ''
}

// ==================== 加载我的宠物 ====================
async function loadMyPets() {
  loadingMyPets.value = true
  try {
    const res = await petApi.myPets()
    if (res.data.code === 200) {
      myPets.value = res.data.data || []
    }
  } catch (e) {
    showToast('加载我的宠物失败', 'error')
  } finally {
    loadingMyPets.value = false
  }
}

// ==================== 取消领养申请 ====================
async function cancelAdoption(adoption) {
  const confirmed = await showConfirm(`确定要取消对「${adoption.petName}」的领养申请吗？`)
  if (!confirmed) return
  try {
    const res = await petApi.cancelAdoption(adoption.adoptionId)
    if (res.data.code === 200) {
      showToast('申请已取消', 'success')
      await Promise.all([loadMyAdoptions(), loadAdoptionStatuses()])
    } else {
      showToast(res.data.message || '取消失败', 'error')
    }
  } catch (e) {
    const msg = e.response?.data?.message || '取消失败'
    showToast(msg, 'error')
  }
}

// ==================== 个人中心 ====================
async function loadProfile() {
  loadLoginHistory()
  try {
    const res = await userApi.getProfile()
    if (res.data.code === 200) {
      const data = res.data.data || {}
      profile.value = { ...profile.value, ...data }
      profileForm.value = {
        nickname: data.nickname || '',
        phone: data.phone || '',
        email: data.email || '',
        bio: data.bio || ''
      }
    }
  } catch (e) {
    showToast('加载个人信息失败', 'error')
  }
}

async function saveProfile() {
  savingProfile.value = true
  try {
    const res = await userApi.updateProfile({
      nickname: profileForm.value.nickname,
      phone: profileForm.value.phone,
      email: profileForm.value.email,
      bio: profileForm.value.bio
    })
    if (res.data.code === 200) {
      profile.value.nickname = profileForm.value.nickname
      profile.value.phone = profileForm.value.phone
      profile.value.email = profileForm.value.email
      profile.value.bio = profileForm.value.bio
      showToast('个人信息已保存', 'success')
    } else {
      showToast(res.data.message || '保存失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '保存失败', 'error')
  } finally {
    savingProfile.value = false
  }
}

// ==================== 头像上传 ====================
function triggerAvatarUpload() {
  avatarInput.value?.click()
}

async function handleAvatarUpload(event) {
  const file = event.target.files[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    showToast('请选择图片文件', 'warning')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    showToast('图片大小不能超过 5MB', 'warning')
    return
  }
  try {
    showToast('正在上传头像...', 'info')
    const uploadRes = await userApi.uploadAvatar(file)
    if (uploadRes.data.code === 200) {
      const imageUrl = uploadRes.data.data
      // 保存到用户资料
      const saveRes = await userApi.saveAvatar(imageUrl)
      if (saveRes.data.code === 200) {
        profile.value.avatar = imageUrl
        showToast('头像更新成功', 'success')
      } else {
        showToast('头像保存失败', 'error')
      }
    } else {
      showToast(uploadRes.data.message || '上传失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '头像上传失败', 'error')
  }
  // 清空 input 以便重复上传同一文件
  event.target.value = ''
}

// ==================== 修改密码 ====================
async function changePassword() {
  if (!pwd.value.oldPassword || !pwd.value.newPassword) {
    showToast('请填写原密码和新密码', 'warning')
    return
  }
  if (pwd.value.newPassword !== pwd.value.confirmPassword) {
    showToast('两次输入的密码不一致', 'warning')
    return
  }
  if (pwd.value.newPassword.length < 8) {
    showToast('新密码不能少于8位', 'warning')
    return
  }
  if (!/[A-Z]/.test(pwd.value.newPassword)) {
    showToast('新密码必须包含至少一个大写字母', 'warning')
    return
  }
  if (!/[a-z]/.test(pwd.value.newPassword)) {
    showToast('新密码必须包含至少一个小写字母', 'warning')
    return
  }
  if (!/\d/.test(pwd.value.newPassword)) {
    showToast('新密码必须包含至少一个数字', 'warning')
    return
  }
  changingPwd.value = true
  try {
    const res = await authApi.changePassword(pwd.value.oldPassword, pwd.value.newPassword)
    if (res.data.code === 200) {
      showToast('密码修改成功，请重新登录', 'success')
      showChangePassword.value = false
      setTimeout(() => {
        userStore.logout()
        router.push({ name: 'Login' })
      }, 1500)
    } else {
      showToast(res.data.message || '修改失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '修改失败', 'error')
  } finally {
    changingPwd.value = false
  }
}

// ==================== 手机号管理 ====================
// 统一发送短信入口，根据 type 分发 scene
async function sendPhoneSms(type) {
  const map = {
    bind:       { phone: bindPhoneNumber.value,  cooldown: bindSmsCooldown,  scene: 'bind_phone' },
    change_old: { phone: profile.value.phone, cooldown: changeOldCooldown, scene: 'change_phone' },
    change_new: { phone: changeNewPhone.value,   cooldown: changeNewCooldown, scene: 'change_phone' },
    verify:     { phone: profile.value.phone, cooldown: verifyCooldown,      scene: 'verify_phone' },
  }
  const cfg = map[type]
  if (!cfg || !cfg.phone || cfg.phone.length < 11) {
    showToast('请输入正确的手机号', 'warning')
    return
  }
  try {
    const res = await smsApi.sendCode(cfg.phone, cfg.scene)
    if (res.data.code === 200) {
      showToast('验证码已发送', 'success')
      cfg.cooldown.value = 60
      const timer = setInterval(() => {
        cfg.cooldown.value--
        if (cfg.cooldown.value <= 0) clearInterval(timer)
      }, 1000)
    } else {
      showToast(res.data.message || '发送失败', 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '发送失败', 'error')
  }
}

async function submitBindPhone() {
  if (!bindSmsCode.value) { showToast('请输入验证码', 'warning'); return }
  try {
    const res = await authApi.bindPhone(bindPhoneNumber.value, bindSmsCode.value)
    if (res.data.code === 200) {
      showToast('手机号绑定成功', 'success')
      showBindPhone.value = false
      resetPhoneForm('bind')
      await loadProfile()
    } else {
      showToast(res.data.message, 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '绑定失败', 'error')
  }
}

async function verifyOldPhone() {
  if (!changeOldCode.value) { showToast('请输入验证码', 'warning'); return }
  try {
    const res = await smsApi.verifyCode(profile.value.phone, changeOldCode.value, 'change_phone')
    if (res.data.code === 200) {
      changeStep2.value = true
      showToast('验证通过，请输入新手机号', 'success')
    } else {
      showToast(res.data.message || '验证失败', 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '验证失败', 'error')
  }
}

async function submitChangePhone() {
  if (!changeNewCode.value) { showToast('请输入新手机号的验证码', 'warning'); return }
  try {
    const res = await authApi.changePhone(changeNewCode.value, changeNewPhone.value)
    if (res.data.code === 200) {
      showToast('手机号修改成功', 'success')
      showChangePhone.value = false
      resetPhoneForm('change')
      await loadProfile()
    } else {
      showToast(res.data.message, 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '修改失败', 'error')
  }
}

async function submitVerifyPhone() {
  if (!verifyPhoneCode.value) { showToast('请输入验证码', 'warning'); return }
  try {
    const res = await authApi.verifyPhone(verifyPhoneCode.value)
    if (res.data.code === 200) {
      showToast('手机号验证成功', 'success')
      showVerifyPhone.value = false
      resetPhoneForm('verify')
      await loadProfile()
    } else {
      showToast(res.data.message, 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '验证失败', 'error')
  }
}

function resetPhoneForm(type) {
  if (type === 'bind') {
    bindPhoneNumber.value = ''
    bindSmsCode.value = ''
    bindSmsCooldown.value = 0
  } else if (type === 'change') {
    changeStep2.value = false
    changeOldCode.value = ''
    changeOldCooldown.value = 0
    changeNewPhone.value = ''
    changeNewCode.value = ''
    changeNewCooldown.value = 0
  } else if (type === 'verify') {
    verifyPhoneCode.value = ''
    verifyCooldown.value = 0
  }
}

// ==================== 退出登录 ====================
async function handleLogout() {
  const confirmed = await showConfirm('确定要退出登录吗？')
  if (!confirmed) return
  try {
    await authApi.logout()
  } catch { /* 即使后端登出失败也继续清理本地状态 */ }
  userStore.logout()
  router.push({ name: 'Login' })
}

// ==================== 工具方法 ====================
function statusClass(status) {
  if (status === '优秀') return 'excellent'
  if (status === '良好') return 'good'
  if (status === '一般') return 'fair'
  if (status === '较差') return 'poor'
  return ''
}

function genderClass(gender) {
  if (gender === '公') return 'male'
  if (gender === '母') return 'female'
  return ''
}

function adoptionStatusText(status) {
  return { 0: '待审核', 1: '已通过', 2: '已拒绝', 3: '已取消' }[status] || '未知'
}

function adoptionStatusClass(status) {
  return { 0: 'pending', 1: 'approved', 2: 'rejected', 3: 'cancelled' }[status] || ''
}

function formatTime(t) {
  if (!t) return '-'
  if (Array.isArray(t)) {
    const [y, m, d, h, mi] = t
    return `${y}-${String(m).padStart(2, '0')}-${String(d).padStart(2, '0')} ${String(h || 0).padStart(2, '0')}:${String(mi || 0).padStart(2, '0')}`
  }
  return String(t).replace('T', ' ').substring(0, 16)
}

// ==================== 初始化 ====================
onMounted(() => {
  loadPets()
  loadSpecies()
  loadProfile()
  loadFavoriteIds()
  loadAnnouncements()
})
</script>

<style scoped>
/* ==================== 全局布局 ==================== */
.user-home {
  min-height: 100vh;
  background: var(--bg, #faf7f2);
}

/* ==================== 导航栏 ==================== */
.navbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 32px;
  height: 64px;
  background: var(--card-bg, #fff);
  box-shadow: 0 2px 16px rgba(0, 0, 0, 0.06);
  position: sticky;
  top: 0;
  z-index: 100;
  gap: 16px;
}

.nav-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.brand-icon {
  font-size: 26px;
}

.brand-text {
  font-size: 20px;
  font-weight: 700;
  color: #e07856;
  font-family: 'Georgia', 'Noto Serif SC', serif;
  letter-spacing: 0.5px;
}

.nav-tabs {
  display: flex;
  gap: 4px;
}

.nav-tab-btn {
  padding: 8px 18px;
  border: none;
  background: transparent;
  font-size: 14px;
  cursor: pointer;
  color: #8B95A5;
  border-radius: 20px;
  transition: all 0.25s ease;
  font-weight: 500;
  white-space: nowrap;
}

.nav-tab-btn:hover {
  color: #e07856;
  background: rgba(224, 120, 86, 0.08);
}

.nav-tab-btn.active {
  color: #fff;
  background: #e07856;
  font-weight: 600;
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.user-greeting {
  display: flex;
  align-items: center;
  gap: 8px;
}

.nav-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid #F2B8AE;
}

.nav-avatar-placeholder {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(135deg, #e07856, #E8A87C);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
}

.greeting-text {
  color: #4A5568;
  font-size: 14px;
  font-weight: 500;
}

.btn-sm {
  padding: 6px 14px;
  font-size: 13px;
}

.btn-logout {
  color: #E74C3C;
  border-color: #f8d7da;
}

.btn-logout:hover {
  background: #E74C3C;
  color: #fff;
  border-color: #E74C3C;
}

/* ==================== 内容区域 ==================== */
.content-area {
  padding: 24px 32px;
  max-width: 1280px;
  margin: 0 auto;
}

/* ==================== 搜索面板 ==================== */
.search-panel {
  background: var(--card-bg, #fff);
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  margin-bottom: 24px;
  border: 1px solid var(--border, #E8ECF1);
}

.search-row {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.search-field {
  flex: 1;
  min-width: 160px;
}

.search-field-range {
  min-width: 200px;
}

.search-label {
  display: block;
  font-size: 12px;
  font-weight: 600;
  color: #8B95A5;
  margin-bottom: 6px;
  text-transform: uppercase;
  letter-spacing: 0.3px;
}

.range-inputs {
  display: flex;
  align-items: center;
  gap: 8px;
}

.range-input {
  width: 80px !important;
  flex: none;
}

.range-sep {
  color: #8B95A5;
  font-size: 14px;
}

.search-actions {
  display: flex;
  gap: 10px;
}

/* ==================== 加载 & 空状态 ==================== */
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  color: #8B95A5;
  font-size: 15px;
  gap: 12px;
}

.loading-spinner {
  width: 36px;
  height: 36px;
  border: 3px solid #E8ECF1;
  border-top-color: #e07856;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  color: #8B95A5;
  font-size: 16px;
  gap: 12px;
}

.empty-icon {
  font-size: 48px;
  opacity: 0.4;
}

/* ==================== 宠物卡片网格 ==================== */
.pet-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(270px, 1fr));
  gap: 20px;
}

.pet-card {
  background: var(--card-bg, #fff);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1), box-shadow 0.3s ease, border-color 0.3s ease;
  border: 1px solid var(--border, #E8ECF1);
}

.pet-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 16px 40px rgba(224, 120, 86, 0.18);
  border-color: var(--primary-light, #F2B8AE);
}

.pet-image {
  width: 100%;
  height: 190px;
  overflow: hidden;
  background: linear-gradient(135deg, #FFF5F0, #FDE8E0);
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.pet-image::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(0,0,0,0.08), transparent 50%);
  opacity: 0;
  transition: opacity 0.3s ease;
  pointer-events: none;
}
.pet-card:hover .pet-image::after {
  opacity: 1;
}

.pet-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

.pet-card:hover .pet-image img {
  transform: scale(1.08);
}

.no-image {
  font-size: 48px;
  opacity: 0.3;
}

.no-image.large {
  font-size: 72px;
}

.pet-info {
  padding: 16px;
  transition: padding 0.3s ease;
}
.pet-card:hover .pet-info {
  padding-bottom: 20px;
}

.pet-name {
  font-size: 18px;
  font-weight: 700;
  color: #2C3E50;
  margin: 0 0 10px;
  font-family: 'Georgia', 'Noto Serif SC', serif;
}

.pet-meta {
  display: flex;
  gap: 6px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.species-tag {
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
  background: #FFF5F0;
  color: #e07856;
  font-weight: 600;
}

.age-tag {
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
  background: #F7F8FA;
  color: #4A5568;
  font-weight: 500;
}

.gender-tag {
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
  background: #F7F8FA;
  color: #8B95A5;
  font-weight: 500;
}

.gender-tag.male {
  background: #E3F0FF;
  color: #3B82F6;
}

.gender-tag.female {
  background: #FFE3F0;
  color: #EC4899;
}

/* ==================== 健康状态徽章 ==================== */
.health-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 1px;
}
.health-badge.excellent { background: linear-gradient(135deg, #a8edea, #fed6e3); color: #0d9488; }
.health-badge.good { background: linear-gradient(135deg, #d4fc79, #96e6a1); color: #15803d; }
.health-badge.fair { background: linear-gradient(135deg, #ffecd2, #fcb69f); color: #c2410c; }
.health-badge.poor { background: linear-gradient(135deg, #fccb90, #d57eeb); color: #b91c1c; }
.health-badge.large { padding: 8px 24px; font-size: 16px; }

.pet-health-badge {
  margin-bottom: 14px;
}

.detail-health-badge {
  margin: 16px 0 20px;
  text-align: center;
}

/* Health records tab */
.health-records-section {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #eee;
}

.health-records-title {
  margin: 0 0 16px;
  font-size: 1rem;
}

.health-summary-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-bottom: 20px;
}
.health-stat-card {
  background: var(--card-bg, #f8f9fa);
  border-radius: 12px;
  padding: 16px;
  text-align: center;
  border: 1px solid var(--border-color, #eee);
}
.health-stat-card .stat-number {
  font-size: 28px;
  font-weight: 700;
  color: var(--primary-color, #4a90d9);
}
.health-stat-card .stat-number.stat-danger {
  color: #ef4444;
}
.health-stat-card .stat-label {
  font-size: 13px;
  color: #888;
  margin-top: 4px;
}
.health-tab-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.health-tab-btn {
  padding: 6px 16px;
  border-radius: 20px;
  border: 1px solid #ddd;
  background: transparent;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.2s;
}
.health-tab-btn.active {
  background: var(--primary-color, #4a90d9);
  color: white;
  border-color: var(--primary-color, #4a90d9);
}
.health-records-section .timeline-item {
  display: flex;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
}
.health-records-section .timeline-item::before {
  display: none;
}
.health-records-section .timeline-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  margin-top: 4px;
  flex-shrink: 0;
  font-size: 0;
  border: none;
}
.health-records-section .timeline-dot.normal { background: #4ade80; }
.health-records-section .timeline-dot.warning { background: #fbbf24; }
.health-records-section .timeline-dot.danger { background: #f87171; }
.record-card {
  background: var(--card-bg, #fff);
  border: 1px solid var(--border-color, #eee);
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 12px;
}
.record-card .record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.overdue-badge {
  background: #ff4d4f;
  color: white;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
}

/* ==================== 领养按钮 ==================== */
.adopt-btn {
  width: 100%;
  justify-content: center;
}

.adopt-btn.large {
  padding: 12px 24px;
  font-size: 15px;
  border-radius: 12px;
}

.appointment-btn.large {
  width: 100%;
  justify-content: center;
  margin-top: 10px;
  padding: 12px 24px;
  font-size: 15px;
  border-radius: 12px;
}

.appointment-title {
  margin-top: 36px;
}

.appt-species {
  color: #999;
  font-size: 12px;
}

.no-appointments {
  padding: 24px;
  text-align: center;
  color: #999;
  background: #fff;
  border-radius: 12px;
}

/* ==================== 领养表格 ==================== */
.adoption-table-wrapper {
  overflow-x: auto;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.status-badge {
  display: inline-block;
  padding: 4px 14px;
  border-radius: 14px;
  font-size: 12px;
  font-weight: 700;
}

.status-badge.pending {
  background: #FEF3CD;
  color: #856404;
}

.status-badge.approved {
  background: #D4EDDA;
  color: #155724;
}

.status-badge.rejected {
  background: #F8D7DA;
  color: #721C24;
}

.status-badge.cancelled {
  background: #E2E3E5;
  color: #495057;
}

.review-comment-cell {
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: var(--text-secondary, #6B7A8D);
}

.cancel-adoption-btn {
  margin-left: 6px;
  color: #C0392B;
  border-color: #E8B4B0;
}

.cancel-adoption-btn:hover {
  background: #FDF2F1;
}

/* ==================== 个人中心 ==================== */
.profile-layout {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 24px;
  align-items: start;
}

.profile-avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.avatar-wrapper {
  position: relative;
  width: 140px;
  height: 140px;
  border-radius: 50%;
  overflow: hidden;
  margin-bottom: 12px;
  cursor: pointer;
  box-shadow: 0 4px 20px rgba(224, 120, 86, 0.2);
}

.profile-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-avatar-placeholder {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #e07856, #E8A87C);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48px;
  font-weight: 700;
}

.avatar-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.25s ease;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
}

.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}

.avatar-hint {
  font-size: 12px;
  color: #8B95A5;
  margin-bottom: 16px;
}

.profile-role-badge {
  display: inline-block;
  padding: 4px 16px;
  border-radius: 14px;
  font-size: 13px;
  font-weight: 600;
  background: #FFF5F0;
  color: #e07856;
  margin-bottom: 8px;
}

.profile-join-date {
  font-size: 12px;
  color: #8B95A5;
}

.profile-form-section {
  min-width: 0;
}

/* ==================== 安全中心 ==================== */
.security-section {
  margin-top: 24px;
}

.security-header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
}

.security-hint {
  font-size: 12px;
  color: #8B95A5;
}

.security-subtitle {
  font-size: 14px;
  font-weight: 600;
  color: #4A5568;
  margin: 8px 0 12px;
}

.security-loading {
  font-size: 13px;
  color: #8B95A5;
  padding: 12px 0;
}

.login-history-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.login-history-table th,
.login-history-table td {
  text-align: left;
  padding: 10px 12px;
  border-bottom: 1px solid #F0EAE4;
  color: #4A5568;
}

.login-history-table th {
  font-weight: 600;
  color: #8B95A5;
  font-size: 12px;
}

.login-result-badge {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 600;
}

.login-result-badge.ok {
  background: #E6F6EC;
  color: #2F9E5F;
}

.login-result-badge.fail {
  background: #FDEBEA;
  color: #D9534F;
}

.login-detail {
  color: #8B95A5;
}

.form-section-title {
  font-size: 18px;
  font-weight: 700;
  color: #2C3E50;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 2px solid #F2B8AE;
  font-family: 'Georgia', 'Noto Serif SC', serif;
}

.form-group {
  margin-bottom: 18px;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #4A5568;
  margin-bottom: 6px;
}

.form-group .form-input {
  width: 100%;
}

.form-group .form-input:disabled {
  background: #F7F8FA;
  color: #8B95A5;
  cursor: not-allowed;
}

.profile-bio {
  resize: vertical;
  min-height: 80px;
  font-family: inherit;
  line-height: 1.6;
}

.form-actions {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
}

/* ==================== 详情弹窗 ==================== */
.detail-modal {
  max-width: 580px;
}

.detail-info {
  padding-top: 4px;
}

.detail-pet-name {
  font-size: 24px;
  font-weight: 700;
  color: #2C3E50;
  margin: 0 0 16px;
  font-family: 'Georgia', 'Noto Serif SC', serif;
}

.detail-meta {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.meta-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 14px;
  background: var(--bg, #faf7f2);
  border-radius: 10px;
}

.meta-label {
  color: #8B95A5;
  font-size: 13px;
}

.meta-value {
  font-weight: 600;
  color: #2C3E50;
  font-size: 13px;
}

/* ==================== 图片轮播 ==================== */
.carousel {
  position: relative;
  width: 100%;
  height: 300px;
  border-radius: 14px;
  overflow: hidden;
  margin-bottom: 20px;
  background: linear-gradient(135deg, #FFF5F0, #FDE8E0);
}

.carousel-track {
  width: 100%;
  height: 100%;
  position: relative;
}

.carousel-slide {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.carousel-slide img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.carousel-placeholder {
  flex-direction: column;
  gap: 8px;
  color: #8B95A5;
  font-size: 14px;
}

.carousel-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 40px;
  height: 40px;
  border: none;
  background: rgba(255, 255, 255, 0.85);
  border-radius: 50%;
  font-size: 22px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #2C3E50;
  transition: all 0.2s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  z-index: 2;
}

.carousel-btn:hover {
  background: #fff;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
}

.carousel-prev {
  left: 12px;
}

.carousel-next {
  right: 12px;
}

.carousel-dots {
  position: absolute;
  bottom: 12px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 8px;
  z-index: 2;
}

.carousel-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.5);
  cursor: pointer;
  transition: all 0.2s ease;
  border: 2px solid transparent;
}

.carousel-dot.active {
  background: #e07856;
  border-color: #fff;
  transform: scale(1.2);
}

.carousel-dot:hover {
  background: rgba(255, 255, 255, 0.8);
}

.carousel-dot.active:hover {
  background: #e07856;
}

/* ==================== 修改密码弹窗 ==================== */
.password-modal {
  max-width: 420px;
}

.modal-title {
  font-size: 20px;
  font-weight: 700;
  margin: 0 0 24px;
  text-align: center;
  color: #2C3E50;
  font-family: 'Georgia', 'Noto Serif SC', serif;
}

.modal-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 24px;
}

/* ==================== 弹窗通用 ==================== */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  opacity: 1;
  pointer-events: auto;
}

.modal-content {
  background: var(--card-bg, #fff);
  border-radius: 16px;
  padding: 28px;
  width: 90%;
  max-height: 85vh;
  overflow-y: auto;
  position: relative;
  animation: modalIn 0.25s ease;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.15);
}

@keyframes modalIn {
  from {
    opacity: 0;
    transform: scale(0.95) translateY(10px);
  }
  to {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

.modal-close {
  position: absolute;
  top: 14px;
  right: 14px;
  width: 34px;
  height: 34px;
  border: none;
  background: #F7F8FA;
  border-radius: 50%;
  font-size: 20px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #8B95A5;
  transition: all 0.2s ease;
  z-index: 10;
}

.modal-close:hover {
  background: #E74C3C;
  color: #fff;
}

/* ==================== 密码强度指示器 ==================== */
.pwd-strength {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}
.pwd-strength-bar {
  flex: 1;
  height: 4px;
  background: #e0e0e0;
  border-radius: 2px;
  overflow: hidden;
}
.pwd-strength-fill {
  height: 100%;
  border-radius: 2px;
  transition: width 0.3s, background 0.3s;
}
.pwd-strength-fill.weak { width: 33%; background: #e74c3c; }
.pwd-strength-fill.medium { width: 66%; background: #f39c12; }
.pwd-strength-fill.strong { width: 100%; background: #27ae60; }
.pwd-strength-text {
  font-size: 0.8rem;
  font-weight: 600;
  min-width: 20px;
}
.pwd-strength-text.weak { color: #e74c3c; }
.pwd-strength-text.medium { color: #f39c12; }
.pwd-strength-text.strong { color: #27ae60; }
.pwd-requirements {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 12px;
  margin-top: 8px;
  font-size: 0.75rem;
  color: #999;
}
.pwd-requirements .met {
  color: #27ae60;
}

/* ==================== 领养状态标签 ==================== */
.adoption-status-label {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 600;
  margin-top: 8px;
  letter-spacing: 0.5px;
}

.adoption-status-label.adopted {
  background: #E8F5E9;
  color: #2E7D32;
  border: 1px solid #A5D6A7;
}

.adoption-status-label.pending {
  background: #FFF3E0;
  color: #E65100;
  border: 1px solid #FFCC80;
}

.adoption-status-label.large {
  padding: 10px 20px;
  font-size: 15px;
  border-radius: 25px;
}

/* ==================== 我的宠物 ==================== */
.my-pet-adopt-time {
  margin-top: 8px;
  font-size: 13px;
  color: #666;
  text-align: center;
}

.my-pet-health-btn {
  width: 100%;
  margin-top: 8px;
}

/* ==================== 收藏按钮 ==================== */
.fav-btn {
  position: absolute;
  top: 8px;
  right: 8px;
  background: rgba(255,255,255,0.85);
  border: none;
  border-radius: 50%;
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 16px;
  z-index: 5;
  transition: transform 0.25s cubic-bezier(0.34, 1.56, 0.64, 1), background 0.2s ease, box-shadow 0.2s ease;
  box-shadow: 0 1px 4px rgba(0,0,0,0.15);
  backdrop-filter: blur(4px);
}
.fav-btn:hover {
  transform: scale(1.25);
  box-shadow: 0 3px 10px rgba(0,0,0,0.2);
}
.fav-btn:active {
  transform: scale(0.9);
}
.fav-btn.favorited {
  background: #FFF0F0;
  animation: heartPop 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}
@keyframes heartPop {
  0% { transform: scale(0.6); }
  50% { transform: scale(1.3); }
  100% { transform: scale(1); }
}

/* ==================== 领养进度时间线 ==================== */
.timeline { padding: 16px 0; }
.timeline-item {
  display: flex;
  gap: 16px;
  padding: 12px 0;
  position: relative;
}
.timeline-item::before {
  content: '';
  position: absolute;
  left: 15px;
  top: 40px;
  bottom: -12px;
  width: 2px;
  background: #e0e0e0;
}
.timeline-item:last-child::before { display: none; }
.timeline-item.completed::before { background: #27ae60; }
.timeline-dot {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  flex-shrink: 0;
  z-index: 1;
}
.timeline-item.completed .timeline-dot {
  background: #27ae60;
  color: #fff;
}
.timeline-item.pending .timeline-dot {
  background: #f0f0f0;
  color: #999;
  border: 2px dashed #ccc;
}
.timeline-content h4 {
  margin: 0 0 4px;
  font-size: 0.95rem;
  color: #333;
}
.timeline-content p {
  margin: 0;
  font-size: 0.85rem;
  color: #666;
}
.timeline-time {
  font-size: 0.75rem;
  color: #999;
}
.timeline-modal {
  max-width: 480px;
}

/* ==================== 评论区 ==================== */
.comments-section {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #eee;
}
.comments-section h4 {
  margin: 0 0 12px;
  font-size: 1rem;
}
.comment-input {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}
.comment-input input {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 20px;
  font-size: 0.9rem;
  outline: none;
}
.comment-input input:focus { border-color: var(--primary); }
.comment-list { max-height: 200px; overflow-y: auto; }
.no-comments {
  text-align: center;
  color: #999;
  padding: 20px 0;
  font-size: 0.9rem;
}
.comment-item {
  padding: 8px 0;
  border-bottom: 1px solid #f5f5f5;
}
.comment-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}
.comment-user {
  font-weight: 600;
  font-size: 0.85rem;
  color: #333;
}
.comment-time {
  font-size: 0.75rem;
  color: #999;
}
.comment-delete {
  margin-left: auto;
  background: none;
  border: none;
  color: #ccc;
  cursor: pointer;
  font-size: 16px;
  padding: 0 4px;
}
.comment-delete:hover { color: #e74c3c; }
.comment-text {
  margin: 0;
  font-size: 0.9rem;
  color: #555;
  line-height: 1.5;
}

/* ==================== 汉堡菜单按钮 ==================== */
.nav-hamburger {
  display: none;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  width: 36px;
  height: 36px;
  border: none;
  background: transparent;
  cursor: pointer;
  padding: 6px;
  border-radius: 8px;
  transition: background 0.2s;
}
.nav-hamburger:hover {
  background: rgba(0,0,0,0.05);
}
.hamburger-bar {
  display: block;
  width: 20px;
  height: 2px;
  background: #4A5568;
  border-radius: 2px;
  transition: all 0.2s ease;
}

/* 骨架屏包装 */
.skeleton-adoptions {
  background: var(--card-bg, #fff);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
}

.carousel-skeleton {
  display: flex;
  align-items: center;
  justify-content: center;
}

.carousel-skeleton .skeleton-image {
  width: 100%;
  height: 100%;
}

/* ==================== 响应式 ==================== */
@media (max-width: 900px) {
  .navbar {
    flex-wrap: wrap;
    height: auto;
    padding: 12px 16px;
    gap: 8px;
  }

  .nav-tabs {
    order: 3;
    width: 100%;
    justify-content: center;
  }

  .profile-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .nav-hamburger {
    display: flex;
  }

  .nav-tabs {
    display: none;
    position: absolute;
    top: 64px;
    left: 0;
    right: 0;
    background: var(--card-bg, #fff);
    flex-direction: column;
    padding: 12px 16px;
    box-shadow: 0 8px 24px rgba(0,0,0,0.12);
    z-index: 99;
    border-radius: 0 0 16px 16px;
    gap: 4px;
  }

  .nav-tabs.nav-tabs-open {
    display: flex;
  }

  .nav-tab-btn {
    width: 100%;
    text-align: left;
    padding: 10px 16px;
    border-radius: 12px;
  }

  .nav-actions {
    margin-left: auto;
  }
}

@media (max-width: 600px) {
  .navbar {
    padding: 10px 12px;
  }

  .nav-tab-btn {
    padding: 6px 12px;
    font-size: 13px;
  }

  .content-area {
    padding: 16px;
  }

  .search-panel {
    padding: 16px;
  }

  .search-row {
    flex-direction: column;
  }

  .search-field {
    min-width: 100%;
  }

  .pet-grid {
    grid-template-columns: 1fr;
  }

  .detail-meta {
    grid-template-columns: 1fr;
  }

  .carousel {
    height: 220px;
  }

  .greeting-text {
    display: none;
  }

  .brand-text {
    font-size: 16px;
  }

  .nav-actions {
    gap: 6px;
  }

  .btn-sm {
    padding: 5px 10px;
    font-size: 12px;
  }

  .health-summary-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}

/* ==================== 公告横幅 ==================== */
.announcement-banner {
  margin: 0 24px 16px;
  background: linear-gradient(135deg, #fff7ed 0%, #fffbeb 100%);
  border: 1px solid #fed7aa;
  border-radius: 12px;
  overflow: hidden;
}

.announcement-banner-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: rgba(251, 146, 60, 0.08);
}

.announcement-banner-title {
  font-weight: 600;
  font-size: 0.9rem;
  color: #9a3412;
}

.announcement-close {
  background: none;
  border: none;
  font-size: 1.2rem;
  color: #9a3412;
  cursor: pointer;
  padding: 0 4px;
  line-height: 1;
  opacity: 0.6;
  transition: opacity 0.2s;
}

.announcement-close:hover {
  opacity: 1;
}

.announcement-banner-list {
  padding: 8px 16px 12px;
}

.announcement-banner-item {
  display: flex;
  gap: 8px;
  padding: 6px 0;
  font-size: 0.88rem;
  color: #78350f;
  border-bottom: 1px solid rgba(251, 146, 60, 0.15);
  line-height: 1.5;
}

.announcement-banner-item:last-child {
  border-bottom: none;
}

.announcement-banner-item strong {
  white-space: nowrap;
  color: #92400e;
}

.announcement-banner-content {
  color: #78350f;
  flex: 1;
}

/* ==================== 手机号管理 ==================== */
.phone-display-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.phone-display-value {
  font-size: 0.95rem;
  font-weight: 600;
  color: #2C3E50;
}

.phone-display-value.no-phone {
  color: #8B95A5;
  font-weight: 400;
}

.phone-verified-badge {
  font-size: 0.82rem;
  color: #27ae60;
  font-weight: 600;
}

.phone-modal-hint {
  color: #666;
  font-size: 0.88rem;
  margin-bottom: 16px;
  text-align: center;
}

/* 短信输入行（复用 Login.vue 样式） */
.phone-row {
  display: flex;
  gap: 8px;
}

.phone-row input {
  flex: 1;
}

.btn-sms {
  white-space: nowrap;
  padding: 0 14px;
  height: 40px;
  border: 1px solid var(--primary);
  border-radius: 8px;
  background: white;
  color: var(--primary);
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-sms:hover:not(:disabled) {
  background: var(--primary);
  color: white;
}

.btn-sms:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  border-color: #ccc;
  color: #999;
}
</style>
