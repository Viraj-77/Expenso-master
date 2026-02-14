package dev.spikeysanju.expensetracker.view.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import dev.spikeysanju.expensetracker.databinding.ItemBillBinding
import dev.spikeysanju.expensetracker.model.Bill
import dev.spikeysanju.expensetracker.utils.DateUtils
import indianRupee

class BillAdapter(
    private val onPaid: (Bill) -> Unit
) : RecyclerView.Adapter<BillAdapter.BillVH>() {

    inner class BillVH(val binding: ItemBillBinding) : RecyclerView.ViewHolder(binding.root)

    private var items: List<Bill> = emptyList()

    fun submitList(list: List<Bill>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BillVH {
        val binding = ItemBillBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BillVH(binding)
    }

    override fun onBindViewHolder(holder: BillVH, position: Int) {
        val item = items[position]
        holder.binding.apply {
            tvBillName.text = item.name
            tvBillAmount.text = indianRupee(item.amount)
            tvBillDue.text = "Due: ${DateUtils.formatDate(item.dueDate)}"
            btnMarkPaid.setOnClickListener { onPaid(item) }
        }
    }

    override fun getItemCount(): Int = items.size
}
