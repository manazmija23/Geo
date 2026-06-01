package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class GameRepository(context: Context) {
    private val db = GameDatabase.getDatabase(context)
    private val geoQuestionDao = db.geoQuestionDao()
    private val highScoreDao = db.highScoreDao()

    val allHighScoreEntries: Flow<List<HighScore>> = highScoreDao.getTopScores()

    fun getQuestionsByRegion(region: String): Flow<List<GeoQuestion>> {
        return if (region == "GLOBAL") {
            geoQuestionDao.getAllQuestions()
        } else {
            geoQuestionDao.getQuestionsByRegion(region)
        }
    }

    suspend fun getQuestionsByRegionDirect(region: String): List<GeoQuestion> {
        return if (region == "GLOBAL") {
            geoQuestionDao.getAllQuestionsDirect()
        } else {
            geoQuestionDao.getQuestionsByRegionDirect(region)
        }
    }

    fun getTopScoresByRegion(region: String): Flow<List<HighScore>> {
        return highScoreDao.getTopScoresByRegion(region)
    }

    suspend fun insertHighScore(score: HighScore) {
        highScoreDao.insertScore(score)
    }

    // Auto-seed data on first compile/launch if empty or if database has fewer questions than latest seed pool
    suspend fun checkAndSeedDatabase() {
        val count = geoQuestionDao.getQuestionCount()
        val defaultQuestions = GameDatabase.getSeedQuestions()
        if (count < defaultQuestions.size) {
            geoQuestionDao.insertQuestions(defaultQuestions)
        }

        // Seed default high scores if high_scores table is empty
        val scoreCount = highScoreDao.getHighScoreCount()
        if (scoreCount == 0) {
            val mockScores = listOf(
                HighScore(nickname = "MAX", score = 3800, region = "GLOBAL", difficultyReached = 3, timestamp = 1716952800000),
                HighScore(nickname = "GEO", score = 2500, region = "EUROPE", difficultyReached = 2, timestamp = 1716952810000),
                HighScore(nickname = "NEO", score = 1800, region = "ASIA", difficultyReached = 2, timestamp = 1716952820000),
                HighScore(nickname = "ARC", score = 1200, region = "AMERICAS", difficultyReached = 1, timestamp = 1716952830000),
                HighScore(nickname = "PCT", score = 800, region = "AFRICA", difficultyReached = 1, timestamp = 1716952840000)
            )
            for (s in mockScores) {
                highScoreDao.insertScore(s)
            }
        }
    }

    // Direct insert function for future online / dynamic question generation
    suspend fun addQuestions(questions: List<GeoQuestion>) {
        geoQuestionDao.insertQuestions(questions)
    }
}
