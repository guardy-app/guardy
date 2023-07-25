package com.guardy.guardyapp.ui.routine

import androidx.lifecycle.ViewModelProvider
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentRoutineBinding
import com.guardy.guardyapp.model.Routine

class RoutineFragment : Fragment() {

    companion object {
        fun newInstance() = RoutineFragment()
    }
    private var _binding: FragmentRoutineBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    private lateinit var itemRoutine: String
    private lateinit var viewModel: RoutineViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Retrieve the LETTER from the Fragment arguments
        arguments?.let {
            itemRoutine = it.getString("routine").toString()
        }
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return FragmentRoutineBinding.inflate(inflater, container, false).root
    }

    /*override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel = ViewModelProvider(this).get(RoutineViewModel::class.java)
        // TODO: Use the ViewModel
    }*/
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val routineName = view.findViewById<TextView>(R.id.routine_name)
        val routineAlarm = view.findViewById<TextView>(R.id.alarm_options)
        val routineInfo = view.findViewById<TextView>(R.id.info_to_share)
        val routineContact = view.findViewById<TextView>(R.id.designated_contact)

        //routineName.text = itemRoutine.routineName
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}