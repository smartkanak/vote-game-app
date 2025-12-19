<template>
  <div class="space-y-6">
    
    <!-- Header / Scoreboard -->
    <div class="flex space-x-2 overflow-x-auto pb-2 custom-scrollbar">
        <div v-for="u in sortedUsers" :key="u.id" 
             class="flex-shrink-0 flex flex-col items-center bg-gray-800 p-2 rounded-lg min-w-[4rem] border border-gray-700">
             <div class="text-xs font-bold truncate w-full text-center">{{ u.name }}</div>
             <div class="text-blue-400 font-bold">{{ u.score }}</div>
        </div>
    </div>

    <!-- 1. ANSWER PHASE -->
    <div v-if="gameState === 'GUESS_ANSWER'" class="bg-gray-800 rounded-lg p-6 border border-gray-700 text-center space-y-6">
        <h2 class="text-gray-400 text-sm uppercase tracking-widest">Question</h2>
        <p class="text-2xl font-bold text-white">{{ currentQuestion?.text }}</p>
        
        <div v-if="!hasAnswered">
            <textarea v-model="myAnswer" rows="3" placeholder="Type your answer here..." 
                      class="w-full mt-4 bg-gray-700 border border-gray-600 rounded-lg p-4 text-white focus:ring-2 focus:ring-blue-500 outline-none"></textarea>
            <button @click="submitAnswer" :disabled="!myAnswer.trim()"
                    class="w-full mt-4 py-3 bg-blue-600 hover:bg-blue-700 rounded-lg font-bold transition disabled:opacity-50">
                Submit Answer
            </button>
        </div>
        <div v-else class="py-8 animate-pulse text-gray-400">
            Waiting for other players to answer...
        </div>
    </div>

    <!-- 2. VOTE PHASE -->
    <div v-else-if="gameState === 'GUESS_VOTE'" class="bg-gray-800 rounded-lg p-6 border border-gray-700 text-center space-y-6">
        <h2 class="text-gray-400 text-sm uppercase tracking-widest">Who said this?</h2>
        <div class="bg-gray-700 p-6 rounded-xl relative">
            <span class="text-4xl absolute top-2 left-4 text-gray-600">"</span>
            <p class="text-2xl font-bold text-white italic px-4">{{ selectedAnswer }}</p>
            <span class="text-4xl absolute bottom-[-10px] right-4 text-gray-600">"</span>
        </div>

        <div v-if="!hasVoted" class="grid grid-cols-2 gap-3 mt-4">
            <button v-for="u in otherUsers" :key="u.id" @click="submitVote(u.id)"
                    class="p-4 bg-gray-700 hover:bg-gray-600 border border-gray-600 rounded-lg font-bold transition">
                {{ u.name }}
            </button>
        </div>
        <div v-else class="py-8 animate-pulse text-gray-400">
            Waiting for votes...
        </div>
    </div>

    <!-- 3. RESULT PHASE -->
    <div v-else-if="gameState === 'GUESS_RESULT'" class="bg-gray-800 rounded-lg p-6 border border-gray-700 text-center space-y-6">
         <h2 class="text-gray-400 text-sm uppercase tracking-widest">Results</h2>
         
         <div class="bg-gray-700 p-4 rounded-xl">
             <p class="text-gray-400 text-sm mb-1">The answer was</p>
             <p class="text-xl italic font-bold mb-4">"{{ selectedAnswer }}"</p>
             <p class="text-gray-400 text-sm mb-1">Written by</p>
             <div class="text-3xl font-bold text-transparent bg-clip-text bg-gradient-to-r from-blue-400 to-purple-500">
                 {{ authorName }}
             </div>
         </div>

         <!-- Did I win? -->
         <div class="p-4 rounded-lg bg-gray-900 border border-gray-700">
             <div v-if="amIAuthor">
                 <p class="text-lg">You wrote this!</p>
                 <p class="text-sm text-gray-400">Did you fool them?</p>
             </div>
             <div v-else>
                 <p class="text-lg" :class="didIGuessRight ? 'text-green-400' : 'text-red-400'">
                     {{ didIGuessRight ? 'You guessed correctly! (+2)' : 'You guessed wrong.' }}
                 </p>
             </div>
         </div>

         <!-- Controls -->
         <div v-if="store.isHost" class="flex flex-col space-y-3 pt-4">
             <button @click="nextRound" class="w-full py-3 bg-green-600 hover:bg-green-700 rounded-lg font-bold">
                 Next Round
             </button>
             <button @click="toLobby" class="w-full py-3 bg-gray-700 hover:bg-gray-600 rounded-lg font-bold">
                 Back to Lobby
             </button>
         </div>
         <div v-else class="text-gray-400 animate-pulse">
             Waiting for host...
         </div>
    </div>

  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useGameStore } from '../stores/game'

const store = useGameStore()
const myAnswer = ref('')

const sortedUsers = computed(() => {
    return [...store.room!.users].sort((a, b) => b.score - a.score)
})

const gameState = computed(() => store.room!.state)

const currentQuestion = computed(() => {
    const qId = store.room!.currentRound?.currentQuestionId
    return store.room!.questions.find((q: any) => q.id === qId)
})

const hasAnswered = computed(() => {
    return !!store.room!.currentRound.answers[store.user.id]
})

const selectedAnswer = computed(() => {
    const targetId = store.room!.currentRound.selectedAnswerUserId
    return targetId ? (store.room!.currentRound.answers[targetId] || '') : ''
})

const hasVoted = computed(() => {
    return !!store.room!.currentRound.votes[store.user.id]
})

const otherUsers = computed(() => {
    return store.room!.users.filter((u: any) => u.id !== store.user.id)
})

// Result Helpers
const authorId = computed(() => store.room!.currentRound.selectedAnswerUserId)
const authorName = computed(() => store.room!.users.find((u: any) => u.id === authorId.value)?.name || 'Unknown')
const amIAuthor = computed(() => authorId.value === store.user.id)
const didIGuessRight = computed(() => {
    const myVote = store.room!.currentRound.votes[store.user.id]
    return myVote === authorId.value
})

function submitAnswer() {
    store.sendAction('answer', myAnswer.value)
    myAnswer.value = ''
}

function submitVote(targetId: string) {
    store.sendAction('vote', targetId)
}

function nextRound() {
    store.sendAction('next')
}

function toLobby() {
    store.sendAction('lobby')
}
</script>

<style scoped>
.custom-scrollbar::-webkit-scrollbar {
  height: 4px;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  background: #4B5563; 
  border-radius: 2px;
}
</style>