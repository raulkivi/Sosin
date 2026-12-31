package io.github.raulkivi.sosin

import android.app.Activity
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowActivity

/** Remembers what the activity asked the system to do with its picture in the list of recent apps. */
@Implements(Activity::class)
class RecentsRecordingShadowActivity : ShadowActivity() {
    @Implementation
    protected fun setRecentsScreenshotEnabled(enabled: Boolean) {
        recentsScreenshotEnabled = enabled
    }

    companion object {
        var recentsScreenshotEnabled: Boolean? = null
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [RecentsRecordingShadowActivity::class])
class MainActivityTest {
    @Before
    fun reset() {
        RecentsRecordingShadowActivity.recentsScreenshotEnabled = null
    }

    @Test
    fun `the list of recent apps does not show a picture of the messages`() {
        Robolectric.buildActivity(MainActivity::class.java).setup()
        assertEquals(false, RecentsRecordingShadowActivity.recentsScreenshotEnabled)
    }
}
