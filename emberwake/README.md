# Emberwake – Ember Tyrant boss (NeoForge 1.21.1)

## Build / run
Requires JDK 21 and Gradle (or copy the gradle wrapper from the NeoForge MDK).
    gradle wrapper
    ./gradlew runClient     # test in dev
    ./gradlew build         # jar in build/libs

## Getting the boss
- Creative: Ember Tyrant Spawn Egg, or Smoldering Sigil (right-click a block).
- /summon emberwake:ember_tyrant

## Fight
Phase 1: melee + Shockwave Slam (jump it when the ring hits you).
Phase 2 (<50%): Flame Barrage + Infernal Leap.
Phase 3 (<25%): enraged, summons Blazes, shorter cooldowns.
Per-hit damage capped at 25. Drops: Tyrant's Heart, Ember Maul, blaze rods, netherite scrap.

Tweak stats in EmberTyrant.createAttributes(); ability numbers are in the tick* methods.
