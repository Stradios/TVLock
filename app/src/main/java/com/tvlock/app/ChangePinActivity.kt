package com.tvlock.app

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast

/**
 * Change the PIN from inside the app: enter the current PIN, then the new PIN twice.
 * Only reachable from the app list. Leaving this screen any other way than Back or finishing
 * ends the session, so the list asks for the PIN again.
 */
class ChangePinActivity : Activity() {

    private enum class Step { VERIFY, NEW, CONFIRM }

    private lateinit var store: PinStore
    private lateinit var pad: PinPad
    private var step = Step.VERIFY
    private var newPin = ""
    private var leftOnPurpose = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Session.unlocked) {
            finish()
            return
        }
        setContentView(R.layout.activity_main)
        store = PinStore(this)
        pad = PinPad(findViewById(R.id.pinPad)) { pin -> onPinEntered(pin) }
        showStep(Step.VERIFY)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        (::pad.isInitialized && pad.handleKey(event)) || super.dispatchKeyEvent(event)

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when (step) {
            Step.CONFIRM -> {
                newPin = ""
                showStep(Step.NEW)
            }
            else -> {
                // Cancel: nothing was changed.
                leftOnPurpose = true
                finish()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Sent to Home or standby in the middle of changing the PIN: the list must ask again.
        if (!leftOnPurpose) Session.unlocked = false
    }

    override fun onDestroy() {
        if (::pad.isInitialized) pad.release()
        super.onDestroy()
    }

    private fun showStep(newStep: Step) {
        step = newStep
        pad.clear()
        when (newStep) {
            Step.VERIFY -> {
                pad.slots = store.pinLength().coerceIn(PinStore.MIN_PIN_LENGTH, PinStore.MAX_PIN_LENGTH)
                pad.autoSubmitLength = pad.slots
                pad.setTitle(getString(R.string.change_pin_verify_title))
                pad.setMessage(getString(R.string.change_pin_verify_hint))
                val remaining = store.lockoutRemainingMs()
                if (remaining > 0) startLockout(remaining)
            }
            Step.NEW -> {
                pad.slots = PinStore.MAX_PIN_LENGTH
                pad.autoSubmitLength = 0
                pad.setTitle(getString(R.string.change_pin_new_title))
                pad.setMessage(getString(R.string.create_pin_hint))
            }
            Step.CONFIRM -> {
                pad.slots = PinStore.MAX_PIN_LENGTH
                pad.autoSubmitLength = 0
                pad.setTitle(getString(R.string.confirm_pin_title))
                pad.setMessage(getString(R.string.confirm_pin_hint))
            }
        }
        pad.focusDefault()
    }

    private fun onPinEntered(pin: String) {
        when (step) {
            Step.VERIFY -> {
                if (store.verify(pin)) {
                    showStep(Step.NEW)
                } else {
                    pad.clear()
                    val remaining = store.lockoutRemainingMs()
                    if (remaining > 0) {
                        startLockout(remaining)
                    } else {
                        pad.setMessage(getString(R.string.wrong_pin), true)
                    }
                }
            }

            Step.NEW -> {
                if (pin.length < PinStore.MIN_PIN_LENGTH) {
                    pad.clear()
                    pad.setMessage(getString(R.string.pin_too_short), true)
                    return
                }
                newPin = pin
                showStep(Step.CONFIRM)
            }

            Step.CONFIRM -> {
                if (pin == newPin) {
                    store.setPin(pin)
                    Toast.makeText(this, R.string.pin_changed, Toast.LENGTH_LONG).show()
                    leftOnPurpose = true
                    finish()
                } else {
                    newPin = ""
                    showStep(Step.NEW)
                    pad.setMessage(getString(R.string.pins_do_not_match), true)
                }
            }
        }
    }

    private fun startLockout(remainingMs: Long) {
        pad.lockFor(remainingMs) { pad.setMessage(getString(R.string.change_pin_verify_hint)) }
    }
}
