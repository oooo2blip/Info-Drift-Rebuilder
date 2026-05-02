<template>
  <div class="evolution-area">
    <div class="panel-header">
      <h2>演化区</h2>
      <button class="btn-sm btn-secondary" @click="$emit('refresh')">
        刷新
      </button>
    </div>
    
    <div class="evolution-content scrollbar-thin">
      <div v-if="recentResults.length === 0" class="empty-state">
        <div class="empty-icon">✨</div>
        <p>等待第一次重组...</p>
        <p class="hint">确保至少有2个碎片，然后点击"手动触发"或"开始"</p>
      </div>
      
      <div 
        v-for="(result, index) in recentResults" 
        :key="index"
        class="recombination-card card"
        :class="[
          { latest: index === 0 },
          `type-${result.newFragment?.type?.toLowerCase() || 'normal'}`
        ]"
      >
        <div class="card-header">
          <div class="header-left">
            <span class="combination-type" :class="result.combinationType?.toLowerCase()">
              {{ result.combinationType === 'SIMPLE_CONCAT' ? '简单拼接' : '模板生成' }}
            </span>
            <span v-if="result.isMutated" class="mutated-indicator">
              ⚡ 已突变
            </span>
          </div>
          <span v-if="index === 0" class="latest-badge">最新</span>
        </div>
        
        <div class="parents-container">
          <div class="parent-item">
            <span class="parent-label">A</span>
            <div class="parent-content">
              <div class="parent-meta">
                <span class="fragment-ref">#{{ result.fragmentA?.id }}</span>
                <span class="type-badge small" :class="result.fragmentA?.type?.toLowerCase()">
                  {{ getTypeLabel(result.fragmentA?.type) }}
                </span>
                <span class="gen-badge">G{{ result.fragmentA?.generation || 1 }}</span>
              </div>
              <p>{{ result.fragmentA?.content }}</p>
            </div>
          </div>
          
          <div class="combination-arrow">
            <span>+</span>
          </div>
          
          <div class="parent-item">
            <span class="parent-label">B</span>
            <div class="parent-content">
              <div class="parent-meta">
                <span class="fragment-ref">#{{ result.fragmentB?.id }}</span>
                <span class="type-badge small" :class="result.fragmentB?.type?.toLowerCase()">
                  {{ getTypeLabel(result.fragmentB?.type) }}
                </span>
                <span class="gen-badge">G{{ result.fragmentB?.generation || 1 }}</span>
              </div>
              <p>{{ result.fragmentB?.content }}</p>
            </div>
          </div>
        </div>
        
        <div class="result-arrow">↓</div>
        
        <div class="new-fragment" :class="{ mutated: result.isMutated }">
          <div class="new-header">
            <span class="new-label">新碎片</span>
            <span class="fragment-ref">#{{ result.newFragment?.id }}</span>
            <span class="type-badge" :class="result.newFragment?.type?.toLowerCase()">
              {{ getTypeLabel(result.newFragment?.type) }}
            </span>
            <span class="gen-badge">G{{ result.newFragment?.generation || 1 }}</span>
            <span class="weight-info">权重: {{ result.newFragment?.weight?.toFixed(1) }}</span>
          </div>
          <p class="new-content">{{ result.newFragment?.content }}</p>
        </div>
        
        <div v-if="result.noiseFragment" class="noise-section">
          <div class="noise-label">🔊 噪声注入</div>
          <div class="noise-fragment">
            <span class="fragment-ref">#{{ result.noiseFragment?.id }}</span>
            <span class="noise-content">{{ result.noiseFragment?.content }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  recentResults: {
    type: Array,
    default: () => []
  }
})

defineEmits(['refresh'])

const getTypeLabel = (type) => {
  const labels = {
    'NORMAL': '普通',
    'MUTATED': '突变',
    'NOISE': '噪声',
    'CORE': '核心'
  }
  return labels[type] || '普通'
}
</script>

