package net.elytrarace.voyager.platform.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

import java.util.List;

/**
 * The pages and buttons of the tutorial book.
 */
@ApiStatus.Internal
public abstract class TutorialMessages {

    private static final String TUTORIAL_BACK = "voyager.tutorial.button.back";
    private static final String TUTORIAL_NEXT = "voyager.tutorial.button.next";
    private static final String TUTORIAL_CLOSE = "voyager.tutorial.button.close";
    private static final String TUTORIAL_PAGE_1_TITLE = "voyager.tutorial.page.1.title";
    private static final String TUTORIAL_PAGE_2_TITLE = "voyager.tutorial.page.2.title";
    private static final String TUTORIAL_PAGE_3_TITLE = "voyager.tutorial.page.3.title";
    private static final String TUTORIAL_PAGE_4_TITLE = "voyager.tutorial.page.4.title";
    private static final String TUTORIAL_PAGE_5_TITLE = "voyager.tutorial.page.5.title";
    private static final String TUTORIAL_PAGE_1_BODY = "voyager.tutorial.page.1.body";
    private static final String TUTORIAL_PAGE_2_BODY = "voyager.tutorial.page.2.body";
    private static final String TUTORIAL_PAGE_3_BODY = "voyager.tutorial.page.3.body";
    private static final String TUTORIAL_PAGE_4_BODY = "voyager.tutorial.page.4.body";
    private static final String TUTORIAL_PAGE_5_BODY = "voyager.tutorial.page.5.body";
    private static final String TUTORIAL_PAGE_6_TITLE = "voyager.tutorial.page.6.title";
    private static final String TUTORIAL_PAGE_6_BODY = "voyager.tutorial.page.6.body";
    private static final String TUTORIAL_PAGE_6_AUTHORS = "voyager.tutorial.page.6.authors";

    private TutorialMessages() {
    }

    /**
     * The title of one tutorial page.
     *
     * @param page the page, counted from one
     */
    @Contract(pure = true)
    public static Component tutorialPageTitle(int page) {
        return Component.translatable(switch (page) {
            case 1 -> TUTORIAL_PAGE_1_TITLE;
            case 2 -> TUTORIAL_PAGE_2_TITLE;
            case 3 -> TUTORIAL_PAGE_3_TITLE;
            case 4 -> TUTORIAL_PAGE_4_TITLE;
            case 5 -> TUTORIAL_PAGE_5_TITLE;
            default -> throw new IllegalArgumentException("the tutorial has pages 1 to 5, not %s".formatted(page));
        });
    }

    /**
     * The body of one tutorial page. Its lines are separated by a newline inside the translation value.
     *
     * @param page the page, counted from one
     */
    @Contract(pure = true)
    public static Component tutorialPageBody(int page) {
        return Component.translatable(switch (page) {
            case 1 -> TUTORIAL_PAGE_1_BODY;
            case 2 -> TUTORIAL_PAGE_2_BODY;
            case 3 -> TUTORIAL_PAGE_3_BODY;
            case 4 -> TUTORIAL_PAGE_4_BODY;
            case 5 -> TUTORIAL_PAGE_5_BODY;
            default -> throw new IllegalArgumentException("the tutorial has pages 1 to 5, not %s".formatted(page));
        });
    }

    /** The Back button of the tutorial. */
    @Contract(pure = true)
    public static Component tutorialBack() {
        return Component.translatable(TUTORIAL_BACK);
    }

    /** The Next button of the tutorial. */
    @Contract(pure = true)
    public static Component tutorialNext() {
        return Component.translatable(TUTORIAL_NEXT);
    }

    /** The sixth tutorial page's title: the cup the racer waits for, in its colour. */
    @Contract(pure = true)
    public static Component tutorialCupTitle(Component cupName) {
        return Component.translatable(TUTORIAL_PAGE_6_TITLE, cupName);
    }

    /** The sixth tutorial page's body: one line per map, in play order, and the cup's authors when it has any. */
    @Contract(pure = true)
    public static Component tutorialCupBody(List<Component> lines) {
        return Component.translatable(TUTORIAL_PAGE_6_BODY, Component.join(JoinConfiguration.newlines(), lines));
    }

    /** One line of the sixth tutorial page: the cup's authors. */
    @Contract(pure = true)
    public static Component tutorialCupAuthors(String authors) {
        return Component.translatable(TUTORIAL_PAGE_6_AUTHORS, Component.text(authors));
    }

    /** The Close button of the tutorial, on every page. */
    @Contract(pure = true)
    public static Component tutorialClose() {
        return Component.translatable(TUTORIAL_CLOSE);
    }
}
