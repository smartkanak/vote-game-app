<template>
  <div class="flex flex-col items-center justify-center min-h-screen p-4 space-y-8 bg-gray-900 text-white">
    <h1 class="text-4xl font-bold text-transparent bg-clip-text bg-gradient-to-r from-blue-400 to-purple-500">
      Question Game
    </h1>

    <div class="w-full max-w-md p-6 space-y-6 bg-gray-800 rounded-xl shadow-lg border border-gray-700">
      
      <div class="space-y-2">
        <label class="block text-sm font-medium text-gray-400">{{ t('home.nameLabel') }}</label>
        <input 
          v-model="name" 
          type="text" 
          :placeholder="t('home.namePlaceholder')"
          class="w-full px-4 py-2 bg-gray-700 border border-gray-600 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none transition"
        />
      </div>

      <div class="grid grid-cols-1 gap-4 pt-4">
        <button 
          @click="createRoom" 
          :disabled="!name"
          class="w-full py-3 px-4 bg-blue-600 hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed rounded-lg font-semibold transition"
        >
          {{ t('home.createBtn') }}
        </button>

        <div class="relative flex py-2 items-center">
          <div class="flex-grow border-t border-gray-600"></div>
          <span class="flex-shrink-0 mx-4 text-gray-400 text-sm">{{ t('home.orJoin') }}</span>
          <div class="flex-grow border-t border-gray-600"></div>
        </div>

        <div class="flex space-x-2">
          <input 
            v-model="roomCode" 
            type="text" 
            :placeholder="t('home.roomPlaceholder')"
            class="flex-1 min-w-0 px-4 py-2 bg-gray-700 border border-gray-600 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent outline-none transition uppercase"
            maxlength="5"
          />
          <button 
            @click="joinRoom" 
            :disabled="!name || roomCode.length !== 5"
            class="px-4 py-2 bg-purple-600 hover:bg-purple-700 disabled:opacity-50 disabled:cursor-not-allowed rounded-lg font-semibold transition"
          >
            {{ t('home.joinBtn') }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useGameStore } from '../stores/game'
import { useUiStore } from '../stores/ui'
import { useI18n } from 'vue-i18n'

const name = ref('')
const roomCode = ref('')
const router = useRouter()
const route = useRoute()
const store = useGameStore()
const ui = useUiStore()
const { t, locale } = useI18n()

onMounted(() => {
    if (store.user.name) {
        name.value = store.user.name
    }
    if (route.query.code) {
        roomCode.value = route.query.code as string
    }
})

async function createRoom() {
  if (!name.value) return
  
  ui.showLoading(t('home.createBtn') + '...')
  try {
    const res = await fetch(`/api/game/create?playerName=${encodeURIComponent(name.value)}&locale=${locale.value}`, { method: 'POST' })
    if (res.ok) {
      const data = await res.json()
      store.user = data.user
      store.room = data.room
      router.push(`/room/${data.room.code}`)
    } else {
      ui.showAlert(t('alerts.createFail'), t('alerts.error'), 'error')
    }
  } catch (e) {
    console.error(e)
    ui.showAlert(t('alerts.createNetworkFail'), t('alerts.error'), 'error')
  } finally {
    ui.hideLoading()
  }
}

async function joinRoom() {
  if (!name.value || !roomCode.value) return

  ui.showLoading(t('home.joinBtn') + '...')
  try {
    const res = await fetch(`/api/game/join?code=${roomCode.value}&playerName=${encodeURIComponent(name.value)}`, { method: 'POST' })
    if (res.ok) {
      const data = await res.json()
      store.user = data.user
      store.room = data.room
      router.push(`/room/${data.room.code}`)
    } else if (res.status === 409) {
        ui.showAlert(t('alerts.joinGameInProgress'), t('alerts.cannotJoin'), 'error')
    } else {
        ui.showAlert(t('alerts.joinFail'), t('alerts.error'), 'error')
    }
  } catch (e) {
    console.error(e)
    ui.showAlert(t('alerts.joinNetworkFail'), t('alerts.error'), 'error')
  } finally {
    ui.hideLoading()
  }
}
</script>
