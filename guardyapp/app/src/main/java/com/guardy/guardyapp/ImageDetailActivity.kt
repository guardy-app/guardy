package com.guardy.guardyapp

import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class ImageDetailActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_detail) // Asegúrate de que tengas un diseño XML apropiado

        val imageUriString = intent.getStringExtra("imageUri")
        if (imageUriString != null) {
            val imageUri = Uri.parse(imageUriString)

            val imageView = findViewById<ImageView>(R.id.imageView)
            imageView.setImageURI(imageUri)
        } else {
            // Manejar el caso en el que no se proporcionó una URI válida
            // Puedes mostrar un mensaje de error o realizar alguna otra acción
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
    }

}