<style scoped>
.evolution-area {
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

.evolution-content {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  color: var(--text-secondary);
  text-align: center;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.empty-state p {
  font-size: 15px;
  margin-bottom: 8px;
}

.hint {
  font-size: 13px !important;
  color: #94a3b8 !important;
}

.recombination-card {
  padding: 20px;
  transition: all 0.3s;
  border-top: 3px solid #e2e8f0;
}

.recombination-card.type-normal {
  border-top-color: #94a3b8;
}

.recombination-card.type-mutated {
  border-top-color: #f59e0b;
}

.recombination-card.type-noise {
  border-top-color: #ef4444;
}

.recombination-card.type-core {
  border-top-color: #8b5cf6;
}

.recombination-card.latest {
  border: 2px solid var(--primary-color);
  background: linear-gradient(135deg, #fefce8 0%, #ffffff 100%);
}

.recombination-card:hover {
  box-shadow: var(--shadow-md);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.combination-type {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 20px;
}

.combination-type.simple_concat {
  background: #e0e7ff;
  color: #4338ca;
}

.combination-type.template {
  background: #d1fae5;
  color: #065f46;
}

.mutated-indicator {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 20px;
  background: #fef3c7;
  color: #d97706;
  animation: pulse 2s infinite;
}

.latest-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 20px;
  background: var(--primary-color);
  color: white;
  animation: fadeIn 0.5s;
}

@keyframes fadeIn {
  from { opacity: 0; transform: scale(0.9); }
  to { opacity: 1; transform: scale(1); }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

.parents-container {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  gap: 12px;
  align-items: start;
}

.parent-item {
  display: flex;
  gap: 8px;
  background: #f8fafc;
  border-radius: 8px;
  padding: 12px;
}

.parent-label {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--primary-color);
  color: white;
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.parent-content {
  flex: 1;
  min-width: 0;
}

.parent-meta {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
  margin-bottom: 4px;
}

.fragment-ref {
  font-size: 11px;
  color: var(--text-secondary);
  font-weight: 500;
}

.type-badge {
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 3px;
  font-weight: 600;
}

.type-badge.small {
  font-size: 9px;
  padding: 1px 4px;
}

.type-badge.normal {
  background: #f1f5f9;
  color: #64748b;
}

.type-badge.mutated {
  background: #fef3c7;
  color: #d97706;
}

.type-badge.noise {
  background: #fee2e2;
  color: #dc2626;
}

.type-badge.core {
  background: #ede9fe;
  color: #7c3aed;
}

.gen-badge {
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 3px;
  font-weight: 600;
  background: #dbeafe;
  color: #2563eb;
}

.parent-content p {
  font-size: 13px;
  color: var(--text-primary);
  margin-top: 4px;
  word-break: break-word;
  line-height: 1.4;
}

.combination-arrow {
  display: flex;
  align-items: center;
  justify-content: center;
  padding-top: 12px;
}

.combination-arrow span {
  font-size: 20px;
  font-weight: 300;
  color: var(--text-secondary);
}

.result-arrow {
  text-align: center;
  font-size: 20px;
  color: var(--primary-color);
  padding: 8px 0;
}

.new-fragment {
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border-radius: 8px;
  padding: 14px;
  border: 1px solid #bae6fd;
}

.new-fragment.mutated {
  background: linear-gradient(135deg, #fffbeb 0%, #fef3c7 100%);
  border-color: #fbbf24;
}

.new-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.new-label {
  font-size: 12px;
  font-weight: 600;
  color: #0369a1;
  background: #bae6fd;
  padding: 2px 8px;
  border-radius: 4px;
}

.weight-info {
  font-size: 11px;
  color: var(--text-secondary);
  margin-left: auto;
}

.new-content {
  font-size: 15px;
  font-weight: 500;
  color: var(--text-primary);
  line-height: 1.5;
  word-break: break-word;
}

.noise-section {
  margin-top: 12px;
  padding: 10px;
  background: #fef2f2;
  border-radius: 6px;
  border: 1px dashed #fca5a5;
}

.noise-label {
  font-size: 11px;
  font-weight: 600;
  color: #dc2626;
  margin-bottom: 6px;
}

.noise-fragment {
  display: flex;
  align-items: center;
  gap: 8px;
}

.noise-content {
  font-size: 13px;
  color: #991b1b;
  font-style: italic;
}
</style>
