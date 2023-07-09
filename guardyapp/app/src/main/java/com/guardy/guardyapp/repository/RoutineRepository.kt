package com.guardy.guardyapp.repository

import com.guardy.guardyapp.model.Routine

class RoutineRepository {
    // lista de rutinas
    companion object {
        @Volatile
        private var instance: RoutineRepository? = null

        fun getInstance(): RoutineRepository {
            if (instance == null) {
                synchronized(this) {
                    if (instance == null) {
                        instance = RoutineRepository()
                    }
                }
            }
            return instance!!
        }
    }

    private val _routines:MutableList<Routine> = arrayListOf()
    private val routines get() = _routines

    fun addRoutine(r:Routine){
        _routines.add(r)
    }

    // val routineRepository = RoutineRepository.getInstance()
}