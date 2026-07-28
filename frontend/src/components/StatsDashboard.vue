<template>
  <div class="stats-dashboard">
    <div class="dash-header">
      <h2>数据大屏</h2>
      <button class="refresh-btn" :disabled="loading" @click="loadData">
        {{ loading ? '加载中...' : '🔄 刷新数据' }}
      </button>
    </div>

    <!-- 指标卡 -->
    <div class="summary-grid">
      <div class="summary-card" v-for="card in summaryCards" :key="card.label">
        <div class="summary-icon">{{ card.icon }}</div>
        <div class="summary-info">
          <div class="summary-value">{{ card.value }}</div>
          <div class="summary-label">{{ card.label }}</div>
        </div>
      </div>
    </div>

    <!-- 图表区 -->
    <div class="chart-grid">
      <div class="chart-card chart-wide">
        <h3>近 30 天趋势</h3>
        <div ref="trendChartRef" class="chart-box chart-box-tall"></div>
      </div>
      <div class="chart-card">
        <h3>宠物种类分布</h3>
        <div ref="speciesChartRef" class="chart-box"></div>
      </div>
      <div class="chart-card">
        <h3>领养申请状态</h3>
        <div ref="adoptionChartRef" class="chart-box"></div>
      </div>
      <div class="chart-card">
        <h3>帖子分类占比</h3>
        <div ref="postTypeChartRef" class="chart-box"></div>
      </div>
      <div class="chart-card">
        <h3>活跃用户 TOP5</h3>
        <div class="rank-list" v-if="activeUsers.length">
          <div class="rank-item" v-for="(u, i) in activeUsers" :key="u.username">
            <span class="rank-no" :class="'rank-' + (i + 1)">{{ i + 1 }}</span>
            <span class="rank-name">{{ u.username }}</span>
            <span class="rank-meta">发帖 {{ u.postCount }} · 评论 {{ u.commentCount }}</span>
            <span class="rank-score">{{ u.total }}</span>
          </div>
        </div>
        <div class="empty-tip" v-else>暂无数据</div>
      </div>
    </div>

    <!-- 热门帖子榜 -->
    <div class="chart-card hot-posts-card">
      <h3>热门帖子 TOP5</h3>
      <div class="rank-list" v-if="hotPosts.length">
        <div class="rank-item" v-for="(p, i) in hotPosts" :key="p.id">
          <span class="rank-no" :class="'rank-' + (i + 1)">{{ i + 1 }}</span>
          <span class="rank-name post-author">{{ p.username }}</span>
          <span class="rank-content">{{ p.content }}</span>
          <span class="rank-meta">👍 {{ p.likeCount }} · 💬 {{ p.commentCount }}</span>
        </div>
      </div>
      <div class="empty-tip" v-else>暂无数据</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts/core'
import { LineChart, PieChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { statsApi } from '../api'

echarts.use([LineChart, PieChart, BarChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

// 沿用后台主题配色
const COLORS = ['#e07856', '#4ade80', '#60a5fa', '#fbbf24', '#a78bfa', '#f472b6', '#38bdf8']

const loading = ref(false)
const summary = ref({})
const hotPosts = ref([])
const activeUsers = ref([])

const trendChartRef = ref(null)
const speciesChartRef = ref(null)
const adoptionChartRef = ref(null)
const postTypeChartRef = ref(null)

let charts = []

const summaryCards = computed(() => [
  { icon: '👥', label: '总用户数', value: summary.value.totalUsers ?? '-' },
  { icon: '🐾', label: '总宠物数', value: summary.value.totalPets ?? '-' },
  { icon: '🏠', label: '待领养宠物', value: summary.value.availablePets ?? '-' },
  { icon: '✅', label: '领养成功', value: summary.value.approvedAdoptions ?? '-' },
  { icon: '📝', label: '帖子总数', value: summary.value.totalPosts ?? '-' },
  { icon: '💬', label: '评论总数', value: summary.value.totalComments ?? '-' },
  { icon: '🆕', label: '今日新增用户', value: summary.value.todayNewUsers ?? '-' },
  { icon: '✨', label: '今日新增帖子', value: summary.value.todayNewPosts ?? '-' }
])

async function loadData() {
  loading.value = true
  try {
    const res = await statsApi.dashboard()
    if (res.data.code === 200) {
      const data = res.data.data || {}
      summary.value = data.summary || {}
      hotPosts.value = data.hotPosts || []
      activeUsers.value = data.activeUsers || []
      await nextTick()
      renderTrend(data.trend30d || [])
      renderSpecies(data.petSpecies || [])
      renderAdoption(data.adoptionStatus || [])
      renderPostTypes(data.postTypes || [])
    }
  } catch (e) {
    console.error('加载数据大屏失败', e)
  } finally {
    loading.value = false
  }
}

function getChart(el) {
  if (!el) return null
  let chart = echarts.getInstanceByDom(el)
  if (!chart) {
    chart = echarts.init(el)
    charts.push(chart)
  }
  return chart
}

function renderTrend(trend) {
  const chart = getChart(trendChartRef.value)
  if (!chart) return
  chart.setOption({
    color: [COLORS[0], COLORS[2], COLORS[4]],
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增用户', '领养申请', '新发帖子'], bottom: 0 },
    grid: { left: 40, right: 20, top: 20, bottom: 50 },
    xAxis: { type: 'category', data: trend.map(d => d.date), boundaryGap: false },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { name: '新增用户', type: 'line', smooth: true, data: trend.map(d => d.newUsers), areaStyle: { opacity: 0.08 } },
      { name: '领养申请', type: 'line', smooth: true, data: trend.map(d => d.newAdoptions), areaStyle: { opacity: 0.08 } },
      { name: '新发帖子', type: 'line', smooth: true, data: trend.map(d => d.newPosts), areaStyle: { opacity: 0.08 } }
    ]
  })
}

function renderSpecies(list) {
  const chart = getChart(speciesChartRef.value)
  if (!chart) return
  chart.setOption({
    color: COLORS,
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, type: 'scroll' },
    series: [{
      type: 'pie',
      radius: '62%',
      center: ['50%', '44%'],
      data: list,
      label: { formatter: '{b} {c}' }
    }]
  })
}

function renderAdoption(list) {
  const chart = getChart(adoptionChartRef.value)
  if (!chart) return
  chart.setOption({
    color: ['#fbbf24', '#4ade80', '#f472b6', '#9ca3af'],
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['40%', '62%'],
      center: ['50%', '44%'],
      data: list,
      label: { formatter: '{b} {c}' }
    }]
  })
}

