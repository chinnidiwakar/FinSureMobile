package com.finsure.mobile

import com.finsure.mobile.core.sound.NoOpSoundEngine
import org.junit.Assert.assertFalse
import org.junit.Test

class FinSoundEngineTest {

    @Test
    fun noOpSoundEngineIsDisabledAndSafe() {
        assertFalse(NoOpSoundEngine.isEnabled)
        NoOpSoundEngine.navTick()
        NoOpSoundEngine.selectClick()
        NoOpSoundEngine.transactionConfirmed()
        NoOpSoundEngine.billPaid()
        NoOpSoundEngine.refreshDone()
        NoOpSoundEngine.error()
    }
}
