package ru.relabs.shippingagent.domain.usecase

import com.github.florent37.runtimepermission.PermissionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class PermissionsUC(
    private val internal: suspend (permissions: List<String>) -> PermissionResult
) {
    suspend fun askPermission(permissions: List<String>): EitherE<PermissionResult> =
        io { withContext(Dispatchers.Main) { internal(permissions) } }
}