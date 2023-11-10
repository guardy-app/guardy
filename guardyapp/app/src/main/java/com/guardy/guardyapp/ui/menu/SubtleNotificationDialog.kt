package com.guardy.guardyapp.ui.menu

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.guardy.guardyapp.databinding.DialogSubtleNotificationBinding
import com.guardy.guardyapp.model.GuardyAlertDialog

class SubtleNotificationDialog : DialogFragment() {

    private val viewModel: MenuViewModel by activityViewModels()

    private var _binding: DialogSubtleNotificationBinding? = null
    private val binding get() = _binding!!

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return activity?.let {
            val inflater = requireActivity().layoutInflater
            _binding = DialogSubtleNotificationBinding.inflate(inflater)

            val builder = AlertDialog.Builder(it)
            builder.setView(binding.root)

            val dialog = builder.create()
            dialog.show()

            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

            dialog.setCancelable(true)
            dialog.setCanceledOnTouchOutside(true)

            dialog
        } ?: throw IllegalStateException("Activity cannot be null")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogSubtleNotificationBinding.inflate(inflater, container, false)
        return binding.root
    }

    fun onSendClicked() {
        val title = binding.textSubtleNotification1.text.toString()
        val message = binding.textSubtleNotification2.text.toString()

        viewModel.setSubtleNotification(title, message)
        dismiss()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            subtleNotificationDialogFragment = this@SubtleNotificationDialog
            menuViewModel = viewModel
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}