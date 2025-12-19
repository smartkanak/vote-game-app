package com.game.question.model

import java.util.UUID

data class User(
    val id: String = UUID.randomUUID().toString(),
    var name: String,
    var score: Int = 0,
    var isReady: Boolean = false
)

data class Question(
    val id: String = UUID.randomUUID().toString(),
    var text: String,
    val authorId: String,
    var isAsked: Boolean = false
)

enum class GameState {
    LOBBY,
    GUESS_ANSWER,
    GUESS_VOTE,
    GUESS_RESULT,
    RANK_MODE // Future use
}

data class RoundInfo(
    var currentQuestionId: String? = null,
    val answers: MutableMap<String, String> = mutableMapOf(), // UserId -> Answer Text
    val votes: MutableMap<String, String> = mutableMapOf(),   // VoterId -> Target UserId (who they think answered)
    var selectedAnswerUserId: String? = null, // The user whose answer was picked to be guessed
    var lynchedUserId: String? = null
)

data class Room(
    val code: String,
    var hostId: String,
    val users: MutableList<User> = mutableListOf(),
    val questions: MutableList<Question> = mutableListOf(),
    var state: GameState = GameState.LOBBY,
    var currentRound: RoundInfo = RoundInfo(),
    var adminOnlyQuestions: Boolean = false,
    var hideQuestions: Boolean = false
)
