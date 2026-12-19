THE WATCHER - NeoForge 1.21.1

BUILD
  Easiest: copy this project's src/ folder, build.gradle and settings.gradle into a fresh NeoForge MDK
  (or any NeoForge 1.21.1 project, e.g. your other mod's setup - change the mod id/package) and run:
     ./gradlew build      -> build/libs/watcher-1.0.0.jar
     ./gradlew runClient  -> test in dev

MUSIC
  Put your own .ogg here (YouTube can't be bundled for you):
     src/main/resources/assets/watcher/sounds/lobotomy.ogg
  Mono ogg works best. Without the file the mod still works, just silent music.

TEST
  /watcher      random encounter on yourself (op)
  /watcher 1    music + behind your back + jumpscare
  /watcher 2    black holes and grabbing hands (hit a hand to make it let go)
  /watcher 3    stalker (looks away -> it moves)
  Spawn egg: creative tab -> Spawn Eggs.
  Natural spawns: night or darkness, avg every ~7 min (WatcherMod.SPAWN_CHANCE).
