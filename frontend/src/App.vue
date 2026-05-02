<template>
  <div class="app-container">
    <Toast ref="toastRef" />
    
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
          :disabled="isTogglingDrift"
        >
          <span v-if="isTogglingDrift">{{ isRunning ? '暂停中...' : '开始中...' }}</span>
          <span v-else>{{ isRunning ? '暂停' : '开始' }}</span>
        </button>
        <button 
          class="btn-secondary" 
          @click="triggerOnce"
          :disabled="isTriggering"
        >
          <span v-if="isTriggering">触发中...</span>
          <span v-else>手动触发</span>
        </button>
      </div>
    </header>
    
    <main class="main-content">
      <section class="panel left-panel">
        <FragmentPool 
          :fragments="fragments"
          :is-creating="isCreating"
          :loading-ids="loadingIds"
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
import { ref, reactive, onMounted, onUnmounted, watch } from 'vue'
import { fragmentApi, driftApi, evolutionApi } from './api'
import FragmentPool from './components/FragmentPool.vue'
import EvolutionArea from './components/EvolutionArea.vue'
import EvolutionLog from './components/EvolutionLog.vue'
import Toast from './components/Toast.vue'

const toastRef = ref(null)

const fragments = ref([])
const recentResults = ref([])
const evolutionLogs = ref([])
const isRunning = ref(true)

const isCreating = ref(false)
const isTriggering = ref(false)
const isTogglingDrift = ref(false)
const loadingIds = reactive({
  deleting: new Set(),
  increasingWeight: new Set(),
  decreasingWeight: new Set(),
  togglingDisable: new Set()
})

let pollTimer = null
let logTimer = null
let fragmentTimer = null
let broadcastChannel = null

const STORAGE_KEYS = {
  FRAGMENTS: 'drift_fragments',
  RECENT_RESULTS: 'drift_recent_results',
  LOGS: 'drift_logs',
  IS_RUNNING: 'drift_is_running',
  TIMESTAMP: 'drift_last_update'
}

const CHANNEL_NAME = 'drift_state_sync'

const showSuccess = (message) => {
  if (toastRef.value) {
    toastRef.value.success(message)
  }
}

const showError = (message) => {
  if (toastRef.value) {
    toastRef.value.error(message)
  }
}

const saveStateToStorage = (key, data) => {
  try {
    const state = {
      data,
      timestamp: Date.now()
    }
    localStorage.setItem(key, JSON.stringify(state))
  } catch (e) {
    console.warn('Failed to save to localStorage:', e)
  }
}

const loadStateFromStorage = (key) => {
  try {
    const stored = localStorage.getItem(key)
    if (stored) {
      const state = JSON.parse(stored)
      return state
    }
  } catch (e) {
    console.warn('Failed to load from localStorage:', e)
  }
  return null
}

const broadcastState = (type, data) => {
  if (broadcastChannel) {
    try {
      broadcastChannel.postMessage({
        type,
        data,
        timestamp: Date.now(),
        sender: Date.now() + Math.random()
      })
    } catch (e) {
      console.warn('Failed to broadcast:', e)
    }
  }
}

const syncStateFromStorage = () => {
  const fragmentsState = loadStateFromStorage(STORAGE_KEYS.FRAGMENTS)
  const resultsState = loadStateFromStorage(STORAGE_KEYS.RECENT_RESULTS)
  const logsState = loadStateFromStorage(STORAGE_KEYS.LOGS)
  const runningState = loadStateFromStorage(STORAGE_KEYS.IS_RUNNING)
  
  if (fragmentsState && Array.isArray(fragmentsState.data)) {
    fragments.value = fragmentsState.data
  }
  if (resultsState && Array.isArray(resultsState.data)) {
    recentResults.value = resultsState.data
  }
  if (logsState && Array.isArray(logsState.data)) {
    evolutionLogs.value = logsState.data
  }
  if (runningState && typeof runningState.data === 'boolean') {
    isRunning.value = runningState.data
  }
}

const handleBroadcastMessage = (event) => {
  const { type, data, timestamp, sender } = event.data
  
  switch (type) {
    case 'fragments_update':
      fragments.value = data
      saveStateToStorage(STORAGE_KEYS.FRAGMENTS, data)
      break
    case 'results_update':
      recentResults.value = data
      saveStateToStorage(STORAGE_KEYS.RECENT_RESULTS, data)
      break
    case 'logs_update':
      evolutionLogs.value = data
      saveStateToStorage(STORAGE_KEYS.LOGS, data)
      break
    case 'status_update':
      isRunning.value = data
      saveStateToStorage(STORAGE_KEYS.IS_RUNNING, data)
      break
    case 'full_sync':
      if (data.fragments) {
        fragments.value = data.fragments
        saveStateToStorage(STORAGE_KEYS.FRAGMENTS, data.fragments)
      }
      if (data.recentResults) {
        recentResults.value = data.recentResults
        saveStateToStorage(STORAGE_KEYS.RECENT_RESULTS, data.recentResults)
      }
      if (data.evolutionLogs) {
        evolutionLogs.value = data.evolutionLogs
        saveStateToStorage(STORAGE_KEYS.LOGS, data.evolutionLogs)
      }
      if (typeof data.isRunning === 'boolean') {
        isRunning.value = data.isRunning
        saveStateToStorage(STORAGE_KEYS.IS_RUNNING, data.isRunning)
      }
      break
  }
}

const handleVisibilityChange = () => {
  if (document.visibilityState === 'visible') {
    syncStateFromStorage()
    broadcastState('full_sync', {
      fragments: fragments.value,
      recentResults: recentResults.value,
      evolutionLogs: evolutionLogs.value,
      isRunning: isRunning.value
    })
  }
}

