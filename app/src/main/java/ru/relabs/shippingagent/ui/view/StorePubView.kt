package ru.relabs.shippingagent.ui.view

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.core.text.HtmlCompat
import ru.relabs.shippingagent.data.database.StorePublication
import ru.relabs.shippingagent.databinding.ItemStorePubBinding
import ru.relabs.shippingagent.ui.design.Colors

class StorePubView @kotlin.jvm.JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val binding = ItemStorePubBinding.inflate(LayoutInflater.from(context), this, true)

    companion object {
        fun bindPublication(binding: ItemStorePubBinding, publication: StorePublication) {
            binding.pubName.text = HtmlCompat.fromHtml(publication.name, HtmlCompat.FROM_HTML_MODE_COMPACT)
            binding.timePlan.text = publication.planTime
            binding.timeActual.text = publication.actualTime
            binding.total.text = publication.editionCount.toString()
            binding.packs.text = publication.packCount.toString()
            binding.leftover.text = publication.leftoverCount.toString()
            binding.auto.text = publication.carNumber
            binding
                .run { listOf(total, packs, leftover) }
                .forEach { v ->
                    v.setTextColor(Colors.normalize(publication.editionCountColor ?: Colors.textPrimary()))
                }
        }
    }

}
