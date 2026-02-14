package dev.spikeysanju.expensetracker.view.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import dev.spikeysanju.expensetracker.databinding.ItemRecurringBinding
import dev.spikeysanju.expensetracker.model.RecurringTransaction
import dev.spikeysanju.expensetracker.utils.DateUtils
import indianRupee

class RecurringAdapter : RecyclerView.Adapter<RecurringAdapter.RecurringVH>() {

    inner class RecurringVH(val binding: ItemRecurringBinding) : RecyclerView.ViewHolder(binding.root)

    private var items: List<RecurringTransaction> = emptyList()

    fun submitList(list: List<RecurringTransaction>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecurringVH {
        val binding = ItemRecurringBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RecurringVH(binding)
    }

    override fun onBindViewHolder(holder: RecurringVH, position: Int) {
        val item = items[position]
        holder.binding.apply {
            tvRecurringTitle.text = "${item.title} (${item.transactionType})"
            tvRecurringMeta.text = "${indianRupee(item.amount)} • Next: ${DateUtils.formatDate(item.nextOccurrence)}"
        }
    }

    override fun getItemCount(): Int = items.size
}
