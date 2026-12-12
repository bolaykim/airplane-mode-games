package com.airplanemodegames.i18n

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageManagerTest {

    @Test
    fun `fromCode resolves language tags accurately`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en-US"))
        assertEquals(AppLanguage.TURKISH, AppLanguage.fromCode("tr_TR"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromCode("DE"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromCode("fr-FR"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("es-ES"))
        assertEquals(AppLanguage.CHINESE, AppLanguage.fromCode("zh-CN"))
        assertEquals(null, AppLanguage.fromCode("unknown"))
    }

    @Test
    fun `trText returns matching translation for all six languages`() {
        val sample = { lang: AppLanguage ->
            trText(
                en = "Settings",
                tr = "Ayarlar",
                de = "Einstellungen",
                fr = "Paramètres",
                es = "Ajustes",
                zh = "设置",
                lang = lang
            )
        }
        assertEquals("Settings", sample(AppLanguage.ENGLISH))
        assertEquals("Ayarlar", sample(AppLanguage.TURKISH))
        assertEquals("Einstellungen", sample(AppLanguage.GERMAN))
        assertEquals("Paramètres", sample(AppLanguage.FRENCH))
        assertEquals("Ajustes", sample(AppLanguage.SPANISH))
        assertEquals("设置", sample(AppLanguage.CHINESE))
    }
}
