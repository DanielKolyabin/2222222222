package ru.relabs.shippingagent.utils

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.text.style.ClickableSpan
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.annotation.StringRes
import com.github.razir.progressbutton.hideProgress
import com.github.razir.progressbutton.showProgress
import com.hannesdorfmann.adapterdelegates4.ListDelegationAdapter
import ru.relabs.shippingagent.ui.design.Colors

fun Resources.dip(size: Int): Float {
    return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, size.toFloat(), displayMetrics)
}

fun View.dip(size: Int): Int = resources.dip(size).toInt()

fun Resources.sp(size: Int): Float {
    return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size.toFloat(), displayMetrics)
}

fun View.sp(size: Int): Int = resources.sp(size).toInt()

fun <T : List<*>> ListDelegationAdapter<T>.replaceItems(items: T) {
    this.items = items
    notifyDataSetChanged()
}

fun <V : TextView> V.renderLoading(isLoading: Boolean, @StringRes textRes: Int) {
    if (isLoading) {
        showProgress {
            progressColor = Colors.white()
        }
    } else {
        hideProgress(textRes)
    }
}

fun Context.makeCall(phone: String) {
    phone.split(",").firstOrNull()
        ?.let { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))) }
}

fun spanClickable(f: (View) -> Unit): ClickableSpan = object : ClickableSpan() {
    override fun onClick(widget: View) {
        f(widget)
    }

}