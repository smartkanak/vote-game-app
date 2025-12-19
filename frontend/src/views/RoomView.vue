<template>
  <div class="min-h-screen bg-gray-900 text-white p-4">
    <div v-if="store.room" class="max-w-4xl mx-auto space-y-6">
      
      <!-- Header -->
      <div class="flex justify-between items-center bg-gray-800 p-4 rounded-lg shadow border border-gray-700">
        <div>
          <span class="text-gray-400 text-sm block">{{ t('home.roomPlaceholder').toUpperCase() }}</span>
          <span class="text-2xl font-mono font-bold text-blue-400 tracking-wider">{{ store.room?.code }}</span>
        </div>
        <div class="text-right">
            <div class="text-sm text-gray-400">{{ t('lobby.players').toUpperCase() }}</div>
            <div class="font-bold">{{ store.room?.users.length }}</div>
        </div>
      </div>

      <!-- Main Content -->
      <Lobby v-if="store.gameState === 'LOBBY'" />
      <Game v-else />
      
    </div>
    <div v-else class="flex justify-center items-center h-screen">
      <div class="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useGameStore } from '../stores/game'
import { useI18n } from 'vue-i18n'
import Lobby from '../components/Lobby.vue'
import Game from '../components/Game.vue'

const route = useRoute()
const router = useRouter()
const store = useGameStore()
const { t } = useI18n()
const code = route.params.code as string

onMounted(() => {
  if (!store.user.id) {
    router.replace('/')
    return
  }
  store.connect(code)
})
</script>
