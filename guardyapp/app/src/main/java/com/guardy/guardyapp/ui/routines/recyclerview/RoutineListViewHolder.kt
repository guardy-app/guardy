package com.guardy.guardyapp.ui.routines.recyclerview

import android.view.View
import android.widget.Button
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.model.routine.Routine

class RoutineListViewHolder(view:View): RecyclerView.ViewHolder(view) {

    val button = view.findViewById<Button>(R.id.button_item)
    fun render(routine: Routine, onClickListener:(Routine)->Unit) {
        button.text = routine.name
        button.setOnClickListener {
            onClickListener(routine)
        }
    }
}