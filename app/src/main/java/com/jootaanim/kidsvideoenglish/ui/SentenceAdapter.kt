package com.jootaanim.kidsvideoenglish.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.jootaanim.kidsvideoenglish.R
import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.databinding.ItemSentenceBinding

/** Sentence cards in the review detail screen. */
class SentenceAdapter(
    private val onReplay: (ReviewSentence) -> Unit
) : RecyclerView.Adapter<SentenceAdapter.Holder>() {

    private val items = mutableListOf<ReviewSentence>()

    fun submit(list: List<ReviewSentence>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemSentenceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class Holder(private val binding: ItemSentenceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(sentence: ReviewSentence) {
            val context = binding.root.context
            binding.tvOriginalSentence.text = sentence.original
            binding.tvCorrectedSentence.text = sentence.corrected
            if (sentence.meaningKo.isNotBlank()) {
                binding.tvMeaning.visibility = View.VISIBLE
                binding.tvMeaning.text = context.getString(R.string.review_meaning_label) + " · " + sentence.meaningKo
            } else {
                binding.tvMeaning.visibility = View.GONE
            }
            if (sentence.tipKo.isNotBlank()) {
                binding.tvTip.visibility = View.VISIBLE
                binding.tvTip.text = context.getString(R.string.review_tip_label) + " · " + sentence.tipKo
            } else {
                binding.tvTip.visibility = View.GONE
            }
            if (sentence.tutorLine.isNotBlank()) {
                binding.tvTutorLine.visibility = View.VISIBLE
                binding.tvTutorLine.text = sentence.tutorLine
            } else {
                binding.tvTutorLine.visibility = View.GONE
            }
            binding.btnReplaySentence.setOnClickListener { onReplay(sentence) }
        }
    }
}
