package com.guardy.guardyapp.ui.routines

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineDetailBinding
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.model.routine.StateType

class RoutineDetailFragment : Fragment() {

    lateinit var routine: Routine
    private lateinit var idRoutine : String
    private val navigationArgs: RoutineDetailFragmentArgs by navArgs()

    private var _binding: FragmentRoutineDetailBinding? = null


    private val binding get() = _binding!!

    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).routineRoomDatabase.routineDao()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutineDetailBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        /*binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineFragment = this@RoutineFragment
        }*/

        super.onViewCreated(view, savedInstanceState)
        val id = navigationArgs.routineId

        idRoutine = id

        viewModel.getRoutineById(id).observe(this.viewLifecycleOwner) { selectedItem ->
            routine = selectedItem
            bind(routine)
        }


       // routine = viewModel.getRoutineById(id).value!!


        /**
        ** ESTO LO HAGO PARA VER COMO FUNCIONA EL DISPARO, SI DA BIEN O MAL
         */
        viewModel.routineResult.observe(viewLifecycleOwner) { routineResult ->
            when (routineResult) {
                is RoutineResult.Success -> {
                    // Realiza las acciones necesarias, como mostrar un mensaje de éxito o navegar a la siguiente pantalla
                    Toast.makeText(requireContext(), "Operación exitosa", Toast.LENGTH_SHORT).show()
                    viewModel.resetRoutineResult()
                }

                is RoutineResult.Error -> {
                    // Muestra un mensaje de error o realiza las acciones necesarias
                    Toast.makeText(requireContext(), routineResult.message, Toast.LENGTH_SHORT)
                        .show()
                    viewModel.resetRoutineResult()
                }
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineDetailFragment = this@RoutineDetailFragment
        }

        //routineName.text = itemRoutine.routineName
    }

    fun favouriteRoutine() {

            if (!routine.isFavourite) {
                if(viewModel.allFavouritesRoutines.value?.size!! < 6) {
                    val emptyHeartDrawable =
                        ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_filled)
                    binding.apply { favoriteButton.setImageDrawable(emptyHeartDrawable) }
                    viewModel.addToFavorites(routine)}
                else {
                    showErrorMessage("Aviso","Puedes tener solo 6 rutinas favoritas como máximo.")
                }
            } else {
                val emptyHeartDrawable =
                    ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_empty)
                binding.apply { favoriteButton.setImageDrawable(emptyHeartDrawable) }
                viewModel.removeFromFavorites(routine)
            }
    }


    private fun bind(routine: Routine) {
        binding.apply {
            routineNameDetail.text = routine.name
            routineTitle.text = routine.name
            alarmOptionsDetail.text = routine.triggerType.toString()
            infoToShareDetail.text = routine.textInformation
            designatedContactDetail.text = routine.designatedContact

            if(!routine.isFavourite){
                val emptyHeartDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_empty)
                favoriteButton.setImageDrawable(emptyHeartDrawable)
            } else{
                val emptyHeartDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_filled)
                favoriteButton.setImageDrawable(emptyHeartDrawable)
            }

        }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun activeAlarm(){
        if(viewModel.getActiveRoutines.value?.isEmpty() == true) {
            viewModel.activeAlarm(idRoutine)
        } else if (routine.state.stateType == StateType.ACTIVE){
            showErrorMessage("Aviso","La rutina ya está activada.")
        } else {
            showErrorMessage("Aviso","No puedes tener mas de una rutina activada a la vez.")
        }
    }

    fun desactiveAlarm(){

        if(routine.state.stateType == StateType.DESACTIVATED || routine.state.stateType == StateType.STAND_BY){
            showErrorMessage("Aviso", "La rutina ya esta desactivada.")
        } else{

            /**
             * TODO estas dos primeras lineas que vienen no van, lo hice solo para probar sin que rompa
             */
            routine.state.stateType = StateType.DESACTIVATED
            viewModel.updateRoutine(routine)

            viewModel.desactiveAlarm(idRoutine)
        }
    }


    fun deleteRoutine(){
        viewModel.deleteRoutine(idRoutine)
        //navigate to routines
        val action = RoutineDetailFragmentDirections.actionNavigationRoutineDetailsToNavigationRoutines()
        findNavController().navigate(action)
    }

    private fun showErrorMessage(title : String, errorMessage: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(errorMessage)
            .setPositiveButton("Aceptar", null)
            .show()
    }


}