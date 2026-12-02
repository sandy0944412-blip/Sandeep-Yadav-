package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BabyChangingStation
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Sanitizer
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

fun formatInr(amount: Double): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    nf.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    return nf.format(amount)
}

fun categoryIcon(category: String): ImageVector = when (category) {
    "Tablets" -> Icons.Filled.Medication
    "Capsules" -> Icons.Filled.LocalPharmacy
    "Syrups" -> Icons.Filled.Science
    "Injections" -> Icons.Filled.Vaccines
    "Antibiotics" -> Icons.Filled.Biotech
    "Pain Relief" -> Icons.Filled.Healing
    "Vitamins & Supplements" -> Icons.Filled.Favorite
    "Creams & Ointments" -> Icons.Filled.Spa
    "Baby Care" -> Icons.Filled.BabyChangingStation
    "Personal Care" -> Icons.Filled.Sanitizer
    "Medical Equipment" -> Icons.Filled.MonitorHeart
    "Healthcare Products" -> Icons.Filled.HealthAndSafety
    else -> Icons.Filled.MedicalServices
}

fun encodeUriToCompressedBase64(context: Context, uri: Uri): String? {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val original = stream.use { BitmapFactory.decodeStream(it) } ?: return null
        val maxDim = 420
        val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(original, targetW, targetH, true)
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 55, baos)
        val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$encoded"
    } catch (_: Exception) {
        null
    }
}

fun decodeBase64Bitmap(dataUri: String): Bitmap? {
    return try {
        val pure = dataUri.substringAfter("base64,", dataUri)
        val bytes = Base64.decode(pure, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun PharmacyImage(
    imageData: String?,
    category: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    when {
        imageData?.startsWith("res:") == true -> {
            val resId = when (imageData.removePrefix("res:")) {
                "img_banner_wellness" -> R.drawable.img_banner_wellness
                "img_banner_delivery" -> R.drawable.img_banner_delivery
                "img_pharmacy_storefront" -> R.drawable.img_pharmacy_storefront
                "img_prescription_care" -> R.drawable.img_prescription_care
                "ic_pharmacy_logo" -> R.drawable.ic_pharmacy_logo
                else -> R.drawable.img_banner_wellness
            }
            Image(
                painter = painterResource(id = resId),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        imageData?.startsWith("data:image") == true -> {
            val bitmap = remember(imageData) { decodeBase64Bitmap(imageData) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = contentScale
                )
            } else {
                CategoryArtPlaceholder(category = category, modifier = modifier)
            }
        }
        imageData?.startsWith("http") == true -> {
            AsyncImage(
                model = imageData,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        else -> {
            CategoryArtPlaceholder(category = category, modifier = modifier)
        }
    }
}

@Composable
fun CategoryArtPlaceholder(
    category: String,
    modifier: Modifier = Modifier
) {
    val c1 = MaterialTheme.colorScheme.primaryContainer
    val c2 = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(c1, c2))),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.fillMaxSize())
        Icon(
            imageVector = categoryIcon(category),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(38.dp)
        )
    }
}

fun openWhatsAppSupport(context: Context, message: String = "Hello Manas Vihar Pharmacy, I need assistance with my order/prescription.") {
    val encoded = URLEncoder.encode(message, "UTF-8")
    val url = "https://wa.me/919839045120?text=$encoded"
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }
}

fun openPharmacyDialer(context: Context) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+919839045120"))
    runCatching { context.startActivity(intent) }
}

fun openPharmacyMap(context: Context) {
    val query = URLEncoder.encode("Manas Vihar Market Indira Nagar Lucknow", "UTF-8")
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:26.8766,80.9961?q=$query"))
    runCatching { context.startActivity(intent) }
}
