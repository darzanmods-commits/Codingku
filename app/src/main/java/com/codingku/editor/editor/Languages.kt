package com.codingku.editor.editor

/**
 * How a language's source can be executed by the app.
 */
enum class RunKind {
    NONE,   // not executable here
    WEB,    // render in a WebView (html / css)
    JS,     // run inside a WebView and capture console output
    REMOTE  // send to a Piston-compatible remote executor
}

/**
 * Describes a programming language: file extensions, keywords used for highlighting and
 * auto-complete, comment styles and how it can be run.
 */
data class LanguageDef(
    val id: String,
    val name: String,
    val extensions: List<String>,
    val keywords: Set<String> = emptySet(),
    val types: Set<String> = emptySet(),
    val builtins: Set<String> = emptySet(),
    val lineComment: String? = null,
    val blockCommentStart: String? = null,
    val blockCommentEnd: String? = null,
    val stringDelimiters: List<Char> = listOf('"', '\''),
    val runKind: RunKind = RunKind.NONE,
    val pistonLanguage: String? = null
)

object Languages {

    private val KOTLIN = LanguageDef(
        id = "kotlin",
        name = "Kotlin",
        extensions = listOf("kt", "kts"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if",
            "in", "interface", "is", "null", "object", "package", "return", "super", "this",
            "throw", "true", "try", "typealias", "typeof", "val", "var", "when", "while",
            "by", "catch", "constructor", "delegate", "dynamic", "field", "file", "finally",
            "get", "import", "init", "param", "property", "receiver", "set", "setparam",
            "where", "actual", "abstract", "annotation", "companion", "const", "crossinline",
            "data", "enum", "expect", "external", "final", "infix", "inline", "inner", "internal",
            "lateinit", "noinline", "open", "operator", "out", "override", "private", "protected",
            "public", "reified", "sealed", "suspend", "tailrec", "vararg"
        ),
        types = setOf(
            "Int", "Long", "Double", "Float", "Short", "Byte", "Boolean", "Char", "String",
            "Any", "Unit", "Array", "List", "Map", "Set", "MutableList", "MutableMap",
            "Pair", "Triple", "Exception", "Throwable", "Number", "Nothing"
        ),
        builtins = setOf("println", "print", "run", "let", "also", "apply", "with", "use", "readLine"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "kotlin"
    )

    private val JAVA = LanguageDef(
        id = "java",
        name = "Java",
        extensions = listOf("java"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
            "const", "continue", "default", "do", "double", "else", "enum", "exports", "extends",
            "final", "finally", "float", "for", "goto", "if", "implements", "import", "instanceof",
            "int", "interface", "long", "native", "new", "package", "private", "protected", "public",
            "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
            "throw", "throws", "transient", "try", "var", "void", "volatile", "while", "true",
            "false", "null", "record", "sealed", "yield", "module", "requires", "opens", "to", "with"
        ),
        types = setOf(
            "String", "Integer", "Double", "Float", "Long", "Short", "Byte", "Boolean", "Character",
            "Object", "List", "Map", "Set", "Array", "Exception", "RuntimeException", "Throwable"
        ),
        builtins = setOf("System", "Math", "println", "print", "out", "err"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "java"
    )

    private val PYTHON = LanguageDef(
        id = "python",
        name = "Python",
        extensions = listOf("py", "pyw"),
        lineComment = "#",
        blockCommentStart = "\"\"\"",
        blockCommentEnd = "\"\"\"",
        keywords = setOf(
            "and", "as", "assert", "async", "await", "break", "class", "continue", "def", "del",
            "elif", "else", "except", "finally", "for", "from", "global", "if", "import", "in",
            "is", "lambda", "nonlocal", "not", "or", "pass", "raise", "return", "try", "while",
            "with", "yield", "True", "False", "None", "self"
        ),
        types = setOf(
            "int", "float", "str", "bool", "list", "dict", "set", "tuple", "bytes", "object",
            "Exception", "TypeError", "ValueError", "IndexError", "KeyError"
        ),
        builtins = setOf("print", "len", "range", "open", "input", "str", "int", "float", "list", "dict", "enumerate", "zip", "map", "filter"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "python"
    )

    private val JAVASCRIPT = LanguageDef(
        id = "javascript",
        name = "JavaScript",
        extensions = listOf("js", "mjs", "cjs"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "break", "case", "catch", "class", "const", "continue", "debugger", "default", "delete",
            "do", "else", "export", "extends", "finally", "for", "function", "if", "import", "in",
            "instanceof", "new", "return", "super", "switch", "this", "throw", "try", "typeof",
            "var", "void", "while", "with", "yield", "let", "static", "await", "async", "of",
            "true", "false", "null", "undefined", "NaN", "Infinity"
        ),
        types = setOf("Number", "String", "Boolean", "Object", "Array", "Symbol", "Map", "Set", "Promise", "JSON", "Math", "Date", "RegExp"),
        builtins = setOf("console", "document", "window", "setTimeout", "fetch", "parseInt", "parseFloat", "require"),
        runKind = RunKind.JS
    )

    private val TYPESCRIPT = LanguageDef(
        id = "typescript",
        name = "TypeScript",
        extensions = listOf("ts"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "break", "case", "catch", "class", "const", "continue", "debugger", "default", "delete",
            "do", "else", "enum", "export", "extends", "finally", "for", "function", "if", "import",
            "in", "instanceof", "new", "return", "super", "switch", "this", "throw", "try", "typeof",
            "var", "void", "while", "with", "yield", "let", "static", "await", "async", "of",
            "interface", "type", "namespace", "public", "private", "protected", "readonly", "implements",
            "true", "false", "null", "undefined"
        ),
        types = setOf("string", "number", "boolean", "any", "unknown", "never", "object", "Array", "Promise", "Map", "Set", "Record"),
        builtins = setOf("console", "document", "window", "setTimeout", "fetch"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "typescript"
    )

    private val HTML = LanguageDef(
        id = "html",
        name = "HTML",
        extensions = listOf("html", "htm"),
        blockCommentStart = "<!--",
        blockCommentEnd = "-->",
        runKind = RunKind.WEB
    )

    private val CSS = LanguageDef(
        id = "css",
        name = "CSS",
        extensions = listOf("css"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        runKind = RunKind.WEB
    )

    private val JSON = LanguageDef(
        id = "json",
        name = "JSON",
        extensions = listOf("json"),
        keywords = setOf("true", "false", "null"),
        runKind = RunKind.NONE
    )

    private val XML = LanguageDef(
        id = "xml",
        name = "XML",
        extensions = listOf("xml", "svg"),
        runKind = RunKind.NONE
    )

    private val C = LanguageDef(
        id = "c",
        name = "C",
        extensions = listOf("c", "h"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "auto", "break", "case", "char", "const", "continue", "default", "do", "double", "else",
            "enum", "extern", "float", "for", "goto", "if", "inline", "int", "long", "register",
            "return", "short", "signed", "sizeof", "static", "struct", "switch", "typedef", "union",
            "unsigned", "void", "volatile", "while", "true", "false", "NULL"
        ),
        types = setOf("int", "char", "float", "double", "long", "short", "unsigned", "signed", "void", "size_t", "FILE"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "c"
    )

    private val CPP = LanguageDef(
        id = "cpp",
        name = "C++",
        extensions = listOf("cpp", "cc", "cxx", "hpp", "hxx"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "alignas", "alignof", "and", "and_eq", "asm", "atomic_cancel", "auto", "bitand", "bitor",
            "bool", "break", "case", "catch", "class", "compl", "concept", "const", "consteval",
            "constexpr", "constinit", "continue", "decltype", "default", "delete", "do", "dynamic_cast",
            "else", "enum", "explicit", "export", "extern", "false", "for", "friend", "goto", "if",
            "inline", "new", "noexcept", "not", "not_eq", "nullptr", "operator", "or", "or_eq", "private",
            "protected", "public", "reflexpr", "register", "reinterpret_cast", "requires", "return",
            "static", "static_assert", "static_cast", "struct", "switch", "template", "this", "thread_local",
            "throw", "true", "try", "typedef", "typeid", "typename", "union", "using", "virtual", "void",
            "volatile", "while", "xor", "xor_eq"
        ),
        types = setOf("int", "char", "float", "double", "bool", "long", "short", "unsigned", "signed", "void", "string", "vector", "map", "set", "auto", "size_t"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "cpp"
    )

    private val CSHARP = LanguageDef(
        id = "csharp",
        name = "C#",
        extensions = listOf("cs"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "abstract", "as", "base", "bool", "break", "byte", "case", "catch", "char", "checked",
            "class", "const", "continue", "decimal", "default", "delegate", "do", "double", "else",
            "enum", "event", "explicit", "extern", "false", "finally", "fixed", "float", "for",
            "foreach", "goto", "if", "implicit", "in", "int", "interface", "internal", "is", "lock",
            "long", "namespace", "new", "null", "object", "operator", "out", "override", "params",
            "private", "protected", "public", "readonly", "ref", "return", "sbyte", "sealed", "short",
            "sizeof", "stackalloc", "static", "string", "struct", "switch", "this", "throw", "true",
            "try", "typeof", "uint", "ulong", "unchecked", "unsafe", "ushort", "using", "virtual",
            "void", "volatile", "while", "var"
        ),
        types = setOf("int", "string", "bool", "double", "float", "long", "object", "List", "Dictionary", "Task", "Exception"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "csharp"
    )

    private val GO = LanguageDef(
        id = "go",
        name = "Go",
        extensions = listOf("go"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "break", "case", "chan", "const", "continue", "default", "defer", "else", "fallthrough",
            "for", "func", "go", "goto", "if", "import", "interface", "map", "package", "range",
            "return", "select", "struct", "switch", "type", "var", "true", "false", "nil"
        ),
        types = setOf("int", "string", "bool", "float64", "byte", "rune", "error", "any"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "go"
    )

    private val RUST = LanguageDef(
        id = "rust",
        name = "Rust",
        extensions = listOf("rs"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "as", "break", "const", "continue", "crate", "dyn", "else", "enum", "extern", "false",
            "fn", "for", "if", "impl", "in", "let", "loop", "match", "mod", "move", "mut", "pub",
            "ref", "return", "self", "Self", "static", "struct", "super", "trait", "true", "type",
            "unsafe", "use", "where", "while", "async", "await"
        ),
        types = setOf("i32", "i64", "u32", "u64", "f32", "f64", "bool", "char", "str", "String", "Vec", "Option", "Result"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "rust"
    )

    private val PHP = LanguageDef(
        id = "php",
        name = "PHP",
        extensions = listOf("php"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "abstract", "and", "array", "as", "break", "callable", "case", "catch", "class", "clone",
            "const", "continue", "declare", "default", "die", "do", "echo", "else", "elseif", "empty",
            "enddeclare", "endfor", "endforeach", "endif", "endswitch", "endwhile", "eval", "exit",
            "extends", "final", "finally", "for", "foreach", "function", "global", "goto", "if",
            "implements", "include", "include_once", "instanceof", "insteadof", "interface", "isset",
            "list", "namespace", "new", "or", "print", "private", "protected", "public", "require",
            "require_once", "return", "static", "switch", "throw", "trait", "try", "unset", "use",
            "var", "while", "xor", "yield", "true", "false", "null"
        ),
        types = setOf("int", "float", "string", "bool", "array", "object", "callable", "iterable", "void", "mixed"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "php"
    )

    private val SQL = LanguageDef(
        id = "sql",
        name = "SQL",
        extensions = listOf("sql"),
        keywords = setOf(
            "select", "from", "where", "insert", "into", "values", "update", "set", "delete", "create",
            "table", "drop", "alter", "join", "left", "right", "inner", "outer", "on", "group", "by",
            "order", "having", "limit", "distinct", "as", "and", "or", "not", "null", "is", "in",
            "like", "between", "count", "sum", "avg", "min", "max", "index", "view", "primary", "key",
            "foreign", "references", "default", "constraint", "union", "all", "case", "when", "then", "else", "end"
        ),
        types = emptySet(),
        runKind = RunKind.NONE
    )

    private val DART = LanguageDef(
        id = "dart",
        name = "Dart",
        extensions = listOf("dart"),
        lineComment = "//",
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "abstract", "as", "assert", "async", "await", "break", "case", "catch", "class", "const",
            "continue", "default", "deferred", "do", "dynamic", "else", "enum", "export", "extends",
            "external", "factory", "false", "final", "finally", "for", "get", "hide", "if", "implements",
            "import", "in", "interface", "is", "library", "new", "null", "on", "operator", "part",
            "rethrow", "return", "set", "show", "static", "super", "switch", "sync", "this", "throw",
            "true", "try", "typedef", "var", "void", "while", "with", "yield"
        ),
        types = setOf("int", "double", "String", "bool", "List", "Map", "Set", "Future", "Stream", "Object", "dynamic"),
        runKind = RunKind.REMOTE,
        pistonLanguage = "dart"
    )

    private val SHELL = LanguageDef(
        id = "shell",
        name = "Shell",
        extensions = listOf("sh", "bash"),
        lineComment = "#",
        keywords = setOf(
            "if", "then", "else", "elif", "fi", "for", "while", "do", "done", "case", "esac", "function",
            "return", "exit", "echo", "export", "source", "cd", "pwd", "ls", "cat", "mkdir", "rm", "cp", "mv"
        ),
        runKind = RunKind.NONE
    )

    private val YAML = LanguageDef(
        id = "yaml",
        name = "YAML",
        extensions = listOf("yml", "yaml"),
        runKind = RunKind.NONE
    )

    private val MARKDOWN = LanguageDef(
        id = "markdown",
        name = "Markdown",
        extensions = listOf("md", "markdown"),
        runKind = RunKind.NONE
    )

    private val PLAINTEXT = LanguageDef(
        id = "plaintext",
        name = "Plain Text",
        extensions = listOf("txt", "text"),
        runKind = RunKind.NONE
    )

    val ALL: List<LanguageDef> = listOf(
        KOTLIN, JAVA, PYTHON, JAVASCRIPT, TYPESCRIPT, HTML, CSS, JSON, XML, C, CPP, CSHARP,
        GO, RUST, PHP, SQL, DART, SHELL, YAML, MARKDOWN, PLAINTEXT
    )

    private val byExtension = buildMap {
        for (lang in ALL) for (ext in lang.extensions) put(ext.lowercase(), lang)
    }

    /** Resolve a language definition from a file name / extension. */
    fun fromFileName(name: String): LanguageDef {
        val ext = name.substringAfterLast('.', "").lowercase()
        return byExtension[ext] ?: PLAINTEXT
    }
}
