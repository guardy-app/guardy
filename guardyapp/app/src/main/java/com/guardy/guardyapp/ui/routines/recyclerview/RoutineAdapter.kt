package com.guardy.guardyapp.ui.routines.recyclerview

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.databinding.RoutineListItemBinding
import com.guardy.guardyapp.databinding.RoutineListItemGridBinding

class RoutineAdapter(private val isGridLayout: Boolean,
    private val onImageClicked: (Routine) -> Unit
) : ListAdapter<Routine, RecyclerView.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (isGridLayout) {
            val binding = RoutineListItemGridBinding.inflate(inflater, parent, false)
            GridRoutineViewHolder(binding)
        } else {
            val binding = RoutineListItemBinding.inflate(inflater, parent, false)
            ListRoutineViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val current = getItem(position)
        when (holder) {
            is ListRoutineViewHolder -> holder.bind(current)
            is GridRoutineViewHolder -> {
                holder.bind(current)
            }
        }
    }

    inner class ListRoutineViewHolder(private val binding: RoutineListItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.routineItemCard.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val routine = getItem(position)
                    onImageClicked(routine)
                }
            }

            binding.arrowImageButton.setOnClickListener {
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

    @SuppressLint("ClickableViewAccessibility")
    inner class GridRoutineViewHolder(private val binding: RoutineListItemGridBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.routineItemCardGrid.setOnClickListener {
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

