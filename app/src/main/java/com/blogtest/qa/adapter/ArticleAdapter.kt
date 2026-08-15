package com.blogtest.qa.adapter

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blogtest.qa.R
import com.blogtest.qa.data.Article

class ArticleAdapter(
    private val articles: List<Article>,
    private val onLikeClicked: (Article) -> Unit,
    private val onCommentSent: (Article, String) -> Unit,
    private val onInputTracked: () -> Unit
) : RecyclerView.Adapter<ArticleAdapter.ArticleViewHolder>() {

    inner class ArticleViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvArticleTitle)
        val tvDate: TextView = itemView.findViewById(R.id.tvArticleDate)
        val tvSnippet: TextView = itemView.findViewById(R.id.tvArticleSnippet)
        val btnLike: Button = itemView.findViewById(R.id.btnLike)
        val btnComment: Button = itemView.findViewById(R.id.btnComment)
        val llCommentSection: LinearLayout = itemView.findViewById(R.id.llCommentSection)
        val etComment: EditText = itemView.findViewById(R.id.etComment)
        val btnSendComment: Button = itemView.findViewById(R.id.btnSendComment)

        fun bind(article: Article) {
            tvTitle.text = article.title
            tvDate.text = article.date
            tvSnippet.text = article.snippet
            btnLike.text = "J'aime (${article.likes})"
            
            btnLike.setOnClickListener {
                onLikeClicked(article)
                btnLike.text = "J'aime (${article.likes})"
            }

            btnComment.setOnClickListener {
                llCommentSection.visibility = if (llCommentSection.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }

            etComment.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    onInputTracked()
                }
                override fun afterTextChanged(s: Editable?) {}
            })

            btnSendComment.setOnClickListener {
                val text = etComment.text.toString()
                if (text.isNotEmpty()) {
                    onCommentSent(article, text)
                    etComment.text.clear()
                    llCommentSection.visibility = View.GONE
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArticleViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_article, parent, false)
        return ArticleViewHolder(view)
    }

    override fun onBindViewHolder(holder: ArticleViewHolder, position: Int) {
        holder.bind(articles[position])
    }

    override fun getItemCount() = articles.size
}
