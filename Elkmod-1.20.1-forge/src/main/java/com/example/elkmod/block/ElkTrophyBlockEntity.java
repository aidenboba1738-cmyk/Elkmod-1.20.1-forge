package com.example.elkmod.block;

import com.example.elkmod.entity.ElkGenes;
import com.example.elkmod.entity.ElkLook;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ElkTrophyBlockEntity extends BlockEntity {
    // Trophies that did not come from a real elk (creative mode, or placed before this existed) all show the
    // same neat 8-point bull with this seed, so they look identical every time you place them.
    public static final int DEFAULT_SEED = 424242;

    private ElkGenes genes = defaultGenes();
    private boolean bull = true;
    private int ageYears = 8;
    // Decides the exact rack shape. It is stored with the trophy (taken from the elk) instead of being
    // worked out from where the block is, so moving the trophy never changes how it looks.
    private int seed = DEFAULT_SEED;

    private static ElkGenes defaultGenes() {
        ElkGenes g = ElkGenes.random(RandomSource.create(20261206L));
        for (int i = 0; i < 2; i++) {
            g.potential[i] = 2;            // high potential
            g.tineBonus[i] = 0;
            g.antlerMass[i] = 1.1f;
            g.antlerLength[i] = 1.1f;
            g.symmetry[i] = 1.0f;          // even rack
            g.palmation[i] = 0f;
            g.dropTine[i] = 0f;
        }
        return g;
    }

    public ElkTrophyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELK_TROPHY.get(), pos, state);
    }

    public ElkLook getLook() { return ElkLook.of(genes, ageYears, bull, seed); }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag g = new CompoundTag();
        genes.save(g);
        tag.put("Genes", g);
        tag.putBoolean("Bull", bull);
        tag.putInt("Age", ageYears);
        tag.putInt("Seed", seed);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Genes")) genes = ElkGenes.load(tag.getCompound("Genes"));
        bull = tag.getBoolean("Bull");
        ageYears = tag.getInt("Age");
        seed = tag.contains("Seed") ? tag.getInt("Seed") : DEFAULT_SEED;
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
