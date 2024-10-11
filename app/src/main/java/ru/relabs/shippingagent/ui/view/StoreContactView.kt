package ru.relabs.shippingagent.ui.view

import android.content.Context
import android.text.method.LinkMovementMethod
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import ru.relabs.shippingagent.data.database.ContactInfo
import ru.relabs.shippingagent.databinding.ViewStoreContactBinding
import ru.relabs.shippingagent.utils.makeCall
import ru.relabs.shippingagent.utils.spanClickable

class StoreContactView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val binding = ViewStoreContactBinding.inflate(LayoutInflater.from(context), this, true)

    init {
        binding.phone.movementMethod = LinkMovementMethod.getInstance()
    }

    fun setContact(contact: ContactInfo) {
        binding.name.text = contact.name
        binding.phone.text = buildSpannedString {
            contact.phone
                .split(",")
                .map { p -> p.trim() }
                .map { p -> p to spanClickable { v -> v.context.makeCall(p) } }
                .forEachIndexed { idx, (p, s) -> inSpans(s) { append("\n".takeIf { idx > 0 }.orEmpty() + p) } }
        }
    }

}