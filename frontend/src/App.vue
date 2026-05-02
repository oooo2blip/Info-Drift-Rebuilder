<template>
  <div class="app-container">
    <header class="app-header">
      <div class="header-title">
        <h1>信息漂流重组器</h1>
        <span class="subtitle">Info Drift Recombiner</span>
      </div>
      <div class="header-controls">
        <div class="status-indicator" :class="{ running: isRunning }">
          <span class="status-dot"></span>
          <span>{{ isRunning ? '运行中' : '已暂停' }}</span>
        </div>
        <button 
          class="btn-primary" 
          :class="{ active: isRunning }"
          @click="toggleDrift"
        >
          {{ isRunning ? '暂停' : '开始' }}
        </button>
        <button class="btn-secondary" @click="triggerOnce">手动触发</button>
      </div>
    </header>
    
    <main class="main-content">
      <section class="panel left-panel">
        <FragmentPool 
          :fragments="fragments"
          @refresh="loadFragments"
          @create="createFragment"
          @delete="deleteFragment"
          @increase-weight="increaseWeight"
          @decrease-weight="decreaseWeight"
          @toggle-disable="toggleDisable"
        />
      </section>
      
      <section class="panel center-panel">
        <EvolutionArea 
          :recent-results="recentResults"
          @refresh="loadRecentResults"
        />
      </section>
      
      <section class="panel right-panel">
        <EvolutionLog :logs="evolutionLogs" />
      </section>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { fragmentApi, driftApi, evolutionApi } from './api'
import FragmentPool from './components/FragmentPool.vue'
import EvolutionArea from './components/EvolutionArea.vue'
import EvolutionLog from './components/EvolutionLog.vue'

const fragments = ref([])
const recentResults = ref([])
const evolutionLogs = ref([])
const isRunning = ref(true)

let pollTimer = null
let logTimer = null
let fragmentTimer = null

const loadFragments = async () => {
  try {
    const res = await fragmentApi.getAll()
    fragments.value = res.data
  } catch (e) {
    console.error('加载碎片失败:', e)
  }
}

const loadRecentResults = async () => {
  try {
    const res = await driftApi.getRecent()
    recentResults.value = res.data
  } catch (e) {
    console.error('加载最近结果失败:', e)
  }
}

const loadLogs = async () => {
  try {
    const res = await evolutionApi.getLogs()
    evolutionLogs.value = res.data
  } catch (e) {
    console.error('加载日志失败:', e)
  }
}

const loadStatus = async () => {
  try {
    const res = await driftApi.getStatus()
    isRunning.value = res.data.isRunning
  } catch (e) {
    console.error('加载状态失败:', e)
  }
}

const toggleDrift = async () => {
  try {
    if (isRunning.value) {
      await driftApi.pause()
    } else {
      await driftApi.start()
    }
    isRunning.value = !isRunning.value
  } catch (e) {
    console.error('切换状态失败:', e)
  }
}

const triggerOnce = async () => {
  try {
    await driftApi.trigger()
    await Promise.all([
      loadRecentResults(),
      loadLogs(),
      loadFragments()
    ])
  } catch (e) {
    console.error('手动触发失败:', e)
  }
}

const createFragment = async (data) => {
  try {
    await fragmentApi.create(data)
    await loadFragments()
  } catch (e) {
    console.error('创建碎片失败:', e)
  }
}

const deleteFragment = async (id) => {
  try {
    await fragmentApi.delete(id)
    await loadFragments()
  } catch (e) {
    console.error('删除碎片失败:', e)
  }
}

const increaseWeight = async (id) => {
  try {
    await fragmentApi.increaseWeight(id)
    await loadFragments()
  } catch (e) {
    console.error('增加权重失败:', e)
  }
}

const decreaseWeight = async (id) => {
  try {
    await fragmentApi.decreaseWeight(id)
    await loadFragments()
  } catch (e) {
    console.error('降低权重失败:', e)
  }
}

const toggleDisable = async (id, isDisabled) => {
  try {
    if (isDisabled) {
      await fragmentApi.enable(id)
    } else {
      await fragmentApi.disable(id)
    }
    await loadFragments()
  } catch (e) {
    console.error('切换禁用状态失败:', e)
  }
}

onMounted(() => {
  loadStatus()
  loadFragments()
  loadRecentResults()
  loadLogs()
  
  pollTimer = setInterval(() => {
    loadRecentResults()
  }, 3000)
  
  logTimer = setInterval(() => {
    loadLogs()
  }, 5000)
  
  fragmentTimer = setInterval(() => {
    loadFragments()
  }, 10000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
  if (logTimer) clearInterval(logTimer)
  if (fragmentTimer) clearInterval(fragmentTimer)
})
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.app-header {
  background: white;
  border-bottom: 1px solid var(--border-color);
  padding: 16px 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: var(--shadow-sm);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-title {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.header-title h1 {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary);
}

.subtitle {
  font-size: 12px;
  color: var(--text-secondary);
}

.header-controls {
  display: flex;
  align-items: center;
  gap: 12px;
}

.status-indicator {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: var(--text-secondary);
  padding: 6px 12px;
  border-radius: 6px;
  background: var(--bg-color);
}

.status-indicator.running {
  color: var(--success-color);
  background: rgba(34, 197, 94, 0.1);
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--text-secondary);
}

.status-indicator.running .status-dot {
  background: var(--success-color);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.main-content {
  flex: 1;
  display: grid;
  grid-template-columns: 320px 1fr 320px;
  gap: 16px;
  padding: 16px;
  min-height: 0;
}

.panel {
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 12px;
  border: 1px solid var(--border-color);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
}

@media (max-width: 1200px) {
  .main-content {
    grid-template-columns: 1fr;
    gap: 16px;
  }
}
</style>
