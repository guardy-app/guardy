package com.guardy.guardyapp.ui.dashboard

import android.view.View
import android.widget.Button
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.model.Routine

class RoutineListViewHolder(view:View): RecyclerView.ViewHolder(view) {

    val button = view.findViewById<Button>(R.id.button_item)
    fun render(routine: Routine) {
        button.text = routine.name
    }
}