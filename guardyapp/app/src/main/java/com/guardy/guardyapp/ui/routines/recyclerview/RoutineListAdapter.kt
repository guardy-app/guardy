package com.guardy.guardyapp.ui.routines.recyclerview

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.model.routine.Routine

class RoutineListAdapter(val listOfRoutines:MutableList<Routine>, private val onClickListener:(Routine)->Unit) :RecyclerView.Adapter<RoutineListViewHolder>(){


    //agarra la lista y lo convierte en recycleview
    override fun getItemCount(): Int {
        return listOfRoutines.size
    }

    //agarra el item y lo muestra
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoutineListViewHolder {
        val layout = LayoutInflater
            .from(parent.context)
            .inflate(R.layout.item_routine, parent, false)
        return RoutineListViewHolder(layout)
    }
    override fun onBindViewHolder(holder: RoutineListViewHolder, position: Int) {
        val item = listOfRoutines.get(position)
        holder.render(item, onClickListener)

    }
}