package com.bignerdranch.criminal_intent

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.util.*

class HistoryFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_history, container, false)
        val rv = view.findViewById<RecyclerView>(R.id.history_recycler_view)
        rv.layoutManager = LinearLayoutManager(context)

        val crimesList = CrimeLab.getAll()
        rv.adapter = HistoryAdapter(crimesList) { crime ->
            (activity as? MainActivity)?.openCrimeForm(crime.id.toString())
        }

        view.findViewById<Button>(R.id.btn_new_crime).setOnClickListener {
            (activity as? MainActivity)?.openCrimeForm(null)
        }

        return view
    }

    private inner class HistoryHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.history_item_title)
        val tvInfo: TextView = itemView.findViewById(R.id.history_item_info)
        val img: ImageView = itemView.findViewById(R.id.history_item_photo)
    }

    private inner class HistoryAdapter(
        val list: List<Crime>,
        val onItemClick: (Crime) -> Unit
    ) : RecyclerView.Adapter<HistoryHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryHolder {
            return HistoryHolder(layoutInflater.inflate(R.layout.item_history, parent, false))
        }

        override fun onBindViewHolder(holder: HistoryHolder, position: Int) {
            val crime = list[position]
            holder.tvTitle.text = crime.title
            holder.tvInfo.text = "${crime.suspect} | ${crime.category}\n${if (crime.isSolved) "Раскрыто" else "Не раскрыто"}"

            val file = File(requireContext().filesDir, "photo_${crime.id}.jpg")
            if (file.exists()) {
                holder.img.setImageBitmap(BitmapFactory.decodeFile(file.path))
            } else {
                holder.img.setImageResource(android.R.drawable.ic_menu_camera)
            }

            holder.itemView.setOnClickListener {
                onItemClick(crime)
            }
        }

        override fun getItemCount() = list.size
    }
}