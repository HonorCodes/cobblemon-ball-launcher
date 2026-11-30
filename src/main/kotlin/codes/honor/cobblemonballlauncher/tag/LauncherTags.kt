package codes.honor.cobblemonballlauncher.tag

import codes.honor.cobblemonballlauncher.id
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item

object LauncherTags {
    val INCLUDED_LAUNCHERS: TagKey<Item> = TagKey.create(Registries.ITEM, id("launchers"))
    val EXCLUDED_WEAPONS: TagKey<Item> = TagKey.create(Registries.ITEM, id("excluded_weapons"))
    val EXCLUDED_BALLS: TagKey<Item> = TagKey.create(Registries.ITEM, id("excluded_balls"))
    val BASIC_BALLS: TagKey<Item> = TagKey.create(Registries.ITEM, id("basic_balls"))
    val OFFHAND_ONLY_BALLS: TagKey<Item> = TagKey.create(Registries.ITEM, id("offhand_only_balls"))
    val NEVER_SAVE_BALLS: TagKey<Item> = TagKey.create(Registries.ITEM, id("never_save_balls"))
}
