import { defineStore } from 'pinia'
import { Client } from '@stomp/stompjs'
import { ref, computed } from 'vue'
import { useUiStore } from './ui'
import router from '../router'
import i18n from '../i18n'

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
  const ui = useUiStore()

  const isHost = computed(() => room.value?.hostId === user.value.id)
  const gameState = computed(() => room.value?.state || 'LOBBY')

  function connect(roomCode: String) {
    if (client.value) {
        client.value.deactivate();
    }
    
    // Determine protocol: ws or wss based on current location
    const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const host = window.location.host; // e.g., localhost:8080
    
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
          
          // Check if I am still in the user list. If not, I was kicked/disconnected.
          const me = body.users.find((u: any) => u.id === user.value.id)
          if (!me) {
             client.value?.deactivate()
             isConnected.value = false
             
             // Capture code before clearing
             const currentCode = room.value?.code
             room.value = null 
             
             const t = i18n.global.t
             ui.showAlert(
                t('alerts.inactivityKick'), 
                t('alerts.disconnected'), 
                'error',
                () => { 
                    router.replace({ path: '/', query: { code: currentCode } }) 
                }
             )
             return
          }

          room.value = body
          user.value.score = me.score
        })

        // Immediate Sync Request
        sendAction('sync')
      },
      onDisconnect: () => {
        isConnected.value = false
        console.log('Disconnected')
      }
    })

    client.value.activate()

    // Add Visibility Listener to sync when coming back to tab
    document.addEventListener('visibilitychange', () => {
        if (document.visibilityState === 'visible' && isConnected.value) {
            console.log('App visible, syncing...')
            sendAction('sync')
        }
    })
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
