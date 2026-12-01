package com.tvapplock.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.tvapplock.R
import com.tvapplock.databinding.ItemAppCardBinding

class AppListAdapter(
    private val onAppClick: (AppEntry) -> Unit
) : ListAdapter<AppEntry, AppListAdapter.AppViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val binding = ItemAppCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AppViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AppViewHolder(
        private val binding: ItemAppCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: AppEntry) {
            val ctx = binding.root.context
            binding.tvAppName.text = entry.label
            binding.tvPackageName.text = entry.packageName

            if (entry.icon != null) {
                binding.ivAppIcon.setImageDrawable(entry.icon)
            } else {
                binding.ivAppIcon.setImageResource(R.drawable.ic_launcher)
            }

            binding.appCardRoot.isSelected = entry.isLocked

            if (entry.isLocked) {
                binding.ivLockIcon.setImageResource(R.drawable.ic_lock)
                binding.tvLockBadge.text = ctx.getString(R.string.badge_locked)
                binding.tvLockBadge.setBackgroundResource(R.drawable.bg_badge_locked)
                binding.tvLockBadge.setTextColor(ContextCompat.getColor(ctx, R.color.tv_text_on_accent))
            } else {
                binding.ivLockIcon.setImageResource(R.drawable.ic_lock_open)
                binding.tvLockBadge.text = ctx.getString(R.string.badge_unlocked)
                binding.tvLockBadge.setBackgroundResource(R.drawable.bg_badge_unlocked)
                binding.tvLockBadge.setTextColor(ContextCompat.getColor(ctx, R.color.tv_text_secondary))
            }

            binding.appCardRoot.setOnClickListener {
                onAppClick(entry)
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<AppEntry>() {
        override fun areItemsTheSame(oldItem: AppEntry, newItem: AppEntry): Boolean {
            return oldItem.packageName == newItem.packageName
        }

        override fun areContentsTheSame(oldItem: AppEntry, newItem: AppEntry): Boolean {
            return oldItem.packageName == newItem.packageName &&
                oldItem.label == newItem.label &&
                oldItem.isLocked == newItem.isLocked &&
                oldItem.isSystemApp == newItem.isSystemApp
        }
    }
}
