package com.example.cafemanagement.controller

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cafemanagement.R
import com.example.cafemanagement.databinding.ActivityAdminFeedbackBinding
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

data class FeedbackModel(
    val email: String = "",
    val rating: Float = 0f,
    val comment: String = "",
    val time: Long = 0
)

class AdminFeedbackActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminFeedbackBinding
    private val fbList = mutableListOf<FeedbackModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminFeedbackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        val lm = LinearLayoutManager(this)
        binding.rvAdminFeedback.layoutManager = lm
        binding.rvAdminFeedback.addItemDecoration(
            DividerItemDecoration(this, lm.orientation)
        )

        val adapter = FbAdapter(fbList)
        binding.rvAdminFeedback.adapter = adapter

        FirebaseDatabase.getInstance()
            .getReference("Feedbacks")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    fbList.clear()
                    for (data in snapshot.children) {
                        data.getValue(FeedbackModel::class.java)?.let {
                            fbList.add(0, it)
                        }
                    }
                    adapter.notifyDataSetChanged()
                    binding.txtEmpty.visibility =
                        if (fbList.isEmpty()) View.VISIBLE else View.GONE
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    inner class FbAdapter(
        private val list: List<FeedbackModel>
    ) : RecyclerView.Adapter<FbAdapter.FbViewHolder>() {

        inner class FbViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val email: TextView = view.findViewById(R.id.tvFbEmail)
            val comment: TextView = view.findViewById(R.id.tvFbComment)
            val rating: TextView = view.findViewById(R.id.tvFbRating)
            val time: TextView = view.findViewById(R.id.tvFbTime)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            FbViewHolder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_feedback, parent, false)
            )

        override fun onBindViewHolder(holder: FbViewHolder, position: Int) {
            val fb = list[position]
            holder.email.text = fb.email
            holder.comment.text = fb.comment
            // rating và time vẫn set data phòng khi cần dùng sau
            holder.rating.text = "⭐ ${fb.rating} Sao"
            holder.time.text = SimpleDateFormat(
                "dd/MM/yyyy HH:mm", Locale.getDefault()
            ).format(Date(fb.time))
        }

        override fun getItemCount() = list.size
    }
}