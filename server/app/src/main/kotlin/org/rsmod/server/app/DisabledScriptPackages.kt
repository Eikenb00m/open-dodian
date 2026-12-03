package org.rsmod.server.app

/**
 * Packages whose plugin scripts are not started. A script is disabled when its class sits in one
 * of the [packages] or any sub-package of one; `org.rsmod.content.quest.area` does not match
 * `org.rsmod.content.quest.areas`. An entry may also be a full class name.
 */
class DisabledScriptPackages(packages: Collection<String>) {
    private val prefixes: List<String> =
        packages.map { it.trim().trimEnd('.') }.filter { it.isNotEmpty() }

    val isEmpty: Boolean
        get() = prefixes.isEmpty()

    fun disables(className: String): Boolean =
        prefixes.any { className == it || className.startsWith("$it.") }

    fun disables(type: Class<*>): Boolean = disables(type.name)
}
