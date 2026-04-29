package com.android.cookeasy

import android.view.*
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AIRecipeAdapter(
    private val list: List<AIRecipe>,
    private val onClick: (AIRecipe) -> Unit
) : RecyclerView.Adapter<AIRecipeAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ai_recipe, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount() = list.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]

        val percent = String.format("%.0f", item.confidence * 100) // 👈 thêm dòng này
        holder.tvName.text = "${item.name} ($percent%)" // 👈 sửa dòng này

        holder.itemView.setOnClickListener {
            onClick(item)
        }
    }
}