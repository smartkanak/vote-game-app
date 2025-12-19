package com.game.question.listener

import com.game.question.service.GameService
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.messaging.simp.stomp.StompHeaderAccessor
import org.springframework.stereotype.Component
import org.springframework.web.socket.messaging.SessionConnectEvent
import org.springframework.web.socket.messaging.SessionDisconnectEvent
import java.util.concurrent.ConcurrentHashMap

@Component
class WebSocketEventListener(private val gameService: GameService) {

    private val logger = LoggerFactory.getLogger(WebSocketEventListener::class.java)
    
    // Map sessionId -> Pair(userId, roomCode)
    private val sessionMap = ConcurrentHashMap<String, Pair<String, String>>()

    @EventListener
    fun handleSessionConnect(event: SessionConnectEvent) {
        val headers = StompHeaderAccessor.wrap(event.message)
        val sessionId = headers.sessionId ?: return
        
        // Extract headers sent by client
        val userIdList = headers.getNativeHeader("userId")
        val roomCodeList = headers.getNativeHeader("roomCode")
        
        if (!userIdList.isNullOrEmpty() && !roomCodeList.isNullOrEmpty()) {
            val userId = userIdList[0]
            val roomCode = roomCodeList[0]
            
            sessionMap[sessionId] = Pair(userId, roomCode)
            logger.info("New session: $sessionId for User: $userId in Room: $roomCode")
        }
    }

    @EventListener
    fun handleSessionDisconnect(event: SessionDisconnectEvent) {
        val headers = StompHeaderAccessor.wrap(event.message)
        val sessionId = headers.sessionId ?: return
        
        val userInfo = sessionMap.remove(sessionId)
        if (userInfo != null) {
            val (userId, roomCode) = userInfo
            logger.info("Session Disconnected: $sessionId. Removing User: $userId from Room: $roomCode")
            
            // Execute removal logic
            gameService.removeUser(roomCode, userId)
        }
    }
}