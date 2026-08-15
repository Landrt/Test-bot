package com.blogtest.qa

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.blogtest.qa.data.Article
import com.blogtest.qa.data.EventType
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class BlogViewModel(application: Application) : AndroidViewModel(application) {

    private val analyzer = InteractionAnalyzer()
    private val sessionManager = SessionManager(application, analyzer)

    private val _articles = MutableLiveData<List<Article>>()
    val articles: LiveData<List<Article>> = _articles

    private val _timeText = MutableLiveData<String>()
    val timeText: LiveData<String> = _timeText
    
    private val _scoreText = MutableLiveData<String>()
    val scoreText: LiveData<String> = _scoreText
    
    private val _reportReady = MutableLiveData<File?>()
    val reportReady: LiveData<File?> = _reportReady

    init {
        loadArticles()
        startSessionTimer()
    }

    private fun loadArticles() {
        val list = mutableListOf<Article>()
        for (i in 1..5) {
            list.add(
                Article(
                    id = i,
                    title = "Article Fictif QA #$i",
                    snippet = "Ceci est un extrait de l'article $i utilisé pour tester l'interface utilisateur et analyser les comportements internes.",
                    date = "2023-10-0$i"
                )
            )
        }
        _articles.value = list
    }

    private fun startSessionTimer() {
        sessionManager.startSession()
        viewModelScope.launch {
            while (isActive) {
                if (sessionManager.isSessionExpired()) {
                    generateReport()
                    sessionManager.startSession()
                } else {
                    val seconds = sessionManager.getElapsedTimeSeconds()
                    val m = seconds / 60
                    val s = seconds % 60
                    _timeText.postValue(String.format("Session: %d | Temps: %02d:%02d", sessionManager.sessionId, m, s))
                    updateScoreDisplay()
                }
                delay(1000)
            }
        }
    }

    fun recordAction(type: EventType, target: String) {
        analyzer.recordEvent(type, target)
        updateScoreDisplay()
    }

    fun likeArticle(article: Article) {
        val currentList = _articles.value?.toMutableList() ?: return
        val index = currentList.indexOfFirst { it.id == article.id }
        if (index != -1) {
            currentList[index] = article.copy(likes = article.likes + 1)
            _articles.value = currentList
            recordAction(EventType.CLICK, "Like_Article_${article.id}")
        }
    }

    fun addComment(article: Article, text: String) {
        val currentList = _articles.value?.toMutableList() ?: return
        val index = currentList.indexOfFirst { it.id == article.id }
        if (index != -1) {
            currentList[index] = article.copy(commentsCount = article.commentsCount + 1)
            _articles.value = currentList
            recordAction(EventType.CLICK, "SendComment_Article_${article.id}")
        }
    }
    
    private fun updateScoreDisplay() {
        val score = analyzer.calculateVariabilityScore()
        val category = when(score) {
            in 0..29 -> "Très répétitif"
            in 30..69 -> "Mixte"
            else -> "Varié"
        }
        _scoreText.postValue("Score: $score ($category)")
    }

    fun simulateRepetitiveActions() {
        viewModelScope.launch {
            for (i in 1..8) {
                recordAction(EventType.SIMULATED, "Like_Article_1")
                delay(100)
            }
            updateScoreDisplay()
        }
    }

    fun simulateVariedActions() {
        viewModelScope.launch {
            recordAction(EventType.SIMULATED, "Scroll_Down")
            delay(400)
            recordAction(EventType.SIMULATED, "Like_Article_2")
            delay(1200)
            recordAction(EventType.SIMULATED, "Input_Comment")
            delay(700)
            recordAction(EventType.SIMULATED, "SendComment_Article_2")
            delay(500)
            recordAction(EventType.SIMULATED, "Scroll_Up")
            updateScoreDisplay()
        }
    }

    fun resetMetrics() {
        loadArticles()
        sessionManager.startSession()
        updateScoreDisplay()
    }

    fun generateReport() {
        val reportFile = sessionManager.generateReport()
        _reportReady.postValue(reportFile)
    }
    
    fun reportHandled() {
        _reportReady.postValue(null)
    }
}
