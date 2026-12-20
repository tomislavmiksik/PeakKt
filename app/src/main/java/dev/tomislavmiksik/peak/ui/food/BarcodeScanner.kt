package dev.tomislavmiksik.peak.ui.food

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * Opens Google's code scanner (change 0019). It runs in Google Play services with its own camera
 * screen, so Peak asks for no camera permission. [onCode] gets the barcode's digits; closing the
 * scanner calls nothing; [onUnavailable] when the phone can't scan (no Play services, or its
 * scanner module couldn't be downloaded).
 */
fun startBarcodeScan(context: Context, onCode: (String) -> Unit, onUnavailable: () -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
        .enableAutoZoom()
        .build()
    GmsBarcodeScanning.getClient(context, options)
        .startScan()
        .addOnSuccessListener { barcode ->
            barcode.rawValue?.filter(Char::isDigit)?.takeIf { it.isNotEmpty() }?.let(onCode)
        }
        .addOnFailureListener { onUnavailable() }
}
