package codes.honor.cobblemonballlauncher

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import java.nio.file.Files
import java.nio.file.Path

class BytecodeSafetyAndMixinTest {
    private val forbiddenServerPrefixes =
        listOf(
            "net/minecraft/client/",
            "com/mojang/blaze3d/",
            "com/cobblemon/mod/common/client/",
            "net/neoforged/neoforge/client/",
        )

    @Test
    fun `non-client classes never reference client-only packages`() {
        val classRoots =
            listOf(
                Path.of("build/classes/kotlin/main"),
                Path.of("build/classes/java/main"),
            ).filter { Files.isDirectory(it) }
        assertTrue(classRoots.isNotEmpty(), "Expected compiled main classes under build/classes")

        val violations = mutableListOf<String>()
        for (root in classRoots) {
            Files.walk(root).use { stream ->
                stream
                    .filter { Files.isRegularFile(it) && it.toString().endsWith(".class") }
                    .forEach { classFile ->
                        val bytes = Files.readAllBytes(classFile)
                        val reader = ClassReader(bytes)
                        val className = reader.className
                        if (!className.startsWith("codes/honor/cobblemonballlauncher/client/") &&
                            !className.startsWith("codes/honor/cobblemonballlauncher/mixin/client/")
                        ) {
                            scanClassReferences(reader, className, violations)
                        }
                    }
            }
        }
        assertTrue(violations.isEmpty(), "Client-only references in common/server classes:\n" + violations.joinToString("\n"))
    }

    @Test
    fun `mod registers zero client-synced registries or custom network payloads`() {
        val classRoots =
            listOf(
                Path.of("build/classes/kotlin/main"),
                Path.of("build/classes/java/main"),
            ).filter { Files.isDirectory(it) }
        assertTrue(classRoots.isNotEmpty())

        val forbiddenApis =
            setOf(
                "net/neoforged/neoforge/network/event/RegisterPayloadHandlersEvent",
                "net/neoforged/neoforge/registries/DeferredRegister\$DataComponents",
                "net/neoforged/neoforge/registries/DeferredRegister\$Blocks",
                "net/neoforged/neoforge/registries/DeferredRegister\$Items",
            )
        val hits = mutableListOf<String>()
        for (root in classRoots) {
            Files.walk(root).use { stream ->
                stream
                    .filter { Files.isRegularFile(it) && it.toString().endsWith(".class") }
                    .forEach { classFile ->
                        val reader = ClassReader(Files.readAllBytes(classFile))
                        reader.accept(
                            object : ClassVisitor(Opcodes.ASM9) {
                                override fun visitMethod(
                                    access: Int,
                                    name: String,
                                    descriptor: String,
                                    signature: String?,
                                    exceptions: Array<out String>?,
                                ): MethodVisitor = object : MethodVisitor(Opcodes.ASM9) {
                                    override fun visitMethodInsn(
                                        opcode: Int,
                                        owner: String,
                                        mName: String,
                                        mDesc: String,
                                        isInterface: Boolean,
                                    ) {
                                        if (owner in forbiddenApis || mName == "createDataComponents") {
                                            hits.add("${reader.className} -> $owner#$mName")
                                        }
                                    }
                                }
                            },
                            ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES,
                        )
                    }
            }
        }
        assertTrue(hits.isEmpty(), "Found client-synced registry or payload registration:\n" + hits.joinToString("\n"))
    }

