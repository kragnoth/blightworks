Put create-1.21.1-6.0.10.jar here (copy it from your game's mods folder).
Gradle uses it as a compileOnly dependency; it is not bundled into the Blightworks jar.
The jar is ignored by git (see .gitignore).
Alternative: if you know the exact Maven version string on maven.createmod.net, replace the fileTree line in build.gradle with
  compileOnly "com.simibubi.create:create-${minecraft_version}:<version>:slim"
(untested: the build-number suffix of published 6.0.10 artifacts was not available when this was written).
