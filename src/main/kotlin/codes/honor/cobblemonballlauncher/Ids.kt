package codes.honor.cobblemonballlauncher

import net.minecraft.resources.ResourceLocation

const val MOD_ID = "cobblemon_ball_launcher"

fun id(path: String): ResourceLocation = ResourceLocation.fromNamespaceAndPath(MOD_ID, path)
