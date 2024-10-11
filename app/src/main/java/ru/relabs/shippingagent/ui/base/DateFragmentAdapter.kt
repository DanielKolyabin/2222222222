package ru.relabs.shippingagent.ui.base

import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import org.threeten.bp.LocalDate

open class FragmentPagerAdapter<T, F : Fragment>(
    protected val fragment: Fragment,
    protected val builder: (T) -> F,
) : FragmentStateAdapter(fragment.childFragmentManager, fragment.lifecycle) {

    protected val items = mutableListOf<T>()

    open fun setItems(new: List<T>) {
        items.clear()
        items.addAll(new)
        notifyDataSetChanged()
    }

    fun getFragment(itemID: Long): F? {
        val tag = "f$itemID"
        return fragment.childFragmentManager.findFragmentByTag(tag)?.let { it as F }
    }

    override fun getItemCount(): Int = items.count()

    override fun createFragment(position: Int): Fragment {
        return builder(items[position])
    }

}

class DatePagerAdapter<F : Fragment>(
    fragment: Fragment,
    builder: (date: LocalDate) -> F,
) : FragmentPagerAdapter<LocalDate, F>(fragment, builder) {

    override fun getItemId(position: Int): Long {
        return items.getOrNull(position)?.toEpochDay() ?: RecyclerView.NO_ID
    }

    override fun containsItem(itemId: Long): Boolean {
        return items.any { it.toEpochDay() == itemId }
    }

    fun setupForPager(pager: ViewPager2, onSelected: (LocalDate, F) -> Unit) {
        pager.adapter = this
        pager.offscreenPageLimit = 2
        pager.registerOnPageChangeCallback(onPageChangeCallback(onSelected))
    }

    private fun onPageChangeCallback(onSelected: (LocalDate, F) -> Unit): ViewPager2.OnPageChangeCallback {
        return object : ViewPager2.OnPageChangeCallback() {

            override fun onPageScrollStateChanged(state: Int) {
            }

            override fun onPageSelected(position: Int) {
                getFragment(getItemId(position))?.let { f -> onSelected(LocalDate.ofEpochDay(getItemId(position)), f) }
            }
        }
    }
}

class CalendarPagerAdapter<F : Fragment>(
    fragment: Fragment,
    builder: (date: LocalDate) -> F,
    private val now: LocalDate = LocalDate.now(),
) : FragmentPagerAdapter<LocalDate, F>(fragment, builder) {

    private var before = 5
    private var after = 5

    init {
        items.addAll((0 until (before + after + 1L)).map { now.plusDays(it - before) })
    }

    override fun getItemId(position: Int): Long {
        return now.plusDays((position - before).toLong()).toEpochDay()
    }

    override fun containsItem(itemId: Long): Boolean {
        val date = LocalDate.ofEpochDay(itemId)
        val firstDate = now.minusDays(before.toLong() - 1)
        val lastDate = now.plusDays(after.toLong())
        return date in firstDate..lastDate
    }

    fun setupForPager(pager: ViewPager2, onSelected: (LocalDate) -> Unit) {
        pager.adapter = this
        pager.offscreenPageLimit = 2
        pager.registerOnPageChangeCallback(onPageChangeCallback(pager, onSelected))
        pager.post { pager.setCurrentItem(before, false) }
    }

    private fun onPageChangeCallback(
        pager: ViewPager2,
        onSelected: (LocalDate) -> Unit,
    ): ViewPager2.OnPageChangeCallback {
        return object : ViewPager2.OnPageChangeCallback() {

            private var action: (() -> Unit)? = null

            override fun onPageScrollStateChanged(state: Int) {
                if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    pager.post {
                        action?.invoke()
                        action = null
                    }
                }
            }

            override fun onPageSelected(position: Int) {
                onSelected(LocalDate.ofEpochDay(getItemId(position)))
                if (position == 3) {
                    action = {
                        before += 10
                        items.addAll(0, (0 until 10).map { LocalDate.ofEpochDay(getItemId(it)) })
                        notifyDataSetChanged()
                        pager.setCurrentItem(10 + position, false)
                    }
                } else if (position == itemCount - 1) {
                    action = {
                        items.addAll((0 until 10L).map { now.plusDays(after + it + 1) })
                        after += 10
                        notifyDataSetChanged()
                    }
                }
            }
        }
    }
}

