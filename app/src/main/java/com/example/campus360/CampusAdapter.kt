package com.example.campus360

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.campus360.model.CampusLocation

class CampusAdapter(
    private var locationList: List<CampusLocation>,
    private val onClick: (CampusLocation) -> Unit
) : RecyclerView.Adapter<CampusAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(android.R.id.text1)
        val description: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // We use a built-in Android layout (simple_list_item_2) so we don't have to design a row
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = locationList[position]
        holder.name.text = item.name
        holder.description.text = "${item.type} • ${item.description}"
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = locationList.size

    // This helper function lets us update the list when searching
    fun updateList(newList: List<CampusLocation>) {
        locationList = newList
        notifyDataSetChanged()
    }
}