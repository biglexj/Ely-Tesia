package com.biglexj.elytesia.theme

object ThemeDefaults {
    val Aurora = ElyThemeDefinition(
        id = "com.biglexj.aurora",
        name = "Aurora",
        author = "biglexj",
        description = "Tema original oscuro de Ely-Tesia.",
        builtIn = true,
        material = MaterialThemeTokens(
            primary = "#5B4CFF", onPrimary = "#FFFFFF",
            primaryContainer = "#302A78", onPrimaryContainer = "#E5E1FF",
            secondary = "#00C7B1", onSecondary = "#001F1B",
            secondaryContainer = "#004F47", onSecondaryContainer = "#A5F2E8",
            tertiary = "#FB7793", onTertiary = "#3B0715",
            background = "#0F172A", onBackground = "#F8FAFC",
            surface = "#1E293B", onSurface = "#F8FAFC",
            surfaceVariant = "#334155", onSurfaceVariant = "#CBD5E1",
            error = "#FFD166", onError = "#2C1C00", outline = "#64748B"
        ),
        music = MusicThemeTokens(
            leftHand = "#00C7B1", rightHand = "#5B4CFF", neutralTrack = "#FFE6CA",
            whiteKey = "#E2E8F0", whiteKeyPressed = "#00C7B1",
            blackKey = "#0F172A", blackKeyPressed = "#FB7793",
            correctNote = "#00C7B1", wrongNote = "#FFD166", waitingNote = "#FB7793",
            particleLeft = "#00C7B1CC", particleRight = "#5B4CFFCC"
        )
    )

    val Classic = ElyThemeDefinition(
        id = "com.biglexj.classic",
        name = "Clásico",
        author = "biglexj",
        description = "Marfil, granate y azul de concierto.",
        builtIn = true,
        material = MaterialThemeTokens(
            primary = "#A43D52", onPrimary = "#FFFFFF",
            primaryContainer = "#5A1727", onPrimaryContainer = "#FFD9DF",
            secondary = "#3E6C8C", onSecondary = "#FFFFFF",
            secondaryContainer = "#18364A", onSecondaryContainer = "#C9E6FF",
            tertiary = "#D5A021", onTertiary = "#261A00",
            background = "#171411", onBackground = "#F5EEE4",
            surface = "#24201C", onSurface = "#F5EEE4",
            surfaceVariant = "#3A342E", onSurfaceVariant = "#D8CEC3",
            error = "#FFB4AB", onError = "#690005", outline = "#8E8378"
        ),
        music = MusicThemeTokens(
            leftHand = "#3E8EAF", rightHand = "#B8485F", neutralTrack = "#D5A021",
            whiteKey = "#F1E5D2", whiteKeyPressed = "#3E8EAF",
            blackKey = "#191512", blackKeyPressed = "#B8485F",
            correctNote = "#70B77E", wrongNote = "#FFB347", waitingNote = "#D5A021",
            particleLeft = "#3E8EAFCC", particleRight = "#B8485FCC"
        )
    )

    val AuroraLight = ElyThemeDefinition(
        id = "com.biglexj.aurora",
        name = "Aurora",
        author = "biglexj",
        description = "Tema compartido del ecosistema con acento Ely turquesa.",
        mode = ThemeMode.LIGHT,
        builtIn = true,
        material = MaterialThemeTokens(
            primary = "#00695F", onPrimary = "#FFFFFF",
            primaryContainer = "#D4EFE8", onPrimaryContainer = "#00201B",
            secondary = "#00C9B9", onSecondary = "#000000",
            secondaryContainer = "#EAF6F1", onSecondaryContainer = "#00201B",
            tertiary = "#5B4CFF", onTertiary = "#FFFFFF",
            background = "#FAFFFD", onBackground = "#000000",
            surface = "#F6FBF9", onSurface = "#000000",
            surfaceVariant = "#EAF6F1", onSurfaceVariant = "#51665E",
            error = "#C81E4A", onError = "#FFFFFF", outline = "#C3DAD3"
        ),
        music = MusicThemeTokens(
            leftHand = "#00695F", rightHand = "#5B4CFF", neutralTrack = "#D97706",
            whiteKey = "#FFFFFF", whiteKeyPressed = "#00C9B9",
            blackKey = "#142723", blackKeyPressed = "#EC4899",
            correctNote = "#059669", wrongNote = "#C81E4A", waitingNote = "#D97706",
            particleLeft = "#00C9B9CC", particleRight = "#5B4CFFCC"
        )
    )

    val ClassicLight = ElyThemeDefinition(
        id = "com.biglexj.classic",
        name = "Clásico",
        author = "biglexj",
        description = "Marfil, granate y azul de concierto.",
        mode = ThemeMode.LIGHT,
        builtIn = true,
        material = MaterialThemeTokens(
            primary = "#A43D52", onPrimary = "#FFFFFF",
            primaryContainer = "#FFD9DF", onPrimaryContainer = "#400012",
            secondary = "#3E6C8C", onSecondary = "#FFFFFF",
            secondaryContainer = "#D3E7F5", onSecondaryContainer = "#0F293A",
            tertiary = "#9A6B00", onTertiary = "#FFFFFF",
            background = "#FBF7F1", onBackground = "#1D1814",
            surface = "#F5EEE4", onSurface = "#1D1814",
            surfaceVariant = "#EAE0D2", onSurfaceVariant = "#5C5147",
            error = "#BA1A1A", onError = "#FFFFFF", outline = "#CFC2B2"
        ),
        music = MusicThemeTokens(
            leftHand = "#3E6C8C", rightHand = "#A43D52", neutralTrack = "#9A6B00",
            whiteKey = "#FFFDF9", whiteKeyPressed = "#3E8EAF",
            blackKey = "#24201C", blackKeyPressed = "#A43D52",
            correctNote = "#2E7D32", wrongNote = "#C81E4A", waitingNote = "#B4690E",
            particleLeft = "#3E6C8CCC", particleRight = "#A43D52CC"
        )
    )

    val builtIns = listOf(Aurora, Classic)

    fun byId(id: String?): ElyThemeDefinition = builtIns.firstOrNull { it.id == id } ?: Aurora

    fun resolve(id: String?, darkTheme: Boolean): ElyThemeDefinition = when (id) {
        Classic.id -> if (darkTheme) Classic else ClassicLight
        else -> if (darkTheme) Aurora else AuroraLight
    }
}
