<template>
  <div class="space-y-6">
    
    <!-- Player List -->
    <div class="bg-gray-800 rounded-lg p-6 border border-gray-700">
      <h2 class="text-xl font-bold mb-4 flex items-center">
        <span class="bg-blue-500 w-2 h-8 mr-3 rounded"></span>
        Players
      </h2>
      <div class="grid md:grid-cols-3 gap-3">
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
                  <div class="space-y-3 max-h-60 overflow-y-auto pr-2 custom-scrollbar">
                      <div v-if="store.room!.hideQuestions" class="text-center py-6 space-y-3 bg-gray-900/50 rounded-xl border border-gray-700">
                          <div class="text-4xl">🙈</div>
                          <p class="text-gray-400 italic">Questions are hidden for a surprise!</p>
                          <p class="text-sm font-bold text-blue-400">{{ store.room!.questions.length }} questions in pool</p>
                      </div>
                      <div v-else class="space-y-2">
                          <div v-for="q in store.room!.questions" :key="q.id" class="flex justify-between items-center p-4 bg-gray-700/50 rounded-lg border border-gray-600">
                              <span class="text-gray-200 text-sm md:text-base">{{ q.text }}</span>
                              <button v-if="store.isHost" @click="removeQuestion(q.id)" 
                                      class="ml-2 text-red-500 bg-red-900/20 p-2 rounded-lg hover:bg-red-900/40 transition flex-shrink-0">
                                  <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" viewBox="0 0 20 20" fill="currentColor">
                                    <path fill-rule="evenodd" d="M9 2a1 1 0 00-.894.553L7.382 4H4a1 1 0 000 2v10a2 2 0 002 2h8a2 2 0 002-2V6a1 1 0 100-2h-3.382l-.724-1.447A1 1 0 0011 2H9zM7 8a1 1 0 012 0v6a1 1 0 11-2 0V8zm5-1a1 1 0 00-1 1v6a1 1 0 102 0V8a1 1 0 00-1-1z" clip-rule="evenodd" />
                                  </svg>
                              </button>
                          </div>
                          <div v-if="store.room!.questions.length === 0" class="text-center text-gray-500 italic py-6">
                              No questions yet. Add some!
                          </div>
                      </div>
                  </div>          </div>
      
          <!-- Settings (Host Only) -->
          <div v-if="store.isHost" class="bg-gray-800 rounded-lg p-6 border border-gray-700">
              <h2 class="text-xl font-bold mb-4 flex items-center">
                  <span class="bg-gray-500 w-2 h-8 mr-3 rounded"></span>
                  Settings
              </h2>
              <div class="flex flex-col space-y-3">
                  <div class="flex items-center space-x-3">
                      <input type="checkbox" :checked="store.room!.adminOnlyQuestions" @change="toggleSettings" id="adminOnly" class="w-5 h-5 rounded bg-gray-700 border-gray-600 text-purple-600 focus:ring-purple-500" />
                      <label for="adminOnly" class="text-gray-300">Only Host can manage questions</label>
                  </div>
                  <div class="flex items-center space-x-3">
                      <input type="checkbox" :checked="store.room!.hideQuestions" @change="toggleSettings" id="hideQs" class="w-5 h-5 rounded bg-gray-700 border-gray-600 text-purple-600 focus:ring-purple-500" />
                      <label for="hideQs" class="text-gray-300">Blind Mode (Hide questions in lobby)</label>
                  </div>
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

function toggleSettings() {
    // We construct the payload based on current state of inputs
    // But since this is triggered by @change on one input, we need to grab the NEW state of that input
    // and the OLD state of the other. OR better: just read from the DOM or model?
    // Since we rely on store for values, store is "old" value until server update.
    // So let's pass the specific change.
    
    // Actually, simpler: Read the checkbox elements directly or assume event target.
    // Let's defer to a small timeout or just read document.getElementById? No, that's ugly.
    // Let's compute the intended next state.
    
    // It's cleaner to bind inputs to local refs and watch them?
    // Or just manually read the values from the event?
    
    // Let's use document.getElementById for simplicity in this setup since we didn't v-model to local state
    // (we bound :checked to store).
    
    const adminOnly = (document.getElementById('adminOnly') as HTMLInputElement).checked
    const hideQs = (document.getElementById('hideQs') as HTMLInputElement).checked
    
    store.sendAction('settings', `${adminOnly},${hideQs}`)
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
