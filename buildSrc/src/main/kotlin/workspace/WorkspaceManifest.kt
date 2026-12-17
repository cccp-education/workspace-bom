package workspace

/**
 * GBL-017 D2 — the generator's projection of `sources.yml`.
 *
 * The *authority* for strictness is the `conventions` guard
 * (`build.sources.SourceManifest` + `SourceManifestAudit`, run as
 * `verifySourceManifest` on every `check`): it owns the bidirectional catalogue
 * audit and the `version`/`mode`/`layer` vocabulary. This reader understands
 * exactly the six fields the umbrella needs and refuses everything else, so a
 * manifest reshaped differently fails **loudly** here instead of being silently
 * half-read.
 *
 * Why local instead of reusing the conventions model: a session never publishes
 * (GBL-017 D12), so a new conventions release cannot be consumed; and buildSrc
 * cannot depend on the conventions plugin jar without leaking its plugin
 * descriptors onto the build-script classpath (the main build requests those
 * ids *with a version*). The logic is workspace-specific — one umbrella exists.
 *
 * Pure: no Gradle type, unit-testable.
 */
data class WorkspaceManifest(
    val version: Int,
    val entries: List<Entry>,
    val errors: List<String>,
) {
    data class Entry(
        val alias: String,
        val group: String,
        val name: String,
        val layer: String,
        val repo: String,
        val subdir: String,
        val mode: String,
    )

    companion object {
        const val SUPPORTED_VERSION = 1
        val MODES = setOf("source", "artifact", "auto")
        val LAYERS = setOf("N0", "N1", "N2", "N3", "N4")
        private val REQUIRED_FIELDS = listOf("group", "name", "layer", "repo", "subdir", "mode")

        fun parse(text: String): WorkspaceManifest {
            var version = -1
            val entries = linkedMapOf<String, Entry>()
            val errors = mutableListOf<String>()
            var current: String? = null
            var fields = linkedMapOf<String, String>()
            var inArtifacts = false

            text.split("\n").forEachIndexed { index, raw ->
                val lineNumber = index + 1
                val line = raw.removeSuffix("\r")
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEachIndexed

                if (!inArtifacts) {
                    when {
                        trimmed.startsWith("version:") -> {
                            val value = trimmed.removePrefix("version:").trim()
                            version =
                                value.toIntOrNull() ?: run {
                                    errors += "line $lineNumber: version must be an integer (was '$value')"
                                    -1
                                }
                        }
                        trimmed == "artifacts:" -> inArtifacts = true
                        else -> errors += "line $lineNumber: expected 'version:' or 'artifacts:' at top level"
                    }
                    return@forEachIndexed
                }

                when {
                    line.startsWith("    ") -> {
                        if (current == null) {
                            errors += "line $lineNumber: field '$trimmed' without an entry"
                            return@forEachIndexed
                        }
                        val colon = trimmed.indexOf(':')
                        if (colon <= 0) {
                            errors += "line $lineNumber: field must be 'key: value'"
                            return@forEachIndexed
                        }
                        val key = trimmed.substring(0, colon).trim()
                        if (key !in REQUIRED_FIELDS) {
                            errors += "line $lineNumber: unsupported field '$key' " +
                                "(the generator reads ${REQUIRED_FIELDS.joinToString()})"
                            return@forEachIndexed
                        }
                        if (fields.put(key, trimmed.substring(colon + 1).trim()) != null) {
                            errors += "line $lineNumber: duplicate field '$key'"
                        }
                    }
                    line.startsWith("  ") -> {
                        flush(current, fields, entries, errors)
                        if (!trimmed.endsWith(":")) {
                            errors += "line $lineNumber: entry must be 'alias:' (got '$trimmed')"
                            current = null
                        } else {
                            val alias = trimmed.removeSuffix(":").trim()
                            if (alias.isEmpty()) {
                                errors += "line $lineNumber: blank entry alias"
                                current = null
                            } else {
                                if (entries.containsKey(alias)) {
                                    errors += "line $lineNumber: duplicate entry '$alias'"
                                }
                                current = alias
                            }
                        }
                        fields = linkedMapOf()
                    }
                    else -> errors += "line $lineNumber: indentation must be 2 spaces (entry) or 4 spaces (field)"
                }
            }

            flush(current, fields, entries, errors)
            if (version < 0) errors += "missing top-level 'version:'"
            if (!inArtifacts) errors += "missing top-level 'artifacts:'"
            if (version > SUPPORTED_VERSION) errors += "unsupported manifest version $version"
            return WorkspaceManifest(version, entries.values.toList(), errors)
        }

        private fun flush(
            alias: String?,
            fields: Map<String, String>,
            entries: MutableMap<String, Entry>,
            errors: MutableList<String>,
        ) {
            if (alias == null) return
            for (required in REQUIRED_FIELDS) {
                if (fields[required].isNullOrEmpty()) {
                    errors += "$alias: missing required field '$required'"
                }
            }
            if (entries.containsKey(alias)) return
            val layer = fields["layer"] ?: ""
            if (layer.isNotEmpty() && layer !in LAYERS) errors += "$alias: invalid layer '$layer'"
            val mode = fields["mode"] ?: ""
            if (mode.isNotEmpty() && mode !in MODES) errors += "$alias: invalid mode '$mode'"
            entries[alias] =
                Entry(
                    alias = alias,
                    group = fields["group"] ?: "",
                    name = fields["name"] ?: "",
                    layer = layer,
                    repo = fields["repo"] ?: "",
                    subdir = fields["subdir"] ?: "",
                    mode = mode,
                )
        }
    }
}
