package com.devzakaria.dharerhisab.data.locale

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `empty tags mean follow the phone`() {
        assertThat(AppLanguage.fromTags("")).isEqualTo(AppLanguage.SYSTEM)
    }

    @Test
    fun `bangla tags with or without region map to BANGLA`() {
        assertThat(AppLanguage.fromTags("bn")).isEqualTo(AppLanguage.BANGLA)
        assertThat(AppLanguage.fromTags("bn-BD")).isEqualTo(AppLanguage.BANGLA)
        assertThat(AppLanguage.fromTags("bn-IN,en-US")).isEqualTo(AppLanguage.BANGLA)
    }

    @Test
    fun `english tags map to ENGLISH`() {
        assertThat(AppLanguage.fromTags("en-US")).isEqualTo(AppLanguage.ENGLISH)
    }

    @Test
    fun `unsupported languages fall back to SYSTEM`() {
        assertThat(AppLanguage.fromTags("fr-FR")).isEqualTo(AppLanguage.SYSTEM)
    }
}
