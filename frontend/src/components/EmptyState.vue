<template>
  <div class="empty-state">
    <div class="empty-illustration">
      <!-- 宠物列表空 -->
      <svg v-if="type === 'pets'" viewBox="0 0 200 160" fill="none" class="empty-svg">
        <ellipse cx="100" cy="145" rx="60" ry="8" fill="var(--border, #E8ECF1)" opacity="0.5"/>
        <rect x="55" y="40" width="90" height="95" rx="12" fill="var(--border, #E8ECF1)" opacity="0.3"/>
        <rect x="62" y="55" width="76" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.3"/>
        <rect x="62" y="67" width="52" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.25"/>
        <rect x="62" y="79" width="64" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.2"/>
        <!-- 爪印 -->
        <circle cx="100" cy="105" r="10" fill="var(--primary, #D96C5B)" opacity="0.25"/>
        <circle cx="85" cy="92" r="5.5" fill="var(--primary, #D96C5B)" opacity="0.2"/>
        <circle cx="115" cy="92" r="5.5" fill="var(--primary, #D96C5B)" opacity="0.2"/>
        <circle cx="92" cy="82" r="4.5" fill="var(--primary, #D96C5B)" opacity="0.15"/>
        <circle cx="108" cy="82" r="4.5" fill="var(--primary, #D96C5B)" opacity="0.15"/>
        <!-- 放大镜 -->
        <circle cx="148" cy="48" r="18" stroke="var(--primary, #D96C5B)" stroke-width="3" opacity="0.35" fill="none"/>
        <line x1="161" y1="61" x2="172" y2="72" stroke="var(--primary, #D96C5B)" stroke-width="3" stroke-linecap="round" opacity="0.35"/>
      </svg>

      <!-- 领养记录空 -->
      <svg v-else-if="type === 'adoptions'" viewBox="0 0 200 160" fill="none" class="empty-svg">
        <ellipse cx="100" cy="145" rx="60" ry="8" fill="var(--border, #E8ECF1)" opacity="0.5"/>
        <!-- 剪贴板 -->
        <rect x="60" y="28" width="80" height="105" rx="10" fill="var(--border, #E8ECF1)" opacity="0.3"/>
        <rect x="82" y="22" width="36" height="14" rx="5" fill="var(--primary, #D96C5B)" opacity="0.25"/>
        <circle cx="100" cy="29" r="4" fill="var(--card-bg, #fff)"/>
        <!-- 列表行 -->
        <rect x="72" y="48" width="56" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.25"/>
        <rect x="72" y="60" width="40" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.2"/>
        <rect x="72" y="72" width="48" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.15"/>
        <rect x="72" y="84" width="36" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.12"/>
        <!-- 对勾圆圈 -->
        <circle cx="100" cy="108" r="14" stroke="var(--success, #41B883)" stroke-width="2.5" opacity="0.3" fill="none"/>
        <path d="M92 108 L98 114 L110 102" stroke="var(--success, #41B883)" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" opacity="0.3"/>
      </svg>

      <!-- 收藏空 -->
      <svg v-else-if="type === 'favorites'" viewBox="0 0 200 160" fill="none" class="empty-svg">
        <ellipse cx="100" cy="145" rx="60" ry="8" fill="var(--border, #E8ECF1)" opacity="0.5"/>
        <!-- 大爱心 -->
        <path d="M100 120 C100 120, 55 90, 55 65 C55 48, 68 38, 80 38 C90 38, 97 44, 100 50 C103 44, 110 38, 120 38 C132 38, 145 48, 145 65 C145 90, 100 120, 100 120Z" fill="var(--danger, #E74C3C)" opacity="0.12" stroke="var(--danger, #E74C3C)" stroke-width="2" stroke-opacity="0.2"/>
        <!-- 虚线爱心 -->
        <path d="M100 108 C100 108, 68 85, 68 66 C68 54, 77 47, 86 47 C93 47, 98 51, 100 55 C102 51, 107 47, 114 47 C123 47, 132 54, 132 66 C132 85, 100 108, 100 108Z" fill="none" stroke="var(--danger, #E74C3C)" stroke-width="1.5" stroke-dasharray="4 3" opacity="0.25"/>
        <!-- 星星装饰 -->
        <circle cx="60" cy="45" r="3" fill="var(--warning, #F5A623)" opacity="0.3"/>
        <circle cx="145" cy="50" r="2.5" fill="var(--warning, #F5A623)" opacity="0.25"/>
        <circle cx="50" cy="80" r="2" fill="var(--primary, #D96C5B)" opacity="0.2"/>
        <circle cx="155" cy="85" r="2" fill="var(--primary, #D96C5B)" opacity="0.2"/>
      </svg>

      <!-- 评论空 -->
      <svg v-else-if="type === 'comments'" viewBox="0 0 200 160" fill="none" class="empty-svg">
        <ellipse cx="100" cy="145" rx="60" ry="8" fill="var(--border, #E8ECF1)" opacity="0.5"/>
        <!-- 对话气泡 -->
        <rect x="45" y="35" width="110" height="70" rx="16" fill="var(--border, #E8ECF1)" opacity="0.3"/>
        <path d="M75 105 L65 125 L95 105" fill="var(--border, #E8ECF1)" opacity="0.3"/>
        <!-- 文字线条 -->
        <rect x="60" y="52" width="80" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.25"/>
        <rect x="60" y="64" width="55" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.2"/>
        <rect x="60" y="76" width="68" height="4" rx="2" fill="var(--text-secondary, #8B95A5)" opacity="0.15"/>
        <!-- 装饰点 -->
        <circle cx="140" cy="42" r="6" fill="var(--primary, #D96C5B)" opacity="0.15"/>
        <circle cx="155" cy="55" r="4" fill="var(--primary, #D96C5B)" opacity="0.1"/>
      </svg>

      <!-- 回收站空 -->
      <svg v-else-if="type === 'recycle'" viewBox="0 0 200 160" fill="none" class="empty-svg">
        <ellipse cx="100" cy="145" rx="60" ry="8" fill="var(--border, #E8ECF1)" opacity="0.5"/>
        <!-- 垃圾桶 -->
        <rect x="68" y="50" width="64" height="78" rx="8" fill="var(--border, #E8ECF1)" opacity="0.3"/>
        <rect x="60" y="42" width="80" height="12" rx="4" fill="var(--text-secondary, #8B95A5)" opacity="0.2"/>
        <rect x="90" y="36" width="20" height="10" rx="3" fill="var(--text-secondary, #8B95A5)" opacity="0.15"/>
        <!-- 竖线 -->
        <line x1="85" y1="66" x2="85" y2="116" stroke="var(--text-secondary, #8B95A5)" stroke-width="2" opacity="0.15" stroke-linecap="round"/>
        <line x1="100" y1="66" x2="100" y2="116" stroke="var(--text-secondary, #8B95A5)" stroke-width="2" opacity="0.15" stroke-linecap="round"/>
        <line x1="115" y1="66" x2="115" y2="116" stroke="var(--text-secondary, #8B95A5)" stroke-width="2" opacity="0.15" stroke-linecap="round"/>
      </svg>

      <!-- 通用空 -->
      <svg v-else viewBox="0 0 200 160" fill="none" class="empty-svg">
        <ellipse cx="100" cy="145" rx="60" ry="8" fill="var(--border, #E8ECF1)" opacity="0.5"/>
        <circle cx="100" cy="75" r="42" fill="var(--border, #E8ECF1)" opacity="0.25"/>
        <line x1="80" y1="65" x2="88" y2="73" stroke="var(--text-secondary, #8B95A5)" stroke-width="2.5" stroke-linecap="round" opacity="0.3"/>
        <line x1="88" y1="65" x2="80" y2="73" stroke="var(--text-secondary, #8B95A5)" stroke-width="2.5" stroke-linecap="round" opacity="0.3"/>
        <line x1="112" y1="65" x2="120" y2="73" stroke="var(--text-secondary, #8B95A5)" stroke-width="2.5" stroke-linecap="round" opacity="0.3"/>
        <line x1="120" y1="65" x2="112" y2="73" stroke="var(--text-secondary, #8B95A5)" stroke-width="2.5" stroke-linecap="round" opacity="0.3"/>
        <path d="M88 90 C88 90, 94 96, 100 96 C106 96, 112 90, 112 90" stroke="var(--text-secondary, #8B95A5)" stroke-width="2.5" stroke-linecap="round" opacity="0.3" fill="none"/>
      </svg>
    </div>

    <p class="empty-title">{{ title }}</p>
    <p v-if="description" class="empty-desc">{{ description }}</p>
    <button v-if="actionText" class="empty-action-btn" @click="$emit('action')">
      {{ actionText }}
    </button>
  </div>
