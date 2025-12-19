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
    fun createRoom(@RequestParam playerName: String): JoinResponse {
        val room = gameService.createRoom(playerName)
        return JoinResponse(room, room.users.first())
    }

    @PostMapping("/join")
    fun joinRoom(@RequestParam code: String, @RequestParam playerName: String): ResponseEntity<JoinResponse> {
        return try {
            val (room, user) = gameService.joinRoom(code.uppercase(), playerName)
            ResponseEntity.ok(JoinResponse(room, user))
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
        // payload: "true" or "false" for adminOnlyQuestions
        gameService.updateSettings(code, request.userId, request.payload.toBoolean())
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

    @MessageMapping("/game/{code}/next")
    fun nextRound(@DestinationVariable code: String) {
        // Any user can trigger next round or just admin? Let's say Admin or anyone for flow
        // For security, usually admin, but let's just trigger it.
        gameService.nextRound(code)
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
