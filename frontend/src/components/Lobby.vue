<template>
  <div class="space-y-6">
    
    <!-- Player List -->
    <div class="bg-gray-800 rounded-lg p-6 border border-gray-700">
      <h2 class="text-xl font-bold mb-4 flex items-center">
        <span class="bg-blue-500 w-2 h-8 mr-3 rounded"></span>
        Players
      </h2>
      <div class="grid grid-cols-2 md:grid-cols-3 gap-3">
        <div v-for="u in store.room!.users" :key="u.id" 
             class="flex items-center p-3 bg-gray-700 rounded-lg border border-gray-600">
             <div class="w-8 h-8 rounded-full bg-gradient-to-br from-blue-400 to-purple-500 flex items-center justify-center font-bold text-sm mr-3">
                 {{ u.name.charAt(0).toUpperCase() }}
             </div>
             <span>{{ u.name }}</span>
             <span v-if="u.id === store.room!.hostId" class="ml-auto text-xs bg-yellow-600 px-2 py-0.5 rounded text-white">HOST</span>
        </div>
      </div>
    </div>

    <!-- Questions -->
    <div class="bg-gray-800 rounded-lg p-6 border border-gray-700">
      <div class="flex justify-between items-center mb-4">
        <h2 class="text-xl font-bold flex items-center">
            <span class="bg-purple-500 w-2 h-8 mr-3 rounded"></span>
            Question Pool ({{ store.room!.questions.length }})
        </h2>
        <div v-if="canManageQuestions" class="flex space-x-2">
            <!-- Add Question Button/Input logic can go here or below -->
        </div>
      </div>

      <!-- Add Question -->
      <div v-if="canManageQuestions" class="flex space-x-2 mb-4">
          <input v-model="newQuestion" @keyup.enter="addQuestion" type="text" placeholder="Add a custom question..." 
                 class="flex-1 px-4 py-2 bg-gray-700 border border-gray-600 rounded-lg focus:ring-2 focus:ring-purple-500 outline-none" />
          <button @click="addQuestion" class="px-4 py-2 bg-purple-600 hover:bg-purple-700 rounded-lg font-bold">+</button>
      </div>

      <!-- Question List -->
      <div class="space-y-2 max-h-60 overflow-y-auto pr-2 custom-scrollbar">
          <div v-for="q in store.room!.questions" :key="q.id" class="flex justify-between items-center p-3 bg-gray-700 rounded-lg group">
              <span class="text-gray-300">{{ q.text }}</span>
              <button v-if="canManageQuestions" @click="removeQuestion(q.id)" 
                      class="text-red-400 opacity-0 group-hover:opacity-100 transition px-2">
                  &times;
              </button>
          </div>
          <div v-if="store.room!.questions.length === 0" class="text-center text-gray-500 italic py-4">
              No questions yet. Add some!
          </div>
      </div>
    </div>

    <!-- Settings (Host Only) -->
    <div v-if="store.isHost" class="bg-gray-800 rounded-lg p-6 border border-gray-700">
        <h2 class="text-xl font-bold mb-4 flex items-center">
            <span class="bg-gray-500 w-2 h-8 mr-3 rounded"></span>
            Settings
        </h2>
        <div class="flex items-center space-x-3">
            <input type="checkbox" :checked="store.room!.adminOnlyQuestions" @change="toggleSettings" id="adminOnly" class="w-5 h-5 rounded bg-gray-700 border-gray-600 text-purple-600 focus:ring-purple-500" />
            <label for="adminOnly" class="text-gray-300">Only Host can manage questions</label>
        </div>
    </div>

    <!-- Start Button -->
    <div v-if="store.isHost" class="pt-4">
        <button @click="startGame" 
                :disabled="store.room!.questions.length === 0"
                class="w-full py-4 bg-gradient-to-r from-blue-600 to-purple-600 hover:from-blue-700 hover:to-purple-700 disabled:opacity-50 disabled:cursor-not-allowed rounded-xl font-bold text-lg shadow-lg transition transform hover:scale-[1.02]">
            START GAME
        </button>
    </div>
    <div v-else class="text-center text-gray-400 animate-pulse pt-4">
        Waiting for host to start...
    </div>

  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useGameStore } from '../stores/game'

const store = useGameStore()
const newQuestion = ref('')

const canManageQuestions = computed(() => {
    return !store.room!.adminOnlyQuestions || store.isHost
})

function addQuestion() {
    if (!newQuestion.value.trim()) return
    store.sendAction('question/add', newQuestion.value.trim())
    newQuestion.value = ''
}

function removeQuestion(id: string) {
    store.sendAction('question/remove', id)
}

function toggleSettings(e: Event) {
    const target = e.target as HTMLInputElement
    store.sendAction('settings', target.checked.toString())
}

function startGame() {
    store.sendAction('start')
}
</script>

<style scoped>
.custom-scrollbar::-webkit-scrollbar {
  width: 6px;
}
.custom-scrollbar::-webkit-scrollbar-track {
  background: #374151; 
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  background: #4B5563; 
  border-radius: 3px;
}
</style>