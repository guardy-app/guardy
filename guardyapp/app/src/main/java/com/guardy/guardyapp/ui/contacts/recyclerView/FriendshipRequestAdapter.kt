package com.guardy.guardyapp.ui.contacts.recyclerView

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.databinding.FriendshipCardBinding
import com.guardy.guardyapp.network.contacts.FriendshipRequest

class FriendshipRequestAdapter(private val onAcceptClicked: (FriendshipRequest) -> Unit,
                               private val onDeclineClicked: (FriendshipRequest) -> Unit
) :
    ListAdapter<FriendshipRequest, FriendshipRequestAdapter.FriendshipRequestViewHolder>(DiffCallback) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FriendshipRequestViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = FriendshipCardBinding.inflate(inflater, parent, false)
        return FriendshipRequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FriendshipRequestViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current)
    }

    inner class FriendshipRequestViewHolder(private val binding: FriendshipCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.acceptFriend.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val friendshipRequest = getItem(position)
                    onAcceptClicked(friendshipRequest)
                }
            }

            binding.declineFriend.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val friendshipRequest = getItem(position)
                    onDeclineClicked(friendshipRequest)
                }
            }
        }
        fun bind(friendshipRequest: FriendshipRequest) {
            binding.textContactEmail.text = friendshipRequest.fromEmail
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<FriendshipRequest>() {
            override fun areItemsTheSame(oldItem: FriendshipRequest, newItem: FriendshipRequest): Boolean {
                return oldItem === newItem
            }

            override fun areContentsTheSame(oldItem: FriendshipRequest, newItem: FriendshipRequest): Boolean {
                return oldItem.fromEmail == newItem.fromEmail
            }
        }
    }
}