const loadFragments = async () => {
  try {
    const res = await fragmentApi.getAll()
    const newFragments = res.data
    fragments.value = newFragments
    saveStateToStorage(STORAGE_KEYS.FRAGMENTS, newFragments)
    broadcastState('fragments_update', newFragments)
  } catch (e) {
    console.error('加载碎片失败:', e)
  }
}

const loadRecentResults = async () => {
  try {
    const res = await driftApi.getRecent()
    const newResults = res.data
    recentResults.value = newResults
    saveStateToStorage(STORAGE_KEYS.RECENT_RESULTS, newResults)
    broadcastState('results_update', newResults)
  } catch (e) {
    console.error('加载最近结果失败:', e)
  }
}

const loadLogs = async () => {
  try {
    const res = await evolutionApi.getLogs()
    const newLogs = res.data
    evolutionLogs.value = newLogs
    saveStateToStorage(STORAGE_KEYS.LOGS, newLogs)
    broadcastState('logs_update', newLogs)
  } catch (e) {
    console.error('加载日志失败:', e)
  }
}

const loadStatus = async () => {
  try {
    const res = await driftApi.getStatus()
    const newStatus = res.data.isRunning
    isRunning.value = newStatus
    saveStateToStorage(STORAGE_KEYS.IS_RUNNING, newStatus)
    broadcastState('status_update', newStatus)
  } catch (e) {
    console.error('加载状态失败:', e)
  }
}

const toggleDrift = async () => {
  isTogglingDrift.value = true
  try {
    if (isRunning.value) {
      await driftApi.pause()
      showSuccess('漂移重组已暂停')
    } else {
      await driftApi.start()
      showSuccess('漂移重组已开始')
    }
    const newStatus = !isRunning.value
    isRunning.value = newStatus
    saveStateToStorage(STORAGE_KEYS.IS_RUNNING, newStatus)
    broadcastState('status_update', newStatus)
  } catch (e) {
    console.error('切换状态失败:', e)
    showError('切换状态失败：' + (e.message || '未知错误'))
  } finally {
    isTogglingDrift.value = false
  }
}

const triggerOnce = async () => {
  isTriggering.value = true
  try {
    const res = await driftApi.trigger()
    await Promise.all([
      loadRecentResults(),
      loadLogs(),
      loadFragments()
    ])
    if (res.data.success) {
      showSuccess('重组成功！新碎片已生成')
    } else {
      showError(res.data.message || '重组失败')
    }
  } catch (e) {
    console.error('手动触发失败:', e)
    showError('手动触发失败：' + (e.message || '未知错误'))
  } finally {
    isTriggering.value = false
  }
}

const createFragment = async (data) => {
  isCreating.value = true
  try {
    await fragmentApi.create(data)
    await loadFragments()
    showSuccess('碎片创建成功')
  } catch (e) {
    console.error('创建碎片失败:', e)
    showError('创建碎片失败：' + (e.message || '未知错误'))
  } finally {
    isCreating.value = false
  }
}

const deleteFragment = async (id) => {
  loadingIds.deleting.add(id)
  try {
    await fragmentApi.delete(id)
    await loadFragments()
    showSuccess(`碎片 #${id} 已删除`)
  } catch (e) {
    console.error('删除碎片失败:', e)
    showError('删除碎片失败：' + (e.message || '未知错误'))
  } finally {
    loadingIds.deleting.delete(id)
  }
}

const increaseWeight = async (id) => {
  loadingIds.increasingWeight.add(id)
  try {
    await fragmentApi.increaseWeight(id)
    await loadFragments()
    showSuccess(`碎片 #${id} 权重已提升`)
  } catch (e) {
    console.error('增加权重失败:', e)
    showError('增加权重失败：' + (e.message || '未知错误'))
  } finally {
    loadingIds.increasingWeight.delete(id)
  }
}

const decreaseWeight = async (id) => {
  loadingIds.decreasingWeight.add(id)
  try {
    await fragmentApi.decreaseWeight(id)
    await loadFragments()
    showSuccess(`碎片 #${id} 权重已降低`)
  } catch (e) {
    console.error('降低权重失败:', e)
    showError('降低权重失败：' + (e.message || '未知错误'))
  } finally {
    loadingIds.decreasingWeight.delete(id)
  }
}

const toggleDisable = async (id, isDisabled) => {
  loadingIds.togglingDisable.add(id)
  try {
    if (isDisabled) {
      await fragmentApi.enable(id)
      showSuccess(`碎片 #${id} 已启用`)
    } else {
      await fragmentApi.disable(id)
      showSuccess(`碎片 #${id} 已禁用`)
    }
    await loadFragments()
  } catch (e) {
    console.error('切换禁用状态失败:', e)
    showError('切换禁用状态失败：' + (e.message || '未知错误'))
  } finally {
    loadingIds.togglingDisable.delete(id)
  }
}

const initBroadcastChannel = () => {
  if (typeof BroadcastChannel !== 'undefined') {
    broadcastChannel = new BroadcastChannel(CHANNEL_NAME)
    broadcastChannel.onmessage = handleBroadcastMessage
    console.log('BroadcastChannel initialized:', CHANNEL_NAME)
  } else {
    console.warn('BroadcastChannel not supported, using localStorage fallback')
  }
}

onMounted(() => {
  syncStateFromStorage()
  
  initBroadcastChannel()
  
  document.addEventListener('visibilitychange', handleVisibilityChange)
  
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
  if (broadcastChannel) {
    broadcastChannel.close()
    broadcastChannel = null
  }
  document.removeEventListener('visibilitychange', handleVisibilityChange)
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

button:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

@media (max-width: 1200px) {
  .main-content {
    grid-template-columns: 1fr;
    gap: 16px;
  }
}
</style>
