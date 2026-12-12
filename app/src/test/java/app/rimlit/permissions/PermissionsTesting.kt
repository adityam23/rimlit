package app.rimlit.permissions

internal fun statusesMissing(vararg missing: PermissionKind): List<PermissionStatus> =
    PermissionKind.entries.map { PermissionStatus(it, granted = it !in missing) }

internal fun statusesGranting(vararg granted: PermissionKind): List<PermissionStatus> =
    statusesMissing(*(PermissionKind.entries - granted.toSet()).toTypedArray())
