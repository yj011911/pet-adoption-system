<template>
  <div v-if="type === 'card'" class="skeleton-card">
    <div class="skeleton-image shimmer"></div>
    <div class="skeleton-card-body">
      <div class="skeleton-line shimmer w-70"></div>
      <div class="skeleton-line shimmer w-50"></div>
      <div class="skeleton-line shimmer w-90"></div>
    </div>
  </div>

  <div v-else-if="type === 'detail'" class="skeleton-detail">
    <div class="skeleton-image large shimmer"></div>
    <div class="skeleton-detail-body">
      <div class="skeleton-line shimmer w-60 h-lg"></div>
      <div class="skeleton-line shimmer w-40"></div>
      <div class="skeleton-line shimmer w-80"></div>
      <div class="skeleton-line shimmer w-50"></div>
      <div class="skeleton-line shimmer w-90"></div>
      <div class="skeleton-line shimmer w-70"></div>
    </div>
  </div>

  <div v-else-if="type === 'table-row'" class="skeleton-table-row">
    <div class="skeleton-cell shimmer" v-for="i in (cols || 6)" :key="i"></div>
  </div>

  <div v-else-if="type === 'text'" class="skeleton-text">
    <div class="skeleton-line shimmer w-90"></div>
    <div class="skeleton-line shimmer w-80"></div>
    <div class="skeleton-line shimmer w-60"></div>
  </div>
</template>

<script setup>
defineProps({
  type: {
    type: String,
    default: 'card',
    validator: (v) => ['card', 'detail', 'table-row', 'text'].includes(v)
  },
  cols: {
    type: Number,
    default: 6
  }
})
</script>

<style scoped>
/* ===== Shimmer Base ===== */
.shimmer {
  background: linear-gradient(
    90deg,
    var(--light, #f0f0f0) 25%,
    var(--border, #e0e0e0) 50%,
    var(--light, #f0f0f0) 75%
  );
  background-size: 200% 100%;
  animation: shimmer 1.5s ease-in-out infinite;
  border-radius: 8px;
}

/* ===== Skeleton Card ===== */
.skeleton-card {
  background: var(--card-bg, #fff);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: var(--shadow-sm, 0 2px 12px rgba(0,0,0,0.06));
  border: 1px solid var(--border, #E8ECF1);
  display: flex;
  flex-direction: column;
}

.skeleton-image {
  width: 100%;
  height: 190px;
}

.skeleton-image.large {
  height: 300px;
  border-radius: 14px;
}

.skeleton-card-body {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.skeleton-detail-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px 0;
}

/* ===== Skeleton Lines ===== */
.skeleton-line {
  height: 14px;
}

.skeleton-line.h-lg {
  height: 22px;
}

.w-40 { width: 40%; }
.w-50 { width: 50%; }
.w-60 { width: 60%; }
.w-70 { width: 70%; }
.w-80 { width: 80%; }
.w-90 { width: 90%; }

/* ===== Skeleton Table Row ===== */
.skeleton-table-row {
  display: flex;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--border, #f0f0f0);
  align-items: center;
}

.skeleton-cell {
  height: 16px;
  flex: 1;
  min-width: 40px;
}

/* ===== Skeleton Text ===== */
.skeleton-text {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px 0;
}

/* ===== Skeleton Detail ===== */
.skeleton-detail {
  background: var(--card-bg, #fff);
  border-radius: 16px;
  padding: 24px;
}
</style>
