package com.guardy.guardyapp.ui.maps

import android.content.Context
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.LinkedList

class PhotoUploader(context: Context) {

    private val contentResolver = context.contentResolver
    private lateinit var imagesObserver: ContentObserver
    private val imagePathsQueue = LinkedList<String>()


    fun compressImageToMaxSize(imageFile: File, maxSizeKB: Int): File {
        Log.d(TAG, "compressImageToMaxSize, imageFile: $imageFile, maxSizeKB: $maxSizeKB")
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = false
            inSampleSize = 1
        }

        val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath, options)
        val baos = ByteArrayOutputStream()

        var quality = 100
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)

        while (baos.toByteArray().size / 1024 > maxSizeKB && quality > 0) {
            baos.reset()
            quality -= 5
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }

        val compressedFile = File(imageFile.parent, "compressed_${imageFile.name}")
        FileOutputStream(compressedFile).use {
            baos.writeTo(it)
        }

        bitmap.recycle()

        Log.d(TAG, "compressImageToMaxSize, compressedFile: $compressedFile")
        return compressedFile
    }


    fun startMonitoring() {
        Log.d(TAG, "startMonitoring")
        val imagesUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        imagesObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                handleNewImage()
            }
        }
        contentResolver.registerContentObserver(imagesUri, true, imagesObserver)
    }

    fun stopMonitoring() {
        Log.d(TAG, "stopMonitoring")
        contentResolver.unregisterContentObserver(imagesObserver)
    }


    private fun handleNewImage() {
        Log.d(TAG, "handleNewImage")
        val projection = arrayOf(MediaStore.Images.Media.DATA)
        val cursor = contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection, null, null, MediaStore.Images.Media.DATE_ADDED + " DESC"
        )
        Log.d(TAG, "handleNewImage, cursor: $cursor")

        cursor?.use {
            val columnIndex = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
            Log.d(TAG, "handleNewImage, columnIndex: $columnIndex")
            if (columnIndex != -1 && cursor.moveToFirst()) {
                val imagePath = cursor.getString(columnIndex)
                Log.d(TAG, "handleNewImage, imagePath: $imagePath")
                imagePathsQueue.add(imagePath)
            }
        }
    }

    fun getAllImagePathsAndClear(): List<String> {
        Log.d(TAG, "getAllImagePathsAndClear")
        val currentPaths = imagePathsQueue.toList()  // Create a copy of the current queue
        imagePathsQueue.clear()  // Clear the original queue
        return currentPaths
    }


    companion object {
        const val TAG = LocationService.TAG + "_PhotoUploader"
    }

}