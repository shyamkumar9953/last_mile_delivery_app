package com.delivery.confirmation

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.delivery.confirmation.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val apiService = RetrofitClient.apiService
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupUI()
    }
    
    private fun setupUI() {
        binding.btnConfirm.setOnClickListener {
            val shipmentId = binding.etShipmentId.text.toString().trim()
            val otp = binding.etOtp.text.toString().trim()
            val deliveredBy = binding.etDeliveredBy.text.toString().trim()
            
            if (validateInputs(shipmentId, otp, deliveredBy)) {
                confirmDelivery(shipmentId, otp, deliveredBy)
            }
        }
        
        binding.btnClear.setOnClickListener {
            clearForm()
        }
    }
    
    private fun validateInputs(shipmentId: String, otp: String, deliveredBy: String): Boolean {
        when {
            shipmentId.isEmpty() -> {
                binding.etShipmentId.error = "Shipment ID required"
                return false
            }
            otp.isEmpty() -> {
                binding.etOtp.error = "OTP required"
                return false
            }
            otp.length != 6 -> {
                binding.etOtp.error = "OTP must be 6 digits"
                return false
            }
            deliveredBy.isEmpty() -> {
                binding.etDeliveredBy.error = "Agent name required"
                return false
            }
        }
        return true
    }
    
    private fun confirmDelivery(shipmentId: String, otp: String, deliveredBy: String) {
        setLoading(true)
        
        lifecycleScope.launch {
            try {
                val request = DeliveryRequest(
                    shipment_id = shipmentId,
                    otp_code = otp,
                    delivered_by = deliveredBy
                )
                
                val response = apiService.confirmDelivery(request)
                
                setLoading(false)
                
                if (response.isSuccessful && response.body()?.success == true) {
                    val data = response.body()?.data
                    showSuccessDialog(
                        "Delivery Confirmed!",
                        "Shipment: ${data?.shipment_id}\n" +
                        "Customer: ${data?.customer_name}\n" +
                        "Delivered by: ${data?.delivered_by}"
                    )
                    clearForm()
                } else {
                    val errorMsg = response.body()?.message ?: "Confirmation failed"
                    showError(errorMsg)
                }
                
            } catch (e: Exception) {
                setLoading(false)
                showError("Network error: ${e.message}")
            }
        }
    }
    
    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnConfirm.isEnabled = !isLoading
        binding.btnClear.isEnabled = !isLoading
    }
    
    private fun clearForm() {
        binding.etShipmentId.text?.clear()
        binding.etOtp.text?.clear()
        binding.etDeliveredBy.text?.clear()
        binding.etShipmentId.requestFocus()
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
    
    private fun showSuccessDialog(title: String, message: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .setIcon(android.R.drawable.ic_dialog_info)
            .show()
    }
}
