package com.veyra.vpn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivationCodeValidatorTest {

    @Test
    fun normalize_removesSeparatorsCaseAndWhitespace() {
        assertEquals("VEYRA2026", ActivationCodeValidator.normalize("  veyra-2026  "))
        assertEquals("ABCD1234", ActivationCodeValidator.normalize("ab cd-12_34"))
    }

    @Test
    fun previewCode_isAcceptedWithCommonFormatting() {
        assertTrue(ActivationCodeValidator.isAcceptedPreviewCode("VEYRA-2026"))
        assertTrue(ActivationCodeValidator.isAcceptedPreviewCode(" veyra 2026 "))
        assertFalse(ActivationCodeValidator.isAcceptedPreviewCode("VEYRA-2025"))
    }

    @Test
    fun usableFormat_requiresEightToTwentyCharacters() {
        assertFalse(ActivationCodeValidator.hasUsableFormat("1234567"))
        assertTrue(ActivationCodeValidator.hasUsableFormat("12345678"))
        assertTrue(ActivationCodeValidator.hasUsableFormat("1234-5678-9012-3456"))
        assertFalse(ActivationCodeValidator.hasUsableFormat("123456789012345678901"))
        assertFalse(ActivationCodeValidator.hasUsableFormat("--------"))
    }
}
