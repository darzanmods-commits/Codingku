package com.codingku.editor.editor

/**
 * Small library of code snippets used for auto-completion.
 * `$name` style placeholders are inserted verbatim (the editor keeps them as plain text).
 */
data class Snippet(val label: String, val body: String, val desc: String = "")

object Snippets {
    private val map: Map<String, List<Snippet>> = mapOf(
        "kotlin" to listOf(
            Snippet("fun", "fun ${'$'}name() {\n    \n}", "function"),
            Snippet("main", "fun main() {\n    \n}", "main"),
            Snippet("for", "for (i in 0 until ${'$'}n) {\n    \n}", "for loop"),
            Snippet("if", "if (${'$'}cond) {\n    \n}", "if"),
            Snippet("when", "when (${'$'}x) {\n    ${'$'}a -> {}\n    else -> {}\n}", "when"),
            Snippet("class", "class ${'$'}Name {\n    \n}", "class"),
        ),
        "java" to listOf(
            Snippet("main", "public static void main(String[] args) {\n    \n}", "main"),
            Snippet("for", "for (int i = 0; i < ${'$'}n; i++) {\n    \n}", "for loop"),
            Snippet("if", "if (${'$'}cond) {\n    \n}", "if"),
            Snippet("class", "public class ${'$'}Name {\n    \n}", "class"),
        ),
        "python" to listOf(
            Snippet("def", "def ${'$'}name():\n    ", "function"),
            Snippet("main", "if __name__ == \"__main__\":\n    ", "main"),
            Snippet("for", "for i in range(${'$'}n):\n    ", "for loop"),
            Snippet("if", "if ${'$'}cond}:\n    ", "if"),
            Snippet("class", "class ${'$'}Name:\n    def __init__(self):\n        ", "class"),
        ),
        "javascript" to listOf(
            Snippet("fun", "function ${'$'}name() {\n    \n}", "function"),
            Snippet("arrow", "const ${'$'}name = (${'$'}args) => {\n    \n};", "arrow function"),
            Snippet("for", "for (let i = 0; i < ${'$'}n; i++) {\n    \n}", "for loop"),
            Snippet("if", "if (${'$'}cond) {\n    \n}", "if"),
            Snippet("log", "console.log(${'$'}x);", "log"),
        ),
        "typescript" to listOf(
            Snippet("fun", "function ${'$'}name(): void {\n    \n}", "function"),
            Snippet("iface", "interface ${'$'}Name {\n    \n}", "interface"),
            Snippet("if", "if (${'$'}cond) {\n    \n}", "if"),
        ),
        "html" to listOf(
            Snippet(
                "html5",
                "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"utf-8\">\n  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n  <title>${'$'}title</title>\n</head>\n<body>\n  \n</body>\n</html>",
                "HTML5 template"
            ),
        ),
        "css" to listOf(
            Snippet("rule", "${'$'}selector {\n  \n}", "rule"),
        ),
        "c" to listOf(
            Snippet("main", "int main(int argc, char** argv) {\n    \n    return 0;\n}", "main"),
            Snippet("for", "for (int i = 0; i < ${'$'}n; i++) {\n    \n}", "for loop"),
            Snippet("if", "if (${'$'}cond) {\n    \n}", "if"),
        ),
        "cpp" to listOf(
            Snippet("main", "int main() {\n    \n    return 0;\n}", "main"),
            Snippet("class", "class ${'$'}Name {\npublic:\n    \n};", "class"),
            Snippet("for", "for (int i = 0; i < ${'$'}n; i++) {\n    \n}", "for loop"),
        ),
        "go" to listOf(
            Snippet("main", "func main() {\n    \n}", "main"),
            Snippet("for", "for i := 0; i < ${'$'}n; i++ {\n    \n}", "for loop"),
            Snippet("func", "func ${'$'}name() {\n    \n}", "function"),
        ),
        "rust" to listOf(
            Snippet("main", "fn main() {\n    \n}", "main"),
            Snippet("for", "for i in 0..${'$'}n {\n    \n}", "for loop"),
            Snippet("fn", "fn ${'$'}name() {\n    \n}", "function"),
        ),
        "php" to listOf(
            Snippet("echo", "echo \"${'$'}text\";", "echo"),
            Snippet("if", "if (${'$'}cond) {\n    \n}", "if"),
            Snippet("func", "function ${'$'}name() {\n    \n}", "function"),
        ),
    )

    fun forLanguage(id: String, prefix: String): List<Snippet> =
        (map[id] ?: emptyList()).filter { it.label.startsWith(prefix, ignoreCase = true) }
}
