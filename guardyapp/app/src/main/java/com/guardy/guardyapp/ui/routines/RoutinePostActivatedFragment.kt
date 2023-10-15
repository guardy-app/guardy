package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutinePostActivatedBinding
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.StateType

class RoutinePostActivatedFragment : Fragment() {
    private var _binding: FragmentRoutinePostActivatedBinding? = null
    private val binding get() = _binding!!
    lateinit var alarm: Alarm
    private val navigationArgs: RoutinePostActivatedFragmentArgs by navArgs()

    private val routinesViewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutinePostActivatedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val alarmId = navigationArgs.alarmId

        routinesViewModel.getAlarmById(alarmId).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            alarm = selectedItem
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routinePostActivatedFragment = this@RoutinePostActivatedFragment
        }
    }

    fun cancelRoutineActivated(){
        routinesViewModel.cancelAlarm(alarm)
    }

    fun showDetailRoutine(){
        //no se si mandarlo a ver el detalle de la rutina o no
    }

    fun goToHome(){
        val action = RoutinePostActivatedFragmentDirections.actionRoutinePostActivatedToNavigationHome()
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {

    }
}