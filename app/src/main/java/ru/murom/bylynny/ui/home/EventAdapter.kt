package ru.murom.bylynny.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ru.murom.bylynny.databinding.ItemEventCardBinding
import ru.murom.bylynny.model.Event

/**
 * Адаптер списка карточек мероприятий для витрины «Былинный.Муром».
 */
class EventAdapter(
    private var items: List<Event>,
    private var favoriteIds: Set<Long>,
    private val onEventClick: (Event) -> Unit,
    private val onFavoriteClick: (Event) -> Unit
) : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {

    inner class EventViewHolder(val binding: ItemEventCardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val binding = ItemEventCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return EventViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = items[position]
        with(holder.binding) {
            val context = root.context
            val key = event.imageKey?.trim().orEmpty()
            val resId = if (key.isNotEmpty()) {
                context.resources.getIdentifier(key, "drawable", context.packageName)
            } else {
                0
            }

            if (resId != 0) {
                ivEventPhoto.setImageResource(resId)
            } else {
                ivEventPhoto.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            tvEventTypeAndAge.text = "${event.typeName} • ${event.ageRating}"
            tvEventTitle.text = event.title
            tvEventShortDesc.text = event.shortDescription

            val priceText = if (event.price == 0) "Бесплатно" else "${event.price} ₽"
            tvEventMeta.text = "${event.eventDate} в ${event.startTime} • ${event.location} • $priceText"

            val isFav = favoriteIds.contains(event.id)
            btnFavorite.setImageResource(
                if (isFav) android.R.drawable.btn_star_big_on
                else android.R.drawable.btn_star_big_off
            )

            root.setOnClickListener { onEventClick(event) }
            btnFavorite.setOnClickListener { onFavoriteClick(event) }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<Event>, newFavoriteIds: Set<Long>) {
        items = newItems
        favoriteIds = newFavoriteIds
        notifyDataSetChanged()
    }
}