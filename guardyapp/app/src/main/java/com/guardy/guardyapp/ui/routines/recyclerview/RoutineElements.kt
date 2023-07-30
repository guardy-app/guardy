package com.guardy.guardyapp.ui.routines.recyclerview

import android.util.Log
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.model.routine.TriggerType

class routineElements {
    companion object{
        val routinesElementsList = mutableListOf<Routine>(
            Routine(1, "Rutina 1", "Contacto 1", TriggerType.MANUAL, "Informacion 1", 1),
            Routine(2, "Rutina 2", "Contacto 2", TriggerType.SCHEDULED, "Informacion 2", 2),
            Routine(3, "Rutina 3", "Contacto 3", TriggerType.MANUAL, "Informacion 3", 3),
            Routine(4, "Rutina 4", "Contacto 4", TriggerType.SCHEDULED, "Informacion 4", 4),
            Routine(5, "Rutina 5", "Contacto 5", TriggerType.MANUAL, "Informacion 5", 5)
        )
        fun add(r: Routine){
            routinesElementsList.add(r)
            Log.d("routineElement", "routine added routineElement: $routinesElementsList")
        }
    }
}