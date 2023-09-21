package com.guardy.guardyapp.ui.contacts.recyclerView

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.guardy.guardyapp.R
import android.widget.CheckBox
import android.widget.TextView

class ContactAdapter2(
    private val context: Context,
    private val onCheckBoxClicked: (Boolean, String) -> Unit
) : BaseAdapter() {

    private val contacts = mutableListOf<String>()
    private val selectedContacts = mutableListOf<Boolean>()

    override fun getCount(): Int {
        return contacts.size
    }

    override fun getItem(position: Int): String {
        return contacts[position]
    }

    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val inflater = LayoutInflater.from(context)
        val itemView = inflater.inflate(R.layout.contact_checkbox_item, parent, false)

        val contactMailTextView = itemView.findViewById<TextView>(R.id.contactMail)
        val contactCheckBox = itemView.findViewById<CheckBox>(R.id.contactCheckBox)

        val contactMail = getItem(position)
        contactMailTextView.text = contactMail

        // Importante: Limpia cualquier oyente previo para evitar problemas de reciclaje de vistas
        contactCheckBox.setOnCheckedChangeListener(null)

        // Configura el estado del CheckBox según la lista de seleccionados
        contactCheckBox.isChecked = selectedContacts[position]

        contactCheckBox.setOnCheckedChangeListener { _, isChecked ->
            selectedContacts[position] = isChecked
            onCheckBoxClicked(isChecked, contactMail)
        }

        return itemView
    }

    fun setContacts(contactList: List<String>) {
        contacts.clear()
        contacts.addAll(contactList)

        // Inicializa la lista de seleccionados con elementos en falso (no seleccionados)
        selectedContacts.clear()
        selectedContacts.addAll(List(contactList.size) { false })

        notifyDataSetChanged()
    }
}
