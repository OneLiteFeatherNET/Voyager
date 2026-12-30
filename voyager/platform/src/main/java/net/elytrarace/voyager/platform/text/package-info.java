/**
 * Every user-facing string the game produces, and the colours it produces them in.
 *
 * <p>Nothing outside this package builds a sentence for a player. The {@code *Messages} classes, one per domain, are the
 * only places that name a translation key, {@code Palette} is the only place that names a colour, and
 * {@code VoyagerTranslator} is what turns the first into the second on the way out. A fitness rule
 * holds that boundary: no class in the rebuild outside this package hands Adventure a literal string
 * to show somebody.
 *
 * <p>Structure and wording live in the bundle, in MiniMessage, coloured with the {@code <c-*>} and {@code <m-*>} tags
 * {@code Palette} defines. The two exceptions are arguments whose colour is <em>state</em> rather than layout: the ring
 * counter, which flashes when a ring is passed, and a medal word, coloured by which medal it is. Those arrive as
 * coloured components built from the same palette. The colour, wording and channel rules are in
 * {@code docs/reference/message-style-guide.md}.
 */
@NotNullByDefault
package net.elytrarace.voyager.platform.text;

import org.jetbrains.annotations.NotNullByDefault;
