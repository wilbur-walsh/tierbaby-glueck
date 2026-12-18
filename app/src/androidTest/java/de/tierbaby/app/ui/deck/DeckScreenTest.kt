package de.tierbaby.app.ui.deck

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.tierbaby.app.R
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.ui.licenses.OPEN_SOURCE_LIBRARIES
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Prüft u. a. die KPI „max. 3 Klicks“: jede Hauptaktion ist mit einem Tipp erreichbar. */
@RunWith(AndroidJUnit4::class)
class DeckScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val state = DeckUiState(
        topCard = CardUiState(0, ANIMALS[0], "Oben", isCute = true),
        underCard = CardUiState(1, ANIMALS[1], "Unten"),
        seenCount = 3,
    )

    @Test
    fun showsTopCardStatusAndCounter() {
        composeRule.setContent {
            DeckScreen(uiState = state, onCardSwiped = {}, onHeartGiven = {}, onResetConfirmed = {})
        }
        composeRule.onNodeWithText(context.getString(R.string.card_greets_daily)).assertExists()
        val counter = context.resources.getQuantityString(R.plurals.seen_count, 3, 3L)
        composeRule.onNodeWithText(counter).assertExists()
    }

    @Test
    fun cuteButton_swipesRightWithOneClick() {
        val swipes = mutableListOf<SwipeDirection>()
        composeRule.setContent {
            DeckScreen(
                uiState = state,
                onCardSwiped = { swipes += it },
                onHeartGiven = {},
                onResetConfirmed = {},
            )
        }
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_cute))
            .performClick()
        // Flug-Animation in Testzeit abspielen: unabhängig vom Tempo des Geräts.
        composeRule.mainClock.advanceTimeBy(FLY_OUT_MILLIS)
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeDirection.Right), swipes)
    }

    @Test
    fun nextButton_swipesLeftWithOneClick() {
        val swipes = mutableListOf<SwipeDirection>()
        composeRule.setContent {
            DeckScreen(
                uiState = state,
                onCardSwiped = { swipes += it },
                onHeartGiven = {},
                onResetConfirmed = {},
            )
        }
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_next))
            .performClick()
        // Flug-Animation in Testzeit abspielen: unabhängig vom Tempo des Geräts.
        composeRule.mainClock.advanceTimeBy(FLY_OUT_MILLIS)
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeDirection.Left), swipes)
    }

    @Test
    fun heartButton_givesHeartWithOneClick() {
        var hearts = 0
        composeRule.setContent {
            DeckScreen(
                uiState = state,
                onCardSwiped = {},
                onHeartGiven = { hearts++ },
                onResetConfirmed = {},
            )
        }
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_heart))
            .assertHasClickAction()
            .performClick()
        assertEquals(1, hearts)
    }

    @Test
    fun reset_isReachableInThreeClicks_andNeedsConfirmation() {
        var resets = 0
        composeRule.setContent {
            DeckScreen(
                uiState = state,
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = { resets++ },
            )
        }
        composeRule.onNodeWithContentDescription(context.getString(R.string.menu_more))
            .performClick() // 1
        composeRule.onNodeWithText(context.getString(R.string.menu_reset)).performClick() // 2
        assertEquals(0, resets) // ohne Bestätigung passiert nichts
        composeRule.onNodeWithText(context.getString(R.string.reset_confirm)).performClick() // 3
        assertEquals(1, resets)
    }

    @Test
    fun reset_canBeCancelled() {
        var resets = 0
        composeRule.setContent {
            DeckScreen(
                uiState = state,
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = { resets++ },
            )
        }
        composeRule.onNodeWithContentDescription(context.getString(R.string.menu_more))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.menu_reset)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.reset_cancel)).performClick()
        assertEquals(0, resets)
    }

    @Test
    fun nameDialog_validatesBeforeSaving() {
        val saved = mutableListOf<String>()
        val prompt = NamePromptUiState(animal = ANIMALS[0], hasHeart = false)
        composeRule.setContent {
            DeckScreen(
                uiState = state.copy(namePrompt = prompt),
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = {},
                nameActions = NameDialogActions(onSubmit = { saved += it }),
            )
        }
        val save = composeRule.onNodeWithText(context.getString(R.string.name_save))
        save.assertIsNotEnabled() // leer

        val field = composeRule.onNodeWithText(context.getString(R.string.name_field_label))
        field.performTextInput("<Mausi>")
        save.assertIsNotEnabled()
        composeRule.onNodeWithText(context.getString(R.string.name_error_characters))
            .assertExists()

        field.performTextClearance()
        field.performTextInput("Mausi")
        save.assertIsEnabled().performClick()
        assertEquals(listOf("Mausi"), saved)
    }

    @Test
    fun nameDialog_declineOffersLaterOrNever() {
        var declined = 0
        val prompt = NamePromptUiState(
            animal = ANIMALS[0],
            hasHeart = false,
            step = NamePromptStep.Declined,
        )
        var never = 0
        composeRule.setContent {
            DeckScreen(
                uiState = state.copy(namePrompt = prompt),
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = {},
                nameActions = NameDialogActions(
                    onDecline = { declined++ },
                    onNeverAsk = { never++ },
                ),
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.name_ask_later)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.name_never_ask)).performClick()
        assertEquals(1, never)
        assertEquals(0, declined)
    }

    @Test
    fun gestures_areHidden_forAnimalWithoutName() {
        composeRule.setContent {
            DeckScreen(uiState = state, onCardSwiped = {}, onHeartGiven = {}, onResetConfirmed = {})
        }
        Gesture.entries.forEach {
            composeRule.onNodeWithContentDescription(context.getString(it.description))
                .assertDoesNotExist()
        }
    }

    @Test
    fun gestures_areShown_asSymbols_forAnimalWithName() {
        val named = state.copy(
            topCard = state.topCard.copy(nickname = "Mausi", gestures = Gesture.entries),
        )
        val gestures = mutableListOf<String>()
        composeRule.setContent {
            DeckScreen(
                uiState = named,
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = {},
                onGestureGiven = { gestures += it },
            )
        }
        Gesture.entries.forEach {
            composeRule.onNodeWithContentDescription(context.getString(it.description))
                .assertHasClickAction()
            // nur Symbole: kein sichtbarer Text
            composeRule.onNodeWithText(context.getString(it.description)).assertDoesNotExist()
        }
        composeRule.onNodeWithContentDescription(context.getString(Gesture.Treat.description))
            .performClick()
        composeRule.onNodeWithText("Mausi").assertExists()
        assertEquals(listOf(ANIMALS[0].id), gestures)
    }

    @Test
    fun notificationHint_offersEnableAndDismiss() {
        var enabled = 0
        var dismissed = 0
        composeRule.setContent {
            DeckScreen(
                uiState = state,
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = {},
                notificationHint = NotificationHintActions(
                    onEnable = { enabled++ },
                    onDismiss = { dismissed++ },
                ),
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.notification_hint_text))
            .assertExists()
        composeRule.onNodeWithText(context.getString(R.string.notification_hint_enable))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.notification_hint_dismiss))
            .performClick()
        composeRule.runOnIdle {
            assertEquals(1, enabled)
            assertEquals(1, dismissed)
        }
    }

    @Test
    fun notificationHint_hiddenByDefault() {
        composeRule.setContent {
            DeckScreen(uiState = state, onCardSwiped = {}, onHeartGiven = {}, onResetConfirmed = {})
        }
        composeRule.onNodeWithText(context.getString(R.string.notification_hint_text))
            .assertDoesNotExist()
    }

    private val longText = (1..40).joinToString(" ") { "Wort$it" } // weit über 4 Zeilen

    @Test
    fun afterCute_undoBarAppears_andUndoReportsBack() {
        var undone = 0
        val offer = state.copy(cuteUndo = CuteUndoUiState(id = 7, animal = ANIMALS[0]))
        composeRule.setContent {
            DeckScreen(
                uiState = offer,
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = {},
                onUndoCute = { undone++ },
            )
        }

        composeRule.onNodeWithText(context.getString(R.string.cute_undo_message)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.cute_undo_action)).performClick()

        composeRule.waitForIdle()
        assertEquals(1, undone)
    }

    @Test
    fun undoBar_expires_andReportsDismissed() {
        var dismissed = 0
        val offer = state.copy(cuteUndo = CuteUndoUiState(id = 8, animal = ANIMALS[0]))
        composeRule.setContent {
            DeckScreen(
                uiState = offer,
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = {},
                onUndoDismissed = { dismissed++ },
            )
        }

        composeRule.waitUntil(timeoutMillis = 15_000) { dismissed == 1 }
        composeRule.onNodeWithText(context.getString(R.string.cute_undo_action))
            .assertDoesNotExist()
    }

    @Test
    fun withoutCuteUndo_noUndoBar() {
        setDeck(state)

        composeRule.onNodeWithText(context.getString(R.string.cute_undo_action))
            .assertDoesNotExist()
    }

    private fun setDeck(uiState: DeckUiState) {
        composeRule.setContent {
            DeckScreen(
                uiState = uiState,
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = {},
            )
        }
    }

    private fun withLetter(letter: String) =
        state.copy(topCard = state.topCard.copy(letter = letter))

    @Test
    fun letter_isShownWithTitle_andHidesDailyHint() {
        setDeck(withLetter("Piep! Ich hab dich lieb."))

        composeRule.onNodeWithText(context.getString(R.string.card_letter_title)).assertExists()
        composeRule.onNodeWithText("Piep! Ich hab dich lieb.").assertExists()
        // Mit Brief ist die Karte süß, der Hinweis „schreibt dir bald“ entfällt
        composeRule.onNodeWithText(context.getString(R.string.card_greets_daily))
            .assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.text_expand)).assertDoesNotExist()
    }

    @Test
    fun letter_isPartOfCardDescription() {
        setDeck(withLetter("Piep! Ich hab dich lieb."))

        composeRule.onNode(hasContentDescription("Piep! Ich hab dich lieb.", substring = true))
            .assertExists()
    }

    @Test
    fun letter_showsShareSymbol_withoutVisibleText() {
        setDeck(withLetter("Piep! Ich hab dich lieb."))

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_share_letter))
            .assertExists()
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        // Nur das Symbol: kein sichtbarer Text „Gruß teilen“
        composeRule.onNodeWithText(context.getString(R.string.action_share_letter))
            .assertDoesNotExist()
    }

    @Test
    fun withoutLetter_noShareSymbol() {
        setDeck(state)

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_share_letter))
            .assertDoesNotExist()
    }

    @Test
    fun underCard_withLetter_hasNoShareSymbol() {
        setDeck(state.copy(underCard = state.underCard.copy(letter = "Ich bin unten")))

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_share_letter))
            .assertDoesNotExist()
    }

    @Test
    fun shareSymbol_hasRecommendedTouchSize() {
        setDeck(withLetter("Piep!"))

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_share_letter))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun shareSymbol_reportsTopCardWithOneClick() {
        val shared = mutableListOf<CardUiState>()
        val letterState = withLetter("Schnurr!")
        composeRule.setContent {
            DeckScreen(
                uiState = letterState,
                onCardSwiped = {},
                onHeartGiven = {},
                onResetConfirmed = {},
                onShareLetter = { shared += it },
            )
        }

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_share_letter))
            .performClick()

        assertEquals(listOf(letterState.topCard), shared)
    }

    @Test
    fun withoutLetter_noLetterTitle() {
        setDeck(state)

        composeRule.onNodeWithText(context.getString(R.string.card_letter_title))
            .assertDoesNotExist()
    }

    @Test
    fun longLetter_canBeExpandedAndCollapsed() {
        setDeck(withLetter(longText))

        val expand = context.getString(R.string.text_expand)
        val collapse = context.getString(R.string.text_collapse)
        composeRule.onNodeWithText(collapse).assertDoesNotExist()
        composeRule.onNodeWithText(expand).assertExists().performClick()
        composeRule.onNodeWithText(collapse).assertExists()
        composeRule.onNodeWithText(expand).assertDoesNotExist()

        composeRule.onNodeWithText(collapse).performClick()
        composeRule.onNodeWithText(expand).assertExists()
        composeRule.onNodeWithText(collapse).assertDoesNotExist()
    }

    @Test
    fun expandedText_tapOnText_doesNotCollapse() {
        setDeck(withLetter(longText))
        val collapse = context.getString(R.string.text_collapse)

        composeRule.onNodeWithText(context.getString(R.string.text_expand)).performClick()
        composeRule.onNodeWithText(longText).performClick() // beim Lesen angetippt

        composeRule.onNodeWithText(collapse).assertExists() // bleibt aufgeklappt
    }

    @Test
    fun expandToggle_isAnnouncedAsButtonWithState() {
        setDeck(withLetter(longText))

        composeRule.onNodeWithText(context.getString(R.string.text_expand))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    context.getString(R.string.text_state_collapsed),
                ),
            )
            .performClick()

        composeRule.onNodeWithText(context.getString(R.string.text_collapse))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    context.getString(R.string.text_state_expanded),
                ),
            )
            // Vorgelesen wird „Text einklappen“, nicht das Dreieck
            .assert(hasContentDescription(context.getString(R.string.text_collapse_label)))
    }

    @Test
    fun swipeStartingOnExpandedText_stillSwipesTheCard() {
        val veryLong = (1..120).joinToString(" ") { "Wort$it" } // muss scrollen
        val swipes = mutableListOf<SwipeDirection>()
        composeRule.setContent {
            DeckScreen(
                uiState = withLetter(veryLong),
                onCardSwiped = { swipes += it },
                onHeartGiven = {},
                onResetConfirmed = {},
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.text_expand)).performClick()

        // Leicht schräg nach links, auf dem aufgeklappten Text beginnend
        composeRule.onNodeWithText(veryLong).performTouchInput {
            swipe(start = center, end = center + Offset(-width * 1.5f, height * 0.1f))
        }

        composeRule.waitUntil(timeoutMillis = 3_000) { swipes.isNotEmpty() }
        assertEquals(listOf(SwipeDirection.Left), swipes)
    }

    @Test
    fun longLine_canBeExpanded_andShowsNoLetterTitle() {
        setDeck(state.copy(topCard = state.topCard.copy(line = longText)))

        composeRule.onNodeWithText(context.getString(R.string.text_expand)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.text_collapse)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.card_letter_title))
            .assertDoesNotExist()
        // Süße Karte ohne Brief behält den Hinweis
        composeRule.onNodeWithText(context.getString(R.string.card_greets_daily)).assertExists()
    }

    @Test
    fun shortText_offersNoExpandControl() {
        setDeck(withLetter("Kurz"))

        composeRule.onNodeWithText(context.getString(R.string.text_expand)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.text_collapse)).assertDoesNotExist()
    }

    @Test
    fun longTextOnUnderCard_isNotExpandable() {
        setDeck(state.copy(underCard = state.underCard.copy(line = longText)))

        composeRule.onNodeWithText(context.getString(R.string.text_expand)).assertDoesNotExist()
    }

    @Test
    fun licensesMenuEntry_opensDialogWithLibraries_andClosesAgain() {
        setDeck(state)

        composeRule.onNodeWithContentDescription(context.getString(R.string.menu_more))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.menu_licenses)).performClick()

        composeRule.onNodeWithText(context.getString(R.string.licenses_intro)).assertExists()
        composeRule.onNodeWithText(OPEN_SOURCE_LIBRARIES.first().name).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.licenses_close)).performClick()

        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.licenses_intro))
            .assertDoesNotExist()
        // Das Menü ist zu, die Karte wieder bedienbar
        composeRule.onNodeWithContentDescription(context.getString(R.string.menu_more))
            .assertExists()
    }
}

/** Länger als die Flug-Animation der Karte. */
private const val FLY_OUT_MILLIS = 1_000L
