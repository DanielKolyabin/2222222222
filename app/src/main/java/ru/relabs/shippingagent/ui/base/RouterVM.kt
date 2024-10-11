package ru.relabs.shippingagent.ui.base


import org.koin.core.component.inject
import ru.relabs.shippingagent.root.MainRouter

abstract class RouterVM : BaseVM() {

    protected val router: MainRouter by inject()

    open fun onBack() {
        router.exit()
    }

}