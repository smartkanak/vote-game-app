package com.game.question.controller

import com.game.question.model.Room
import com.game.question.model.User
import com.game.question.service.GameService
import org.springframework.http.ResponseEntity
import org.springframework.messaging.handler.annotation.DestinationVariable
import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.web.bind.annotation.*

data class JoinResponse(val room: Room, val user: User)

@RestController
@RequestMapping("/api/game")
class GameHttpController(private val gameService: GameService) {

    @PostMapping("/create")
    fun createRoom(@RequestParam playerName: String, @RequestParam(defaultValue = "en") locale: String): JoinResponse {
        val room = gameService.createRoom(playerName, locale)
        return JoinResponse(room, room.users.first())
    }

    @PostMapping("/join")
    fun joinRoom(@RequestParam code: String, @RequestParam playerName: String): ResponseEntity<Any> {
        return try {
            val (room, user) = gameService.joinRoom(code.uppercase(), playerName)
            ResponseEntity.ok(JoinResponse(room, user))
        } catch (e: IllegalStateException) {
            ResponseEntity.status(409).body(e.message) // Conflict: Game in progress
        } catch (e: Exception) {
            ResponseEntity.badRequest().build()
        }
    }
}

@RestController
class GameSocketController(private val gameService: GameService) {

    data class ActionRequest(val userId: String, val payload: String = "")

    @MessageMapping("/game/{code}/settings")
    fun updateSettings(@DestinationVariable code: String, request: ActionRequest) {
        // payload: JSON "{ \"adminOnly\": true, \"hideQuestions\": false }"
        // Simple manual parsing or use ObjectMapper if available, but manual is quick for 2 fields
        // Let's assume the client sends a delimited string or simple JSON.
        // Let's rely on Jackson to parse Payload if we change ActionRequest.payload to a Map or Object.
        // But ActionRequest.payload is String.
        // Let's parse it manually for simplicity or expect "bool,bool"
        
        val parts = request.payload.split(",")
        if (parts.size >= 2) {
             val adminOnly = parts[0].toBoolean()
             val hide = parts[1].toBoolean()
             gameService.updateSettings(code, request.userId, adminOnly, hide)
        }
    }

    @MessageMapping("/game/{code}/question/add")
    fun addQuestion(@DestinationVariable code: String, request: ActionRequest) {
        gameService.addQuestion(code, request.userId, request.payload)
    }

    @MessageMapping("/game/{code}/question/remove")
    fun removeQuestion(@DestinationVariable code: String, request: ActionRequest) {
        gameService.removeQuestion(code, request.userId, request.payload) // payload is questionId
    }

    @MessageMapping("/game/{code}/start")
    fun startGame(@DestinationVariable code: String, request: ActionRequest) {
        gameService.startGame(code, request.userId)
    }

    @MessageMapping("/game/{code}/answer")
    fun submitAnswer(@DestinationVariable code: String, request: ActionRequest) {
        gameService.submitAnswer(code, request.userId, request.payload)
    }

    @MessageMapping("/game/{code}/vote")
    fun submitVote(@DestinationVariable code: String, request: ActionRequest) {
        gameService.submitVote(code, request.userId, request.payload) // payload is targetUserId
    }

    @MessageMapping("/game/{code}/sync")
    fun sync(@DestinationVariable code: String) {
        gameService.sync(code)
    }

    @MessageMapping("/game/{code}/next")
    fun nextRound(@DestinationVariable code: String) {
        // Any user can trigger next round or just admin? Let's say Admin or anyone for flow
        // For security, usually admin, but let's just trigger it.
        gameService.nextRound(code)
    }

    @MessageMapping("/game/{code}/skip")
    fun skipQuestion(@DestinationVariable code: String) {
        gameService.skipCurrentQuestion(code)
    }

    @MessageMapping("/game/{code}/lobby")
    fun backToLobby(@DestinationVariable code: String) {
        gameService.backToLobby(code)
    }
    
    // Disconnect logic is tricky with STOMP since we don't map SessionID to UserID easily without an interceptor.
    // For this prototype, we'll skip auto-leave on disconnect or handle it client-side (sending explicit leave).
    @MessageMapping("/game/{code}/leave")
    fun leaveRoom(@DestinationVariable code: String, request: ActionRequest) {
        gameService.removeUser(code, request.userId)
    }
}
