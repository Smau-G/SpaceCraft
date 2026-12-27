package dev.spacecraft.life.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.kinetic.DynamoEntity;
import dev.spacecraft.life.probe.ScannerEntity;
import dev.spacecraft.life.ship.Walls;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Conferencias em servidor sem tela: ./gradlew runGameTestServer. */
@GameTestHolder(SpaceCraft.ID)
@PrefixGameTestTemplate(false)
public final class ServerChecks {
    @GameTest(template = "vazio") public static void recipes(GameTestHelper t) {
        long n = t.getLevel().getRecipeManager().getRecipes().stream().filter(h -> h.id().getNamespace().equals(SpaceCraft.ID)).count();
        t.assertTrue(n >= 200, "receitas: " + n);
        t.succeed();
    }

    @GameTest(template = "vazio") public static void walls(GameTestHelper t) {
        t.assertTrue(Walls.of(LifeContent.HULL.get().defaultBlockState()).strength() == 3, "lista de paredes nao carregou");
        t.assertTrue(Walls.of(Blocks.WHITE_WOOL.defaultBlockState()).insulation() == 3 && Walls.of(Blocks.GLASS.defaultBlockState()).insulation() == 0.2F, "valor pelo material");
        t.succeed();
    }

    @GameTest(template = "vazio", timeoutTicks = 400) public static void spin(GameTestHelper t) {
        BlockPos motor = new BlockPos(1, 2, 1), dynamo = motor.east();
        t.setBlock(motor, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:creative_motor")).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        t.setBlock(dynamo, LifeContent.DYNAMO.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        t.succeedWhen(() -> t.assertTrue(((DynamoEntity) t.getBlockEntity(dynamo)).rate() > 0, "dinamo parado"));
    }

    @GameTest(template = "vazio", timeoutTicks = 400) public static void scanner(GameTestHelper t) {
        BlockPos at = new BlockPos(2, 2, 1);
        t.setBlock(at, LifeContent.SCANNER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        t.setBlock(at.south(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:creative_motor")).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        t.succeedWhen(() -> t.assertTrue(((ScannerEntity) t.getBlockEntity(at)).work > 0, "analisador parado"));
    }
}
