package com.apc.smartinstallation.ui.screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Observer
import com.apc.smartinstallation.R
import androidx.navigation.fragment.findNavController
import com.apc.smartinstallation.databinding.AiEnginOutputBinding
import com.apc.smartinstallation.vm.MainViewModel

class AiEngineOutputFragment : Fragment() {
    private val vm: MainViewModel by activityViewModels()

    private lateinit var accIdText: TextView
    private var _binding: AiEnginOutputBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = AiEnginOutputBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupObservers()

        accIdText = view.findViewById(R.id.accIdText)

        vm.consumer.observe(viewLifecycleOwner) { consumer ->
            consumer?.let {
                accIdText.text = it.acct_id.toString()  // Update account ID text
            }
        }

        binding.okButton.setOnClickListener {
            // Clear the MRN text values
            vm.oldMeterNumberMRN.value = null
            vm.oldMeterReadingMRN.value = null
            vm.newMeterNumberMRN.value = null
            vm.newMeterReadingMRN.value = null

            // Clear the images in MRNFrag through ViewModel
            vm.clearAllWorkflowData()

            // Navigate to ConsumerDetailsFrag
            findNavController().navigate(com.apc.smartinstallation.R.id.action_aiEngineOutputFrag_to_consumerDetailsFrag)
        }
    }

    private fun setupObservers() {
        // Observe only the four required meter fields
        vm.oldMeterNumberMRN.observe(viewLifecycleOwner) { mrn ->
            binding.oldMeterNumberMRN.text =  "${mrn ?: "Not detected"}"
        }

        vm.oldMeterReadingMRN.observe(viewLifecycleOwner) { mrn ->
            binding.oldMeterReadingMRN.text = "${mrn ?: "Not detected"}"
        }

        vm.newMeterNumberMRN.observe(viewLifecycleOwner) { mrn ->
            binding.newMeterNumberMRN.text = "${mrn ?: "Not detected"}"
        }

        vm.newMeterReadingMRN.observe(viewLifecycleOwner) { mrn ->
            binding.newMeterReadingMRN.text = "${mrn ?: "Not detected"}"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Helper methods to update ViewModel data
    fun updateOldMeterReading(reading: String?) {
        vm.oldMeterReading.value = reading
    }

    fun updateOldMeterNumber(number: String?) {
        vm.oldMeterNumber.value = number
    }

    fun updateNewMeterReading(reading: String?) {
        vm.newMeterReading.value = reading
    }

    fun updateNewMeterNumber(number: String?) {
        vm.newMeterNumber.value = number
    }
}