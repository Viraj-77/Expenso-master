package dev.spikeysanju.expensetracker.view.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import dev.spikeysanju.expensetracker.databinding.ItemReceiptItemBinding
import dev.spikeysanju.expensetracker.ml.CategorizedReceiptItem

class ReceiptItemAdapter : RecyclerView.Adapter<ReceiptItemAdapter.ReceiptItemVH>() {

    inner class ReceiptItemVH(val binding: ItemReceiptItemBinding) : RecyclerView.ViewHolder(binding.root)

    private val items = mutableListOf<CategorizedReceiptItem>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiptItemVH {
        val binding = ItemReceiptItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ReceiptItemVH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ReceiptItemVH, position: Int) {
        val item = items[position]
        holder.binding.tvItemName.text = item.name
        holder.binding.tvItemMeta.text = "Qty ${item.quantity}  |  Rs %.2f".format(item.totalPrice)
        holder.binding.chipCategory.text = "%s (%d%%)".format(item.categoryName, (item.confidence * 100).toInt())

        holder.binding.btnEditCategory.setOnClickListener {
            onEditClickListener?.invoke(position, item)
        }
    }

    fun submitList(newItems: List<CategorizedReceiptItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    private var onEditClickListener: ((Int, CategorizedReceiptItem) -> Unit)? = null
    fun setOnEditClickListener(listener: (Int, CategorizedReceiptItem) -> Unit) {
        onEditClickListener = listener
    }
}
