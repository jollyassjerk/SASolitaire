package com.example

import com.example.solitaire.data.SupportTipHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SupportTipHelperTest {

    @Test
    fun normalizeTipUrl_handlesVenmoHandlesAndUrls() {
        assertEquals(
            "https://venmo.com/u/jollyassjerk",
            SupportTipHelper.normalizeTipUrl("@jollyassjerk"),
        )
        assertEquals(
            "https://venmo.com/u/jollyassjerk",
            SupportTipHelper.normalizeTipUrl("https://venmo.com/u/jollyassjerk"),
        )
        assertEquals(
            "https://venmo.com/u/jollyassjerk?txn=pay&amount=7.00&note=The+average+beer+is+now+%247",
            SupportTipHelper.normalizeTipUrl("https://venmo.com/u/jollyassjerk?txn=pay&amount=7.00&note=The+average+beer+is+now+%247"),
        )
        assertEquals(
            "Venmo",
            SupportTipHelper.providerLabel("https://venmo.com/u/jollyassjerk"),
        )
    }

    @Test
    fun normalizeTipUrl_handlesBuyMeACoffeeAndRejectsUnsafeSchemes() {
        assertEquals(
            "https://buymeacoffee.com/sasolitaire",
            SupportTipHelper.normalizeTipUrl("buymeacoffee.com/sasolitaire"),
        )
        assertEquals(
            "https://www.buymeacoffee.com/sasolitaire",
            SupportTipHelper.normalizeTipUrl("http://www.buymeacoffee.com/sasolitaire"),
        )
        assertEquals(
            "Buy Me a Coffee",
            SupportTipHelper.providerLabel("https://buymeacoffee.com/sasolitaire"),
        )
        assertNull(SupportTipHelper.normalizeTipUrl(""))
        assertNull(SupportTipHelper.normalizeTipUrl("javascript:alert(1)"))
        assertNull(SupportTipHelper.normalizeTipUrl("file:///etc/passwd"))
        assertNull(SupportTipHelper.normalizeTipUrl("not a url"))
    }
}
