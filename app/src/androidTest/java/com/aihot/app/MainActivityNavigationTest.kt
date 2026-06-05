package com.aihot.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun startsOnDailyAndSwitchesTabs() {
        composeRule.onNode(tab("日报")).assertIsSelected()
        composeRule.onNodeWithContentDescription("打开归档").assertIsDisplayed()

        composeRule.onNode(tab("精选")).performClick()
        composeRule.onNode(tab("精选")).assertIsSelected()
        composeRule.onNodeWithText("精选列表、搜索与筛选会复用本次新增的卡片和状态组件。")
            .assertIsDisplayed()

        composeRule.onNode(tab("关注")).performClick()
        composeRule.onNode(tab("关注")).assertIsSelected()
        composeRule.onNodeWithText("本地订阅词和关注流将在后续 DataStore 与数据层里程碑实现。")
            .assertIsDisplayed()

        composeRule.onNode(tab("我的")).performClick()
        composeRule.onNode(tab("我的")).assertIsSelected()
        composeRule.onNodeWithText("收藏、缓存、字号和关于页入口先打通导航可达性。")
            .assertIsDisplayed()
    }

    @Test
    fun keepsDailyBackStackWhenSwitchingTabs() {
        composeRule.onNodeWithContentDescription("打开归档").performClick()
        composeRule.onNodeWithText("日历归档入口已接入，真实月份数据留待后续里程碑。")
            .assertIsDisplayed()

        composeRule.onNode(tab("精选")).performClick()
        composeRule.onNodeWithText("精选列表、搜索与筛选会复用本次新增的卡片和状态组件。")
            .assertIsDisplayed()

        composeRule.onNode(tab("日报")).performClick()
        composeRule.onNodeWithText("日历归档入口已接入，真实月份数据留待后续里程碑。")
            .assertIsDisplayed()
    }

    @Test
    fun childRoutesAreReachableAndReturnable() {
        composeRule.onNodeWithContentDescription("打开归档").performClick()
        composeRule.onNodeWithText("日历归档入口已接入，真实月份数据留待后续里程碑。")
            .assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithContentDescription("打开归档").assertIsDisplayed()

        composeRule.onNode(tab("我的")).performClick()
        composeRule.onNodeWithText("查看收藏").performClick()
        composeRule.onNodeWithText("收藏列表先保留本地可达入口，数据层接入后复用同一路由。")
            .assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("收藏、缓存、字号和关于页入口先打通导航可达性。")
            .assertIsDisplayed()

        composeRule.onNodeWithText("关于 AI HOT").performClick()
        composeRule.onNodeWithText("AI HOT 是匿名只读的中文 AI 资讯客户端。")
            .assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("收藏、缓存、字号和关于页入口先打通导航可达性。")
            .assertIsDisplayed()

        composeRule.onNodeWithText("查看归档").performClick()
        composeRule.onNodeWithText("日历归档入口已接入，真实月份数据留待后续里程碑。")
            .assertIsDisplayed()
    }

    private fun tab(label: String): SemanticsMatcher =
        hasText(label) and hasClickAction() and SemanticsMatcher("is selectable tab") { node ->
            node.config.contains(SemanticsActions.OnClick) &&
                node.config.contains(SemanticsProperties.Selected)
        }
}
