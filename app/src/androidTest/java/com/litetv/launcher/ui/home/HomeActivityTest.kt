package com.litetv.launcher.ui.home

import android.view.KeyEvent
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.pressKey
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.hasFocus
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isSelected
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.litetv.launcher.R
import org.hamcrest.Matchers.not
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeActivityTest {

    @Test
    fun homeActivityDisplaysTopHeaderAndControls() {
        ActivityScenario.launch(HomeActivity::class.java).use {
            onView(withId(R.id.topHeader)).check(matches(isDisplayed()))
            onView(withId(R.id.btnFilterTv)).check(matches(isDisplayed()))
            onView(withId(R.id.btnFilterAll)).check(matches(isDisplayed()))
            onView(withId(R.id.btnSearch)).check(matches(isDisplayed()))
            onView(withId(R.id.btnSettings)).check(matches(isDisplayed()))
            onView(withId(R.id.headerClock)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun dpadNavigationMovesFocusAcrossHeaderButtons() {
        ActivityScenario.launch(HomeActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<android.view.View>(R.id.btnFilterTv).requestFocus()
            }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            onView(withId(R.id.btnFilterTv))
                .check(matches(hasFocus()))
                .perform(pressKey(KeyEvent.KEYCODE_DPAD_RIGHT))

            onView(withId(R.id.btnFilterAll))
                .check(matches(hasFocus()))
                .perform(pressKey(KeyEvent.KEYCODE_DPAD_LEFT))

            onView(withId(R.id.btnFilterTv)).check(matches(hasFocus()))
        }
    }

    @Test
    fun filterButtonsToggleSelectedState() {
        ActivityScenario.launch(HomeActivity::class.java).use {
            onView(withId(R.id.btnFilterAll)).perform(click())
            onView(withId(R.id.btnFilterAll)).check(matches(isSelected()))
            onView(withId(R.id.btnFilterTv)).check(matches(not(isSelected())))

            onView(withId(R.id.btnFilterTv)).perform(click())
            onView(withId(R.id.btnFilterTv)).check(matches(isSelected()))
            onView(withId(R.id.btnFilterAll)).check(matches(not(isSelected())))
        }
    }

    @Test
    fun quickSettingsAndSearchDialogsOpenAndDismissOnBack() {
        ActivityScenario.launch(HomeActivity::class.java).use {
            onView(withId(R.id.btnSettings)).perform(click())
            onView(withId(R.id.settingsList))
                .inRoot(isDialog())
                .check(matches(isDisplayed()))
            pressBack()

            onView(withId(R.id.btnSearch)).perform(click())
            onView(withId(R.id.searchInput))
                .inRoot(isDialog())
                .check(matches(isDisplayed()))
            pressBack()

            onView(withId(R.id.topHeader)).check(matches(isDisplayed()))
        }
    }
}
