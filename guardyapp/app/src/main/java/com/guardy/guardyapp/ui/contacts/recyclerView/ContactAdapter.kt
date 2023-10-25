package com.guardy.guardyapp.ui.contacts.recyclerView

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.databinding.ContactCardBinding
import com.guardy.guardyapp.databinding.ContactCheckboxItemBinding
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.Routine

class ContactAdapter(private val contactAdapterType : Int, private val onImageClicked: (Contact) -> Unit
) :
    ListAdapter<Contact, RecyclerView.ViewHolder>(DiffCallback) {

    val listContacts = mutableListOf<Contact>()

    private val _selectedContacts = MutableLiveData<List<Contact>>()
    val selectedContacts: LiveData<List<Contact>> = _selectedContacts

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (contactAdapterType) {
            0 -> {
                val binding = ContactCardBinding.inflate(inflater, parent, false)
                ContactViewHolder(binding)
            }
            1 -> {
                val binding = ContactCheckboxItemBinding.inflate(inflater, parent, false)
                ContactViewHolderWithCheckbox(binding)
            }
            else -> {
                // Manejar cualquier otro tipo de vista aquí si es necesario
                val binding = ContactCardBinding.inflate(inflater, parent, false)
                ContactViewHolder(binding)
            }
        }
    }


    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val current = getItem(position)
        when (holder) {
            is ContactViewHolder -> {
                holder.bind(current)
            }
            is ContactViewHolderWithCheckbox -> {
                holder.bind(current)
            }
        }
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

            binding.contactCard.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val contact = getItem(position)
                    onImageClicked(contact)
                }
            }
        }
        fun bind(contact: Contact) {
            binding.friendRequestMainText.text = contact.mail
        }
    }

    inner class ContactViewHolderWithCheckbox(private val binding: ContactCheckboxItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.contactCheckBox.setOnCheckedChangeListener { _, isChecked ->
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val contact = getItem(position)
                    // Verifica si 'isChecked' es el valor esperado
                    Log.d("ContactAdapter", "Item at position $position, isChecked: $isChecked")

                    // Actualiza el estado de selección del contacto en la lista seleccionada
                    if (isChecked) {
                        listContacts.add(contact)
                    } else {
                        listContacts.remove(contact)
                    }
                    _selectedContacts.value = listContacts
                    Log.d("ContactAdapter", "$selectedContacts")
                }
            }
        }

        fun bind(contact: Contact) {
            binding.contactMail.text = contact.mail // Cambia 'textContactEmail' al nombre de tu campo de nombre en el diseño
            binding.contactCheckBox.isChecked = listContacts.contains(contact)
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