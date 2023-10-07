package com.guardy.guardyapp.ui.routines.recyclerview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.model.FileData
import java.io.File

class FileAdapter(private val fileList: MutableList<FileData>) :
    RecyclerView.Adapter<FileAdapter.FileViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_file, parent, false)
        return FileViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val fileData = fileList[position]
        holder.fileNameTextView.text = fileData.fileName

        // Agrega un clic para eliminar el archivo
        holder.deleteButton.setOnClickListener {
            // Elimina el archivo del almacenamiento (si es necesario)
            // Si el archivo se almacena en el dispositivo, aquí puedes implementar la lógica para eliminarlo.

            // Elimina el archivo de la lista
            fileList.removeAt(position)

            // Notifica al adaptador que se ha eliminado un elemento
            notifyItemRemoved(position)
        }
    }

    override fun getItemCount() = fileList.size

    inner class FileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val fileNameTextView: TextView = itemView.findViewById(R.id.fileNameTextView)
        val deleteButton: ImageView = itemView.findViewById(R.id.deleteButton)
    }
}

