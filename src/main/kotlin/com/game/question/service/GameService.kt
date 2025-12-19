package com.game.question.service

import com.game.question.model.*
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

@Service
class GameService(private val template: SimpMessagingTemplate) {

    // key: roomCode
    private val rooms = ConcurrentHashMap<String, Room>()

    fun createRoom(hostName: String): Room {
        val code = generateRoomCode()
        val host = User(name = hostName)
        val room = Room(code = code, hostId = host.id)
        room.users.add(host)
        
        // Add default questions
        room.questions.add(Question(text = "What is your favorite food?", authorId = "system"))
        room.questions.add(Question(text = "If you could fly, where would you go first?", authorId = "system"))
        room.questions.add(Question(text = "What is the weirdest thing you have ever eaten?", authorId = "system"))

        rooms[code] = room
        return room
    }

    fun joinRoom(code: String, userName: String): Pair<Room, User> {
        val room = rooms[code] ?: throw IllegalArgumentException("Room not found")
        val user = User(name = userName)
        room.users.add(user)
        broadcastRoomUpdate(code)
        return Pair(room, user)
    }

    fun getRoom(code: String): Room? = rooms[code]

    fun updateSettings(code: String, userId: String, adminOnlyQuestions: Boolean) {
        val room = rooms[code] ?: return
        if (room.hostId != userId) return
        room.adminOnlyQuestions = adminOnlyQuestions
        broadcastRoomUpdate(code)
    }

    fun addQuestion(code: String, userId: String, text: String) {
        val room = rooms[code] ?: return
        if (room.adminOnlyQuestions && room.hostId != userId) return
        room.questions.add(Question(text = text, authorId = userId))
        broadcastRoomUpdate(code)
    }

    fun removeQuestion(code: String, userId: String, questionId: String) {
        val room = rooms[code] ?: return
        if (room.adminOnlyQuestions && room.hostId != userId) return
        room.questions.removeIf { it.id == questionId }
        broadcastRoomUpdate(code)
    }

    fun startGame(code: String, userId: String) {
        val room = rooms[code] ?: return
        if (room.hostId != userId) return
        if (room.questions.isEmpty()) return // Need at least one question

        nextRound(code)
    }

    fun nextRound(code: String) {
        val room = rooms[code] ?: return
        
        // Pick a random unasked question
        val availableQuestions = room.questions.filter { !it.isAsked }
        if (availableQuestions.isEmpty()) {
            // Reset if all asked? Or just end? Let's reset for now or notify.
            // For now, let's just pick any random if all asked, or reset all.
            room.questions.forEach { it.isAsked = false }
            // Recursion safety: if still empty (no questions at all), return
            if (room.questions.isEmpty()) return 
            nextRound(code)
            return
        }

        val question = availableQuestions.random()
        question.isAsked = true
        
        room.currentRound = RoundInfo(currentQuestionId = question.id)
        room.state = GameState.GUESS_ANSWER
        
        broadcastRoomUpdate(code)
    }
    
    fun submitAnswer(code: String, userId: String, answer: String) {
        val room = rooms[code] ?: return
        if (room.state != GameState.GUESS_ANSWER) return
        
        room.currentRound.answers[userId] = answer
        
        // If all users answered, move to Vote
        // (Assuming all users in room must answer. In a real app, might need a timer or 'ready' check)
        if (room.currentRound.answers.size == room.users.size) {
            // Pick one answer randomly to be the "Target"
            val randomUserId = room.currentRound.answers.keys.random()
            room.currentRound.selectedAnswerUserId = randomUserId
            room.state = GameState.GUESS_VOTE
        }
        
        broadcastRoomUpdate(code)
    }
    
    fun submitVote(code: String, userId: String, targetUserId: String) {
        val room = rooms[code] ?: return
        if (room.state != GameState.GUESS_VOTE) return
        
        // Cannot vote if you haven't answered (though everyone should have answered)
        // Also, maybe prevent voting for yourself? Or allow it as a bluff?
        // Let's allow voting for anyone for simplicity.
        
        room.currentRound.votes[userId] = targetUserId
        
        // If everyone (except maybe the target? or everyone including target?) voted
        // Let's say everyone votes.
        if (room.currentRound.votes.size == room.users.size) {
            calculateResults(room)
        } else {
             broadcastRoomUpdate(code)
        }
    }
    
    private fun calculateResults(room: Room) {
        room.state = GameState.GUESS_RESULT
        // Logic:
        // Target User (whose answer was shown)
        val targetId = room.currentRound.selectedAnswerUserId ?: return
        
        // Count votes for the target
        // We only care if people guessed the correct target.
        // Or do we show who voted for whom?
        // Game logic: "if the team won (they voted for the correct person) or if the person won (they didn't vote for him)."
        
        // Let's count how many people voted for the TRUE target
        val correctVotes = room.currentRound.votes.values.count { it == targetId }
        val totalVoters = room.currentRound.votes.size
        
        // Simple win condition: Majority guessed right? Or just > 0?
        // "Team wins if they voted for the correct person" implies a collective win.
        // Let's say if > 50% of OTHER players guessed right.
        
        // Calculate scores
        // If you are the target and < 50% guessed you, you get points?
        // If you are a guesser and you guessed right, you get points.
        
        room.users.forEach { user ->
            if (user.id == targetId) {
                // As target, you want to NOT be guessed.
                // If few people guessed you, you win.
                if (correctVotes <= (totalVoters / 2)) {
                    user.score += 5 // Target wins
                }
            } else {
                // As guesser, you want to guess target.
                val votedFor = room.currentRound.votes[user.id]
                if (votedFor == targetId) {
                    user.score += 2
                }
            }
        }
        
        broadcastRoomUpdate(room.code)
    }

    fun backToLobby(code: String) {
        val room = rooms[code] ?: return
        room.state = GameState.LOBBY
        room.currentRound = RoundInfo() // Reset round
        broadcastRoomUpdate(code)
    }

    fun removeUser(code: String, userId: String) {
        val room = rooms[code] ?: return
        room.users.removeIf { it.id == userId }
        
        if (room.users.isEmpty()) {
            rooms.remove(code)
        } else {
            if (room.hostId == userId) {
                room.hostId = room.users.first().id
            }
            broadcastRoomUpdate(code)
        }
    }

    private fun generateRoomCode(): String {
        val charPool = ('A'..'Z')
        return (1..5)
            .map { Random.nextInt(0, charPool.count()) }
            .map(charPool::elementAt)
            .joinToString("")
    }

    private fun broadcastRoomUpdate(roomCode: String) {
        val room = rooms[roomCode]
        if (room != null) {
            template.convertAndSend("/topic/room/$roomCode", room)
        }
    }
}