</template>

<script setup>
defineProps({
  type: {
    type: String,
    default: 'general',
    validator: (v) => ['pets', 'adoptions', 'favorites', 'comments', 'recycle', 'general', 'health'].includes(v)
  },
  title: {
    type: String,
    default: '暂无数据'
  },
  description: {
    type: String,
    default: ''
  },
  actionText: {
    type: String,
    default: ''
  }
})

defineEmits(['action'])
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  animation: emptyFadeIn 0.5s ease;
}

@keyframes emptyFadeIn {
  from { opacity: 0; transform: translateY(12px); }
  to { opacity: 1; transform: translateY(0); }
}

.empty-illustration {
  width: 160px;
  height: 130px;
  margin-bottom: 16px;
}

.empty-svg {
  width: 100%;
  height: 100%;
}

.empty-title {
  font-size: 1rem;
  font-weight: 600;
  color: var(--text-secondary, #8B95A5);
  margin: 0 0 6px;
  text-align: center;
}

.empty-desc {
  font-size: 0.85rem;
  color: var(--text-secondary, #8B95A5);
  opacity: 0.7;
  margin: 0 0 16px;
  text-align: center;
  max-width: 280px;
  line-height: 1.5;
}

.empty-action-btn {
  padding: 8px 20px;
  border: 1.5px solid var(--primary, #D96C5B);
  border-radius: 20px;
  background: transparent;
  color: var(--primary, #D96C5B);
  font-size: 0.85rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.empty-action-btn:hover {
  background: var(--primary, #D96C5B);
  color: #fff;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(217,108,91,0.25);
}
</style>
