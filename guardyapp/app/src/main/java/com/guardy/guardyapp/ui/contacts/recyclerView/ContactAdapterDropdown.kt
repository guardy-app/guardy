package com.guardy.guardyapp.ui.contacts.recyclerView

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AutoCompleteTextView
import android.widget.BaseAdapter
import com.guardy.guardyapp.R
import android.widget.CheckBox
import android.widget.Filter
import android.widget.Filterable
import android.widget.TextView

class ContactAdapterDropdown(
    private val context: Context,
    private val onCheckBoxClicked: (Boolean, String) -> Unit,
    private val autoCompleteTextView: AutoCompleteTextView // Agrega este parámetro para acceder al AutoCompleteTextView
) : BaseAdapter(), Filterable {

    private var contacts = mutableListOf<String>()
    private var selectedContacts = mutableListOf<Boolean>()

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

            val selectedContactsText = selectedContacts
                .mapIndexedNotNull { index, isSelected -> if (isSelected) contacts[index] else null }
                .joinToString("\n")
            autoCompleteTextView.setText(selectedContactsText, false)
        }

        return itemView
    }

    fun setContacts(contactMap: Map<String, Boolean>) {
        contacts.clear()
        contacts.addAll(contactMap.keys.toList())

        // Limpia y luego copia todos los elementos del mapa de contactos seleccionados a selectedStates
        selectedContacts.clear()
        selectedContacts.addAll(contactMap.values.toList())

        notifyDataSetChanged()
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val filterResults = FilterResults()
                val filteredContacts = mutableListOf<String>()
                val filteredSelectedContacts = mutableListOf<Boolean>()

                // Implementa la lógica de filtrado aquí
                if (constraint.isNullOrEmpty()) {
                    // Si el constraint es nulo o vacío, muestra todos los contactos
                    filteredContacts.addAll(contacts)
                    filteredSelectedContacts.addAll(selectedContacts)
                } else {
                    // Filtra los contactos en función de constraint (por ejemplo, coincidencia de texto)
                    for (i in 0 until contacts.size) {
                        val contact = contacts[i]
                        if (contact.contains(constraint, ignoreCase = true)) {
                            filteredContacts.add(contact)
                            filteredSelectedContacts.add(selectedContacts[i])
                        }
                    }
                }

                filterResults.values = Pair(filteredContacts, filteredSelectedContacts)
                return filterResults
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                if (results != null && results.values is Pair<*, *>) {
                    val filteredResults = results.values as Pair<List<String>, List<Boolean>>
                    contacts.clear()
                    contacts.addAll(filteredResults.first)
                    selectedContacts.clear()
                    selectedContacts.addAll(filteredResults.second)
                    notifyDataSetChanged()
                }
            }
        }
    }


}