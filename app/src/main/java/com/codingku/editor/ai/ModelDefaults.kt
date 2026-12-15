package com.codingku.editor.ai

/**
 * Default AI assistant connection.
 *
 * NOTE: This API key is provided by the project owner and is committed as a sensible default so the
 * assistant works out of the box. It can be overridden (or cleared) at any time from Settings.
 * Treat it like a password and avoid sharing the repository publicly with the key intact.
 */
object ModelDefaults {
    const val API_KEY = "bwr_live_dmhox9mfw1ngaiuqnophi1fze11glyknzjszm1vb"
    const val BASE_URL = "https://router.bangunweb.com/v1"
    const val MODEL = "deepseek-v4-flash"

    /** Optional Piston-compatible endpoint used by "Run" for non-web languages. */
    const val DEFAULT_RUN_ENDPOINT = ""
}
