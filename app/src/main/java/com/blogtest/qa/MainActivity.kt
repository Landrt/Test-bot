package com.blogtest.qa

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.blogtest.qa.adapter.ArticleAdapter
import com.blogtest.qa.data.EventType

class MainActivity : AppCompatActivity() {

    private val viewModel: BlogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tvSessionInfo = findViewById<TextView>(R.id.tvSessionInfo)
        val tvScore = findViewById<TextView>(R.id.tvScore)
        val rvArticles = findViewById<RecyclerView>(R.id.rvArticles)
        val btnSimulateRepetitive = findViewById<Button>(R.id.btnSimulateRepetitive)
        val btnSimulateVaried = findViewById<Button>(R.id.btnSimulateVaried)
        val btnReset = findViewById<Button>(R.id.btnReset)
        val btnExport = findViewById<Button>(R.id.btnExport)

        rvArticles.layoutManager = LinearLayoutManager(this)
        rvArticles.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    viewModel.recordAction(EventType.SCROLL, "RecyclerView")
                }
            }
        })

        viewModel.articles.observe(this) { articles ->
            rvArticles.adapter = ArticleAdapter(
                articles = articles,
                onLikeClicked = { article -> viewModel.likeArticle(article) },
                onCommentSent = { article, text -> viewModel.addComment(article, text) },
                onInputTracked = { viewModel.recordAction(EventType.INPUT, "EditText") }
            )
        }

        viewModel.timeText.observe(this) { timeString ->
            tvSessionInfo.text = timeString
        }
        
        viewModel.scoreText.observe(this) { scoreString ->
            tvScore.text = scoreString
        }

        viewModel.reportReady.observe(this) { file ->
            file?.let {
                val uri = FileProvider.getUriForFile(this, "${applicationId}.fileprovider", it)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/markdown"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(intent, "Partager le rapport QA"))
                viewModel.reportHandled()
            }
        }

        btnSimulateRepetitive.setOnClickListener {
            viewModel.recordAction(EventType.CLICK, "Button_Simulate_Repetitive")
            viewModel.simulateRepetitiveActions()
        }

        btnSimulateVaried.setOnClickListener {
            viewModel.recordAction(EventType.CLICK, "Button_Simulate_Varied")
            viewModel.simulateVariedActions()
        }

        btnReset.setOnClickListener {
            viewModel.recordAction(EventType.CLICK, "Button_Reset")
            viewModel.resetMetrics()
        }

        btnExport.setOnClickListener {
            viewModel.recordAction(EventType.CLICK, "Button_Export")
            viewModel.generateReport()
        }
    }
}
