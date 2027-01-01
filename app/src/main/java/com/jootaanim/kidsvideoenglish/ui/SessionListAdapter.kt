package com.jootaanim.kidsvideoenglish.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.jootaanim.kidsvideoenglish.R
import com.jootaanim.kidsvideoenglish.data.SessionRecord
import com.jootaanim.kidsvideoenglish.databinding.ItemSessionBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** List of saved sessions in the Review tab. */
class SessionListAdapter(
    private val labelProvider: (SessionRecord) -> String,
    private val metaProvider: (SessionRecord) -> String,
    private val onOpen: (SessionRecord) -> Unit,
    private val onDelete: (SessionRecord) -> Unit
) : RecyclerView.Adapter<SessionListAdapter.Holder>() {

    private val items = mutableListOf<SessionRecord>()
    private val dateFormat = SimpleDateFormat("M월 d일 HH:mm", Locale.getDefault())

    fun submit(list: List<SessionRecord>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemSessionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class Holder(private val binding: ItemSessionBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(session: SessionRecord) {
            binding.tvSessionTitle.text = labelProvider(session)
            binding.tvSessionDate.text = dateFormat.format(Date(session.endedAt))
            binding.tvSessionMeta.text = metaProvider(session)
            binding.root.setOnClickListener { onOpen(session) }
            binding.btnOpenSession.setOnClickListener { onOpen(session) }
            binding.btnDeleteSession.setOnClickListener { onDelete(session) }
        }
    }
}
