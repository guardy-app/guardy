package com.guardy.guardyapp.ui.routines.recyclerview

import android.graphics.BitmapFactory
import android.text.format.Formatter
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.utils.TimeFormatterUtil

private const val PERMISSION_REQUEST_CODE = 1001

enum class FileTypeAdapter {
    CREACION_RUTINA,
    ALARMA_RECIBIDA
}

class FileAdapter(
    val fileList: MutableList<FileData>,
    private val fileTypeAdapter: FileTypeAdapter,
    private val onDeleteClicked: ((FileData) -> Unit)?,
    private val onExpandClicked: ((FileData) -> Unit)?,
    private val onDownloadClicked: ((FileData) -> Unit)?
) :
    RecyclerView.Adapter<FileAdapter.FileViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val itemView =
            LayoutInflater.from(parent.context).inflate(R.layout.item_file, parent, false)
        return FileViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val fileData = fileList[position]
        holder.fileNameTextView.text = fileData.fileName.split("/").last()

        val byteArray = Base64.decode(fileData.fileBytesBase64, Base64.DEFAULT)

        // Formatear el tamaño en una cadena legible por humanos
        val formattedSize =
            Formatter.formatFileSize(holder.itemView.context, byteArray.size.toLong())

        holder.fileSizeTextView.text = formattedSize


        // Si hay metadata, se muestra la fecha de creación
        if (fileData.metadata?.timestamp != null) {
            holder.fileDateTextView.text =
                TimeFormatterUtil.unixTimestampToUserTimezone(fileData.metadata.timestamp)
            holder.fileDateTextView.visibility = View.VISIBLE
        }


        val bitmap = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
        holder.thumbnailImageView.setImageBitmap(bitmap)

        // Chequeo que tipo de adapter es para mostrar los botones correspondientes
        if (fileTypeAdapter == FileTypeAdapter.CREACION_RUTINA) {
            holder.deleteButton.visibility = View.VISIBLE
        } else {
            holder.downloadButton.visibility = View.VISIBLE
        }

        // Agrega un clic para eliminar el archivo
        holder.deleteButton.setOnClickListener {
            if (fileList.isNotEmpty()) {
                val fileData =
                    fileList[position] // Obtiene el FileData correspondiente a esta posición
                // Elimina el archivo del almacenamiento (si es necesario)
                // Si el archivo se almacena en el dispositivo, aquí puedes implementar la lógica para eliminarlo.

                // Verifica si se trata del último elemento en la lista
                if (fileList.size == 1) {
                    // Maneja el caso del último elemento
                    fileList.clear() // Borra la lista si es el último elemento
                    onDeleteClicked?.let { it1 -> it1(fileData) } // Llama a la función onDeleteClicked con el FileData correspondiente
                } else {
                    // Elimina el archivo de la lista
                    fileList.removeAt(position)
                    onDeleteClicked?.let { it1 -> it1(fileData) } // Llama a la función onDeleteClicked con el FileData correspondiente
                }

                // Notifica al adaptador que se ha eliminado un elemento
                notifyItemRemoved(position)
            }
        }

        holder.expandButton.setOnClickListener {
            val fileData = fileList[position] // Obtiene el FileData correspondiente a esta posición
            onExpandClicked?.invoke(fileData)
        }

        holder.downloadButton.setOnClickListener {
            val fileData = fileList[position] // Obtiene el FileData correspondiente a esta posición
            onDownloadClicked?.invoke(fileData)
        }

    }

    override fun getItemCount() = fileList.size

    inner class FileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val fileNameTextView: TextView = itemView.findViewById(R.id.fileNameTextView)
        val fileSizeTextView: TextView = itemView.findViewById(R.id.fileSizeTextView)
        val fileDateTextView: TextView = itemView.findViewById(R.id.fileDateTimeTextView)
        val deleteButton: ImageView = itemView.findViewById(R.id.deleteButton)
        val expandButton: ImageView = itemView.findViewById(R.id.expandButton)
        val downloadButton: ImageView = itemView.findViewById(R.id.downloadButton)
        val thumbnailImageView: ImageView = itemView.findViewById(R.id.thumbnailImageView)
    }

}

