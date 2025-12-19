import { defineStore } from 'pinia'
import { Client } from '@stomp/stompjs'
import { ref, computed } from 'vue'

interface User {
  id: string
  name: string
  score: number
}

interface Question {
  id: string
  text: string
  authorId: string
  isAsked: boolean
}

interface RoundInfo {
  currentQuestionId?: string
  answers: Record<string, string>
  votes: Record<string, string>
  selectedAnswerUserId?: string
  lynchedUserId?: string
}

interface Room {
  code: string
  hostId: string
  users: User[]
  questions: Question[]
  state: string
  currentRound: RoundInfo
  adminOnlyQuestions: boolean
  hideQuestions: boolean
}

export const useGameStore = defineStore('game', () => {
  const user = ref({ id: '', name: '', score: 0 })
  const room = ref<Room | null>(null)
  const isConnected = ref(false)
  const client = ref<Client | null>(null)

  const isHost = computed(() => room.value?.hostId === user.value.id)
  const gameState = computed(() => room.value?.state || 'LOBBY')

  function connect(roomCode: String) {
    if (client.value) {
        client.value.deactivate();
    }
    
    // Determine protocol: ws or wss based on current location
    const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const host = window.location.host; // e.g., localhost:8080
    
    // In dev, vite runs on 5173, backend on 8080. We need to proxy or point to 8080.
    // For now, let's assume relative path if built, or explicit localhost:8080 for dev.
    // Since we are running outside container, let's hardcode relative for built app or use explicit for dev.
    // But since we will use "buildFrontend" task in gradle, it serves from same port.
    // However, for dev mode (vite), we might need to point to localhost:8080.
    
    const brokerURL = `${protocol}://${host}/ws-game`
    console.log(`Attempting connection to: ${brokerURL}`)

    client.value = new Client({
      brokerURL: brokerURL,
      connectHeaders: {
        userId: user.value.id,
        roomCode: room.value?.code || ''
      },
      onConnect: () => {
        isConnected.value = true
        console.log('Connected to WebSocket')
        
        client.value?.subscribe(`/topic/room/${roomCode}`, (message) => {
          const body = JSON.parse(message.body)
          room.value = body
          
          // Update self score if present
          const me = body.users.find((u: any) => u.id === user.value.id)
          if (me) {
            user.value.score = me.score
          }
        })
      },
      onDisconnect: () => {
        isConnected.value = false
        console.log('Disconnected')
      }
    })

    client.value.activate()
  }

  function sendAction(action: string, payload: string = '') {
    if (!client.value || !isConnected.value || !room.value) return
    client.value.publish({
      destination: `/app/game/${room.value.code}/${action}`,
      body: JSON.stringify({ userId: user.value.id, payload })
    })
  }

  return {
    user,
    room,
    isConnected,
    isHost,
    gameState,
    connect,
    sendAction
  }
})
