<template>
  <div class="admin-dashboard">
    <!-- 汉堡菜单按钮（移动端） -->
    <button class="hamburger-btn" @click="showMobileSidebar = !showMobileSidebar" title="菜单">
      <span class="hamburger-line"></span>
      <span class="hamburger-line"></span>
      <span class="hamburger-line"></span>
    </button>
    <!-- 移动端侧边栏遮罩 -->
    <div v-if="showMobileSidebar" class="sidebar-overlay" @click="showMobileSidebar = false"></div>
    <!-- 侧边栏 -->
    <aside :class="['sidebar', { 'sidebar-open': showMobileSidebar }]">
      <div class="sidebar-brand">
        <span class="brand-icon">🐾</span>
        <div>
          <div class="brand-text">宠物后台管理</div>
          <div class="brand-sub">Admin Panel</div>
        </div>
      </div>
      <nav class="sidebar-nav">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          :class="['nav-item', { active: activeTab === tab.key }]"
          @click="activeTab = tab.key"
        >
          <span class="nav-icon">{{ tab.icon }}</span>
          <span class="nav-label">{{ tab.label }}</span>
          <span v-if="tab.key === 'community' && pendingReportCount > 0" class="nav-badge">{{ pendingReportCount > 99 ? '99+' : pendingReportCount }}</span>
          <span v-if="tab.key === 'appointments' && pendingAppointmentCount > 0" class="nav-badge">{{ pendingAppointmentCount > 99 ? '99+' : pendingAppointmentCount }}</span>
        </button>
      </nav>
      <div class="sidebar-footer">
        <NotificationBell type="admin" @navigate="handleNotifNavigate" />
        <div class="admin-info">
          <span class="admin-avatar">👤</span>
          <span class="admin-name">{{ userStore.username }}</span>
        </div>
        <button class="btn-outline btn-sm" @click="showChangePassword = true">修改密码</button>
        <button class="btn-outline btn-sm" @click="handleLogout">退出登录</button>
      </div>
    </aside>

    <!-- 主内容区 -->
    <main class="main-content">
      <!-- ========== 数据大屏（运营数据 / Redis 监控） ========== -->
      <div v-if="activeTab === 'bigscreen'" class="page">
        <div class="community-sub-tabs">
          <button :class="['sub-tab-btn', { active: bigscreenTab === 'stats' }]" @click="bigscreenTab = 'stats'">📈 运营数据</button>
          <button :class="['sub-tab-btn', { active: bigscreenTab === 'redis' }]" @click="bigscreenTab = 'redis'; loadRedisStats()">📡 Redis 监控</button>
        </div>

        <!-- 子页签一：运营数据 -->
        <StatsDashboard v-if="bigscreenTab === 'stats'" />

        <!-- 子页签二：Redis 监控 -->
        <template v-else>
          <div class="page-header">
            <h1 class="page-title">Redis 运行监控</h1>
            <button class="btn-refresh" @click="loadRedisStats" :disabled="loadingRedis">🔄 刷新</button>
          </div>

          <div v-if="loadingRedis" class="stat-cards">
            <div v-for="i in 4" :key="i" class="stat-card skeleton-stat-card">
              <div class="stat-icon shimmer"></div>
              <div class="stat-data">
                <div class="skeleton-line shimmer w-60" style="height:24px;margin-bottom:6px;"></div>
                <div class="skeleton-line shimmer w-40" style="height:12px;"></div>
              </div>
            </div>
          </div>

          <template v-else-if="redisStats">
            <div class="stat-cards">
              <div class="stat-card">
                <div class="stat-icon" :style="{ background: redisStats.connected ? '#e8f5e9' : '#fce4ec' }">
                  {{ redisStats.connected ? '✅' : '❌' }}
                </div>
                <div class="stat-data">
                  <div class="stat-value" :style="{ color: redisStats.connected ? '#2e7d32' : '#c62828' }">
                    {{ redisStats.connected ? '已连接' : '已断开' }}
                  </div>
                  <div class="stat-label">连接状态</div>
                </div>
              </div>
              <div class="stat-card">
                <div class="stat-icon" style="background:#e3f2fd">🔄</div>
                <div class="stat-data">
                  <div class="stat-value">{{ redisStats.hitRate || '0%' }}</div>
                  <div class="stat-label">缓存命中率</div>
                </div>
              </div>
              <div class="stat-card">
                <div class="stat-icon" style="background:#fff0ec">🗄️</div>
                <div class="stat-data">
                  <div class="stat-value">{{ redisStats.usedMemory || '-' }}</div>
                  <div class="stat-label">内存使用</div>
                </div>
              </div>
              <div class="stat-card">
                <div class="stat-icon" style="background:#f3e5f5">🚫</div>
                <div class="stat-data">
                  <div class="stat-value">{{ redisStats.blacklistSize ?? 0 }}</div>
                  <div class="stat-label">黑名单 Token 数</div>
                </div>
              </div>
            </div>

            <div class="chart-row">
              <div class="chart-card">
                <h3 class="chart-title">服务器信息</h3>
                <div class="info-list">
                  <div class="info-item">
                    <span class="info-label">Redis 版本</span>
                    <span class="info-value">{{ redisStats.redisVersion || '-' }}</span>
                  </div>
                  <div class="info-item">
                    <span class="info-label">连接客户端数</span>
                    <span class="info-value">{{ redisStats.connectedClients || '-' }}</span>
                  </div>
                  <div class="info-item">
                    <span class="info-label">内存峰值</span>
                    <span class="info-value">{{ redisStats.usedMemoryPeak || '-' }}</span>
                  </div>
                  <div class="info-item">
                    <span class="info-label">Key 空间</span>
                    <span class="info-value">{{ redisStats.keyspace || '-' }}</span>
                  </div>
                </div>
              </div>
              <div class="chart-card">
                <h3 class="chart-title">缓存命中统计</h3>
                <div class="info-list">
                  <div class="info-item">
                    <span class="info-label">命中次数</span>
                    <span class="info-value hit">{{ redisStats.keyspaceHits ?? 0 }}</span>
                  </div>
                  <div class="info-item">
                    <span class="info-label">未命中次数</span>
                    <span class="info-value miss">{{ redisStats.keyspaceMisses ?? 0 }}</span>
                  </div>
                  <div class="info-item">
                    <span class="info-label">命中率</span>
                    <span class="info-value">{{ redisStats.hitRate || '0%' }}</span>
                  </div>
                </div>
              </div>
            </div>

            <div class="redis-actions">
              <button class="btn-danger" @click="handleClearCache" :disabled="clearingCache">
                {{ clearingCache ? '清空中...' : '🗑️ 清空所有缓存' }}
              </button>
              <span class="action-hint">清空后，物种列表和已发布公告缓存将被清除，下次查询时重新从数据库加载</span>
            </div>
          </template>

          <div v-else-if="redisError" class="error-state">
            <p>⚠️ 无法获取 Redis 状态</p>
            <p class="error-detail">{{ redisError }}</p>
            <button class="btn-outline" @click="loadRedisStats">重试</button>
          </div>
        </template>
      </div>

      <!-- ========== 宠物管理 ========== -->
      <div v-if="activeTab === 'pets'" class="page">
        <div class="community-sub-tabs">
          <button :class="['sub-tab-btn', { active: petsTab === 'list' }]" @click="petsTab = 'list'">🐾 宠物列表</button>
          <button :class="['sub-tab-btn', { active: petsTab === 'species' }]" @click="petsTab = 'species'; loadSpeciesDict()">🏷️ 品种管理</button>
        </div>

        <!-- 子页签一：宠物列表 -->
        <template v-if="petsTab === 'list'">
        <div class="page-header">
          <h1 class="page-title">宠物管理</h1>
          <button class="btn-primary" @click="openAddPet">➕ 添加宠物</button>
        </div>

        <div v-if="selectedPetIds.length > 0" class="batch-bar">
          <span>已选 {{ selectedPetIds.length }} 项</span>
          <button class="btn-danger btn-sm" @click="batchDeletePets">批量删除</button>
        </div>

        <div v-if="loadingPets" class="skeleton-table-wrapper">
          <SkeletonLoader v-for="i in 6" :key="i" type="table-row" :cols="9" />
        </div>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th><input type="checkbox" :checked="allPetsSelected" @change="toggleAllPets" /></th>
                <th>ID</th>
                <th>图片</th>
                <th>名称</th>
                <th>种类</th>
                <th>年龄</th>
                <th>性别</th>
                <th>健康状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="pet in pets" :key="pet.id">
                <td><input type="checkbox" :value="pet.id" v-model="selectedPetIds" /></td>
                <td>{{ pet.id }}</td>
                <td>
                  <div class="thumb">
                    <img v-if="pet.image" :src="pet.image" alt="宠物图片" />
                    <span v-else>🐾</span>
                  </div>
                </td>
                <td class="pet-name-cell">{{ pet.name }}</td>
                <td>{{ pet.species || '-' }}</td>
                <td>{{ pet.age }}岁</td>
                <td>{{ pet.gender || '-' }}</td>
                <td><span class="health-badge" :class="adminStatusClass(pet.healthStatus)">{{ pet.healthStatus }}</span></td>
                <td>
                  <div class="action-icons">
                    <button class="action-icon-btn edit" title="编辑" @click="openEditPet(pet)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
                    </button>
                    <button class="action-icon-btn delete" title="删除" @click="deletePet(pet)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-if="pets.length === 0" type="pets" title="暂无宠物数据" description="点击上方按钮添加第一只宠物" />
        </div>
        </template>

        <!-- 子页签二：品种管理 -->
        <template v-else>
        <div class="page-header">
          <h1 class="page-title">品种管理</h1>
          <button class="btn-primary" @click="openSpeciesForm()">➕ 添加品种</button>
        </div>
        <div v-if="loadingSpecies" class="skeleton-table-wrapper">
          <SkeletonLoader v-for="i in 5" :key="i" type="table-row" :cols="4" />
        </div>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>名称</th>
                <th>分类</th>
                <th>排序</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="s in speciesDict" :key="s.id">
                <td>{{ s.id }}</td>
                <td class="pet-name-cell">{{ s.name }}</td>
                <td>{{ s.category || '-' }}</td>
                <td>{{ s.sortOrder }}</td>
                <td>
                  <div class="action-icons">
                    <button class="action-icon-btn edit" title="编辑" @click="openSpeciesForm(s)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
                    </button>
                    <button class="action-icon-btn delete" title="删除" @click="deleteSpecies(s)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-if="speciesDict.length === 0" type="general" title="暂无品种数据" description="点击上方按钮添加第一个品种" />
        </div>
        </template>
      </div>

      <!-- ========== 领养审核 ========== -->
      <div v-if="activeTab === 'adoptions'" class="page">
        <h1 class="page-title">领养审核</h1>

        <div v-if="selectedAdoptionIds.length > 0" class="batch-bar">
          <span>已选 {{ selectedAdoptionIds.length }} 项</span>
          <button class="btn-success btn-sm" @click="batchReview(1)">批量通过</button>
          <button class="btn-danger btn-sm" @click="batchReview(2)">批量拒绝</button>
        </div>

        <div v-if="loadingAdoptions" class="skeleton-table-wrapper">
          <SkeletonLoader v-for="i in 5" :key="i" type="table-row" :cols="9" />
        </div>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th><input type="checkbox" :checked="allAdoptionsSelected" @change="toggleAllAdoptions" /></th>
                <th>编号</th>
                <th>宠物</th>
                <th>申请人</th>
                <th>申请留言</th>
                <th>申请时间</th>
                <th>状态</th>
                <th>审核意见</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="a in adoptions" :key="a.id">
                <td><input type="checkbox" :value="a.id" v-model="selectedAdoptionIds" :disabled="a.status !== 0" /></td>
                <td>#{{ a.id }}</td>
                <td>{{ a.petName || `ID:${a.petId}` }}</td>
                <td>{{ a.applicantUsername }}</td>
                <td class="comment-cell" :title="a.applyReason || ''">{{ a.applyReason || '-' }}</td>
                <td>{{ formatTime(a.createTime) }}</td>
                <td>
                  <span :class="['status-badge', adoptionStatusClass(a.status)]">
                    {{ adoptionStatusText(a.status) }}
                  </span>
                </td>
                <td class="comment-cell" :title="a.reviewComment || ''">{{ a.reviewComment || '-' }}</td>
                <td>
                  <div v-if="a.status === 0" class="action-icons">
                    <button class="action-icon-btn success" title="通过" @click="reviewAdoption(a.id, 1)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
                    </button>
                    <button class="action-icon-btn delete" title="拒绝" @click="reviewAdoption(a.id, 2)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
                    </button>
                  </div>
                  <span v-else class="text-muted">已处理</span>
                </td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-if="adoptions.length === 0" type="adoptions" title="暂无领养申请" description="还没有用户提交领养申请" />
        </div>
      </div>

      <!-- ========== 预约管理 ========== -->
      <div v-if="activeTab === 'appointments'" class="page">
        <h1 class="page-title">预约管理</h1>

        <div class="community-sub-tabs">
          <button :class="['sub-tab-btn', { active: appointmentStatusFilter === null }]" @click="appointmentStatusFilter = null; appointmentPage = 1; loadAppointments()">全部</button>
          <button :class="['sub-tab-btn', { active: appointmentStatusFilter === 0 }]" @click="appointmentStatusFilter = 0; appointmentPage = 1; loadAppointments()">⏳ 待确认</button>
          <button :class="['sub-tab-btn', { active: appointmentStatusFilter === 1 }]" @click="appointmentStatusFilter = 1; appointmentPage = 1; loadAppointments()">✅ 已确认</button>
          <button :class="['sub-tab-btn', { active: appointmentStatusFilter === 2 }]" @click="appointmentStatusFilter = 2; appointmentPage = 1; loadAppointments()">❌ 已拒绝</button>
          <button :class="['sub-tab-btn', { active: appointmentStatusFilter === 3 }]" @click="appointmentStatusFilter = 3; appointmentPage = 1; loadAppointments()">🚫 已取消</button>
        </div>

        <div v-if="loadingAppointments" class="skeleton-table-wrapper">
          <SkeletonLoader v-for="i in 5" :key="i" type="table-row" :cols="9" />
        </div>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th>编号</th>
                <th>宠物</th>
                <th>预约人</th>
                <th>到店日期</th>
                <th>时间段</th>
                <th>联系电话</th>
                <th>备注</th>
                <th>状态</th>
                <th>处理意见</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="ap in appointments" :key="ap.id">
                <td>#{{ ap.id }}</td>
                <td>{{ ap.petName || `ID:${ap.petId}` }}</td>
                <td>{{ ap.username }}</td>
                <td>{{ ap.visitDate }}</td>
                <td>{{ ap.timeSlot }}</td>
                <td>{{ ap.phone || '-' }}</td>
                <td class="comment-cell" :title="ap.remark || ''">{{ ap.remark || '-' }}</td>
                <td>
                  <span :class="['status-badge', appointmentStatusClass(ap.status)]">
                    {{ appointmentStatusText(ap.status) }}
                  </span>
                </td>
                <td class="comment-cell" :title="ap.reviewComment || ''">{{ ap.reviewComment || '-' }}</td>
                <td>
                  <div v-if="ap.status === 0" class="action-icons">
                    <button class="action-icon-btn success" title="确认" @click="reviewAppointment(ap.id, 1)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
                    </button>
                    <button class="action-icon-btn delete" title="拒绝" @click="reviewAppointment(ap.id, 2)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
                    </button>
                  </div>
                  <span v-else class="text-muted">已处理</span>
                </td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-if="appointments.length === 0" type="general" title="暂无预约" description="还没有用户提交看宠预约" />
        </div>
        <div v-if="appointmentTotal > appointmentPageSize" class="pagination">
          <button :disabled="appointmentPage <= 1" @click="appointmentPage--; loadAppointments()">上一页</button>
          <span class="page-info">第 {{ appointmentPage }} / {{ Math.ceil(appointmentTotal / appointmentPageSize) }} 页</span>
          <button :disabled="appointmentPage >= Math.ceil(appointmentTotal / appointmentPageSize)" @click="appointmentPage++; loadAppointments()">下一页</button>
        </div>
      </div>

      <!-- ========== 用户管理 ========== -->
      <div v-if="activeTab === 'users'" class="page">
        <div class="page-header">
          <h1 class="page-title">用户管理</h1>
          <div class="user-stats" v-if="userStatsData">
            <span class="stat-chip">总计 {{ userStatsData.totalUsers || 0 }}</span>
            <span class="stat-chip active">正常 {{ userStatsData.activeUsers || 0 }}</span>
            <span class="stat-chip disabled">禁用 {{ userStatsData.disabledUsers || 0 }}</span>
          </div>
        </div>
        <div v-if="loadingUsers" class="skeleton-table-wrapper">
          <SkeletonLoader v-for="i in 8" :key="i" type="table-row" :cols="6" />
        </div>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th>用户名</th>
                <th>昵称</th>
                <th>角色</th>
                <th>状态</th>
                <th>注册时间</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="u in users" :key="u.id">
                <td>{{ u.username }}</td>
                <td>{{ u.nickname || '-' }}</td>
                <td><span :class="['role-badge', u.role === 1 ? 'admin' : 'user']">{{ u.role === 1 ? '管理员' : '用户' }}</span></td>
                <td><span :class="['status-badge', u.status === 1 ? 'disabled' : 'active']">{{ u.status === 1 ? '已禁用' : '正常' }}</span></td>
                <td>{{ formatTime(u.createTime) }}</td>
                <td>
                  <div v-if="u.role !== 1" class="action-icons">
                    <button :class="['action-icon-btn', u.status === 1 ? 'success' : 'edit']" :title="u.status === 1 ? '启用' : '禁用'" @click="toggleUserStatus(u)">
                      <svg v-if="u.status === 1" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
                      <svg v-else width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
                    </button>
                    <button class="action-icon-btn delete" title="删除" @click="deleteUser(u)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                    </button>
                  </div>
                  <span v-if="u.role === 1" class="text-muted">管理员保护</span>
                </td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-if="users.length === 0" type="general" title="暂无用户" description="还没有注册用户" />
        </div>
        <div v-if="userTotal > userPageSize" class="pagination">
          <button :disabled="userPage <= 1" @click="userPage--; loadUsers()">上一页</button>
          <span class="page-info">第 {{ userPage }} / {{ Math.ceil(userTotal / userPageSize) }} 页</span>
          <button :disabled="userPage >= Math.ceil(userTotal / userPageSize)" @click="userPage++; loadUsers()">下一页</button>
        </div>
      </div>

      <!-- ========== 系统公告 ========== -->
      <div v-if="activeTab === 'announcements'" class="page">
        <div class="page-header">
          <h1 class="page-title">系统公告</h1>
          <div class="announcement-toolbar">
            <input v-model="announcementKeyword" class="community-search-input" placeholder="搜索标题/内容…" @keyup.enter="loadAnnouncements()" />
            <button class="btn-outline btn-sm" @click="loadAnnouncements()">搜索</button>
            <button v-if="announcementKeyword" class="btn-outline btn-sm" @click="announcementKeyword = ''; loadAnnouncements()">清除</button>
            <button class="btn-primary" @click="openAnnouncementForm()">➕ 发布公告</button>
          </div>
        </div>
        <div v-if="loadingAnnouncements" class="skeleton-announcements">
          <SkeletonLoader v-for="i in 3" :key="i" type="text" />
        </div>
        <div v-else class="announcement-list">
          <div v-for="a in announcements" :key="a.id" class="announcement-card">
            <div class="announcement-header">
              <h3>{{ a.title }}</h3>
              <span :class="['status-badge', a.status === 1 ? 'active' : 'draft']">{{ a.status === 1 ? '已发布' : '草稿' }}</span>
            </div>
            <p class="announcement-content">{{ a.content }}</p>
            <div class="announcement-footer">
              <span class="text-muted">{{ a.creator }} · {{ formatTime(a.createTime) }}</span>
              <div class="action-icons">
                <button class="action-icon-btn edit" title="编辑" @click="openAnnouncementForm(a)">
                  <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
                </button>
                <button class="action-icon-btn delete" title="删除" @click="deleteAnnouncement(a)">
                  <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                </button>
              </div>
            </div>
          </div>
          <EmptyState v-if="announcements.length === 0" type="general" title="暂无公告" description="点击上方按钮发布第一条系统公告" />
        </div>
      </div>

      <!-- ========== 内容管理（社区 + 宠物评论） ========== -->
      <div v-if="activeTab === 'community'" class="page">
        <h1 class="page-title">内容管理</h1>
        <div class="community-sub-tabs">
          <button :class="['sub-tab-btn', { active: communityTab === 'posts' }]" @click="communityTab = 'posts'; loadCommunityPosts()">📄 帖子管理</button>
          <button :class="['sub-tab-btn', { active: communityTab === 'comments' }]" @click="communityTab = 'comments'; loadPostComments()">💬 帖子评论</button>
          <button :class="['sub-tab-btn', { active: communityTab === 'reports' }]" @click="communityTab = 'reports'; loadPostReports()">⚠️ 举报处理</button>
          <button :class="['sub-tab-btn', { active: communityTab === 'petcomments' }]" @click="communityTab = 'petcomments'; loadComments()">🐕 宠物评论</button>
        </div>

        <!-- 子页签一：帖子管理 -->
        <template v-if="communityTab === 'posts'">
          <div class="community-toolbar">
            <input v-model="communityPostKeyword" class="community-search-input" placeholder="搜索内容/作者…" @keyup.enter="communityPostPage = 1; loadCommunityPosts()" />
            <button class="btn-primary" @click="communityPostPage = 1; loadCommunityPosts()">搜索</button>
          </div>
          <div v-if="loadingCommunityPosts" class="skeleton-table-wrapper">
            <SkeletonLoader v-for="i in 8" :key="i" type="table-row" :cols="8" />
          </div>
          <div v-else class="table-wrapper">
            <table class="data-table">
              <thead>
                <tr>
                  <th>作者</th>
                  <th>分类</th>
                  <th>内容摘要</th>
                  <th>图片</th>
                  <th>点赞</th>
                  <th>评论</th>
                  <th>时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="p in communityPosts" :key="p.id">
                  <td>{{ p.nickname || p.username }}</td>
                  <td><span :class="['post-type-tag', p.type === 1 ? 'help' : 'share']">{{ p.type === 1 ? '求助' : '日常' }}</span></td>
                  <td class="comment-content-cell">{{ p.content }}</td>
                  <td>{{ (p.images && p.images.length) || 0 }} 张</td>
                  <td>{{ p.likeCount }}</td>
                  <td>{{ p.commentCount }}</td>
                  <td>{{ formatTime(p.createTime) }}</td>
                  <td>
                    <button class="action-icon-btn delete" title="删除" @click="adminDeletePost(p)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
            <EmptyState v-if="communityPosts.length === 0" type="general" title="暂无帖子" description="还没有用户发布帖子" />
          </div>
          <div v-if="communityPostTotal > communityPostPageSize" class="pagination">
            <button :disabled="communityPostPage <= 1" @click="communityPostPage--; loadCommunityPosts()">上一页</button>
            <span class="page-info">第 {{ communityPostPage }} / {{ Math.ceil(communityPostTotal / communityPostPageSize) }} 页（共 {{ communityPostTotal }} 条）</span>
            <button :disabled="communityPostPage >= Math.ceil(communityPostTotal / communityPostPageSize)" @click="communityPostPage++; loadCommunityPosts()">下一页</button>
          </div>
        </template>

        <!-- 子页签二：帖子评论 -->
        <template v-else-if="communityTab === 'comments'">
          <div v-if="loadingPostComments" class="skeleton-table-wrapper">
            <SkeletonLoader v-for="i in 8" :key="i" type="table-row" :cols="5" />
          </div>
          <div v-else class="table-wrapper">
            <table class="data-table">
              <thead>
                <tr>
                  <th>用户</th>
                  <th>评论内容</th>
                  <th>所属帖子</th>
                  <th>时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="c in postCommentsList" :key="c.id">
                  <td>{{ c.username }}</td>
                  <td class="comment-content-cell">{{ c.content }}</td>
                  <td class="comment-content-cell">{{ c.postContent }}</td>
                  <td>{{ formatTime(c.createTime) }}</td>
                  <td>
                    <button class="action-icon-btn delete" title="删除" @click="adminDeletePostComment(c)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
            <EmptyState v-if="postCommentsList.length === 0" type="comments" title="暂无评论" description="还没有帖子评论" />
          </div>
          <div v-if="postCommentTotal > postCommentPageSize" class="pagination">
            <button :disabled="postCommentPage <= 1" @click="postCommentPage--; loadPostComments()">上一页</button>
            <span class="page-info">第 {{ postCommentPage }} / {{ Math.ceil(postCommentTotal / postCommentPageSize) }} 页（共 {{ postCommentTotal }} 条）</span>
            <button :disabled="postCommentPage >= Math.ceil(postCommentTotal / postCommentPageSize)" @click="postCommentPage++; loadPostComments()">下一页</button>
          </div>
        </template>

        <!-- 子页签三：举报处理 -->
        <template v-else-if="communityTab === 'reports'">
          <div class="community-toolbar">
            <select v-model="postReportStatus" class="community-status-select" @change="postReportPage = 1; loadPostReports()">
              <option :value="0">待处理</option>
              <option :value="1">已处理</option>
              <option :value="null">全部</option>
            </select>
          </div>
          <div v-if="loadingPostReports" class="skeleton-table-wrapper">
            <SkeletonLoader v-for="i in 6" :key="i" type="table-row" :cols="8" />
          </div>
          <div v-else class="table-wrapper">
            <table class="data-table">
              <thead>
                <tr>
                  <th>类型</th>
                  <th>被举报内容</th>
                  <th>作者</th>
                  <th>举报人</th>
                  <th>原因</th>
                  <th>状态</th>
                  <th>时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="r in postReports" :key="r.id">
                  <td>{{ r.targetType === 0 ? '帖子' : '评论' }}</td>
                  <td class="comment-content-cell">{{ r.targetContent }}</td>
                  <td>{{ r.targetAuthor }}</td>
                  <td>{{ r.reporter }}</td>
                  <td class="comment-content-cell">{{ r.reason || '-' }}</td>
                  <td>
                    <span :class="['report-status-tag', r.status === 0 ? 'pending' : 'done']">{{ r.status === 0 ? '待处理' : '已处理' }}</span>
                  </td>
                  <td>{{ formatTime(r.createTime) }}</td>
                  <td>
                    <template v-if="r.status === 0">
                      <button class="btn-outline btn-sm report-action-btn danger" @click="handlePostReport(r, 'delete')">删除内容</button>
                      <button class="btn-outline btn-sm report-action-btn" @click="handlePostReport(r, 'ignore')">忽略</button>
                    </template>
                    <span v-else class="report-handled-info">{{ r.handler }} 处理</span>
                  </td>
                </tr>
              </tbody>
            </table>
            <EmptyState v-if="postReports.length === 0" type="general" title="暂无举报" description="当前没有需要处理的举报" />
          </div>
          <div v-if="postReportTotal > postReportPageSize" class="pagination">
            <button :disabled="postReportPage <= 1" @click="postReportPage--; loadPostReports()">上一页</button>
            <span class="page-info">第 {{ postReportPage }} / {{ Math.ceil(postReportTotal / postReportPageSize) }} 页（共 {{ postReportTotal }} 条）</span>
            <button :disabled="postReportPage >= Math.ceil(postReportTotal / postReportPageSize)" @click="postReportPage++; loadPostReports()">下一页</button>
          </div>
        </template>

        <!-- 子页签四：宠物评论 -->
        <template v-else>
          <div v-if="loadingComments" class="skeleton-table-wrapper">
            <SkeletonLoader v-for="i in 8" :key="i" type="table-row" :cols="5" />
          </div>
          <div v-else class="table-wrapper">
            <table class="data-table">
              <thead>
                <tr>
                  <th>用户</th>
                  <th>宠物</th>
                  <th>评论内容</th>
                  <th>时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="c in commentsList" :key="c.id">
                  <td>{{ c.username }}</td>
                  <td>{{ c.petName }}</td>
                  <td class="comment-content-cell">{{ c.content }}</td>
                  <td>{{ formatTime(c.createTime) }}</td>
                  <td>
                    <button class="action-icon-btn delete" title="删除" @click="adminDeleteComment(c)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
            <EmptyState v-if="commentsList.length === 0" type="comments" title="暂无评论" description="还没有用户发表评论" />
          </div>
          <div v-if="commentTotal > commentPageSize" class="pagination">
            <button :disabled="commentPage <= 1" @click="commentPage--; loadComments()">上一页</button>
            <span class="page-info">第 {{ commentPage }} / {{ Math.ceil(commentTotal / commentPageSize) }} 页（共 {{ commentTotal }} 条）</span>
            <button :disabled="commentPage >= Math.ceil(commentTotal / commentPageSize)" @click="commentPage++; loadComments()">下一页</button>
          </div>
        </template>
      </div>

      <!-- ========== 系统维护（工具 / 日志 / 回收站） ========== -->
      <div v-if="activeTab === 'maintenance'" class="page">
        <h1 class="page-title">系统维护</h1>
        <div class="community-sub-tabs">
          <button :class="['sub-tab-btn', { active: maintenanceTab === 'tools' }]" @click="maintenanceTab = 'tools'">🔧 系统工具</button>
          <button :class="['sub-tab-btn', { active: maintenanceTab === 'logs' }]" @click="maintenanceTab = 'logs'; loadLogs()">📝 操作日志</button>
          <button :class="['sub-tab-btn', { active: maintenanceTab === 'recycle' }]" @click="maintenanceTab = 'recycle'; loadRecycleBin()">🗑️ 回收站</button>
        </div>

        <!-- 子页签一：系统工具 -->
        <template v-if="maintenanceTab === 'tools'">
        <div class="tools-grid">
          <div class="tool-card">
            <div class="tool-icon">📥</div>
            <h3>导出数据</h3>
            <p>将宠物和领养数据导出为 Excel 文件</p>
            <button class="btn-primary" @click="exportData" :disabled="exporting">
              {{ exporting ? '导出中...' : '下载 Excel' }}
            </button>
          </div>
          <div class="tool-card">
            <div class="tool-icon">🔑</div>
            <h3>重置用户密码</h3>
            <p>将指定用户的密码重置为 123456</p>
            <div class="reset-form">
              <input v-model="resetUsername" class="form-input" placeholder="输入用户名" />
              <button class="btn-warning" @click="resetPassword" :disabled="resetting">
                {{ resetting ? '重置中...' : '重置密码' }}
              </button>
            </div>
          </div>
        </div>
        </template>

        <!-- 子页签二：操作日志 -->
        <template v-else-if="maintenanceTab === 'logs'">
        <div v-if="loadingLogs" class="skeleton-table-wrapper">
          <SkeletonLoader v-for="i in 10" :key="i" type="table-row" :cols="4" />
        </div>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th>操作人</th>
                <th>操作类型</th>
                <th>详情</th>
                <th>时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="log in logs" :key="log.id">
                <td>{{ log.username }}</td>
                <td>
                  <span class="log-action-badge">{{ actionLabels[log.action] || log.action }}</span>
                </td>
                <td class="log-detail">{{ log.detail }}</td>
                <td>{{ formatTime(log.createTime) }}</td>
              </tr>
              <tr v-if="logs.length === 0">
                <td colspan="4"><EmptyState type="general" title="暂无操作日志" description="系统操作记录将在此处显示" /></td>
              </tr>
            </tbody>
          </table>
        </div>
        <!-- 分页 -->
        <div v-if="logTotal > logPageSize" class="pagination">
          <button :disabled="logPage <= 1" @click="logPage--; loadLogs()">上一页</button>
          <span class="page-info">第 {{ logPage }} / {{ Math.ceil(logTotal / logPageSize) }} 页（共 {{ logTotal }} 条）</span>
          <button :disabled="logPage >= Math.ceil(logTotal / logPageSize)" @click="logPage++; loadLogs()">下一页</button>
        </div>
        </template>

        <!-- 子页签三：回收站 -->
        <template v-else>
        <div v-if="loadingRecycle" class="skeleton-table-wrapper">
          <SkeletonLoader v-for="i in 5" :key="i" type="table-row" :cols="5" />
        </div>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>名称</th>
                <th>种类</th>
                <th>健康状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="pet in deletedPets" :key="pet.id">
                <td>{{ pet.id }}</td>
                <td>{{ pet.name }}</td>
                <td>{{ pet.species || '-' }}</td>
                <td><span class="health-badge" :class="adminStatusClass(pet.healthStatus)">{{ pet.healthStatus }}</span></td>
                <td>
                  <div class="action-icons">
                    <button class="action-icon-btn success" title="恢复" @click="restorePet(pet)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="1 4 1 10 7 10"/><path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"/></svg>
                    </button>
                    <button class="action-icon-btn delete" title="永久删除" @click="permanentDelete(pet)">
                      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/><line x1="10" y1="11" x2="10" y2="17"/><line x1="14" y1="11" x2="14" y2="17"/></svg>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-if="deletedPets.length === 0" type="recycle" title="回收站为空" description="被删除的宠物会出现在这里" />
        </div>
        </template>
      </div>

      <!-- ========== 健康档案管理 ========== -->
      <div v-if="activeTab === 'health'" class="page">
        <h3>健康档案管理</h3>
        <div class="health-admin-layout">
          <!-- Left: pet selector -->
          <div class="health-pet-list">
            <input v-model="healthPetSearch" placeholder="搜索宠物..." class="form-input" />
            <div v-for="pet in filteredHealthPets" :key="pet.id"
                 class="health-pet-item" :class="{ active: selectedHealthPet?.id === pet.id }"
                 @click="selectHealthPet(pet)">
              <img :src="pet.image || '/default-pet.png'" class="pet-thumb" />
              <div>
                <div class="pet-item-name">{{ pet.name }}</div>
                <span class="health-badge small" :class="adminStatusClass(pet.healthStatus)">{{ pet.healthStatus }}</span>
              </div>
            </div>
          </div>

          <!-- Right: health records -->
          <div class="health-records-panel" v-if="selectedHealthPet">
            <h4>{{ selectedHealthPet.name }} - 健康档案</h4>

            <!-- Sub-tabs -->
            <div class="health-sub-tabs">
              <button v-for="tab in ['vaccine','medical','checkup','metrics']" :key="tab"
                      class="health-tab-btn" :class="{ active: healthSubTab === tab }"
                      @click="healthSubTab = tab">
                {{ {vaccine:'疫苗记录',medical:'病历记录',checkup:'体检计划',metrics:'体征数据'}[tab] }}
              </button>
              <button class="health-tab-btn recalculate" @click="recalculateHealth">重新评估</button>
              <button class="health-tab-btn export" @click="exportHealthReport">导出报告</button>
            </div>

            <!-- Vaccine records -->
            <div v-if="healthSubTab === 'vaccine'" class="record-section">
              <button class="btn-primary" @click="showVaccineForm = true">+ 新增疫苗记录</button>
              <div v-for="v in vaccinations" :key="v.id" class="record-card">
                <div class="record-header">
                  <strong>{{ v.vaccineName }}</strong>
                  <span>{{ v.vaccinateDate }}</span>
                </div>
                <div class="record-body">
                  <p v-if="v.hospital">医院: {{ v.hospital }}</p>
                  <p v-if="v.veterinarian">兽医: {{ v.veterinarian }}</p>
                  <p v-if="v.nextDate" :class="{ 'text-danger': isOverdue(v.nextDate) }">
                    下次接种: {{ v.nextDate }}
                    <span v-if="isOverdue(v.nextDate)" class="overdue-badge">已逾期</span>
                  </p>
                </div>
                <div class="record-actions">
                  <button class="action-icon-btn" @click="editVaccine(v)" title="编辑">✏️</button>
                  <button class="action-icon-btn danger" @click="deleteVaccine(v.id)" title="删除">🗑️</button>
                </div>
              </div>
              <EmptyState v-if="vaccinations.length === 0" type="health" title="暂无疫苗记录" />
            </div>

            <!-- Medical records -->
            <div v-if="healthSubTab === 'medical'" class="record-section">
              <button class="btn-primary" @click="showMedicalForm = true">+ 新增病历记录</button>
              <div v-for="m in medicalRecords" :key="m.id" class="record-card">
                <div class="record-header">
                  <strong>就诊记录</strong>
                  <span>{{ m.visitDate }}</span>
                </div>
                <div class="record-body">
                  <p>症状: {{ m.symptoms }}</p>
                  <p v-if="m.diagnosis">诊断: {{ m.diagnosis }}</p>
                  <p v-if="m.prescription">处方: {{ m.prescription }}</p>
                  <p v-if="m.cost">费用: ¥{{ m.cost }}</p>
                </div>
                <div class="record-actions">
                  <button class="action-icon-btn" @click="editMedical(m)" title="编辑">✏️</button>
                  <button class="action-icon-btn danger" @click="deleteMedical(m.id)" title="删除">🗑️</button>
                </div>
              </div>
              <EmptyState v-if="medicalRecords.length === 0" type="health" title="暂无病历记录" />
            </div>

            <!-- Checkups -->
            <div v-if="healthSubTab === 'checkup'" class="record-section">
              <button class="btn-primary" @click="showCheckupForm = true">+ 新增体检计划</button>
              <div v-for="c in checkups" :key="c.id" class="record-card">
                <div class="record-header">
                  <strong>{{ c.checkupType }}</strong>
                  <span>{{ c.reminderSent ? '已提醒' : '待提醒' }}</span>
                </div>
                <div class="record-body">
                  <p v-if="c.lastDate">上次体检: {{ c.lastDate }}</p>
                  <p>下次体检: {{ c.nextDate }}</p>
                  <p>间隔: {{ c.intervalDays }}天</p>
                </div>
                <div class="record-actions">
                  <button class="btn-primary small" @click="completeCheckup(c.id)" :disabled="c.reminderSent">标记完成</button>
                  <button class="action-icon-btn" @click="editCheckup(c)" title="编辑">✏️</button>
                  <button class="action-icon-btn danger" @click="deleteCheckup(c.id)" title="删除">🗑️</button>
                </div>
              </div>
              <EmptyState v-if="checkups.length === 0" type="health" title="暂无体检计划" />
            </div>

            <!-- Metrics -->
            <div v-if="healthSubTab === 'metrics'" class="record-section">
              <button class="btn-primary" @click="showMetricForm = true">+ 新增体征记录</button>
              <table class="data-table" v-if="metrics.length > 0">
                <thead><tr><th>日期</th><th>体重(kg)</th><th>体温(°C)</th><th>心率</th><th>操作</th></tr></thead>
                <tbody>
                  <tr v-for="m in metrics" :key="m.id">
                    <td>{{ m.recordDate }}</td>
                    <td>{{ m.weight || '-' }}</td>
                    <td>{{ m.temperature || '-' }}</td>
                    <td>{{ m.heartRate || '-' }}</td>
                    <td><button class="action-icon-btn danger" @click="deleteMetric(m.id)">🗑️</button></td>
                  </tr>
                </tbody>
              </table>
              <EmptyState v-if="metrics.length === 0" type="health" title="暂无体征数据" />
            </div>
          </div>

          <div v-else class="health-records-panel empty">
            <p>请从左侧选择一只宠物查看健康档案</p>
          </div>
        </div>

        <!-- ===== 新增/编辑疫苗记录弹窗 ===== -->
        <div v-if="showVaccineForm" class="modal-overlay">
          <div class="modal-content health-form-modal">
            <button class="modal-close" @click="closeVaccineForm">&times;</button>
            <h2 class="modal-title">{{ editingVaccine?.id ? '编辑疫苗记录' : '新增疫苗记录' }}</h2>
            <div class="form-row">
              <div class="form-group">
                <label>疫苗名称 *</label>
                <input v-model="vaccineForm.vaccineName" class="form-input" placeholder="如：狂犬病、猫三联" />
              </div>
              <div class="form-group">
                <label>疫苗批号</label>
                <input v-model="vaccineForm.vaccineBatch" class="form-input" placeholder="可选" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>接种日期 *</label>
                <input v-model="vaccineForm.vaccinateDate" type="date" class="form-input" />
              </div>
              <div class="form-group">
                <label>下次接种日期</label>
                <input v-model="vaccineForm.nextDate" type="date" class="form-input" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>接种兽医</label>
                <input v-model="vaccineForm.veterinarian" class="form-input" placeholder="可选" />
              </div>
              <div class="form-group">
                <label>接种医院</label>
                <input v-model="vaccineForm.hospital" class="form-input" placeholder="可选" />
              </div>
            </div>
            <div class="form-group">
              <label>备注</label>
              <textarea v-model="vaccineForm.notes" class="form-input" rows="2" placeholder="可选"></textarea>
            </div>
            <div class="modal-actions">
              <button class="btn-secondary" @click="closeVaccineForm">取消</button>
              <button class="btn-primary" @click="submitVaccine">保存</button>
            </div>
          </div>
        </div>

        <!-- ===== 新增/编辑病历记录弹窗 ===== -->
        <div v-if="showMedicalForm" class="modal-overlay">
          <div class="modal-content health-form-modal">
            <button class="modal-close" @click="closeMedicalForm">&times;</button>
            <h2 class="modal-title">{{ editingMedical?.id ? '编辑病历记录' : '新增病历记录' }}</h2>
            <div class="form-row">
              <div class="form-group">
                <label>就诊日期 *</label>
                <input v-model="medicalForm.visitDate" type="date" class="form-input" />
              </div>
              <div class="form-group">
                <label>费用（元）</label>
                <input v-model="medicalForm.cost" type="number" step="0.01" class="form-input" placeholder="可选" />
              </div>
            </div>
            <div class="form-group">
              <label>症状描述 *</label>
              <textarea v-model="medicalForm.symptoms" class="form-input" rows="2" placeholder="描述宠物症状"></textarea>
            </div>
            <div class="form-group">
              <label>诊断结果</label>
              <textarea v-model="medicalForm.diagnosis" class="form-input" rows="2" placeholder="可选"></textarea>
            </div>
            <div class="form-group">
              <label>处方/用药</label>
              <textarea v-model="medicalForm.prescription" class="form-input" rows="2" placeholder="可选"></textarea>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>就诊医院</label>
                <input v-model="medicalForm.hospital" class="form-input" placeholder="可选" />
              </div>
              <div class="form-group">
                <label>主治兽医</label>
                <input v-model="medicalForm.veterinarian" class="form-input" placeholder="可选" />
              </div>
            </div>
            <div class="modal-actions">
              <button class="btn-secondary" @click="closeMedicalForm">取消</button>
              <button class="btn-primary" @click="submitMedical">保存</button>
            </div>
          </div>
        </div>

        <!-- ===== 新增/编辑体检计划弹窗 ===== -->
        <div v-if="showCheckupForm" class="modal-overlay">
          <div class="modal-content health-form-modal">
            <button class="modal-close" @click="closeCheckupForm">&times;</button>
            <h2 class="modal-title">{{ editingCheckup?.id ? '编辑体检计划' : '新增体检计划' }}</h2>
            <div class="form-row">
              <div class="form-group">
                <label>体检类型 *</label>
                <input v-model="checkupForm.checkupType" class="form-input" placeholder="如：年度体检、季度复查" />
              </div>
              <div class="form-group">
                <label>体检间隔（天）</label>
                <input v-model.number="checkupForm.intervalDays" type="number" class="form-input" min="1" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>下次体检日期 *</label>
                <input v-model="checkupForm.nextDate" type="date" class="form-input" />
              </div>
              <div class="form-group">
                <label>上次体检日期</label>
                <input v-model="checkupForm.lastDate" type="date" class="form-input" />
              </div>
            </div>
            <div class="form-group">
              <label>备注</label>
              <textarea v-model="checkupForm.notes" class="form-input" rows="2" placeholder="可选"></textarea>
            </div>
            <div class="modal-actions">
              <button class="btn-secondary" @click="closeCheckupForm">取消</button>
              <button class="btn-primary" @click="submitCheckup">保存</button>
            </div>
          </div>
        </div>

        <!-- ===== 新增体征记录弹窗 ===== -->
        <div v-if="showMetricForm" class="modal-overlay">
          <div class="modal-content health-form-modal">
            <button class="modal-close" @click="closeMetricForm">&times;</button>
            <h2 class="modal-title">新增体征记录</h2>
            <div class="form-row">
              <div class="form-group">
                <label>记录日期 *</label>
                <input v-model="metricForm.recordDate" type="date" class="form-input" />
              </div>
              <div class="form-group">
                <label>体重（kg）</label>
                <input v-model="metricForm.weight" type="number" step="0.1" class="form-input" placeholder="可选" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>体温（°C）</label>
                <input v-model="metricForm.temperature" type="number" step="0.1" class="form-input" placeholder="可选" />
              </div>
              <div class="form-group">
                <label>心率（次/分）</label>
                <input v-model="metricForm.heartRate" type="number" class="form-input" placeholder="可选" />
              </div>
            </div>
            <div class="form-group">
              <label>备注</label>
              <textarea v-model="metricForm.notes" class="form-input" rows="2" placeholder="可选"></textarea>
            </div>
            <div class="modal-actions">
              <button class="btn-secondary" @click="closeMetricForm">取消</button>
              <button class="btn-primary" @click="submitMetric">保存</button>
            </div>
          </div>
        </div>
      </div>
    </main>

    <!-- ========== 添加/编辑宠物弹窗 ========== -->
    <div v-if="showPetForm" class="modal-overlay" @click.self="showPetForm = false">
      <div class="modal-content pet-form-modal">
        <button class="modal-close" @click="showPetForm = false">&times;</button>
        <h2 class="modal-title">{{ editingPet ? '编辑宠物' : '添加宠物' }}</h2>
        <div class="form-row">
          <div class="form-group">
            <label>名称 *</label>
            <input v-model="petForm.name" class="form-input" placeholder="宠物名称" />
          </div>
          <div class="form-group">
            <label>种类</label>
            <div class="species-combo" v-click-outside="closeSpeciesDropdown">
              <input
                v-model="petForm.species"
                class="form-input"
                placeholder="输入或选择种类"
                @focus="showSpeciesDropdown = true"
                autocomplete="off"
              />
              <div v-if="showSpeciesDropdown" class="species-dropdown">
                <div
                  v-for="s in filteredSpecies"
                  :key="s.id"
                  class="species-option"
                  :class="{ selected: s.name === petForm.species }"
                  @mousedown.prevent="selectSpecies(s.name)"
                >{{ s.name }}</div>
                <div
                  v-if="petForm.species.trim() && !speciesNameExists"
                  class="species-option add-new"
                  @mousedown.prevent="inlineAddSpecies"
                >+ 添加新品种「{{ petForm.species.trim() }}」</div>
                <div
                  v-if="filteredSpecies.length === 0 && speciesNameExists"
                  class="species-option empty"
                >无更多匹配</div>
              </div>
            </div>
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>年龄</label>
            <input v-model.number="petForm.age" type="number" class="form-input" min="0" />
          </div>
          <div class="form-group">
            <label>性别</label>
            <select v-model="petForm.gender" class="form-input">
              <option value="">未知</option>
              <option value="公">公</option>
              <option value="母">母</option>
            </select>
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>健康状态</label>
            <select v-model="petForm.healthStatus" class="form-input">
              <option value="优秀">优秀</option>
              <option value="良好">良好</option>
              <option value="一般">一般</option>
              <option value="较差">较差</option>
            </select>
          </div>
          <div class="form-group">
            <label>图片</label>
            <div class="image-upload-area">
              <div v-if="petForm.image" class="preview-thumb">
                <img :src="petForm.image" alt="宠物图片预览" />
                <button class="remove-img" @click="petForm.image = ''">&times;</button>
              </div>
              <template v-else>
                <input ref="fileInput" type="file" accept="image/*" style="display:none" @change="uploadImage" />
                <button class="btn-outline btn-sm" @click="$refs.fileInput.click()">选择图片</button>
              </template>
              <span v-if="uploading" class="uploading-hint">上传中...</span>
            </div>
          </div>
        </div>
        <div class="modal-actions">
          <button class="btn-outline" @click="showPetForm = false">取消</button>
          <button class="btn-primary" @click="submitPetForm" :disabled="submittingPet">
            {{ submittingPet ? '提交中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>

    <!-- ========== 公告编辑弹窗 ========== -->
    <div v-if="showAnnouncementForm" class="modal-overlay" @click.self="showAnnouncementForm = false">
      <div class="modal-content announcement-form">
        <button class="modal-close" @click="showAnnouncementForm = false">&times;</button>
        <h2 class="modal-title">{{ editingAnnouncement ? '编辑公告' : '发布公告' }}</h2>
        <div class="form-group">
          <label>标题</label>
          <input v-model="announcementForm.title" class="form-input" placeholder="公告标题" />
        </div>
        <div class="form-group">
          <label>内容</label>
          <textarea v-model="announcementForm.content" class="form-input form-textarea" rows="6" placeholder="公告内容..."></textarea>
        </div>
        <div class="form-group">
          <label>状态</label>
          <select v-model="announcementForm.status" class="form-input">
            <option :value="1">发布</option>
            <option :value="0">草稿</option>
          </select>
        </div>
        <div class="modal-actions">
          <button class="btn-outline" @click="showAnnouncementForm = false">取消</button>
          <button class="btn-primary" @click="submitAnnouncement" :disabled="submittingAnnouncement">
            {{ submittingAnnouncement ? '提交中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>

    <!-- ========== 品种编辑弹窗 ========== -->
    <div v-if="showSpeciesForm" class="modal-overlay" @click.self="showSpeciesForm = false">
      <div class="modal-content announcement-form">
        <button class="modal-close" @click="showSpeciesForm = false">&times;</button>
        <h2 class="modal-title">{{ editingSpecies ? '编辑品种' : '添加品种' }}</h2>
        <div class="form-group">
          <label>名称 *</label>
          <input v-model="speciesForm.name" class="form-input" placeholder="如：金毛、英短" />
        </div>
        <div class="form-group">
          <label>分类</label>
          <input v-model="speciesForm.category" class="form-input" placeholder="如：犬类、猫类" />
        </div>
        <div class="form-group">
          <label>排序</label>
          <input v-model.number="speciesForm.sortOrder" type="number" class="form-input" min="0" placeholder="数字越小越靠前" />
        </div>
        <div class="modal-actions">
          <button class="btn-outline" @click="showSpeciesForm = false">取消</button>
          <button class="btn-primary" @click="submitSpeciesForm" :disabled="submittingSpecies">
            {{ submittingSpecies ? '提交中...' : '保存' }}
          </button>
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
          <input v-model="pwd.newPassword" type="password" class="form-input" placeholder="请输入新密码" />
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
  </div>
</template>

<script setup>
import { ref, computed, inject, onMounted, onBeforeUnmount, watch, defineAsyncComponent } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { authApi, petApi, adminApi, speciesApi, healthApi, postApi, appointmentApi } from '../api'
import NotificationBell from '../components/NotificationBell.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import EmptyState from '../components/EmptyState.vue'
// 数据大屏懒加载，让 echarts 单独分包，不拖慢后台首屏
const StatsDashboard = defineAsyncComponent(() => import('../components/StatsDashboard.vue'))
import { connectWebSocket, disconnectWebSocket } from '../services/websocket'

const router = useRouter()
const userStore = useUserStore()
const showToast = inject('showToast')
const showConfirm = inject('showConfirm')
const showPrompt = inject('showPrompt')

// v-click-outside 指令：点击元素外部时触发回调
const vClickOutside = {
  mounted(el, binding) {
    el._clickOutsideHandler = (event) => {
      if (!el.contains(event.target)) binding.value(event)
    }
    document.addEventListener('mousedown', el._clickOutsideHandler)
  },
  unmounted(el) {
    document.removeEventListener('mousedown', el._clickOutsideHandler)
    delete el._clickOutsideHandler
  }
}

// ========== 品种下拉组合框 ==========
const showSpeciesDropdown = ref(false)
const filteredSpecies = computed(() => {
  const val = (petForm.value.species || '').trim().toLowerCase()
  if (!val) return speciesDict.value
  return speciesDict.value.filter(s => s.name.toLowerCase().includes(val))
})
const speciesNameExists = computed(() => {
  const val = (petForm.value.species || '').trim()
  if (!val) return false
  return speciesDict.value.some(s => s.name.toLowerCase() === val.toLowerCase())
})
function selectSpecies(name) {
  petForm.value.species = name
  showSpeciesDropdown.value = false
}
function closeSpeciesDropdown() {
  showSpeciesDropdown.value = false
}
async function inlineAddSpecies() {
  const name = petForm.value.species.trim()
  if (!name || speciesNameExists.value) return
  try {
    const res = await speciesApi.add({ name, category: '', sortOrder: 0 })
    if (res.data.code === 200) {
      showToast(`品种「${name}」已添加`, 'success')
      await loadSpeciesDict()
    } else {
      showToast(res.data.message || '添加品种失败', 'error')
    }
  } catch (e) {
    showToast('添加品种失败', 'error')
  }
  showSpeciesDropdown.value = false
}

// 移动端侧边栏
const showMobileSidebar = ref(false)

// 当前激活的标签页
const activeTab = ref('bigscreen')

// 数据大屏子页签（运营数据 / Redis 监控）
const bigscreenTab = ref('stats')

// 宠物管理子页签（宠物列表 / 品种管理）
const petsTab = ref('list')

// 系统维护子页签（工具 / 日志 / 回收站）
const maintenanceTab = ref('tools')

// 切换标签时在移动端关闭侧边栏
watch(activeTab, () => {
  showMobileSidebar.value = false
})

// 点击铃铛通知跳转到对应页签
function handleNotifNavigate(n) {
  if (n.type === 'NEW_ADOPTION') {
    activeTab.value = 'adoptions'
  } else if (n.type === 'NEW_APPOINTMENT') {
    activeTab.value = 'appointments'
  } else if (n.type === 'ANNOUNCEMENT') {
    activeTab.value = 'announcements'
  }
}

// ========== 导航 ==========
const tabs = [
  { key: 'bigscreen', icon: '📊', label: '数据大屏' },
  { key: 'pets', icon: '🐾', label: '宠物管理' },
  { key: 'health', icon: '🏥', label: '健康档案' },
  { key: 'adoptions', icon: '📋', label: '领养审核' },
  { key: 'appointments', icon: '📅', label: '预约管理' },
  { key: 'users', icon: '👥', label: '用户管理' },
  { key: 'announcements', icon: '📢', label: '系统公告' },
  { key: 'community', icon: '🌍', label: '内容管理' },
  { key: 'maintenance', icon: '🛠️', label: '系统维护' }
]

// ========== 宠物管理 ==========
const pets = ref([])
const loadingPets = ref(false)
const showPetForm = ref(false)
const editingPet = ref(null)
const submittingPet = ref(false)
const uploading = ref(false)
const fileInput = ref(null)
const petForm = ref({ name: '', species: '', age: 0, gender: '', healthStatus: '良好', image: '' })

// ========== 批量操作 ==========
const selectedPetIds = ref([])
const selectedAdoptionIds = ref([])
const allPetsSelected = computed(() => pets.value.length > 0 && selectedPetIds.value.length === pets.value.length)

async function loadPets() {
  loadingPets.value = true
  try {
    const res = await petApi.list()
    if (res.data.code === 200) {
      pets.value = res.data.data || []
    }
  } catch (e) {
    showToast('加载宠物列表失败', 'error')
  } finally {
    loadingPets.value = false
  }
}

function openAddPet() {
  editingPet.value = null
  petForm.value = { name: '', species: '', age: 0, gender: '', healthStatus: '良好', image: '' }
  showPetForm.value = true
}

function openEditPet(pet) {
  editingPet.value = pet
  petForm.value = { ...pet, species: pet.species || '' }
  showPetForm.value = true
}

async function submitPetForm() {
  if (!petForm.value.name || !petForm.value.name.trim()) {
    showToast('请填写宠物名称', 'warning')
    return
  }
  submittingPet.value = true
  try {
    // 如果品种是新建的，先自动添加到 species_dict
    const speciesName = (petForm.value.species || '').trim()
    if (speciesName && !speciesNameExists.value) {
      const sRes = await speciesApi.add({ name: speciesName, category: '', sortOrder: 0 })
      if (sRes.data.code === 200) {
        showToast(`品种「${speciesName}」已自动添加`, 'success')
        await loadSpeciesDict()
      }
    }
    if (editingPet.value) {
      const res = await petApi.update({ ...editingPet.value, ...petForm.value })
      if (res.data.code === 200) showToast('更新成功', 'success')
      else showToast(res.data.message || '更新失败', 'error')
    } else {
      const res = await petApi.add(petForm.value)
      if (res.data.code === 200) showToast('添加成功', 'success')
      else showToast(res.data.message || '添加失败', 'error')
    }
    showPetForm.value = false
    loadPets()
  } catch (e) {
    showToast(e.response?.data?.message || '操作失败', 'error')
  } finally {
    submittingPet.value = false
  }
}

async function deletePet(pet) {
  const confirmed = await showConfirm(`确定要删除「${pet.name}」吗？删除后可在回收站中恢复。`)
  if (!confirmed) return
  try {
    const res = await petApi.delete(pet.id)
    if (res.data.code === 200) {
      showToast('已删除', 'success')
      loadPets()
    } else {
      showToast(res.data.message || '删除失败', 'error')
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

async function uploadImage(e) {
  const file = e.target.files[0]
  if (!file) return
  uploading.value = true
  try {
    const res = await petApi.uploadImage(file)
    if (res.data.code === 200) {
      petForm.value.image = res.data.data
      showToast('图片上传成功', 'success')
    } else {
      showToast(res.data.message || '上传失败', 'error')
    }
  } catch (e) {
    showToast('上传失败', 'error')
  } finally {
    uploading.value = false
    e.target.value = ''
  }
}

// ========== 领养审核 ==========
const adoptions = ref([])
const loadingAdoptions = ref(false)

async function loadAdoptions() {
  loadingAdoptions.value = true
  try {
    const [adopRes, petRes] = await Promise.all([
      adminApi.allAdoptions(),
      petApi.list()
    ])
    const petMap = {}
    if (petRes.data.code === 200) {
      (petRes.data.data || []).forEach(p => { petMap[p.id] = p })
    }
    if (adopRes.data.code === 200) {
      adoptions.value = (adopRes.data.data || []).map(a => ({
        ...a,
        petName: petMap[a.petId]?.name || `ID:${a.petId}`,
        petSpecies: petMap[a.petId]?.species || '-'
      }))
    }
  } catch (e) {
    showToast('加载领养数据失败', 'error')
  } finally {
    loadingAdoptions.value = false
  }
}

async function reviewAdoption(id, status) {
  const label = status === 1 ? '通过' : '拒绝'
  const result = await showPrompt(`确定要${label}此领养申请吗？`, status === 1 ? '✅' : '❌', '审核意见（可选）...')
  if (!result.confirmed) return
  try {
    const res = await adminApi.reviewAdoption(id, status, result.text || null)
    if (res.data.code === 200) {
      showToast(`已${label}`, 'success')
      loadAdoptions()
    } else {
      showToast(res.data.message || '操作失败', 'error')
    }
  } catch (e) {
    showToast('操作失败', 'error')
  }
}

// ========== 预约管理 ==========
const appointments = ref([])
const loadingAppointments = ref(false)
const appointmentStatusFilter = ref(null)
const appointmentPage = ref(1)
const appointmentPageSize = ref(15)
const appointmentTotal = ref(0)
const pendingAppointmentCount = ref(0)

async function loadAppointments() {
  loadingAppointments.value = true
  try {
    const res = await appointmentApi.adminList(appointmentPage.value, appointmentPageSize.value, appointmentStatusFilter.value)
    if (res.data.code === 200) {
      const page = res.data.data
      appointments.value = page?.records || []
      appointmentTotal.value = page?.total || 0
    }
  } catch (e) {
    showToast('加载预约数据失败', 'error')
  } finally {
    loadingAppointments.value = false
  }
  loadPendingAppointmentCount()
}

async function loadPendingAppointmentCount() {
  try {
    const res = await appointmentApi.pendingCount()
    if (res.data.code === 200) {
      pendingAppointmentCount.value = res.data.data || 0
    }
  } catch (e) {
    // 待确认角标加载失败不影响使用
  }
}

async function reviewAppointment(id, status) {
  const label = status === 1 ? '确认' : '拒绝'
  const result = await showPrompt(`确定要${label}此看宠预约吗？`, status === 1 ? '✅' : '❌', '处理意见（可选）...')
  if (!result.confirmed) return
  try {
    const res = await appointmentApi.review(id, status, result.text || null)
    if (res.data.code === 200) {
      showToast(`已${label}`, 'success')
      loadAppointments()
    } else {
      showToast(res.data.message || '操作失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '操作失败', 'error')
  }
}

function appointmentStatusText(s) {
  return { 0: '待确认', 1: '已确认', 2: '已拒绝', 3: '已取消' }[s] || '未知'
}

function appointmentStatusClass(s) {
  return { 0: 'pending', 1: 'approved', 2: 'rejected', 3: 'cancelled' }[s] || ''
}

// ========== 用户管理 ==========
const users = ref([])
const loadingUsers = ref(false)
const userStatsData = ref(null)
const userPage = ref(1)
const userPageSize = ref(15)
const userTotal = ref(0)

// ========== 系统公告 ==========
const announcements = ref([])
const loadingAnnouncements = ref(false)
const announcementKeyword = ref('')
const showAnnouncementForm = ref(false)
const editingAnnouncement = ref(null)
const announcementForm = ref({ title: '', content: '', status: 1 })
const submittingAnnouncement = ref(false)

// ========== 评论管理 ==========
const commentsList = ref([])
const loadingComments = ref(false)
const commentPage = ref(1)
const commentPageSize = ref(20)
const commentTotal = ref(0)

async function loadUsers() {
  loadingUsers.value = true
  try {
    const [listRes, statsRes] = await Promise.all([
      adminApi.userList(userPage.value, userPageSize.value),
      adminApi.userStats()
    ])
    if (listRes.data.code === 200) {
      const page = listRes.data.data
      users.value = page.records || []
      userTotal.value = page.total || 0
    }
    if (statsRes.data.code === 200) {
      userStatsData.value = statsRes.data.data
    }
  } catch (e) {
    showToast('加载用户列表失败', 'error')
  } finally {
    loadingUsers.value = false
  }
}

async function toggleUserStatus(user) {
  const newStatus = user.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '禁用' : '启用'
  const confirmed = await showConfirm(`确定${action}用户「${user.username}」吗？`, '⚠️')
  if (!confirmed) return
  try {
    const res = await adminApi.setUserStatus(user.username, newStatus)
    if (res.data.code === 200) {
      showToast(`已${action}用户 ${user.username}`, 'success')
      loadUsers()
    } else {
      showToast(res.data.message || '操作失败', 'error')
    }
  } catch (e) {
    showToast('操作失败', 'error')
  }
}

async function deleteUser(user) {
  const confirmed = await showConfirm(`确定删除用户「${user.username}」吗？该操作不可恢复！`, '⚠️')
  if (!confirmed) return
  try {
    const res = await adminApi.deleteUser(user.username)
    if (res.data.code === 200) {
      showToast(`已删除用户 ${user.username}`, 'success')
      loadUsers()
    } else {
      showToast(res.data.message || '删除失败', 'error')
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

function toggleAllPets() {
  if (allPetsSelected.value) {
    selectedPetIds.value = []
  } else {
    selectedPetIds.value = pets.value.map(p => p.id)
  }
}

const allAdoptionsSelected = computed(() => adoptions.value.length > 0 && selectedAdoptionIds.value.length === adoptions.value.length)

function toggleAllAdoptions() {
  if (allAdoptionsSelected.value) {
    selectedAdoptionIds.value = []
  } else {
    selectedAdoptionIds.value = adoptions.value.filter(a => a.status === 0).map(a => a.id)
  }
}

async function batchDeletePets() {
  const confirmed = await showConfirm(`确定批量删除 ${selectedPetIds.value.length} 只宠物吗？`, '⚠️')
  if (!confirmed) return
  try {
    const res = await adminApi.batchDeletePets(selectedPetIds.value)
    if (res.data.code === 200) {
      showToast(res.data.data, 'success')
      selectedPetIds.value = []
      loadPets()
    } else {
      showToast(res.data.message || '操作失败', 'error')
    }
  } catch (e) {
    showToast('批量删除失败', 'error')
  }
}

async function batchReview(status) {
  const action = status === 1 ? '通过' : '拒绝'
  const confirmed = await showConfirm(`确定批量${action} ${selectedAdoptionIds.value.length} 条申请吗？`, '⚠️')
  if (!confirmed) return
  try {
    const res = await adminApi.batchReviewAdoptions(selectedAdoptionIds.value, status)
    if (res.data.code === 200) {
      showToast(res.data.data, 'success')
      selectedAdoptionIds.value = []
      loadAdoptions()
    } else {
      showToast(res.data.message || '操作失败', 'error')
    }
  } catch (e) {
    showToast('批量审核失败', 'error')
  }
}

async function loadAnnouncements() {
  loadingAnnouncements.value = true
  try {
    const res = await adminApi.announcements(1, 50, announcementKeyword.value.trim() || null)
    if (res.data.code === 200) {
      announcements.value = res.data.data?.records || []
    }
  } catch (e) {
    showToast('加载公告失败', 'error')
  } finally {
    loadingAnnouncements.value = false
  }
}

function openAnnouncementForm(announcement = null) {
  editingAnnouncement.value = announcement
  if (announcement) {
    announcementForm.value = { id: announcement.id, title: announcement.title, content: announcement.content, status: announcement.status }
  } else {
    announcementForm.value = { title: '', content: '', status: 1 }
  }
  showAnnouncementForm.value = true
}

async function submitAnnouncement() {
  if (!announcementForm.value.title || !announcementForm.value.content) {
    showToast('请填写标题和内容', 'error')
    return
  }
  submittingAnnouncement.value = true
  try {
    let res
    if (editingAnnouncement.value) {
      res = await adminApi.updateAnnouncement(announcementForm.value)
    } else {
      res = await adminApi.createAnnouncement(announcementForm.value)
    }
    if (res.data.code === 200) {
      showToast(editingAnnouncement.value ? '公告已更新' : '公告已发布', 'success')
      showAnnouncementForm.value = false
      loadAnnouncements()
    } else {
      showToast(res.data.message || '操作失败', 'error')
    }
  } catch (e) {
    showToast('操作失败', 'error')
  } finally {
    submittingAnnouncement.value = false
  }
}

async function deleteAnnouncement(announcement) {
  const confirmed = await showConfirm(`确定删除公告「${announcement.title}」吗？`, '⚠️')
  if (!confirmed) return
  try {
    const res = await adminApi.deleteAnnouncement(announcement.id)
    if (res.data.code === 200) {
      showToast('公告已删除', 'success')
      loadAnnouncements()
    } else {
      showToast(res.data.message || '删除失败', 'error')
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

// ========== 评论管理 ==========
async function loadComments() {
  loadingComments.value = true
  try {
    const res = await adminApi.allComments(commentPage.value, commentPageSize.value)
    if (res.data.code === 200) {
      const page = res.data.data
      commentsList.value = page.records || []
      commentTotal.value = page.total || 0
    }
  } catch (e) {
    showToast('加载评论失败', 'error')
  } finally {
    loadingComments.value = false
  }
}

async function adminDeleteComment(comment) {
  const confirmed = await showConfirm(`确定删除「${comment.username}」的评论吗？`, '⚠️')
  if (!confirmed) return
  try {
    const res = await adminApi.adminDeleteComment(comment.id)
    if (res.data.code === 200) {
      showToast('评论已删除', 'success')
      loadComments()
    } else {
      showToast(res.data.message || '删除失败', 'error')
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

// ========== 社区管理 ==========
const communityTab = ref('posts')

// 帖子管理
const communityPosts = ref([])
const loadingCommunityPosts = ref(false)
const communityPostPage = ref(1)
const communityPostPageSize = 15
const communityPostTotal = ref(0)
const communityPostKeyword = ref('')

async function loadCommunityPosts() {
  loadingCommunityPosts.value = true
  try {
    const res = await postApi.adminList(communityPostPage.value, communityPostPageSize, communityPostKeyword.value)
    if (res.data.code === 200) {
      const page = res.data.data
      communityPosts.value = page.records || []
      communityPostTotal.value = page.total || 0
    }
  } catch (e) {
    showToast('加载帖子失败', 'error')
  } finally {
    loadingCommunityPosts.value = false
  }
}

async function adminDeletePost(post) {
  const confirmed = await showConfirm(`确定删除「${post.nickname || post.username}」的帖子吗？点赞、评论会一并删除。`, '⚠️')
  if (!confirmed) return
  try {
    const res = await postApi.adminDelete(post.id)
    if (res.data.code === 200) {
      showToast('帖子已删除', 'success')
      loadCommunityPosts()
    } else {
      showToast(res.data.message || '删除失败', 'error')
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

// 帖子评论管理
const postCommentsList = ref([])
const loadingPostComments = ref(false)
const postCommentPage = ref(1)
const postCommentPageSize = 20
const postCommentTotal = ref(0)

async function loadPostComments() {
  loadingPostComments.value = true
  try {
    const res = await postApi.adminComments(postCommentPage.value, postCommentPageSize)
    if (res.data.code === 200) {
      const page = res.data.data
      postCommentsList.value = page.records || []
      postCommentTotal.value = page.total || 0
    }
  } catch (e) {
    showToast('加载评论失败', 'error')
  } finally {
    loadingPostComments.value = false
  }
}

async function adminDeletePostComment(comment) {
  const confirmed = await showConfirm(`确定删除「${comment.username}」的评论吗？`, '⚠️')
  if (!confirmed) return
  try {
    const res = await postApi.adminDeleteComment(comment.id)
    if (res.data.code === 200) {
      showToast('评论已删除', 'success')
      loadPostComments()
    } else {
      showToast(res.data.message || '删除失败', 'error')
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

// 举报处理
const postReports = ref([])
const loadingPostReports = ref(false)
const postReportPage = ref(1)
const postReportPageSize = 15
const postReportTotal = ref(0)
const postReportStatus = ref(0)
const pendingReportCount = ref(0)

// 待处理举报数量（侧边栏角标）
async function loadPendingReportCount() {
  try {
    const res = await postApi.adminPendingReportCount()
    if (res.data.code === 200) {
      pendingReportCount.value = res.data.data || 0
    }
  } catch (e) {
    // 角标加载失败不提示
  }
}

async function loadPostReports() {
  loadingPostReports.value = true
  try {
    const res = await postApi.adminReports(postReportPage.value, postReportPageSize, postReportStatus.value)
    if (res.data.code === 200) {
      const page = res.data.data
      postReports.value = page.records || []
      postReportTotal.value = page.total || 0
    }
  } catch (e) {
    showToast('加载举报失败', 'error')
  } finally {
    loadingPostReports.value = false
  }
  loadPendingReportCount()
}

async function handlePostReport(report, action) {
  const tip = action === 'delete'
    ? `确定删除被举报的${report.targetType === 0 ? '帖子' : '评论'}吗？同一目标的待处理举报会一并标记已处理。`
    : '确定忽略该举报吗？内容将保留，举报标记为已处理。'
  const confirmed = await showConfirm(tip, action === 'delete' ? '🗑️' : 'ℹ️')
  if (!confirmed) return
  try {
    const res = await postApi.handleReport(report.id, action)
    if (res.data.code === 200) {
      showToast('处理完成', 'success')
      loadPostReports()
    } else {
      showToast(res.data.message || '处理失败', 'error')
    }
  } catch (e) {
    // 拦截器已提示 400 错误
  }
}

// 进入内容管理标签时按当前子页签加载
function loadCommunityTab() {
  if (communityTab.value === 'posts') loadCommunityPosts()
  else if (communityTab.value === 'comments') loadPostComments()
  else if (communityTab.value === 'reports') loadPostReports()
  else loadComments()
}

// ========== 操作日志 ==========
const logs = ref([])
const loadingLogs = ref(false)
const logPage = ref(1)
const logPageSize = 15
const logTotal = ref(0)

const actionLabels = {
  ADD_PET: '➕ 添加宠物',
  EDIT_PET: '✏️ 编辑宠物',
  DELETE_PET: '🗑️ 删除宠物',
  REVIEW_ADOPTION: '📋 审核领养',
  LOGIN: '🔓 登录',
  LOGOUT: '🚪 登出',
  EXPORT_DATA: '📥 导出数据',
  RESET_PASSWORD: '🔑 重置密码',
  RESTORE_PET: '♻️ 恢复宠物',
  PERMANENT_DELETE_PET: '❌ 永久删除',
  CREATE_POST: '🌍 发布帖子',
  DELETE_POST: '🗑️ 删除帖子',
  DELETE_POST_COMMENT: '🗑️ 删除帖子评论',
  HANDLE_POST_REPORT: '⚠️ 处理举报'
}

async function loadLogs() {
  loadingLogs.value = true
  try {
    const res = await adminApi.logs(logPage.value, logPageSize)
    if (res.data.code === 200) {
      const page = res.data.data
      logs.value = page.records || []
      logTotal.value = page.total || 0
    }
  } catch (e) {
    showToast('加载日志失败', 'error')
  } finally {
    loadingLogs.value = false
  }
}

// ========== 品种管理 ==========
const speciesDict = ref([])
const loadingSpecies = ref(false)
const showSpeciesForm = ref(false)
const editingSpecies = ref(null)
const speciesForm = ref({ name: '', category: '', sortOrder: 0 })
const submittingSpecies = ref(false)

async function loadSpeciesDict() {
  loadingSpecies.value = true
  try {
    const res = await speciesApi.list()
    if (res.data.code === 200) {
      speciesDict.value = res.data.data || []
    }
  } catch (e) {
    showToast('加载品种列表失败', 'error')
  } finally {
    loadingSpecies.value = false
  }
}

function openSpeciesForm(species = null) {
  editingSpecies.value = species
  if (species) {
    speciesForm.value = { id: species.id, name: species.name, category: species.category || '', sortOrder: species.sortOrder || 0 }
  } else {
    speciesForm.value = { name: '', category: '', sortOrder: 0 }
  }
  showSpeciesForm.value = true
}

async function submitSpeciesForm() {
  if (!speciesForm.value.name || !speciesForm.value.name.trim()) {
    showToast('请输入品种名称', 'warning')
    return
  }
  submittingSpecies.value = true
  try {
    let res
    if (editingSpecies.value) {
      res = await speciesApi.update(speciesForm.value)
    } else {
      res = await speciesApi.add(speciesForm.value)
    }
    if (res.data.code === 200) {
      showToast(editingSpecies.value ? '品种已更新' : '品种已添加', 'success')
      showSpeciesForm.value = false
      loadSpeciesDict()
    } else {
      showToast(res.data.message || '操作失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '操作失败', 'error')
  } finally {
    submittingSpecies.value = false
  }
}

async function deleteSpecies(species) {
  const confirmed = await showConfirm(`确定删除品种「${species.name}」吗？已关联此品种的宠物不受影响。`)
  if (!confirmed) return
  try {
    const res = await speciesApi.delete(species.id)
    if (res.data.code === 200) {
      showToast('品种已删除', 'success')
      loadSpeciesDict()
    } else {
      showToast(res.data.message || '删除失败', 'error')
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

// ========== 回收站 ==========
const deletedPets = ref([])
const loadingRecycle = ref(false)

async function loadRecycleBin() {
  loadingRecycle.value = true
  try {
    const res = await adminApi.recycleBin()
    if (res.data.code === 200) {
      deletedPets.value = res.data.data || []
    }
  } catch (e) {
    showToast('加载回收站失败', 'error')
  } finally {
    loadingRecycle.value = false
  }
}

async function restorePet(pet) {
  const confirmed = await showConfirm(`确定要恢复「${pet.name}」吗？`)
  if (!confirmed) return
  try {
    const res = await adminApi.restorePet(pet.id)
    if (res.data.code === 200) {
      showToast(res.data.data || '已恢复', 'success')
      loadRecycleBin()
      loadPets()
    } else {
      showToast(res.data.message || '恢复失败', 'error')
    }
  } catch (e) {
    showToast('恢复失败', 'error')
  }
}

async function permanentDelete(pet) {
  const confirmed = await showConfirm(`⚠️ 确定要永久删除「${pet.name}」吗？此操作不可恢复！`)
  if (!confirmed) return
  try {
    const res = await adminApi.permanentDelete(pet.id)
    if (res.data.code === 200) {
      showToast('已永久删除', 'success')
      loadRecycleBin()
    } else {
      showToast(res.data.message || '删除失败', 'error')
    }
  } catch (e) {
    showToast('删除失败', 'error')
  }
}

// ========== 系统工具 ==========
const exporting = ref(false)
const resetUsername = ref('')
const resetting = ref(false)

// ========== Redis 监控 ==========
const loadingRedis = ref(false)
const redisStats = ref(null)
const redisError = ref('')
const clearingCache = ref(false)

async function loadRedisStats() {
  loadingRedis.value = true
  redisError.value = ''
  try {
    const res = await adminApi.redisStats()
    if (res.data.code === 200) {
      redisStats.value = res.data.data
    } else {
      redisError.value = res.data.message || '获取失败'
    }
  } catch (e) {
    redisError.value = e.response?.data?.message || '无法连接到 Redis 服务'
  } finally {
    loadingRedis.value = false
  }
}

async function handleClearCache() {
  const confirmed = await showConfirm('确定要清空所有 Redis 缓存吗？这会清除物种列表和已发布公告的缓存，下次查询时将从数据库重新加载。')
  if (!confirmed) return
  clearingCache.value = true
  try {
    const res = await adminApi.redisClearCache()
    if (res.data.code === 200) {
      showToast('缓存已清空', 'success')
      loadRedisStats()
    } else {
      showToast(res.data.message || '清空失败', 'error')
    }
  } catch (e) {
    showToast('清空缓存失败', 'error')
  } finally {
    clearingCache.value = false
  }
}

async function exportData() {
  exporting.value = true
  try {
    const res = await adminApi.exportData()
    const blob = new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '宠物数据导出_' + new Date().toISOString().substring(0, 10) + '.xlsx'
    a.click()
    URL.revokeObjectURL(url)
    showToast('导出成功', 'success')
  } catch (e) {
    showToast('导出失败', 'error')
  } finally {
    exporting.value = false
  }
}

async function resetPassword() {
  if (!resetUsername.value.trim()) {
    showToast('请输入用户名', 'warning')
    return
  }
  const confirmed = await showConfirm(`确定要将用户「${resetUsername.value}」的密码重置为 123456 吗？`)
  if (!confirmed) return
  resetting.value = true
  try {
    const res = await authApi.adminResetPassword(resetUsername.value.trim())
    if (res.data.code === 200) {
      showToast(res.data.data || '密码已重置为 123456', 'success')
      resetUsername.value = ''
    } else {
      showToast(res.data.message || '重置失败', 'error')
    }
  } catch (e) {
    showToast(e.response?.data?.message || '重置失败', 'error')
  } finally {
    resetting.value = false
  }
}

// ========== 修改密码 ==========
const showChangePassword = ref(false)
const changingPwd = ref(false)
const pwd = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function changePassword() {
  if (!pwd.value.oldPassword || !pwd.value.newPassword) {
    showToast('请填写原密码和新密码', 'warning')
    return
  }
  if (pwd.value.newPassword !== pwd.value.confirmPassword) {
    showToast('两次输入的密码不一致', 'warning')
    return
  }
  if (pwd.value.newPassword.length < 6) {
    showToast('新密码不能少于6位', 'warning')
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

// ========== 退出登录 ==========
async function handleLogout() {
  const confirmed = await showConfirm('确定要退出登录吗？')
  if (!confirmed) return
  disconnectWebSocket()
  try {
    await authApi.logout()
  } catch { /* 即使后端登出失败也继续清理本地状态 */ }
  userStore.logout()
  router.push({ name: 'Login' })
}

// ========== 健康档案管理 ==========
const healthPetSearch = ref('')
const selectedHealthPet = ref(null)
const healthSubTab = ref('vaccine')
const vaccinations = ref([])
const medicalRecords = ref([])
const checkups = ref([])
const metrics = ref([])
const showVaccineForm = ref(false)
const showMedicalForm = ref(false)
const showCheckupForm = ref(false)
const showMetricForm = ref(false)

// Form data
const vaccineForm = ref({ vaccineName: '', vaccineBatch: '', vaccinateDate: '', nextDate: '', veterinarian: '', hospital: '', notes: '' })
const medicalForm = ref({ visitDate: '', symptoms: '', diagnosis: '', prescription: '', treatment: '', cost: null, hospital: '', veterinarian: '', notes: '' })
const checkupForm = ref({ checkupType: '', nextDate: '', lastDate: '', intervalDays: 365, notes: '' })
const metricForm = ref({ recordDate: '', weight: null, temperature: null, heartRate: null, notes: '' })

const editingVaccine = ref(null)
const editingMedical = ref(null)
const editingCheckup = ref(null)

function resetVaccineForm() {
  vaccineForm.value = { vaccineName: '', vaccineBatch: '', vaccinateDate: '', nextDate: '', veterinarian: '', hospital: '', notes: '' }
  editingVaccine.value = null
}
function resetMedicalForm() {
  medicalForm.value = { visitDate: '', symptoms: '', diagnosis: '', prescription: '', treatment: '', cost: null, hospital: '', veterinarian: '', notes: '' }
  editingMedical.value = null
}
function resetCheckupForm() {
  checkupForm.value = { checkupType: '', nextDate: '', lastDate: '', intervalDays: 365, notes: '' }
  editingCheckup.value = null
}
function resetMetricForm() {
  metricForm.value = { recordDate: '', weight: null, temperature: null, heartRate: null, notes: '' }
}

function closeVaccineForm() { resetVaccineForm(); showVaccineForm.value = false }
function closeMedicalForm() { resetMedicalForm(); showMedicalForm.value = false }
function closeCheckupForm() { resetCheckupForm(); showCheckupForm.value = false }
function closeMetricForm() { resetMetricForm(); showMetricForm.value = false }

function editVaccine(v) {
  editingVaccine.value = v
  vaccineForm.value = { vaccineName: v.vaccineName || '', vaccineBatch: v.vaccineBatch || '', vaccinateDate: v.vaccinateDate || '', nextDate: v.nextDate || '', veterinarian: v.veterinarian || '', hospital: v.hospital || '', notes: v.notes || '' }
  showVaccineForm.value = true
}

function editMedical(m) {
  editingMedical.value = m
  medicalForm.value = { visitDate: m.visitDate || '', symptoms: m.symptoms || '', diagnosis: m.diagnosis || '', prescription: m.prescription || '', treatment: m.treatment || '', cost: m.cost, hospital: m.hospital || '', veterinarian: m.veterinarian || '', notes: m.notes || '' }
  showMedicalForm.value = true
}

function editCheckup(c) {
  editingCheckup.value = c
  checkupForm.value = { checkupType: c.checkupType || '', nextDate: c.nextDate || '', lastDate: c.lastDate || '', intervalDays: c.intervalDays || 365, notes: c.notes || '' }
  showCheckupForm.value = true
}

async function submitVaccine() {
  if (!vaccineForm.value.vaccineName || !vaccineForm.value.vaccinateDate) { alert('请填写疫苗名称和接种日期'); return }
  try {
    const pid = selectedHealthPet.value.id
    if (editingVaccine.value?.id) {
      await healthApi.updateVaccination(pid, editingVaccine.value.id, vaccineForm.value)
    } else {
      await healthApi.addVaccination(pid, vaccineForm.value)
    }
    showVaccineForm.value = false
    resetVaccineForm()
    await loadHealthRecords(pid)
  } catch (e) { console.error(e); alert('保存失败') }
}

async function submitMedical() {
  if (!medicalForm.value.symptoms || !medicalForm.value.visitDate) { alert('请填写症状描述和就诊日期'); return }
  try {
    const pid = selectedHealthPet.value.id
    if (editingMedical.value?.id) {
      await healthApi.updateMedicalRecord(pid, editingMedical.value.id, medicalForm.value)
    } else {
      await healthApi.addMedicalRecord(pid, medicalForm.value)
    }
    showMedicalForm.value = false
    resetMedicalForm()
    await loadHealthRecords(pid)
  } catch (e) { console.error(e); alert('保存失败') }
}

async function submitCheckup() {
  if (!checkupForm.value.checkupType || !checkupForm.value.nextDate) { alert('请填写体检类型和下次体检日期'); return }
  try {
    const pid = selectedHealthPet.value.id
    if (editingCheckup.value?.id) {
      await healthApi.updateCheckup(pid, editingCheckup.value.id, checkupForm.value)
    } else {
      await healthApi.addCheckup(pid, checkupForm.value)
    }
    showCheckupForm.value = false
    resetCheckupForm()
    await loadHealthRecords(pid)
  } catch (e) { console.error(e); alert('保存失败') }
}

async function submitMetric() {
  if (!metricForm.value.recordDate) { alert('请填写记录日期'); return }
  try {
    const pid = selectedHealthPet.value.id
    await healthApi.addMetric(pid, metricForm.value)
    showMetricForm.value = false
    resetMetricForm()
    await loadHealthRecords(pid)
  } catch (e) { console.error(e); alert('保存失败') }
}

const filteredHealthPets = computed(() => {
  if (!healthPetSearch.value) return pets.value
  return pets.value.filter(p => p.name.includes(healthPetSearch.value))
})

async function selectHealthPet(pet) {
  selectedHealthPet.value = pet
  await loadHealthRecords(pet.id)
}

async function loadHealthRecords(petId) {
  try {
    const [vRes, mRes, cRes, mtRes] = await Promise.all([
      healthApi.getVaccinations(petId),
      healthApi.getMedicalRecords(petId),
      healthApi.getCheckups(petId),
      healthApi.getMetrics(petId),
    ])
    vaccinations.value = vRes.data.data || []
    medicalRecords.value = mRes.data.data || []
    checkups.value = cRes.data.data || []
    metrics.value = mtRes.data.data || []
  } catch (e) {
    console.error('加载健康记录失败:', e)
  }
}

async function deleteVaccine(id) {
  if (!confirm('确认删除此疫苗记录？')) return
  await healthApi.deleteVaccination(selectedHealthPet.value.id, id)
  await loadHealthRecords(selectedHealthPet.value.id)
}

async function deleteMedical(id) {
  if (!confirm('确认删除此病历记录？')) return
  await healthApi.deleteMedicalRecord(selectedHealthPet.value.id, id)
  await loadHealthRecords(selectedHealthPet.value.id)
}

async function deleteCheckup(id) {
  if (!confirm('确认删除此体检计划？')) return
  await healthApi.deleteCheckup(selectedHealthPet.value.id, id)
  await loadHealthRecords(selectedHealthPet.value.id)
}

async function completeCheckup(id) {
  await healthApi.completeCheckup(selectedHealthPet.value.id, id)
  await loadHealthRecords(selectedHealthPet.value.id)
}

async function deleteMetric(id) {
  if (!confirm('确认删除此体征记录？')) return
  await healthApi.deleteMetric(selectedHealthPet.value.id, id)
  await loadHealthRecords(selectedHealthPet.value.id)
}

async function recalculateHealth() {
  try {
    const petId = selectedHealthPet.value.id
    const res = await healthApi.recalculateStatus(petId)
    alert('健康状态已更新为: ' + res.data.data)
    await loadPets()
    // loadPets 替换了 pets 数组，需要重新查找对应的宠物对象
    const updatedPet = pets.value.find(p => p.id === petId)
    if (updatedPet) {
      selectHealthPet(updatedPet)
    }
  } catch (err) {
    showToast('重新评估失败: ' + (err.response?.data?.message || err.message), 'error')
  }
}

async function exportHealthReport() {
  if (!selectedHealthPet.value) return
  try {
    const res = await healthApi.exportHealthReport(selectedHealthPet.value.id)
    const blob = new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = selectedHealthPet.value.name + '-健康报告.xlsx'
    link.click()
    window.URL.revokeObjectURL(url)
  } catch (e) {
    console.error('导出失败:', e)
  }
}

// ========== 工具方法 ==========
function isOverdue(dateStr) {
  return new Date(dateStr) < new Date()
}

function adminStatusClass(status) {
  if (status === '优秀') return 'excellent'
  if (status === '良好') return 'good'
  if (status === '一般') return 'fair'
  if (status === '较差') return 'poor'
  return ''
}

function adoptionStatusText(s) {
  return { 0: '待审核', 1: '已通过', 2: '已拒绝', 3: '已取消' }[s] || '未知'
}

function adoptionStatusClass(s) {
  return { 0: 'pending', 1: 'approved', 2: 'rejected', 3: 'cancelled' }[s] || ''
}

function formatTime(t) {
  if (!t) return '-'
  if (Array.isArray(t)) {
    const [y, m, d, h, mi] = t
    return `${y}-${String(m).padStart(2, '0')}-${String(d).padStart(2, '0')} ${String(h).padStart(2, '0')}:${String(mi).padStart(2, '0')}`
  }
  return String(t).replace('T', ' ').substring(0, 16)
}

// ========== 标签切换自动加载 ==========
watch(activeTab, (tab) => {
  if (tab === 'bigscreen') { if (bigscreenTab.value === 'redis') loadRedisStats() }
  else if (tab === 'pets') { loadPets(); loadSpeciesDict() }
  else if (tab === 'health') loadPets()
  else if (tab === 'adoptions') loadAdoptions()
  else if (tab === 'appointments') loadAppointments()
  else if (tab === 'users') loadUsers()
  else if (tab === 'announcements') loadAnnouncements()
  else if (tab === 'community') loadCommunityTab()
  else if (tab === 'maintenance') {
    if (maintenanceTab.value === 'logs') loadLogs()
    else if (maintenanceTab.value === 'recycle') loadRecycleBin()
  }
})

onMounted(() => {
  loadPendingReportCount()
  loadPendingAppointmentCount()
  connectWebSocket()
})

onBeforeUnmount(() => {
  disconnectWebSocket()
})
</script>

<style scoped>
/* ========== 社区管理 ========== */
.community-sub-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.sub-tab-btn {
  padding: 7px 18px;
  border: 1px solid #e0e0e0;
  border-radius: 20px;
  background: #fff;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
}

.sub-tab-btn.active {
  background: #e07856;
  border-color: #e07856;
  color: #fff;
}

.community-toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}

.announcement-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.community-search-input {
  width: 240px;
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
}

.community-search-input:focus {
  border-color: #e07856;
}

.community-status-select {
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 13px;
  background: #fff;
  cursor: pointer;
  outline: none;
}

.post-type-tag {
  padding: 2px 10px;
  border-radius: 10px;
  font-size: 12px;
}

.post-type-tag.share {
  background: #eef2ff;
  color: #667eea;
}

.post-type-tag.help {
  background: #fff1f0;
  color: #f56c6c;
}

.report-status-tag {
  padding: 2px 10px;
  border-radius: 10px;
  font-size: 12px;
}

.report-status-tag.pending {
  background: #fdf6ec;
  color: #e6a23c;
}

.report-status-tag.done {
  background: #f0f9eb;
  color: #67c23a;
}

.report-action-btn {
  margin-right: 6px;
}

.report-action-btn.danger {
  color: #f56c6c;
  border-color: #f5b0b0;
}

.report-handled-info {
  font-size: 12px;
  color: #999;
}

.admin-dashboard {
  display: flex;
  min-height: 100vh;
  background: var(--bg, #f5f2ed);
}

/* ========== 侧边栏 ========== */
.sidebar {
  width: 240px;
  background: #2c2c3a;
  color: #fff;
  display: flex;
  flex-direction: column;
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  z-index: 200;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px;
  border-bottom: 1px solid rgba(255,255,255,0.08);
}

.brand-icon { font-size: 28px; }
.brand-text { font-size: 16px; font-weight: 700; }
.brand-sub { font-size: 11px; color: rgba(255,255,255,0.4); }

.sidebar-nav {
  flex: 1;
  padding: 12px 0;
  overflow-y: auto;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 12px 24px;
  border: none;
  background: none;
  color: rgba(255,255,255,0.65);
  font-size: 14px;
  cursor: pointer;
  text-align: left;
  transition: all 0.2s;
}

.nav-badge {
  margin-left: auto;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 10px;
  background: #e74c3c;
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  line-height: 20px;
  text-align: center;
}

.nav-item:hover {
  background: rgba(255,255,255,0.06);
  color: #fff;
}

.nav-item.active {
  background: rgba(224, 120, 86, 0.2);
  color: #e07856;
  font-weight: 600;
}

.nav-icon { font-size: 18px; }

.sidebar-footer {
  padding: 16px 20px;
  border-top: 1px solid rgba(255,255,255,0.08);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.admin-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.admin-avatar { font-size: 20px; }
.admin-name { font-size: 14px; font-weight: 600; }

.sidebar-footer .btn-outline {
  color: rgba(255,255,255,0.6);
  border-color: rgba(255,255,255,0.15);
  width: 100%;
  text-align: center;
}

.sidebar-footer .btn-outline:hover {
  color: #fff;
  border-color: rgba(255,255,255,0.4);
}

/* ========== 主内容 ========== */
.main-content {
  flex: 1;
  margin-left: 240px;
  padding: 32px;
  min-height: 100vh;
}

.page { max-width: 1100px; }

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.page-title {
  font-size: 24px;
  font-weight: 700;
  color: var(--text, #333);
  margin: 0 0 24px;
}

.page-header .page-title { margin: 0; }

.loading-state {
  text-align: center;
  padding: 60px;
  color: var(--text-secondary, #999);
}

/* ========== 统计卡片 ========== */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 20px;
  margin-bottom: 28px;
}

.stat-card {
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}

.stat-value {
  font-size: 28px;
  font-weight: 800;
  color: var(--text, #333);
  line-height: 1.2;
}

.stat-label {
  font-size: 13px;
  color: var(--text-secondary, #999);
  margin-top: 2px;
}

/* ========== 图表 ========== */
.chart-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.chart-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.chart-title {
  font-size: 16px;
  font-weight: 700;
  margin: 0 0 20px;
  color: var(--text, #333);
}

/* ========== 表格 ========== */
.table-wrapper {
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.data-table {
  width: 100%;
  border-collapse: collapse;
}

.data-table thead {
  background: #faf7f2;
}

.data-table th {
  padding: 14px 16px;
  text-align: left;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary, #999);
  border-bottom: 1px solid var(--border, #eee);
}

.data-table td {
  padding: 12px 16px;
  font-size: 14px;
  color: var(--text, #333);
  border-bottom: 1px solid #f5f2ed;
}

.data-table tbody tr:hover {
  background: #faf7f2;
}

.pet-name-cell { font-weight: 600; }

.thumb {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  overflow: hidden;
  background: #f5f0eb;
  display: flex;
  align-items: center;
  justify-content: center;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* ========== 健康状态徽章 ========== */
.health-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 600;
}
.health-badge.excellent { background: linear-gradient(135deg, #a8edea, #fed6e3); color: #0d9488; }
.health-badge.good { background: linear-gradient(135deg, #d4fc79, #96e6a1); color: #15803d; }
.health-badge.fair { background: linear-gradient(135deg, #ffecd2, #fcb69f); color: #c2410c; }
.health-badge.poor { background: linear-gradient(135deg, #fccb90, #d57eeb); color: #b91c1c; }

/* ========== 健康档案管理布局 ========== */
.health-admin-layout {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 20px;
  min-height: 500px;
}
.health-pet-list {
  border: 1px solid #eee;
  border-radius: 12px;
  padding: 12px;
  overflow-y: auto;
  max-height: 600px;
}
.health-pet-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}
.health-pet-item:hover { background: #f5f5f5; }
.health-pet-item.active { background: #e8f0fe; }
.pet-thumb { width: 40px; height: 40px; border-radius: 50%; object-fit: cover; }
.pet-item-name { font-weight: 600; font-size: 14px; }
.health-badge.small { padding: 2px 8px; font-size: 11px; }
.health-records-panel {
  border: 1px solid #eee;
  border-radius: 12px;
  padding: 20px;
}
.health-records-panel.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
}
.health-sub-tabs {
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
}
.health-tab-btn.active {
  background: var(--primary-color, #4a90d9);
  color: white;
  border-color: var(--primary-color, #4a90d9);
}
.health-tab-btn.recalculate {
  margin-left: auto;
  background: #f0f0f0;
  border-color: #ccc;
}
.health-tab-btn.export {
  background: #e8f5e9;
  border-color: #a5d6a7;
  color: #2e7d32;
}
.health-tab-btn.export:hover {
  background: #c8e6c9;
}
.record-section { margin-top: 12px; }
.record-card {
  background: #fff;
  border: 1px solid #eee;
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 12px;
}
.record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.record-body p { margin: 4px 0; font-size: 14px; color: #555; }
.record-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}
.text-danger { color: #ff4d4f !important; }
.overdue-badge {
  background: #ff4d4f;
  color: white;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
}
.btn-primary.small {
  padding: 4px 12px;
  font-size: 12px;
}

.empty-cell {
  text-align: center;
  padding: 40px !important;
  color: var(--text-secondary, #ccc);
}

.action-icons {
  display: flex;
  gap: 4px;
}

.btn-xs {
  padding: 4px 12px;
  font-size: 12px;
  border-radius: 6px;
}

/* ========== 状态徽标 ========== */
.status-badge {
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.status-badge.pending { background: #fff3cd; color: #856404; }
.status-badge.approved { background: #d4edda; color: #155724; }
.status-badge.rejected { background: #f8d7da; color: #721c24; }
.status-badge.cancelled { background: #e9ecef; color: #6c757d; }

.comment-cell {
  max-width: 160px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.log-action-badge {
  padding: 3px 10px;
  background: #f5f0eb;
  border-radius: 8px;
  font-size: 12px;
  white-space: nowrap;
}

.log-detail { max-width: 300px; word-break: break-all; }

.text-muted { color: var(--text-secondary, #ccc); font-size: 13px; }

/* ========== 分页 ========== */
.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 24px 20px;
  margin-top: 8px;
}

.pagination button {
  padding: 8px 20px;
  border: 1px solid var(--border, #ddd);
  border-radius: 20px;
  background: var(--card-bg, #fff);
  color: var(--text, #333);
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: all 0.2s ease;
}

.pagination button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

.pagination button:not(:disabled):hover {
  background: var(--primary, #D96C5B);
  border-color: var(--primary, #D96C5B);
  color: #fff;
  transform: translateY(-1px);
  box-shadow: 0 3px 8px rgba(217, 108, 91, 0.25);
}

.page-info {
  font-size: 13px;
  color: var(--text-secondary, #888);
  padding: 0 8px;
  font-weight: 500;
}

/* ========== 工具卡片 ========== */
.tools-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 20px;
}

.tool-card {
  background: #fff;
  border-radius: 16px;
  padding: 28px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.tool-icon { font-size: 36px; margin-bottom: 12px; }

.tool-card h3 {
  font-size: 18px;
  margin: 0 0 8px;
  color: var(--text, #333);
}

.tool-card p {
  font-size: 13px;
  color: var(--text-secondary, #999);
  margin: 0 0 16px;
}

.reset-form {
  display: flex;
  gap: 10px;
}

.reset-form .form-input {
  flex: 1;
}

/* ========== 弹窗 ========== */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  opacity: 1;
  pointer-events: auto;
}

.modal-content {
  background: #fff;
  border-radius: 16px;
  padding: 28px;
  width: 90%;
  max-height: 85vh;
  overflow-y: auto;
  position: relative;
  animation: modalIn 0.25s ease;
  transform: none;
}

@keyframes modalIn {
  from { opacity: 0; transform: scale(0.95) translateY(10px); }
  to { opacity: 1; transform: scale(1) translateY(0); }
}

.modal-close {
  position: absolute;
  top: 16px;
  right: 16px;
  width: 32px;
  height: 32px;
  border: none;
  background: #f5f0eb;
  border-radius: 50%;
  font-size: 18px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-secondary, #999);
  transition: all 0.2s;
}

.modal-close:hover {
  background: var(--danger, #e74c3c);
  color: #fff;
}

.modal-title {
  font-size: 20px;
  margin: 0 0 20px;
  text-align: center;
  color: var(--text, #333);
}

.pet-form-modal { max-width: 520px; }
.password-modal { max-width: 400px; }

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary, #666);
  margin-bottom: 6px;
}

/* 品种组合输入框 */
.species-combo {
  position: relative;
}

.species-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: #fff;
  border: 1px solid #ddd;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
  max-height: 180px;
  overflow-y: auto;
  z-index: 200;
  margin-top: 2px;
}

.species-option {
  padding: 8px 12px;
  cursor: pointer;
  font-size: 14px;
  color: var(--text, #333);
  transition: background 0.15s;
}

.species-option:hover {
  background: #f5f0eb;
}

.species-option.selected {
  background: #fff3e0;
  font-weight: 600;
}

.species-option.add-new {
  color: var(--primary, #e67e22);
  font-weight: 500;
  border-top: 1px solid #eee;
}

.species-option.add-new:hover {
  background: #fff8f0;
}

.species-option.empty {
  color: #aaa;
  cursor: default;
  pointer-events: none;
}

.image-upload-area {
  display: flex;
  align-items: center;
  gap: 12px;
}

.preview-thumb {
  position: relative;
  width: 64px;
  height: 64px;
  border-radius: 10px;
  overflow: hidden;
}

.preview-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.remove-img {
  position: absolute;
  top: 2px;
  right: 2px;
  width: 18px;
  height: 18px;
  border: none;
  background: rgba(0,0,0,0.5);
  color: #fff;
  border-radius: 50%;
  font-size: 12px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.uploading-hint {
  font-size: 12px;
  color: var(--primary, #e07856);
}

.modal-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 20px;
}

/* 批量操作栏 */
.batch-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  background: #fff7ed;
  border: 1px solid #fed7aa;
  border-radius: 8px;
  margin-bottom: 12px;
  font-size: 0.9rem;
  color: #9a3412;
}

/* 用户统计标签 */
.user-stats {
  display: flex;
  gap: 8px;
}
.stat-chip {
  padding: 4px 12px;
  border-radius: 16px;
  font-size: 0.82rem;
  background: #f3f4f6;
  color: #6b7280;
}
.stat-chip.active { background: #dcfce7; color: #166534; }
.stat-chip.disabled { background: #fee2e2; color: #991b1b; }

/* 角色/状态标签 */
.role-badge {
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 0.8rem;
  font-weight: 600;
}
.role-badge.admin { background: #ede9fe; color: #6d28d9; }
.role-badge.user { background: #e0f2fe; color: #0369a1; }

.status-badge.active { background: #dcfce7; color: #166534; }
.status-badge.disabled { background: #fee2e2; color: #991b1b; }
.status-badge.draft { background: #f3f4f6; color: #6b7280; }

/* 公告列表 */
.announcement-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.announcement-card {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 20px;
}
.announcement-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.announcement-header h3 {
  margin: 0;
  font-size: 1.05rem;
  color: #1f2937;
}
.announcement-content {
  color: #4b5563;
  line-height: 1.6;
  margin-bottom: 12px;
  white-space: pre-wrap;
}
.announcement-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* 公告表单 */
.form-textarea {
  resize: vertical;
  min-height: 120px;
  font-family: inherit;
}

/* Checkbox styling */
.data-table th input[type="checkbox"],
.data-table td input[type="checkbox"] {
  width: 16px;
  height: 16px;
  cursor: pointer;
  accent-color: #e07856;
}

/* ========== 汉堡菜单按钮（移动端） ========== */
.hamburger-btn {
  display: none;
  position: fixed;
  top: 12px;
  left: 12px;
  z-index: 250;
  width: 40px;
  height: 40px;
  border: none;
  background: var(--card-bg, #fff);
  border-radius: 8px;
  cursor: pointer;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 5px;
  box-shadow: var(--shadow-sm, 0 2px 12px rgba(0,0,0,0.06));
  padding: 8px;
}

.hamburger-line {
  display: block;
  width: 20px;
  height: 2px;
  background: var(--text, #333);
  border-radius: 2px;
  transition: all 0.2s ease;
}

/* 侧边栏遮罩（移动端） */
.sidebar-overlay {
  display: none;
}

/* ========== 骨架屏样式 ========== */
.skeleton-table-wrapper {
  background: var(--card-bg, #fff);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.skeleton-announcements {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.skeleton-stat-card .stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 14px;
}

/* ========== 响应式 ========== */
@media (max-width: 768px) {
  .hamburger-btn {
    display: flex;
  }

  .sidebar-overlay {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(0,0,0,0.5);
    z-index: 210;
  }

  .sidebar {
    width: 240px;
    transform: translateX(-100%);
    transition: transform 0.3s ease;
    z-index: 220;
  }

  .sidebar.sidebar-open {
    transform: translateX(0);
  }

  .sidebar-brand .brand-text,
  .sidebar-brand .brand-sub,
  .nav-label,
  .admin-name {
    display: block;
  }

  .sidebar-brand {
    justify-content: flex-start;
    padding: 20px;
  }

  .nav-item {
    justify-content: flex-start;
    padding: 12px 24px;
  }

  .sidebar-footer {
    align-items: stretch;
  }

  .main-content {
    margin-left: 0;
    padding: 20px 16px;
    padding-top: 64px;
  }

  .chart-row { grid-template-columns: 1fr; }
  .form-row { grid-template-columns: 1fr; }

  .stat-cards {
    grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
    gap: 12px;
  }

  .page-title {
    font-size: 20px;
    margin-bottom: 16px;
  }

  .stat-card {
    padding: 14px;
  }

  .stat-icon {
    width: 42px;
    height: 42px;
    font-size: 20px;
  }

  .stat-value {
    font-size: 22px;
  }

  .data-table th,
  .data-table td {
    padding: 8px 10px;
    font-size: 12px;
  }

  .action-icons {
    flex-wrap: wrap;
  }

  .tools-grid {
    grid-template-columns: 1fr;
  }

  .announcement-card {
    padding: 14px;
  }
}

/* 评论内容单元格 */
.comment-content-cell {
  max-width: 360px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* ========== Redis 监控 ========== */
.btn-refresh {
  padding: 8px 18px;
  border: 1px solid var(--border, #ddd);
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  font-size: 13px;
  color: var(--text-secondary, #666);
  transition: all 0.2s;
}

.btn-refresh:hover:not(:disabled) {
  border-color: var(--primary, #e07856);
  color: var(--primary, #e07856);
}

.btn-refresh:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.info-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid #f5f2ed;
}

.info-item:last-child {
  border-bottom: none;
}

.info-label {
  font-size: 14px;
  color: var(--text-secondary, #888);
}

.info-value {
  font-size: 14px;
  font-weight: 600;
  color: var(--text, #333);
}

.info-value.hit {
  color: #2e7d32;
}

.info-value.miss {
  color: #e65100;
}

.redis-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 24px;
  padding: 20px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.redis-actions .btn-danger {
  padding: 10px 24px;
  background: var(--danger, #e74c3c);
  color: #fff;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.2s;
}

.redis-actions .btn-danger:hover:not(:disabled) {
  background: #c0392b;
}

.redis-actions .btn-danger:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.action-hint {
  font-size: 13px;
  color: var(--text-secondary, #999);
}

.error-state {
  text-align: center;
  padding: 60px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  color: var(--text, #333);
}

.error-state p {
  margin: 0 0 8px;
  font-size: 16px;
}

.error-detail {
  font-size: 13px !important;
  color: var(--text-secondary, #999) !important;
  margin-bottom: 20px !important;
}

/* ========== Health Form Modal ========== */
.health-form-modal {
  max-width: 560px;
  width: 90%;
}
.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 20px;
}
.btn-secondary {
  padding: 8px 20px;
  border-radius: 8px;
  border: 1px solid #ddd;
  background: #fff;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}
.btn-secondary:hover {
  background: #f5f5f5;
}
.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.form-row + .form-group,
.form-row + .form-row {
  margin-top: 12px;
}
.health-form-modal .form-group {
  margin-bottom: 0;
}
.health-form-modal .form-group label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #555;
  margin-bottom: 4px;
}
.health-form-modal textarea.form-input {
  resize: vertical;
  font-family: inherit;
}
</style>
