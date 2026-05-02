<template>
  <div class="fragment-pool">
    <div class="panel-header">
      <h2>碎片池</h2>
      <span class="count">{{ fragments.length }} 个碎片</span>
    </div>
    
    <div class="create-form card">
      <h3>创建新碎片</h3>
      <div class="form-group">
        <label>内容</label>
        <textarea 
          v-model="newFragment.content" 
          placeholder="输入碎片内容..."
          rows="3"
        ></textarea>
      </div>
      <div class="form-row">
        <div class="form-group">
          <label>标签</label>
          <input 
            v-model="newFragment.tags" 
            placeholder="标签（逗号分隔）"
          />
        </div>
        <div class="form-group">
          <label>初始权重</label>
          <input 
            type="number" 
            v-model.number="newFragment.weight" 
            min="0.1"
            step="0.1"
          />
        </div>
      </div>
      <button class="btn-primary" @click="handleCreate" :disabled="!newFragment.content">
        创建碎片
      </button>
    </div>
    
    <div class="fragment-list scrollbar-thin">
      <div 
        v-for="fragment in fragments" 
        :key="fragment.id" 
        class="fragment-item card"
        :class="{ disabled: fragment.isDisabled }"
      >
        <div class="fragment-header">
          <span class="fragment-id">#{{ fragment.id }}</span>
          <div class="fragment-meta">
            <span class="weight-badge">权重: {{ fragment.weight.toFixed(1) }}</span>
            <span class="score-badge">活跃: {{ fragment.activeScore }}</span>
          </div>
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
          <button class="btn-sm btn-success" @click="$emit('increase-weight', fragment.id)">
            +权重
          </button>
          <button class="btn-sm btn-secondary" @click="$emit('decrease-weight', fragment.id)">
            -权重
          </button>
          <button 
            class="btn-sm btn-secondary" 
            @click="$emit('toggle-disable', fragment.id, fragment.isDisabled)"
          >
            {{ fragment.isDisabled ? '启用' : '禁用' }}
          </button>
          <button class="btn-sm btn-danger" @click="confirmDelete(fragment)">
            删除
          </button>
        </div>
      </div>
      
      <div v-if="fragments.length === 0" class="empty-state">
        <p>暂无碎片，创建一个开始吧！</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'

const props = defineProps({
  fragments: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['create', 'delete', 'increase-weight', 'decrease-weight', 'toggle-disable'])

const newFragment = reactive({
  content: '',
  tags: '',
  weight: 1.0
})

const handleCreate = () => {
  if (!newFragment.content.trim()) return
  
  emit('create', {
    content: newFragment.content.trim(),
    tags: newFragment.tags.trim(),
    weight: newFragment.weight
  })
  
  newFragment.content = ''
  newFragment.tags = ''
  newFragment.weight = 1.0
}

const confirmDelete = (fragment) => {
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

.count {
  font-size: 13px;
  color: var(--text-secondary);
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
}

.fragment-item.disabled {
  opacity: 0.5;
  background: #f1f5f9;
}

.fragment-item:hover {
  box-shadow: var(--shadow-md);
}

.fragment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.fragment-id {
  font-size: 12px;
  font-weight: 600;
  color: var(--primary-color);
}

.fragment-meta {
  display: flex;
  gap: 8px;
}

.weight-badge, .score-badge {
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

.fragment-actions {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: var(--text-secondary);
  font-size: 14px;
}
</style>
