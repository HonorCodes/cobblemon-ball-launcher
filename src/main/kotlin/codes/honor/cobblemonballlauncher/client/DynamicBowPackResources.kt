package codes.honor.cobblemonballlauncher.client

import codes.honor.cobblemonballlauncher.MOD_ID
import codes.honor.cobblemonballlauncher.id
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.SharedConstants
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.PackLocationInfo
import net.minecraft.server.packs.PackResources
import net.minecraft.server.packs.PackSelectionConfig
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.metadata.MetadataSectionSerializer
import net.minecraft.server.packs.metadata.pack.PackMetadataSection
import net.minecraft.server.packs.repository.Pack
import net.minecraft.server.packs.repository.PackSource
import net.minecraft.server.packs.resources.IoSupplier
import net.minecraft.world.item.Items
import net.neoforged.neoforge.event.AddPackFindersEvent
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.Optional
import java.util.concurrent.ConcurrentHashMap

class DynamicBowPackResources(private val locationInfo: PackLocationInfo) : PackResources {
    override fun getRootResource(vararg elements: String): IoSupplier<InputStream>? = null

    override fun getResource(type: PackType, location: ResourceLocation): IoSupplier<InputStream>? {
        if (type != PackType.CLIENT_RESOURCES || location.namespace != MOD_ID) return null
        val stage = STAGE_BY_TEXTURE_PATH[location.path] ?: return null
        val bytes = cachedStagePngs.computeIfAbsent(stage) { buildStagePngBytes(it) }
        return if (bytes.isEmpty()) null else IoSupplier { ByteArrayInputStream(bytes) }
    }

    override fun listResources(type: PackType, namespace: String, path: String, output: PackResources.ResourceOutput) {
        if (type != PackType.CLIENT_RESOURCES || namespace != MOD_ID) return
        for ((texPath, stage) in STAGE_BY_TEXTURE_PATH) {
            if (texPath.startsWith(path)) {
                val resLoc = id(texPath)
                output.accept(
                    resLoc,
                    IoSupplier {
                        val bytes = cachedStagePngs.computeIfAbsent(stage) { buildStagePngBytes(it) }
                        ByteArrayInputStream(bytes)
                    },
                )
            }
        }
    }

    override fun getNamespaces(type: PackType): Set<String> = if (type == PackType.CLIENT_RESOURCES) setOf(MOD_ID) else emptySet()

    @Suppress("UNCHECKED_CAST")
    override fun <T> getMetadataSection(serializer: MetadataSectionSerializer<T>): T? {
        if (serializer === PackMetadataSection.TYPE) {
            val packVersion = SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES)
            return PackMetadataSection(Component.literal("Cobblemon Ball Launcher Sprites"), packVersion) as T
        }
        return null
    }

    override fun location(): PackLocationInfo = locationInfo

    override fun close() {}

    companion object {
        private val STAGE_BY_TEXTURE_PATH =
            mapOf(
                "textures/item/bow_ball_pulling_0.png" to 0,
                "textures/item/bow_ball_pulling_1.png" to 1,
                "textures/item/bow_ball_pulling_2.png" to 2,
            )

        private val cachedStagePngs = ConcurrentHashMap<Int, ByteArray>()

        fun onAddPackFinders(event: AddPackFindersEvent) {
            if (event.packType != PackType.CLIENT_RESOURCES) return
            val info =
                PackLocationInfo(
                    "$MOD_ID:generated_bow_sprites",
                    Component.literal("Cobblemon Ball Launcher Sprites"),
                    PackSource.BUILT_IN,
                    Optional.empty(),
                )
            val supplier =
                object : Pack.ResourcesSupplier {
                    override fun openPrimary(location: PackLocationInfo): PackResources = DynamicBowPackResources(location)

                    override fun openFull(location: PackLocationInfo, metadata: Pack.Metadata): PackResources =
                        DynamicBowPackResources(location)
                }
            val pack =
                Pack.readMetaAndCreate(
                    info,
                    supplier,
                    PackType.CLIENT_RESOURCES,
                    PackSelectionConfig(true, Pack.Position.BOTTOM, true),
                )
            if (pack != null) {
                val hiddenPack = pack.hidden()
                event.addRepositorySource { consumer -> consumer.accept(hiddenPack) }
            }
        }

        private fun buildStagePngBytes(stage: Int): ByteArray {
            val idleStream = openVanillaTexture("textures/item/bow.png") ?: return ByteArray(0)
            val pullStream = openVanillaTexture("textures/item/bow_pulling_$stage.png") ?: return ByteArray(0)
            idleStream.use { idleIn ->
                pullStream.use { pullIn ->
                    NativeImage.read(idleIn).use { idleImg ->
                        NativeImage.read(pullIn).use { pullImg ->
                            if (idleImg.width != BowPullSpriteStripper.SPRITE_SIZE ||
                                idleImg.height != BowPullSpriteStripper.SPRITE_SIZE ||
                                pullImg.width != BowPullSpriteStripper.SPRITE_SIZE ||
                                pullImg.height != BowPullSpriteStripper.SPRITE_SIZE
                            ) {
                                return pullImg.asByteArray()
                            }
                            val stripped =
                                BowPullSpriteStripper.stripArrowFromVanillaBowPull(
                                    readRgbaGrid(idleImg),
                                    readRgbaGrid(pullImg),
                                    stage,
                                )
                            NativeImage(BowPullSpriteStripper.SPRITE_SIZE, BowPullSpriteStripper.SPRITE_SIZE, false).use { out ->
                                writeRgbaGrid(out, stripped)
                                return out.asByteArray()
                            }
                        }
                    }
                }
            }
        }

        private fun openVanillaTexture(path: String): InputStream? {
            val vanillaId = ResourceLocation.withDefaultNamespace(path)
            val supplier = runCatching {
                Minecraft.getInstance()?.vanillaPackResources?.getResource(PackType.CLIENT_RESOURCES, vanillaId)
            }.getOrNull()
            if (supplier != null) {
                return runCatching { supplier.get() }.getOrNull()
            }
            return Items::class.java.getResourceAsStream("/assets/minecraft/$path")
        }

        private fun readRgbaGrid(image: NativeImage): IntArray {
            val pixels = IntArray(BowPullSpriteStripper.SPRITE_SIZE * BowPullSpriteStripper.SPRITE_SIZE)
            for (y in 0 until BowPullSpriteStripper.SPRITE_SIZE) {
                for (x in 0 until BowPullSpriteStripper.SPRITE_SIZE) {
                    pixels[BowPullSpriteStripper.pixelIndex(x, y)] = image.getPixelRGBA(x, y)
                }
            }
            return pixels
        }

        private fun writeRgbaGrid(image: NativeImage, pixels: IntArray) {
            for (y in 0 until BowPullSpriteStripper.SPRITE_SIZE) {
                for (x in 0 until BowPullSpriteStripper.SPRITE_SIZE) {
                    image.setPixelRGBA(x, y, pixels[BowPullSpriteStripper.pixelIndex(x, y)])
                }
            }
        }
    }
}
