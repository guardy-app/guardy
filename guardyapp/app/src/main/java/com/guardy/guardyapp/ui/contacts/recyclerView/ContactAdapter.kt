package com.guardy.guardyapp.ui.contacts.recyclerView

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.databinding.ContactCardBinding
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.Routine

class ContactAdapter(private val onImageClicked: (Contact) -> Unit
) :
    ListAdapter<Contact, ContactAdapter.ContactViewHolder>(DiffCallback) {


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ContactCardBinding.inflate(inflater, parent, false)
        return ContactViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current)
    }

    inner class ContactViewHolder(private val binding: ContactCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.goToDetailImage.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val contact = getItem(position)
                    onImageClicked(contact)
                }
            }
        }
        fun bind(contact: Contact) {
            binding.textContactEmail.text = contact.mail
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<Contact>() {
            override fun areItemsTheSame(oldItem: Contact, newItem: Contact): Boolean {
                return oldItem === newItem
            }

            override fun areContentsTheSame(oldItem: Contact, newItem: Contact): Boolean {
                return oldItem.mail == newItem.mail
            }
        }
    }
}