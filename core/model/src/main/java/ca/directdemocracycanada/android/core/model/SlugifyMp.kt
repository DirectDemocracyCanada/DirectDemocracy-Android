package ca.directdemocracycanada.android.core.model

import java.text.Normalizer

/** Kotlin copy of the website's `slugifyMp` (apps/web/lib/slugify.ts). Website MP links are `/mp/{slug}`. */
fun slugifyMp(name: String): String =
    Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace(Regex("[̀-ͯ]"), "")
        .replace(Regex("['’ʼ]"), "")
        .replace(".", "")
        .replace(Regex("\\s+"), "-")
        .replace(Regex("[^a-zA-Z0-9-]"), "")
        .replace(Regex("-{2,}"), "-")
        .trim('-')
        .lowercase()
