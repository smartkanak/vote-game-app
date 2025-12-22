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

    private val defaultQuestionsEn = listOf(
        "What is your favorite food?",
        "If you could fly, where would you go first?",
        "What is the weirdest thing you have ever eaten?",
        "What would you do with a million dollars?",
        "What is your hidden talent?",
        "Which movie could you watch over and over again?",
        "If you were an animal, what would you be?",
        "What is your favorite childhood memory?",
        "What is the best gift you have ever received?",
        "If you could have dinner with anyone, who would it be?",
        "What is your biggest fear?",
        "What makes you laugh the most?"
    )

    private val defaultQuestionsDe = listOf(
        "Was ist dein Lieblingsessen?",
        "Wenn du fliegen könntest, wohin würdest du zuerst fliegen?",
        "Was ist das Seltsamste, das du je gegessen hast?",
        "Was würdest du mit einer Million Euro machen?",
        "Was ist dein verstecktes Talent?",
        "Welchen Film könntest du immer wieder schauen?",
        "Wenn du ein Tier wärst, welches wärst du?",
        "Was ist deine schönste Kindheitserinnerung?",
        "Was ist das beste Geschenk, das du je erhalten hast?",
        "Mit wem würdest du gerne einmal zu Abend essen?",
        "Was ist deine größte Angst?",
        "Was bringt dich am meisten zum Lachen?"
    )

    fun createRoom(hostName: String, locale: String = "en"): Room {
        val code = generateRoomCode()
        val host = User(name = hostName)
        val room = Room(code = code, hostId = host.id)
        room.users.add(host)
        
        // Pick 3 random questions based on locale
        val lang = if (locale.startsWith("de", ignoreCase = true)) "de" else "en"
        val pool = if (lang == "de") defaultQuestionsDe else defaultQuestionsEn
        
        val selectedQuestions = pool.shuffled().take(3)
        selectedQuestions.forEach { text ->
            room.questions.add(Question(text = text, authorId = "system"))
        }

        rooms[code] = room
        return room
    }

    fun joinRoom(code: String, userName: String): Pair<Room, User> {
        val room = rooms[code] ?: throw IllegalArgumentException("Room not found")
        
        if (room.state != GameState.LOBBY) {
            throw IllegalStateException("Game already in progress")
        }
        
        val user = User(name = userName)
        room.users.add(user)
        broadcastRoomUpdate(code)
        return Pair(room, user)
    }

    fun getRoom(code: String): Room? = rooms[code]

    fun updateSettings(code: String, userId: String, adminOnlyQuestions: Boolean, hideQuestions: Boolean) {
        val room = rooms[code] ?: return
        if (room.hostId != userId) return
        room.adminOnlyQuestions = adminOnlyQuestions
        room.hideQuestions = hideQuestions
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

    fun skipCurrentQuestion(code: String) {
        val room = rooms[code] ?: return
        // Reset current question's isAsked status so it can be used again
        val currentQId = room.currentRound.currentQuestionId
        if (currentQId != null) {
            room.questions.find { it.id == currentQId }?.isAsked = false
        }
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
        
        val targetId = room.currentRound.selectedAnswerUserId ?: return
        
        // Count votes per candidate
        val voteCounts = room.currentRound.votes.values.groupingBy { it }.eachCount()
        
        // Find the candidate(s) with the most votes
        val maxVotes = voteCounts.values.maxOrNull() ?: 0
        val candidatesWithMaxVotes = voteCounts.filterValues { it == maxVotes }.keys
        
        // Determine who gets "lynched"
        // If tie, pick random from max voters? Or nobody? 
        // "The person with the most votes gets only 'lynched'" implies one person.
        // Let's resolve tie randomly to ensure game flow.
        val lynchedUserId = candidatesWithMaxVotes.randomOrNull()
        room.currentRound.lynchedUserId = lynchedUserId
        
        val teamWins = lynchedUserId == targetId
        
        // Scoring
        if (teamWins) {
            // Team wins: Everyone except the target (author) gets points.
            // Target gets 0 (or could get negative, but 0 is standard).
            room.users.forEach { user ->
                if (user.id != targetId) {
                    user.score += 3 // Team points
                }
            }
        } else {
            // Target (Author) wins: managed to defend themselves.
            room.users.forEach { user ->
                if (user.id == targetId) {
                    user.score += 10 // Author big win
                }
            }
        }
        
        broadcastRoomUpdate(room.code)
    }

    fun sync(code: String) {
        val room = rooms[code]
        if (room != null) {
            broadcastRoomUpdate(code)
        } else {
            // Optional: Send a message indicating room is gone, 
            // but for now we rely on the fact that if room is gone, 
            // the user will likely have other connection issues or we can implement explicit 'Room Closed' later.
            // If the user was the one who left and room is empty, it's deleted. 
            // If they come back, they won't get an update, so they might stay on the screen until they try an action?
            // Better: Send a specific "Room Deleted" message if possible, but let's stick to simple sync for active rooms first.
            // If room is found, we broadcast. 
        }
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
