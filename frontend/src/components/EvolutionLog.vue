<template>
  <div class="evolution-log">
    <div class="panel-header">
      <h2>演化日志</h2>
      <span class="count">{{ logs.length }} 条记录</span>
    </div>
    
    <div class="log-list scrollbar-thin">
      <div 
        v-for="log in logs" 
        :key="log.id" 
        class="log-item"
      >
        <div class="log-header">
          <span class="log-id">组合 #{{ log.id }}</span>
          <span class="log-time">{{ formatTime(log.createdAt) }}</span>
        </div>
        
        <div class="log-content">
          <div class="log-parent">
            <span class="log-label">A</span>
            <span class="log-text" :title="log.fragmentAContent">{{ truncate(log.fragmentAContent) }}</span>
          </div>
          
          <div class="log-divider">+</div>
          
          <div class="log-parent">
            <span class="log-label">B</span>
            <span class="log-text" :title="log.fragmentBContent">{{ truncate(log.fragmentBContent) }}</span>
          </div>
        </div>
        
        <div class="log-arrow">→</div>
        
        <div class="log-result">
          <span class="log-label new">新</span>
          <span class="log-text new-text" :title="log.newFragmentContent">
            {{ truncate(log.newFragmentContent) }}
          </span>
        </div>
        
        <div class="log-meta">
          <span class="meta-item">新碎片: #{{ log.newFragmentId }}</span>
          <span class="meta-item">权重: {{ log.newFragmentWeight?.toFixed(1) }}</span>
          <span class="meta-item type" :class="log.combinationType?.toLowerCase()">
            {{ log.combinationType === 'SIMPLE_CONCAT' ? '简单拼接' : '模板' }}
          </span>
        </div>
      </div>
      
      <div v-if="logs.length === 0" class="empty-state">
        <p>暂无重组记录</p>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  logs: {
    type: Array,
    default: () => []
  }
})

const formatTime = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const truncate = (text, maxLen = 30) => {
  if (!text) return ''
  if (text.length <= maxLen) return text
  return text.substring(0, maxLen) + '...'
}
</script>

<style scoped>
.evolution-log {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.panel-header {
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.panel-header h2 {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.count {
  font-size: 13px;
  color: var(--text-secondary);
}

.log-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.log-item {
  background: white;
  border: 1px solid var(--border-color);
  border-radius: 10px;
  padding: 12px;
  transition: all 0.2s;
}

.log-item:hover {
  box-shadow: var(--shadow-sm);
  border-color: #cbd5e1;
}

.log-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.log-id {
  font-size: 12px;
  font-weight: 600;
  color: var(--primary-color);
}

.log-time {
  font-size: 11px;
  color: var(--text-secondary);
}

.log-content {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  gap: 8px;
  align-items: start;
  margin-bottom: 6px;
}

.log-parent {
  display: flex;
  gap: 4px;
  align-items: flex-start;
  background: #f8fafc;
  border-radius: 6px;
  padding: 6px 8px;
}

.log-label {
  width: 18px;
  height: 18px;
  border-radius: 4px;
  background: #e0e7ff;
  color: #4338ca;
  font-size: 10px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.log-label.new {
  background: #dcfce7;
  color: #166534;
}

.log-text {
  font-size: 12px;
  color: var(--text-primary);
  word-break: break-word;
  line-height: 1.3;
}

.log-divider {
  font-size: 14px;
  color: var(--text-secondary);
  padding-top: 4px;
}

.log-arrow {
  text-align: center;
  font-size: 14px;
  color: var(--primary-color);
  padding: 4px 0;
}

.log-result {
  display: flex;
  gap: 6px;
  align-items: flex-start;
  background: linear-gradient(135deg, #f0fdf4 0%, #dcfce7 100%);
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 8px;
}

.new-text {
  font-weight: 500;
  color: #166534;
}

.log-meta {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding-top: 8px;
  border-top: 1px dashed #e2e8f0;
}

.meta-item {
  font-size: 11px;
  color: var(--text-secondary);
  padding: 2px 6px;
  background: #f1f5f9;
  border-radius: 4px;
}

.meta-item.type {
  font-weight: 500;
}

.meta-item.type.simple_concat {
  background: #e0e7ff;
  color: #4338ca;
}

.meta-item.type.template {
  background: #d1fae5;
  color: #065f46;
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: var(--text-secondary);
  font-size: 14px;
}
</style>
