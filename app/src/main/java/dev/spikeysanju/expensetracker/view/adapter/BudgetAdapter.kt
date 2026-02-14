package dev.spikeysanju.expensetracker.view.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import dev.spikeysanju.expensetracker.databinding.ItemBudgetBinding
import dev.spikeysanju.expensetracker.model.BudgetStatus
import indianRupee

class BudgetAdapter : RecyclerView.Adapter<BudgetAdapter.BudgetVH>() {

    inner class BudgetVH(val binding: ItemBudgetBinding) : RecyclerView.ViewHolder(binding.root)

    private var items: List<BudgetStatus> = emptyList()

    fun submitList(list: List<BudgetStatus>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BudgetVH {
        val binding = ItemBudgetBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BudgetVH(binding)
    }

    override fun onBindViewHolder(holder: BudgetVH, position: Int) {
        val item = items[position]
        holder.binding.apply {
            val name = if (item.budget.type == "Overall") "Overall Budget" else item.budget.category ?: item.budget.name
            tvBudgetName.text = name
            tvBudgetAmount.text = "Spent ${indianRupee(item.spent)} of ${indianRupee(item.budget.amount)}"
            val progress = (item.progress * 100).toInt().coerceIn(0, 100)
            progressBudget.progress = progress
            val color = when (item.statusColor) {
                "red" -> Color.parseColor("#D32F2F")
                "yellow" -> Color.parseColor("#F9A825")
                else -> Color.parseColor("#388E3C")
            }
            progressBudget.progressDrawable.setTint(color)
            tvBudgetStatus.setTextColor(color)
            tvBudgetStatus.text = "$progress% used"
        }
    }

    override fun getItemCount(): Int = items.size
}