function renderPostTypes(list) {
  const chart = getChart(postTypeChartRef.value)
  if (!chart) return
  chart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 80, right: 40, top: 20, bottom: 30 },
    xAxis: { type: 'value', minInterval: 1 },
    yAxis: { type: 'category', data: list.map(d => d.name) },
    series: [{
      type: 'bar',
      barWidth: 32,
      data: list.map((d, i) => ({
        value: d.value,
        itemStyle: { color: COLORS[i % COLORS.length], borderRadius: [0, 6, 6, 0] }
      })),
      label: { show: true, position: 'right' }
    }]
  })
}

function handleResize() {
  charts.forEach(c => c.resize())
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  charts.forEach(c => c.dispose())
  charts = []
})
</script>

<style scoped>
.stats-dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.dash-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.dash-header h2 {
  margin: 0;
  font-size: 20px;
  color: #3d2c22;
}

.refresh-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  background: #e07856;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.refresh-btn:hover:not(:disabled) {
  background: #c96547;
}

.refresh-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 指标卡 */
.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.summary-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.summary-icon {
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  background: #faf3ef;
  border-radius: 10px;
}

.summary-value {
  font-size: 22px;
  font-weight: 700;
  color: #3d2c22;
  line-height: 1.2;
}

.summary-label {
  font-size: 12px;
  color: #9b8a7d;
}

/* 图表网格 */
.chart-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.chart-card {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.chart-card h3 {
  margin: 0 0 10px;
  font-size: 15px;
  color: #3d2c22;
}

.chart-wide {
  grid-column: span 2;
}

.chart-box {
  width: 100%;
  height: 260px;
}

.chart-box-tall {
  height: 300px;
}

/* 榜单 */
.rank-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  background: #faf7f4;
  border-radius: 8px;
  font-size: 13px;
}

.rank-no {
  width: 22px;
  height: 22px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: #e8e0d8;
  color: #6b5d52;
  font-size: 12px;
  font-weight: 700;
}

.rank-1 { background: #fbbf24; color: #fff; }
.rank-2 { background: #cbd5e1; color: #fff; }
.rank-3 { background: #d8a47f; color: #fff; }

.rank-name {
  font-weight: 600;
  color: #3d2c22;
  flex-shrink: 0;
}

.rank-content {
  flex: 1;
  color: #6b5d52;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-meta {
  color: #9b8a7d;
  font-size: 12px;
  flex-shrink: 0;
  margin-left: auto;
}

.rank-score {
  min-width: 28px;
  text-align: right;
  font-weight: 700;
  color: #e07856;
}

.hot-posts-card .rank-meta {
  margin-left: 0;
}

.empty-tip {
  padding: 30px 0;
  text-align: center;
  color: #b0a598;
  font-size: 13px;
}

/* 窄屏回落 */
@media (max-width: 900px) {
  .summary-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .chart-grid {
    grid-template-columns: 1fr;
  }

  .chart-wide {
    grid-column: span 1;
  }
}
</style>
