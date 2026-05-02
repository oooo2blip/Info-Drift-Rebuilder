<template>
  <div class="fragment-pool">
    <div class="panel-header">
      <h2>碎片池</h2>
      <div class="header-right">
        <span class="count">{{ filteredFragments.length }} 个碎片</span>
        <div class="faction-stats" v-if="fragments.length > 0">
          <span class="stat-badge faction-a" :title="`A阵营: ${factionStats.A}`">
            A: {{ factionStats.A }}
          </span>
          <span class="stat-badge faction-b" :title="`B阵营: ${factionStats.B}`">
            B: {{ factionStats.B }}
          </span>
          <span class="stat-badge faction-neutral" :title="`中立: ${factionStats.NEUTRAL}`">
            N: {{ factionStats.NEUTRAL }}
          </span>
        </div>
      </div>
    </div>
    
    <div class="filter-section card">
      <h3>筛选</h3>
      <div class="filter-row">
        <div class="filter-group">
          <label>类型筛选</label>
          <select v-model="filterType" class="filter-select">
            <option value="ALL">全部类型</option>
            <option value="NORMAL">普通</option>
            <option value="MUTATED">突变</option>
            <option value="NOISE">噪声</option>
            <option value="CORE">核心</option>
          </select>
        </div>
        <div class="filter-group">
          <label>阵营筛选</label>
          <select v-model="filterFaction" class="filter-select">
            <option value="ALL">全部阵营</option>
            <option value="A">A阵营</option>
            <option value="B">B阵营</option>
            <option value="NEUTRAL">中立</option>
          </select>
        </div>
        <div class="filter-group">
          <label>代数筛选</label>
          <select v-model="filterGeneration" class="filter-select">
            <option value="ALL">全部代数</option>
            <option value="1">第1代</option>
            <option value="2">第2代</option>
            <option value="3">第3代</option>
            <option value="4+">第4代及以上</option>
          </select>
        </div>
      </div>
      <div class="filter-row" style="margin-top: 8px;">
        <div class="filter-group">
          <label>突变状态</label>
          <select v-model="filterMutated" class="filter-select">
            <option value="ALL">全部</option>
            <option value="true">已突变</option>
            <option value="false">未突变</option>
          </select>
        </div>
      </div>
    </div>
    
    <div class="create-form card">
      <h3>创建新碎片</h3>
      <div class="form-group">
        <label>内容</label>
        <textarea 
          v-model="newFragment.content" 
          placeholder="输入碎片内容..."
          rows="3"
          :disabled="isCreating"
        ></textarea>
      </div>
      <div class="form-row">
        <div class="form-group">
          <label>标签</label>
          <input 
            v-model="newFragment.tags" 
            placeholder="标签（逗号分隔）"
            :disabled="isCreating"
          />
        </div>
        <div class="form-group">
          <label>初始权重</label>
          <input 
            type="number" 
            v-model.number="newFragment.weight" 
            min="0.1"
            step="0.1"
            :disabled="isCreating"
          />
        </div>
      </div>
      <div class="form-row">
        <div class="form-group">
          <label>初始阵营</label>
          <select v-model="newFragment.faction" class="form-select" :disabled="isCreating">
            <option value="NEUTRAL">中立</option>
            <option value="A">A阵营</option>
            <option value="B">B阵营</option>
          </select>
        </div>
      </div>
      <button 
        class="btn-primary" 
        @click="handleCreate" 
        :disabled="!canCreate"
      >
        <span v-if="isCreating">
          <span class="loading-spinner"></span>
          创建中...
        </span>
        <span v-else>创建碎片</span>
      </button>
    </div>
    
    <div class="fragment-list scrollbar-thin">
      <div 
        v-for="fragment in filteredFragments" 
        :key="fragment.id" 
        class="fragment-item card"
        :class="[
          `type-${fragment.type?.toLowerCase() || 'normal'}`,
          `faction-${fragment.faction?.toLowerCase() || 'neutral'}`,
          { disabled: fragment.isDisabled, loading: isFragmentLoading(fragment.id), mutated: fragment.isMutated }
        ]"
      >
        <div class="fragment-header">
          <div class="header-left">
            <span class="fragment-id">#{{ fragment.id }}</span>
            <span class="type-badge" :class="fragment.type?.toLowerCase() || 'normal'">
              {{ getTypeLabel(fragment.type) }}
            </span>
            <span class="faction-badge" :class="fragment.faction?.toLowerCase() || 'neutral'">
              {{ getFactionLabel(fragment.faction) }}
            </span>
            <span v-if="fragment.isMutated" class="mutated-badge">
              已突变
            </span>
            <span class="generation-badge">
              第{{ fragment.generation || 1 }}代
            </span>
          </div>
        </div>
        
        <div class="fragment-meta-row">
          <span class="weight-badge">权重: {{ fragment.weight?.toFixed(1) || '1.0' }}</span>
          <span class="score-badge">活跃: {{ fragment.activeScore || 0 }}</span>
          <span class="survival-badge">生存: {{ fragment.survivalScore?.toFixed(1) || '50.0' }}</span>
          <span class="influence-badge" :class="getInfluenceClass(fragment.influenceScore)">
            影响: {{ (fragment.influenceScore || 0).toFixed(2) }}
          </span>
        </div>
        
        <p class="fragment-content">{{ fragment.content }}</p>
        
        <div v-if="fragment.tags" class="fragment-tags">
          <span 
            v-for="tag in fragment.tags.split(',')" 
            :key="tag" 
            class="tag"
          >
            {{ tag.trim() }}
          </span>
        </div>
        
        <div class="fragment-actions">
          <button 
            class="btn-sm btn-success" 
            @click="$emit('increase-weight', fragment.id)"
            :disabled="loadingIds.increasingWeight?.has(fragment.id)"
          >
            <span v-if="loadingIds.increasingWeight?.has(fragment.id)">
              <span class="loading-spinner-small"></span>
            </span>
            <span v-else>+权重</span>
          </button>
          <button 
            class="btn-sm btn-secondary" 
            @click="$emit('decrease-weight', fragment.id)"
            :disabled="loadingIds.decreasingWeight?.has(fragment.id)"
          >
            <span v-if="loadingIds.decreasingWeight?.has(fragment.id)">
              <span class="loading-spinner-small"></span>
            </span>
            <span v-else>-权重</span>
          </button>
          <button 
            class="btn-sm btn-secondary" 
            @click="$emit('toggle-disable', fragment.id, fragment.isDisabled)"
            :disabled="loadingIds.togglingDisable?.has(fragment.id)"
          >
            <span v-if="loadingIds.togglingDisable?.has(fragment.id)">
              <span class="loading-spinner-small"></span>
            </span>
            <span v-else>{{ fragment.isDisabled ? '启用' : '禁用' }}</span>
          </button>
          <button 
            class="btn-sm btn-danger" 
            @click="confirmDelete(fragment)"
            :disabled="loadingIds.deleting?.has(fragment.id)"
          >
            <span v-if="loadingIds.deleting?.has(fragment.id)">
              <span class="loading-spinner-small"></span>
            </span>
            <span v-else>删除</span>
          </button>
        </div>
      </div>
      
      <div v-if="filteredFragments.length === 0" class="empty-state">
        <p>{{ fragments.length === 0 ? '暂无碎片，创建一个开始吧！' : '没有符合筛选条件的碎片' }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'

const props = defineProps({
  fragments: {
    type: Array,
    default: () => []
  },
  isCreating: {
    type: Boolean,
    default: false
  },
  loadingIds: {
    type: Object,
    default: () => ({
      deleting: new Set(),
      increasingWeight: new Set(),
      decreasingWeight: new Set(),
      togglingDisable: new Set()
    })
  }
})

const emit = defineEmits(['create', 'delete', 'increase-weight', 'decrease-weight', 'toggle-disable'])

const filterType = ref('ALL')
const filterFaction = ref('ALL')
const filterGeneration = ref('ALL')
const filterMutated = ref('ALL')

const newFragment = reactive({
  content: '',
  tags: '',
  weight: 1.0,
  faction: 'NEUTRAL'
})

const canCreate = computed(() => {
  if (props.isCreating) return false
  if (!newFragment.content || !newFragment.content.trim()) return false
  return true
})

const factionStats = computed(() => {
  const stats = { A: 0, B: 0, NEUTRAL: 0 }
  props.fragments.forEach(f => {
    const faction = f.faction || 'NEUTRAL'
    if (stats[faction] !== undefined) {
      stats[faction]++
    } else {
      stats.NEUTRAL++
    }
  })
  return stats
})

const filteredFragments = computed(() => {
  return props.fragments.filter(fragment => {
    if (filterType.value !== 'ALL' && fragment.type !== filterType.value) {
      return false
    }
    
    if (filterFaction.value !== 'ALL') {
      const fragmentFaction = fragment.faction || 'NEUTRAL'
      if (fragmentFaction !== filterFaction.value) {
        return false
      }
    }
    
    if (filterGeneration.value !== 'ALL') {
      const gen = fragment.generation || 1
      if (filterGeneration.value === '4+') {
        if (gen < 4) return false
      } else {
        if (gen !== parseInt(filterGeneration.value)) return false
      }
    }
    
    if (filterMutated.value !== 'ALL') {
      const isMutated = fragment.isMutated === true
      const filterBool = filterMutated.value === 'true'
      if (isMutated !== filterBool) return false
    }
    
    return true
  })
})

const getTypeLabel = (type) => {
  const labels = {
    'NORMAL': '普通',
    'MUTATED': '突变',
    'NOISE': '噪声',
    'CORE': '核心'
  }
  return labels[type] || '普通'
}

const getFactionLabel = (faction) => {
  const labels = {
    'A': 'A阵营',
    'B': 'B阵营',
    'NEUTRAL': '中立'
  }
  return labels[faction] || '中立'
}

const getInfluenceClass = (influence) => {
  const score = influence || 0
  if (score >= 0.7) return 'high'
  if (score >= 0.3) return 'medium'
  return 'low'
}

const isFragmentLoading = (id) => {
  return (
    props.loadingIds.deleting?.has(id) ||
    props.loadingIds.increasingWeight?.has(id) ||
    props.loadingIds.decreasingWeight?.has(id) ||
    props.loadingIds.togglingDisable?.has(id)
  )
}

const handleCreate = () => {
  if (!canCreate.value) return
  
  emit('create', {
    content: newFragment.content.trim(),
    tags: newFragment.tags.trim(),
    weight: newFragment.weight,
    faction: newFragment.faction
  })
  
  newFragment.content = ''
  newFragment.tags = ''
  newFragment.weight = 1.0
  newFragment.faction = 'NEUTRAL'
}

const confirmDelete = (fragment) => {
  if (props.loadingIds.deleting?.has(fragment.id)) return
  if (confirm(`确定要删除碎片 #${fragment.id} 吗？`)) {
    emit('delete', fragment.id)
  }
}
</script>

<style scoped>
.fragment-pool {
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

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.count {
  font-size: 13px;
  color: var(--text-secondary);
}

.faction-stats {
  display: flex;
  gap: 4px;
}

.stat-badge {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
}

.stat-badge.faction-a {
  background: #dbeafe;
  color: #1d4ed8;
}

.stat-badge.faction-b {
  background: #fce7f3;
  color: #db2777;
}

.stat-badge.faction-neutral {
  background: #f1f5f9;
  color: #64748b;
}

.filter-section {
  margin: 12px 12px 0;
  padding: 12px 16px;
}

.filter-section h3 {
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--text-primary);
}

.filter-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.filter-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.filter-group label {
  font-size: 11px;
  font-weight: 500;
  color: var(--text-secondary);
}

.filter-select, .form-select {
  padding: 6px 10px;
  border: 1px solid var(--border-color);
  border-radius: 6px;
  font-size: 12px;
  color: var(--text-primary);
  background: white;
  cursor: pointer;
}

.filter-select:focus, .form-select:focus {
  outline: none;
  border-color: var(--primary-color);
}

.create-form {
  margin: 12px;
  padding: 16px;
}

.create-form h3 {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--text-primary);
}

