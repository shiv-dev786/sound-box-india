package com.soundbox.india.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiQrGeneratorTest {

    @Test
    fun validatesStandardNpciUpiIdsAndRejectsSpacesOrMalformed() {
        assertTrue(UpiQrGenerator.isValidUpiId("merchant.shop@okaxis"))
        assertTrue(UpiQrGenerator.isValidUpiId("9876543210@ybl"))
        assertTrue(UpiQrGenerator.isValidUpiId("shop_123-pay@icici"))
        assertFalse(UpiQrGenerator.isValidUpiId(""))
        assertFalse(UpiQrGenerator.isValidUpiId("a@b"))
        assertFalse(UpiQrGenerator.isValidUpiId("shop name@okaxis"))
        assertFalse(UpiQrGenerator.isValidUpiId("invalidvpa"))
        assertFalse(UpiQrGenerator.isValidUpiId("merchant@"))
        assertFalse(UpiQrGenerator.isValidUpiId("@okaxis"))
    }

    @Test
    fun buildsUniversalNpciPayUriWithoutFixedAmountOrUnverifiedTags() {
        val uri = UpiQrGenerator.buildUpiUri("  sharma.store@okhdfcbank ", "Sharma Kirana Store")
        assertEquals(
            "upi://pay?pa=sharma.store@okhdfcbank&pn=Sharma%20Kirana%20Store&cu=INR",
            uri
        )
        assertFalse(uri.contains("&am="))
        assertFalse(uri.contains("&tr="))
    }

    @Test
    fun blankShopNameFallsBackToMerchant() {
        val uri = UpiQrGenerator.buildUpiUri("shop@upi", "   ")
        assertEquals("upi://pay?pa=shop@upi&pn=Merchant&cu=INR", uri)
    }
}
