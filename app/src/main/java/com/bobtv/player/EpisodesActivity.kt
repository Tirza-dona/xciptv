package com.bobtv.player

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class EpisodesActivity : AppCompatActivity() {
    private lateinit var session: Session

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val s = SessionStore.load(this)
        if (s == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        session = s
        setContentView(R.layout.activity_episodes)

        val seriesId = intent.getStringExtra("series_id") ?: ""
        val title = intent.getStringExtra("title") ?: "Série"
        val poster = intent.getStringExtra("poster") ?: ""

        findViewById<TextView>(R.id.epTitle).text = title
        ImageLoader.load(findViewById<ImageView>(R.id.epPoster), poster)
        val status = findViewById<TextView>(R.id.epStatus)
        val progress = findViewById<ProgressBar>(R.id.epProgress)
        val list = findViewById<RecyclerView>(R.id.epList)
        list.layoutManager = LinearLayoutManager(this)

        Thread {
            try {
                val eps = Xtream.episodes(session, seriesId)
                runOnUiThread {
                    progress.visibility = View.GONE
                    if (eps.isEmpty()) {
                        status.text = "Nenhum episódio encontrado."
                        return@runOnUiThread
                    }
                    status.text = "${eps.size} episódios"
                    list.adapter = EpisodeAdapter(eps) { ep ->
                        val i = Intent(this, PlayerActivity::class.java)
                        i.putExtra("url", Xtream.seriesEpisodeUrl(session, ep))
                        i.putExtra("title", "$title • T${ep.season} E${ep.number}")
                        startActivity(i)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progress.visibility = View.GONE
                    status.text = "Erro ao carregar: ${e.message}"
                }
            }
        }.start()
    }

    private class EpisodeAdapter(
        private val data: List<Episode>,
        private val onClick: (Episode) -> Unit
    ) : RecyclerView.Adapter<EpisodeAdapter.VH>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_episode, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = data.size

        override fun onBindViewHolder(h: VH, pos: Int) {
            val ep = data[pos]
            (h.itemView as TextView).text = "T${ep.season} • E${ep.number} — ${ep.title}"
            h.itemView.setOnClickListener { onClick(ep) }
        }

        class VH(v: View) : RecyclerView.ViewHolder(v)
    }
}