    @Test
    fun `all mixin target classes and methods exist on the minecraft and cobblemon classpath`() {
        assertMethodExists(
            "net.minecraft.world.item.ProjectileWeaponItem",
            "getSupportedHeldProjectiles",
            "(Lnet/minecraft/world/item/ItemStack;)Ljava/util/function/Predicate;",
        )
        assertMethodExists(
            "net.minecraft.world.item.ProjectileWeaponItem",
            "draw",
            "(" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "Lnet/minecraft/world/entity/LivingEntity;" +
                ")Ljava/util/List;",
        )
        assertMethodExists(
            "net.minecraft.world.item.ProjectileWeaponItem",
            "createProjectile",
            "(" +
                "Lnet/minecraft/world/level/Level;" +
                "Lnet/minecraft/world/entity/LivingEntity;" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "Z)Lnet/minecraft/world/entity/projectile/Projectile;",
        )
        assertMethodExists(
            "net.minecraft.world.item.CrossbowItem",
            "getSupportedHeldProjectiles",
            "()Ljava/util/function/Predicate;",
        )
        assertMethodExists(
            "net.minecraft.world.item.CrossbowItem",
            "createProjectile",
            "(" +
                "Lnet/minecraft/world/level/Level;" +
                "Lnet/minecraft/world/entity/LivingEntity;" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "Z)Lnet/minecraft/world/entity/projectile/Projectile;",
        )
        assertMethodExists(
            "net.minecraft.world.item.CrossbowItem",
            "use",
            "(" +
                "Lnet/minecraft/world/level/Level;" +
                "Lnet/minecraft/world/entity/player/Player;" +
                "Lnet/minecraft/world/InteractionHand;" +
                ")Lnet/minecraft/world/InteractionResultHolder;",
        )
        assertMethodExists(
            "net.minecraft.world.item.CrossbowItem",
            "performShooting",
            "(" +
                "Lnet/minecraft/world/level/Level;" +
                "Lnet/minecraft/world/entity/LivingEntity;" +
                "Lnet/minecraft/world/InteractionHand;" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "FFLnet/minecraft/world/entity/LivingEntity;)V",
        )
        assertMethodExists(
            "net.minecraft.world.item.ItemStack",
            "releaseUsing",
            "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",
        )
        assertMethodExists(
            "net.minecraft.world.entity.Entity",
            "spawnAtLocation",
            "(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
        )
        assertMethodExists(
            "com.cobblemon.mod.common.item.PokeBallItem",
            "use",
            "(" +
                "Lnet/minecraft/world/level/Level;" +
                "Lnet/minecraft/world/entity/player/Player;" +
                "Lnet/minecraft/world/InteractionHand;" +
                ")Lnet/minecraft/world/InteractionResultHolder;",
        )
        assertMethodExists(
            "net.minecraft.client.renderer.entity.ItemRenderer",
            "getModel",
            "(" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "Lnet/minecraft/world/level/Level;" +
                "Lnet/minecraft/world/entity/LivingEntity;" +
                "I)Lnet/minecraft/client/resources/model/BakedModel;",
        )
        assertMethodExists(
            "net.minecraft.client.renderer.entity.ItemRenderer",
            "render",
            "(" +
                "Lnet/minecraft/world/item/ItemStack;" +
                "Lnet/minecraft/world/item/ItemDisplayContext;" +
                "ZLcom/mojang/blaze3d/vertex/PoseStack;" +
                "Lnet/minecraft/client/renderer/MultiBufferSource;" +
                "IILnet/minecraft/client/resources/model/BakedModel;)V",
        )

        val mixinsJson = com.google.gson.JsonParser.parseString(
            Files.readString(Path.of("src/main/resources/cobblemon_ball_launcher.mixins.json")),
        ).asJsonObject
        val commonMixins = mixinsJson.getAsJsonArray("mixins").map { it.asString }
        val clientMixins = mixinsJson.getAsJsonArray("client").map { it.asString }
        assertTrue(
            commonMixins.none {
                it.startsWith("client.")
            },
            "Client mixins must never be registered in common mixins array: $commonMixins",
        )
        assertTrue(clientMixins.contains("client.ItemRendererMixin"), "Expected client.ItemRendererMixin in client mixins array")

        val ballResource =
            Thread.currentThread().contextClassLoader.getResource(
                "com/cobblemon/mod/common/entity/pokeball/EmptyPokeBallEntity.class",
            )
        assertNotNull(ballResource, "Expected Cobblemon EmptyPokeBallEntity on test classpath")
    }

    private fun assertMethodExists(className: String, methodName: String, descriptor: String) {
        val resourcePath = className.replace('.', '/') + ".class"
        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(resourcePath)
        assertNotNull(stream, "Missing target class $className")
        val methods = mutableSetOf<String>()
        stream!!.use { input ->
            ClassReader(input).accept(
                object : ClassVisitor(Opcodes.ASM9) {
                    override fun visitMethod(
                        access: Int,
                        name: String,
                        desc: String,
                        signature: String?,
                        exceptions: Array<out String>?,
                    ): MethodVisitor? {
                        methods.add("$name$desc")
                        return null
                    }
                },
                ClassReader.SKIP_CODE or ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES,
            )
        }
        assertTrue(
            methods.contains("$methodName$descriptor"),
            "Missing target method $className#$methodName$descriptor (found: ${methods.filter { it.startsWith(methodName) }})",
        )
    }

    private fun scanClassReferences(reader: ClassReader, ownerClass: String, violations: MutableList<String>) {
        fun checkInternalName(internalName: String?) {
            if (internalName == null) return
            if (forbiddenServerPrefixes.any { internalName.startsWith(it) }) {
                violations.add("$ownerClass -> $internalName")
            }
        }

        fun checkDescriptor(desc: String?) {
            if (desc == null) return
            val type = Type.getType(desc)
            when (type.sort) {
                Type.OBJECT -> checkInternalName(type.internalName)

                Type.ARRAY -> if (type.elementType.sort == Type.OBJECT) checkInternalName(type.elementType.internalName)

                Type.METHOD -> {
                    checkDescriptor(type.returnType.descriptor)
                    type.argumentTypes.forEach { checkDescriptor(it.descriptor) }
                }
            }
        }

        reader.accept(
            object : ClassVisitor(Opcodes.ASM9) {
                override fun visit(
                    version: Int,
                    access: Int,
                    name: String,
                    signature: String?,
                    superName: String?,
                    interfaces: Array<out String>?,
                ) {
                    checkInternalName(superName)
                    interfaces?.forEach(::checkInternalName)
                }

                override fun visitMethod(
                    access: Int,
                    name: String,
                    descriptor: String,
                    signature: String?,
                    exceptions: Array<out String>?,
                ): MethodVisitor {
                    checkDescriptor(descriptor)
                    exceptions?.forEach(::checkInternalName)
                    return object : MethodVisitor(Opcodes.ASM9) {
                        override fun visitTypeInsn(opcode: Int, type: String) {
                            checkInternalName(type)
                        }

                        override fun visitFieldInsn(opcode: Int, owner: String, name: String, descriptor: String) {
                            checkInternalName(owner)
                            checkDescriptor(descriptor)
                        }

                        override fun visitMethodInsn(opcode: Int, owner: String, name: String, descriptor: String, isInterface: Boolean) {
                            checkInternalName(owner)
                            checkDescriptor(descriptor)
                        }
                    }
                }
            },
            ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES,
        )
    }
}
