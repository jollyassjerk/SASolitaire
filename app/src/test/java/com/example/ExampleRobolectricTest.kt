package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SA Solitaire", appName)
        assertEquals("Buy Me a Beer", context.getString(R.string.action_buy_beer))
        assertEquals(
            "https://venmo.com/u/jollyassjerk?txn=pay&amount=7.00&note=The+average+beer+is+now+%247",
            context.getString(R.string.support_tip_url),
        )
    }
}
