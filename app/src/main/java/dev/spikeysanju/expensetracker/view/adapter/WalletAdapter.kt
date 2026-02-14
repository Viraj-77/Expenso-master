package dev.spikeysanju.expensetracker.view.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import dev.spikeysanju.expensetracker.databinding.ItemWalletBinding
import dev.spikeysanju.expensetracker.model.Wallet
import indianRupee

class WalletAdapter(
    private val onTransfer: (Wallet) -> Unit
) : RecyclerView.Adapter<WalletAdapter.WalletVH>() {

    inner class WalletVH(val binding: ItemWalletBinding) : RecyclerView.ViewHolder(binding.root)

    private var items: List<Wallet> = emptyList()

    fun submitList(list: List<Wallet>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WalletVH {
        val binding = ItemWalletBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return WalletVH(binding)
    }

    override fun onBindViewHolder(holder: WalletVH, position: Int) {
        val item = items[position]
        holder.binding.apply {
            tvWalletName.text = "${item.name} (${item.type})"
            tvWalletBalance.text = indianRupee(item.balance)
            btnTransfer.setOnClickListener { onTransfer(item) }
        }
    }

    override fun getItemCount(): Int = items.size
}
