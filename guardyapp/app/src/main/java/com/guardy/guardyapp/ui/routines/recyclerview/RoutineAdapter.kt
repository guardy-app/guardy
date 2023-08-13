package com.guardy.guardyapp.ui.routines.recyclerview

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.databinding.RoutineListItemBinding

class RoutineAdapter(private val onImageClicked: (Routine) -> Unit) :
    ListAdapter<Routine, RoutineAdapter.RoutineViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoutineViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = RoutineListItemBinding.inflate(inflater, parent, false)
        return RoutineViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RoutineViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current)
    }

    inner class RoutineViewHolder(private val binding: RoutineListItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.arrowImageView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val routine = getItem(position)
                    onImageClicked(routine)
                }
            }
        }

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

