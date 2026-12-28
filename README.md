# Team Ping (Fabric, Minecraft 1.21.11)

A tiny through-wall marker above your head, visible to teammates on the same channel,
showing your ender pearls, golden apples and enchanted golden apples.

## Install
Needs Fabric Loader and Fabric API on **both the server and every client**.
(Open-to-LAN works too.) Vanilla, Paper and Spigot servers cannot relay the markers.
Mod Menu is optional, for the settings screen.

## Use
Press **G** to toggle your marker. Set channel, color and key in Mod Menu.
The channel is a filter, not a password: anyone who picks your number sees your marker.

## Build
Push to GitHub, open **Actions > build**, download the `teamping-jar` artifact.
Locally: `gradle build` with JDK 21 and Gradle 9.2.1.