.form-group {
  margin-bottom: 12px;
}

.form-group label {
  display: block;
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.form-group input:disabled,
.form-group textarea:disabled,
.form-select:disabled {
  background-color: #f1f5f9;
  cursor: not-allowed;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.fragment-list {
  flex: 1;
  overflow-y: auto;
  padding: 0 12px 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.fragment-item {
  padding: 12px;
  transition: all 0.2s;
  border-left: 4px solid #e2e8f0;
}

.fragment-item.type-normal {
  border-left-color: #94a3b8;
}

.fragment-item.type-mutated {
  border-left-color: #f59e0b;
  background: linear-gradient(to right, rgba(245, 158, 11, 0.05), transparent);
}

.fragment-item.type-noise {
  border-left-color: #ef4444;
  background: linear-gradient(to right, rgba(239, 68, 68, 0.05), transparent);
}

.fragment-item.type-core {
  border-left-color: #8b5cf6;
  background: linear-gradient(to right, rgba(139, 92, 246, 0.05), transparent);
}

.fragment-item.faction-a {
  border-top: 2px solid #3b82f6;
}

.fragment-item.faction-b {
  border-top: 2px solid #ec4899;
}

.fragment-item.faction-neutral {
  border-top: 2px solid #94a3b8;
}

.fragment-item.disabled {
  opacity: 0.5;
  background: #f1f5f9;
}

.fragment-item.loading {
  opacity: 0.7;
}

.fragment-item:hover {
  box-shadow: var(--shadow-md);
}

.fragment-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 6px;
  flex-wrap: wrap;
  gap: 4px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.fragment-id {
  font-size: 12px;
  font-weight: 600;
  color: var(--primary-color);
}

.type-badge, .faction-badge {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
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

.faction-badge.a {
  background: #dbeafe;
  color: #1d4ed8;
}

.faction-badge.b {
  background: #fce7f3;
  color: #db2777;
}

.faction-badge.neutral {
  background: #f1f5f9;
  color: #64748b;
}

.mutated-badge {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
  background: #fef3c7;
  color: #d97706;
  animation: pulse 2s infinite;
}

.generation-badge {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
  background: #dbeafe;
  color: #2563eb;
}

.fragment-meta-row {
  display: flex;
  gap: 6px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.weight-badge, .score-badge, .survival-badge, .influence-badge {
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 500;
}

.weight-badge {
  background: #e0e7ff;
  color: #4338ca;
}

.score-badge {
  background: #fef3c7;
  color: #92400e;
}

.survival-badge {
  background: #d1fae5;
  color: #065f46;
}

.influence-badge {
  background: #f1f5f9;
  color: #64748b;
}

.influence-badge.high {
  background: #dcfce7;
  color: #15803d;
}

.influence-badge.medium {
  background: #fef9c3;
  color: #a16207;
}

.influence-badge.low {
  background: #f1f5f9;
  color: #64748b;
}

.fragment-content {
  font-size: 14px;
  color: var(--text-primary);
  line-height: 1.5;
  margin-bottom: 8px;
  word-break: break-word;
}

.fragment-tags {
  margin-bottom: 12px;
}

.tag {
  display: inline-block;
  font-size: 11px;
  padding: 2px 8px;
  margin-right: 4px;
  margin-bottom: 4px;
  border-radius: 4px;
  background: #f1f5f9;
  color: #64748b;
}

.fragment-actions {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.fragment-actions button:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.loading-spinner {
  display: inline-block;
  width: 14px;
  height: 14px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-radius: 50%;
  border-top-color: #fff;
  animation: spin 0.8s ease-in-out infinite;
  margin-right: 6px;
  vertical-align: middle;
}

.loading-spinner-small {
  display: inline-block;
  width: 10px;
  height: 10px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-radius: 50%;
  border-top-color: #fff;
  animation: spin 0.8s ease-in-out infinite;
  vertical-align: middle;
}

.btn-secondary .loading-spinner-small {
  border-color: rgba(100, 116, 139, 0.3);
  border-top-color: #64748b;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: var(--text-secondary);
  font-size: 14px;
}
</style>
