package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiRetroApi
import com.example.audio.RetroAudioEngine
import com.example.data.GameRepository
import com.example.data.GeoQuestion
import com.example.data.HighScore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(application)
    private val TAG = "GameViewModel"

    // Game Screens
    enum class Screen {
        MENU, PLAYING, GAME_OVER, LEADERBOARDS
    }

    // Powerups
    enum class PowerUpType {
        FREEZE,        // ❄️ Pause timer for 5s
        FIFTY_FIFTY,   // ✨ Eliminate 2 wrong choices
        DOUBLE_POINTS  // ⚡ Double score for this question
    }

    // UI Navigation State
    var currentScreen by mutableStateOf(Screen.MENU)
        private set

    // Nickname / Profile Setup
    var nickname by mutableStateOf("ARC")
        private set

    // Game Session States
    var selectedRegion by mutableStateOf("GLOBAL")
        private set

    var currentQuestionIndex by mutableStateOf(0)
        private set

    var currentQuestion by mutableStateOf<GeoQuestion?>(null)
        private set

    var options by mutableStateOf<List<String>>(emptyList())
        private set

    var score by mutableStateOf(0)
        private set

    var lives by mutableStateOf(3)
        private set

    var comboStreak by mutableStateOf(0)
        private set

    var difficultyLevel by mutableStateOf(1)
        private set

    // Interactive Question States
    var timeRemaining by mutableStateOf(15) // Max 15 seconds per round
        private set

    var selectedOptionIndex by mutableStateOf<Int?>(null)
        private set

    var answerSettled by mutableStateOf(false)
        private set

    var isAnswerCorrect by mutableStateOf<Boolean?>(null)
        private set

    // Powerup Active Statuses (Used states)
    var usedPowerUps by mutableStateOf(setOf<PowerUpType>())
        private set

    // Current Question Powerup Application
    var isTimerFrozen by mutableStateOf(false)
        private set

    var freezeCountdown by mutableStateOf(0)
        private set

    var isDoublePointsActive by mutableStateOf(false)
        private set

    var disabledOptionIndices by mutableStateOf(setOf<Int>())
        private set

    // Final game stats
    var commentsGeotron by mutableStateOf("GEOTRON 9000: Loading challenger telemetry...")
        private set

    var isCommentsLoading by mutableStateOf(false)
        private set

    // High Scores State
    val highScores = repository.allHighScoreEntries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    // Sound toggle state
    var isMuted by mutableStateOf(false)
        private set

    var isQuitDialogOpen by mutableStateOf(false)

    var isScoreLogged by mutableStateOf(false)
        private set

    private var timerJob: Job? = null
    private var gameJob: Job? = null
    private var initJob: Job? = null
    private var questionList: List<GeoQuestion> = emptyList()

    init {
        isMuted = RetroAudioEngine.isMuted()
        // Auto seed questions on first launch and retrieve local high scores
        initJob = viewModelScope.launch {
            try {
                kotlinx.coroutines.withTimeout(3000) {
                    repository.checkAndSeedDatabase()
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Error seeding database in init", e)
            }
        }
    }

    fun updateNickname(newName: String) {
        val uppercaseName = newName.uppercase().trim()
        nickname = if (uppercaseName.length > 4) {
            uppercaseName.substring(0, 4)
        } else {
            uppercaseName
        }
    }

    fun selectRegionPack(region: String) {
        selectedRegion = region
    }

    fun toggleMute() {
        isMuted = RetroAudioEngine.toggleMute()
    }

    // Direct in-memory fallback questions in case Database is corrupt/unwritable/empty
    private fun getInMemoryFallbackQuestions(region: String): List<GeoQuestion> {
        val allSeeds = try {
            com.example.data.GameDatabase.getSeedQuestions()
        } catch (e: Exception) {
            emptyList()
        }
        return if (region == "GLOBAL") {
            allSeeds
        } else {
            allSeeds.filter { it.region == region }
        }
    }

    // Game Core Operations
    fun startGame() {
        gameJob?.cancel()
        currentScreen = Screen.PLAYING
        score = 0
        lives = 3
        comboStreak = 0
        difficultyLevel = 1
        currentQuestionIndex = 0
        usedPowerUps = emptySet()
        isScoreLogged = false
        isQuitDialogOpen = false
        resetPowerupStates()

        RetroAudioEngine.startMusic()

        // Fetch questions for selected region
        gameJob = viewModelScope.launch {
            try {
                kotlinx.coroutines.withTimeout(2000) {
                    initJob?.join()
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Timeout waiting for initJob during startGame", e)
            }
            val questions = try {
                val dbQuestions = kotlinx.coroutines.withTimeout(2500) {
                    repository.getQuestionsByRegionDirect(selectedRegion)
                }
                if (dbQuestions.isEmpty()) {
                    Log.w(TAG, "DB returned empty list for $selectedRegion, falling back to in-memory")
                    getInMemoryFallbackQuestions(selectedRegion)
                } else {
                    dbQuestions
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Error fetching questions for region $selectedRegion", e)
                getInMemoryFallbackQuestions(selectedRegion)
            }
            if (questions.isNotEmpty()) {
                questionList = questions.shuffled()
                loadNextQuestion()
            } else {
                Log.e(TAG, "No questions fetched for region: $selectedRegion")
                currentScreen = Screen.MENU
            }
        }
    }

    private fun loadNextQuestion() {
        if (currentQuestionIndex >= questionList.size || lives <= 0) {
            endGame()
            return
        }

        resetPowerupStates()
        selectedOptionIndex = null
        answerSettled = false
        isAnswerCorrect = null

        val question = questionList[currentQuestionIndex]
        val originalOptions = listOf(question.option0, question.option1, question.option2, question.option3)
        val originalCorrectText = originalOptions.getOrNull(question.correctAnswerIndex) ?: question.option0

        val shuffledOptions = originalOptions.shuffled()
        val newCorrectAnswerIndex = shuffledOptions.indexOf(originalCorrectText).coerceIn(0, 3)

        val shuffledQuestion = question.copy(
            option0 = shuffledOptions[0],
            option1 = shuffledOptions[1],
            option2 = shuffledOptions[2],
            option3 = shuffledOptions[3],
            correctAnswerIndex = newCorrectAnswerIndex
        )

        currentQuestion = shuffledQuestion
        options = shuffledOptions

        // Progressive difficulty level based on question progress
        difficultyLevel = when {
            currentQuestionIndex >= 8 -> 3 // Hard
            currentQuestionIndex >= 4 -> 2 // Medium
            else -> 1                      // Easy
        }

        // Set timed round duration based on progressive difficulty
        timeRemaining = when (difficultyLevel) {
            3 -> 10  // Hard: 10 seconds! Fast-paced!
            2 -> 12  // Medium: 12 seconds
            else -> 15 // Easy: 15 seconds
        }

        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (timeRemaining > 0 && !answerSettled) {
                delay(1000)
                if (isQuitDialogOpen) {
                    continue
                }
                if (isTimerFrozen) {
                    freezeCountdown--
                    if (freezeCountdown <= 0) {
                        isTimerFrozen = false
                    }
                } else {
                    timeRemaining--
                }

                // Tick-tock audio effect for final countdown
                if (timeRemaining in 1..3 && !isTimerFrozen && !answerSettled) {
                    RetroAudioEngine.playTick()
                }
            }

            if (timeRemaining == 0 && !answerSettled) {
                onAnswerTimeout()
            }
        }
    }

    // Timer expires
    private fun onAnswerTimeout() {
        selectedOptionIndex = null
        isAnswerCorrect = false
        answerSettled = true
        lives--
        comboStreak = 0 // Break combo

        RetroAudioEngine.playIncorrect()

        viewModelScope.launch {
            delay(2800) // Display correct answers & fun fact trivia briefly before continuation
            if (lives > 0) {
                currentQuestionIndex++
                loadNextQuestion()
            } else {
                endGame()
            }
        }
    }

    // Option tapped
    fun selectOption(index: Int) {
        if (answerSettled || disabledOptionIndices.contains(index)) return

        timerJob?.cancel()
        selectedOptionIndex = index
        answerSettled = true

        val correctIdx = currentQuestion?.correctAnswerIndex ?: -1
        val correct = index == correctIdx
        isAnswerCorrect = correct

        if (correct) {
            comboStreak++
            RetroAudioEngine.playCorrect()

            // Dynamic arcade scoring: base score * difficulty * time remaining modifier
            val base = 100 * difficultyLevel
            val streakMultiplier = 1.0f + (comboStreak * 0.1f).coerceAtMost(1.0f) // Max 2.0x streak multiplier
            var pointsEarned = (base * streakMultiplier).toInt()

            // Powerup DOUBLE score modifier
            if (isDoublePointsActive) {
                pointsEarned *= 2
            }

            // Reward time bonus points
            pointsEarned += timeRemaining * 10

            score += pointsEarned
        } else {
            comboStreak = 0 // Break streak
            lives--
            RetroAudioEngine.playIncorrect()
        }

        viewModelScope.launch {
            delay(3200) // Yield sufficient screen time for players to read the trivia fun fact
            if (lives > 0) {
                currentQuestionIndex++
                loadNextQuestion()
            } else {
                endGame()
            }
        }
    }

    // Trigger Arcade Power-ups
    fun usePowerUp(type: PowerUpType) {
        if (answerSettled || usedPowerUps.contains(type) || currentQuestion == null) return

        usedPowerUps = usedPowerUps + type

        when (type) {
            PowerUpType.FREEZE -> {
                isTimerFrozen = true
                freezeCountdown = 5 // Freezes countdown for 5 full seconds
                RetroAudioEngine.playFreeze()
            }
            PowerUpType.FIFTY_FIFTY -> {
                // Eliminate exactly two incorrect answers
                val correctIdx = currentQuestion!!.correctAnswerIndex
                val incorrectIndices = (0..3).filter { it != correctIdx }.shuffled()
                disabledOptionIndices = incorrectIndices.take(2).toSet()
                RetroAudioEngine.playPowerUp()
            }
            PowerUpType.DOUBLE_POINTS -> {
                isDoublePointsActive = true
                RetroAudioEngine.playPowerUp()
            }
        }
    }

    private fun resetPowerupStates() {
        isTimerFrozen = false
        freezeCountdown = 0
        isDoublePointsActive = false
        disabledOptionIndices = emptySet()
    }

    private fun endGame() {
        timerJob?.cancel()
        currentScreen = Screen.GAME_OVER
        RetroAudioEngine.stopMusic()
        RetroAudioEngine.playGameOver()
        isScoreLogged = false

        viewModelScope.launch {
            // Invoke Gemini API for legendary Geotron commentary
            fetchGeotronCommentary()
        }
    }

    fun logScoreDirectly(customNickname: String) {
        if (isScoreLogged) return
        val finalNickname = if (customNickname.isBlank()) "ARC" else customNickname.uppercase().take(4)
        val highScoreEntry = HighScore(
            nickname = finalNickname,
            score = score,
            region = selectedRegion,
            difficultyReached = difficultyLevel
        )
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withTimeout(2000) {
                    repository.insertHighScore(highScoreEntry)
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Error logging high score to DB", e)
            } finally {
                isScoreLogged = true
                RetroAudioEngine.playPowerUp()
            }
        }
    }

    fun submitHighScoreToGlobalLeaderboard() {
        // Mock global connection sync
        isCommentsLoading = true
        viewModelScope.launch {
            delay(1500)
            isCommentsLoading = false
            // Adds friendly update notification
            commentsGeotron = "GEOTRON 9000: Cloud pipeline secure. Syncing complete! $nickname's high score of $score points is broadcasted to the global arcade nodes! 🌐🚀"
        }
    }

    private suspend fun fetchGeotronCommentary() {
        isCommentsLoading = true
        commentsGeotron = "GEOTRON 9000: Loading challenger telemetry..."
        val nick = if (nickname.isBlank()) "ARC" else nickname
        
        try {
            val summary = GeminiRetroApi.getChallengerCommentary(nick, score, selectedRegion)
            commentsGeotron = summary
        } catch (e: Exception) {
            commentsGeotron = "GEOTRON 9000: Interface warning! Scored $score in $selectedRegion. Excellent fight!"
        } finally {
            isCommentsLoading = false
        }
    }

    fun exitToMenu() {
        timerJob?.cancel()
        RetroAudioEngine.stopMusic()
        currentScreen = Screen.MENU
    }

    fun viewLeaderboards() {
        currentScreen = Screen.LEADERBOARDS
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        RetroAudioEngine.stopMusic()
    }
}
