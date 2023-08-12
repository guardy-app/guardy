package com.guardy.guardyapp.ui.routines.recyclerview

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.databinding.RoutineListItemBinding

class RoutineAdapter(private val onItemClicked: (Routine) -> Unit) :
        ListAdapter<Routine, RoutineAdapter.RoutineViewHolder>(DiffCallback) {


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoutineViewHolder {
        return RoutineViewHolder(
            RoutineListItemBinding.inflate(
                LayoutInflater.from(
                    parent.context
                )
            )
        )
    }

    override fun onBindViewHolder(holder: RoutineViewHolder, position: Int) {
        val current = getItem(position)
        holder.itemView.setOnClickListener {
            onItemClicked(current)
        }
        holder.bind(current)

    }

    class RoutineViewHolder(private var binding: RoutineListItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(routine: Routine) {
            binding.routineItemName.text = routine.name
            // binding.routineItemDesignatedContact.text = routine.designatedContact
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<Routine>() {
            override fun areItemsTheSame(oldItem: Routine, newItem: Routine): Boolean {
                return oldItem === newItem
            }

            override fun areContentsTheSame(oldItem: Routine, newItem: Routine): Boolean {
                return oldItem.name == newItem.name
            }
        }
    }

}
