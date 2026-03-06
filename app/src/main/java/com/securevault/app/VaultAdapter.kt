package com.securevault.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class VaultAdapter(
    private val fileList: List<File>,
    private val onClick: (File) -> Unit
) : RecyclerView.Adapter<VaultAdapter.VaultViewHolder>() {

    inner class VaultViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val fileName: TextView = itemView.findViewById(R.id.fileName)
        val fileIcon: ImageView = itemView.findViewById(R.id.fileIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VaultViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vault, parent, false)
        return VaultViewHolder(view)
    }

    override fun onBindViewHolder(holder: VaultViewHolder, position: Int) {
        val file = fileList[position]

        // Clean filename for display
        holder.fileName.text = cleanFileName(file.name)

        // Set icon based on file type
        when {
            file.name.contains(".pdf", true) ->
                holder.fileIcon.setImageResource(android.R.drawable.ic_menu_save)

            file.name.contains(".mp4", true) ->
                holder.fileIcon.setImageResource(android.R.drawable.ic_media_play)

            file.name.contains(".mp3", true) ->
                holder.fileIcon.setImageResource(android.R.drawable.ic_media_ff)

            file.name.contains(".jpg", true) ||
                    file.name.contains(".png", true) ->
                holder.fileIcon.setImageResource(android.R.drawable.ic_menu_gallery)

            else ->
                holder.fileIcon.setImageResource(android.R.drawable.ic_menu_help)
        }

        holder.itemView.setOnClickListener {
            onClick(file)
        }
    }

    override fun getItemCount(): Int = fileList.size

    // Remove vault_ prefix and .enc suffix
    private fun cleanFileName(name: String): String {
        return name
            .removePrefix("vault_")
            .removeSuffix(".enc")
    }
}