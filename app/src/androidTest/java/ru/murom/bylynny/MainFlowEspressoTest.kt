package ru.murom.bylynny

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainFlowEspressoTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun appLaunches_displaysHomeScreenAndEventsList() {
        onView(withId(R.id.topAppBar)).check(matches(isDisplayed()))
        onView(withId(R.id.rvEvents)).check(matches(isDisplayed()))
        onView(withId(R.id.tvEventsCount)).check(matches(withText(containsString("Найдено мероприятий"))))
    }

    @Test
    fun navigation_switchToAboutAndAuthTabs() {
        onView(withId(R.id.nav_about)).perform(click())
        onView(allOf(withText("О нас"), isDescendantOfA(withId(R.id.topAppBar))))
            .check(matches(isDisplayed()))
        onView(withId(R.id.tvAboutTitle)).check(matches(isDisplayed()))

        onView(withId(R.id.nav_home)).perform(click())
        onView(withId(R.id.rvEvents)).check(matches(isDisplayed()))
        onView(withId(R.id.tvEventsCount)).check(matches(isDisplayed()))
    }

    @Test
    fun authScreen_quickDemoUserLogin_switchesRoleToUser() {
        onView(withId(R.id.nav_auth)).perform(click())
        onView(withId(R.id.btnQuickDemoUser)).perform(click())

        onView(withId(R.id.tvRoleStatus)).check(matches(withText(containsString("Пользователь:"))))
    }

    @Test
    fun homeFilter_locationSearchAndReset_worksWithoutCrash() {
        onView(withId(R.id.etLocationFilter))
            .perform(replaceText("Окский парк"), closeSoftKeyboard())
        onView(withId(R.id.btnApplyFilters)).perform(click())
        onView(withId(R.id.tvEventsCount)).check(matches(isDisplayed()))

        onView(withId(R.id.btnResetFilters)).perform(click())
        onView(withId(R.id.tvEventsCount)).check(matches(isDisplayed()))
    }
}