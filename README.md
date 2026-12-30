# Instant Adaptation

A Fabric mod for Minecraft 26.3. Your body adapts at once, and for good.

- **Pain:** every kind of damage hurts you once. After that it does nothing to you any more: no damage, no flinching, and a blow does not push you either. There is one kind for every damage type of the game, such as blows from mobs, arrows, falls, lava or drowning.
- **Hunger:** when the hunger bar drops to three and a half drumsticks it hurts for five seconds. After that you never get hungry again. The bar stops shaking and never goes down, eating still fills it up to the top, and you can sprint and heal whatever it shows.
- **Bad effects:** poison, slowness, blindness and every other harmful effect leaves you after three seconds at most. That effect never gets hold of you again.
- **Infections:** the infection of Hollow Star is gone after three seconds and never gets in again. So are those of other mods, if they are harmful effects, as in Contagion.
- **Surroundings:** three seconds after you first meet them, you are used to them.
  - You breathe under water, walk through water and lava as fast as on land, and no current carries you away.
  - Cobwebs, powder snow, berry bushes and soul sand do not slow you down.
  - You see in the dark, under water and in lava, and no flames cover your view.
- **Monsters:** a kind of monster that has survived one of your hits dies from your next three, whatever you hit it with. Those with more than 100 health take ten.
- A kind of damage that is new to you never kills you. It leaves you half a heart.
- Death takes nothing away. The void and `/kill` still kill.

Nothing on the screen tells you about any of this.

The mod is needed on the server. Players can join without it, but then lava, cobwebs and the view stay as they are in the normal game.

`python tools/icon.py` draws the icon. `gradlew build` makes the jar in `build/libs` and plays through the tests in `src/gametest`. The one for Hollow Star needs the jar of that mod in `build/run/gameTest/mods`, and passes without doing anything if it is not there.
