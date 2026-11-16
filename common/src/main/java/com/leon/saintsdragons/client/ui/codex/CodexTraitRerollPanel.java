package com.leon.saintsdragons.client.ui.codex;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.network.MessageDragonTraitRerollRequest;
import com.leon.saintsdragons.common.network.MessageDragonTraitRerollState;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.leon.saintsdragons.server.entity.trait.DragonTraitRegistry;
import com.leon.saintsdragons.server.entity.trait.DragonTraitReroll;
import com.leon.saintsdragons.server.entity.trait.DragonTraitDefinition;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;

import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

public final class CodexTraitRerollPanel {
    private static final ResourceLocation TEXTURE = SaintsDragonsCommon.rl("textures/gui/reroll/trait_reroll_box.png");
    private static final ResourceLocation GLOWING_EMITTER =
            SaintsDragonsCommon.rl("textures/particle/shared/emitters/glowing_emitter.png");
    private static final ResourceLocation STAR = SaintsDragonsCommon.rl("textures/particle/shared/stars/star.png");
    private static final ResourceLocation[] THINNING_CIRCLE = new ResourceLocation[12];
    private static final ResourceLocation[] VIOLET_SHATTER = new ResourceLocation[27];
    private static final ResourceLocation[] STAR_BURST_YELLOW = new ResourceLocation[17];
    static {
        for (int i = 0; i < THINNING_CIRCLE.length; i++) {
            THINNING_CIRCLE[i] = SaintsDragonsCommon.rl("textures/particle/shared/rings/circle_thinning/circle_thinning" + i + ".png");
        }
        for (int i = 0; i < VIOLET_SHATTER.length; i++) {
            VIOLET_SHATTER[i] = SaintsDragonsCommon.rl("textures/particle/shared/explosions/violet_shatter/violet_shatter" + i + ".png");
        }
        for (int i = 0; i < STAR_BURST_YELLOW.length; i++) {
            STAR_BURST_YELLOW[i] = SaintsDragonsCommon.rl("textures/particle/shared/explosions/star_burst_yellow/star_burst_yellow" + i + ".png");
        }
    }
    private static final int BASE_WIDTH = 176;
    private static final int FIELDS_OFFSET_X = 25;
    private static final int TRAIT_NAME_FIELD_X = 67;
    private static final int TRAIT_NAME_FIELD_WIDTH = 56;
    private static final int TIER_FIELD_X = 127;
    private static final int TIER_FIELD_WIDTH = 20;
    private static final int FIELD_Y = 54;
    private static final int FIELD_HEIGHT = 11;
    private static final int WIDTH = BASE_WIDTH + FIELDS_OFFSET_X;
    private static final int HEIGHT = 166;
    private static final int COLOR = CodexLayout.TEXT_COLOR;
    private static final BurstStyle TRAIT_BURST = new BurstStyle(24, 0xFFFFFF);
    private static final BurstStyle UNCOMMON_BURST = new BurstStyle(40, CodexTraitRarity.UNCOMMON.color());
    private static final BurstStyle RARE_BURST = new BurstStyle(UNCOMMON_BURST.count(), CodexTraitRarity.RARE.color(),
            new BurstAnimation(THINNING_CIRCLE, 64, 240L, 12.0F, 54.0F, CodexTraitRarity.RARE.color()));
    private static final BurstStyle EPIC_BURST = new BurstStyle(RARE_BURST.count(), CodexTraitRarity.EPIC.color(),
            new BurstAnimation(VIOLET_SHATTER, 96, 400L, 72.0F, 72.0F, 0xFFFFFF));
    private static final BurstStyle LEGENDARY_BURST = new BurstStyle(RARE_BURST.count(), CodexTraitRarity.LEGENDARY.color(),
            new BurstAnimation(STAR_BURST_YELLOW, 64, 320L, 72.0F, 72.0F, 0xFFFFFF), 12);
    private static final float INFO_TEXT_SCALE = 0.7F;
    private static final long TRAIT_SHUFFLE_DURATION_MS = 2600L;
    private static final long TRAIT_REVEAL_HOLD_MS = 250L;
    private static final long TIER_SHUFFLE_DURATION_MS = 2300L;
    private static final long RESULT_REVEAL_HOLD_MS = 250L;
    private static final long ROLL_DURATION_MS = TRAIT_SHUFFLE_DURATION_MS + TRAIT_REVEAL_HOLD_MS
            + TIER_SHUFFLE_DURATION_MS + RESULT_REVEAL_HOLD_MS;
    private static final long REQUEST_TIMEOUT_MS = 15000L;
    private static final long REVEAL_COLOR_HOLD_MS = 250L;
    private static final long REVEAL_COLOR_FADE_MS = 1000L;
    private static final double MAX_LANDING_OFFSET = 0.42D;
    private record Reel(List<String> frames, double landingOffset) {
        private Reel {
            frames = List.copyOf(frames);
        }
    }

    private record BurstParticle(float startX, float startY, float velocityX, float velocityY, float size, long lifetime) {
    }

    private record BurstAnimation(ResourceLocation[] frames, int textureSize, long duration, float startSize, float endSize, int color) {
    }

    private record BurstStyle(int count, int color, BurstAnimation animation, int starCount) {
        private BurstStyle(int count, int color) {
            this(count, color, null, 0);
        }

        private BurstStyle(int count, int color, BurstAnimation animation) {
            this(count, color, animation, 0);
        }
    }

    private record TwinkleStar(float startX, float startY, float velocityX, float velocityY, float size,
                               long delay, long lifetime, float phase, float frequency) {
    }

    private record EmitterBurst(long startedAt, int fieldX, int fieldWidth, BurstStyle style,
                                List<BurstParticle> particles, List<TwinkleStar> stars) {
    }

    private final UUID dragonId;
    private final int slot;
    private final long openedAt = Util.getMillis();
    private ResourceLocation currentTrait;
    private DragonTraitDefinition currentDefinition;
    private int currentTier;
    private List<MessageDragonTraitRerollState.Choice> choices = List.of();
    private DragonTraitReroll.Status status = DragonTraitReroll.Status.SUCCESS;
    private UUID requestId;
    private long requestedAt;
    private long rollStartedAt;
    private long revealStartedAt = -1L;
    private final Random shuffleRandom = new Random();
    private Reel traitReel;
    private Reel tierReel;
    private boolean skipTierRoll;
    private int lastTraitSoundFrame;
    private int lastTierSoundFrame;
    private long lastScrollSoundAt;
    private boolean traitAcquiredFeedbackPlayed;
    private long traitHighlightStartedAt = -1L;
    private long tierHighlightStartedAt = -1L;
    private final List<EmitterBurst> acquisitionBursts = new ArrayList<>();
    private boolean pending;
    private boolean rolling;
    private boolean closeRequested;
    private boolean timedOut;
    private MessageDragonTraitRerollState result;
    private int x;
    private int y;
    private int listOffset;

    public CodexTraitRerollPanel(CodexDragonEntry entry, int slot) {
        this.dragonId = entry.entityId();
        this.slot = slot;
        this.currentDefinition = entry.traits().get(slot - 1);
        this.currentTrait = currentDefinition.id();
        this.currentTier = DragonTraitRegistry.tier(currentTrait);
        request(false);
    }

    private void request(boolean roll) {
        requestId = UUID.randomUUID();
        requestedAt = Util.getMillis();
        pending = true;
        timedOut = false;
        NetworkHandler.sendToServer(new MessageDragonTraitRerollRequest(requestId, dragonId, slot, roll, currentTrait));
    }

    public void receive(MessageDragonTraitRerollState message) {
        if (!message.requestId().equals(requestId) || !message.dragonId().equals(dragonId) || message.slot() != slot) {
            return;
        }
        pending = false;
        if (message.rolled()) {
            if (rolling && result == null) {
                result = message;
                if (message.status() != DragonTraitReroll.Status.SUCCESS) {
                    rolling = false;
                    status = message.status();
                } else {
                    beginReveal(message);
                }
            }
        } else {
            status = message.status();
            choices = message.choices();
            listOffset = 0;
            if (message.currentTrait() != null) {
                currentTrait = message.currentTrait();
                currentTier = message.tier();
            }
            if (message.currentDefinition() != null) {
                currentDefinition = message.currentDefinition();
            }
        }
    }

    public void tick() {
        long now = Util.getMillis();
        if (pending && now - requestedAt >= REQUEST_TIMEOUT_MS) {
            pending = false;
            rolling = false;
            timedOut = true;
            requestId = null;
        }
        if (rolling && result != null && result.status() == DragonTraitReroll.Status.SUCCESS
                && revealStartedAt >= 0L && !traitAcquiredFeedbackPlayed
                && now - revealStartedAt >= TRAIT_SHUFFLE_DURATION_MS + TRAIT_REVEAL_HOLD_MS) {
            traitAcquiredFeedbackPlayed = true;
            playAcquired(now);
        }
        long revealDuration = skipTierRoll ? TRAIT_SHUFFLE_DURATION_MS + TRAIT_REVEAL_HOLD_MS : ROLL_DURATION_MS;
        if (rolling && result != null && revealStartedAt >= 0L && now - revealStartedAt >= revealDuration) {
            rolling = false;
            status = result.status();
            if (status == DragonTraitReroll.Status.SUCCESS) {
                tierHighlightStartedAt = now;
                if (!skipTierRoll) {
                    playTierAcquired(result.tier(), now);
                }
            }
            if (result.currentTrait() != null) {
                currentTrait = result.currentTrait();
                currentTier = result.tier();
            }
            if (result.currentDefinition() != null) {
                currentDefinition = result.currentDefinition();
            }
            result = null;
            request(false);
        }
    }

    public void startRoll() {
        if (rolling || pending) {
            return;
        }
        if (timedOut || status == DragonTraitReroll.Status.STALE_TRAIT) {
            playClick();
            request(false);
            return;
        }
        if (status != DragonTraitReroll.Status.SUCCESS || choices.isEmpty()) {
            return;
        }
        rolling = true;
        playClick();
        result = null;
        revealStartedAt = -1L;
        traitReel = null;
        tierReel = null;
        skipTierRoll = choices.stream().flatMap(choice -> choice.tiers().stream()).noneMatch(tier -> tier > currentTier);
        lastTraitSoundFrame = 0;
        lastTierSoundFrame = 0;
        lastScrollSoundAt = 0L;
        acquisitionBursts.clear();
        traitAcquiredFeedbackPlayed = false;
        traitHighlightStartedAt = -1L;
        tierHighlightStartedAt = -1L;
        rollStartedAt = Util.getMillis();
        request(true);
    }

    private void beginReveal(MessageDragonTraitRerollState message) {
        List<String> names = choices.stream().map(choice -> traitName(choice.definitions().get(0).id())).toList();
        traitReel = createReel(traitName(currentTrait), names, traitName(message.currentTrait()), 12, 18);

        List<Integer> allowedTiers = choices.stream()
                .filter(choice -> choice.definitions().stream().anyMatch(trait -> trait.id().equals(message.currentTrait())))
                .flatMap(choice -> choice.tiers().stream()).filter(tier -> tier >= currentTier).toList();
        skipTierRoll = !allowedTiers.isEmpty() && allowedTiers.stream().noneMatch(tier -> tier > currentTier);
        if (!skipTierRoll) {
            List<String> tiers = allowedTiers.stream().map(CodexTraitRerollPanel::roman).toList();
            tierReel = createReel("—", tiers, roman(message.tier()), 8, 12);
        }
        revealStartedAt = Util.getMillis();
    }

    private Reel createReel(String initial, List<String> candidates, String winner, int minSteps, int maxSteps) {
        List<String> pool = candidates.isEmpty() ? List.of(winner) : candidates;
        List<String> frames = new ArrayList<>();
        frames.add(initial);
        int steps = minSteps + shuffleRandom.nextInt(maxSteps - minSteps + 1);
        for (int i = 0; i < steps; i++) {
            frames.add(pickFrame(pool, frames.get(frames.size() - 1)));
        }
        if (pool.size() > 1 && frames.get(frames.size() - 1).equals(winner)) {
            frames.set(frames.size() - 1, pickFrame(pool, winner));
        }
        frames.add(winner);
        frames.add(pickFrame(pool, winner));
        return new Reel(frames, (shuffleRandom.nextDouble() * 2.0D - 1.0D) * MAX_LANDING_OFFSET);
    }

    private String pickFrame(List<String> pool, String previous) {
        int candidate = shuffleRandom.nextInt(pool.size());
        if (pool.size() > 1 && pool.get(candidate).equals(previous)) {
            candidate = (candidate + 1) % pool.size();
        }
        return pool.get(candidate);
    }

    public void render(GuiGraphics graphics, Font font, int width, int height, int mouseX, int mouseY) {
        long now = Util.getMillis();
        float slide = Math.min(1.0F, (now - openedAt) / 250.0F);
        slide = 1.0F - (float) Math.pow(1.0F - slide, 3.0D);
        x = (width - BASE_WIDTH) / 2;
        int targetY = (height - HEIGHT) / 2;
        y = Math.round(height + (targetY - height) * slide);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 500);
        graphics.fill(0, 0, width, height, 0x99000000);
        graphics.enableScissor(0, 0, width, height);
        drawBackground(graphics);
        graphics.drawString(font, "×", x + 161 + FIELDS_OFFSET_X, y + 11,
                contains(mouseX, mouseY, 157 + FIELDS_OFFSET_X, 8, 14, 14) ? 0xAA5522 : COLOR, false);
        for (int i = listOffset; i < Math.min(choices.size(), listOffset + 6); i++) {
            MessageDragonTraitRerollState.Choice choice = choices.get(i);
            ResourceLocation firstTier = new ResourceLocation(choice.family().getNamespace(),
                    choice.family().getPath() + "_" + choice.tiers().get(0));
            fitted(graphics, font, traitName(firstTier), x + 9, y + 36 + (i - listOffset) * 8, 44, 0.7F);
        }

        drawRollFields(graphics, font, now);
        if (rolling) {
            int frame = (int) ((now - rollStartedAt) / 300 % 3);
            int rollingWidth = 27 + frame * 2;
            graphics.pose().pushPose();
            graphics.pose().translate(x + TRAIT_NAME_FIELD_X + FIELDS_OFFSET_X
                    + (TRAIT_NAME_FIELD_WIDTH - rollingWidth) / 2.0F, y + 67, 0);
            textSprite(graphics, 0, 0, 36, 183 - frame * 8, rollingWidth, 8);
            graphics.pose().popPose();
        } else {
            textSprite(graphics, x + 67 + FIELDS_OFFSET_X, y + 42, 36, 190, 52, 8);
            boolean enabled = !pending && (timedOut || status == DragonTraitReroll.Status.STALE_TRAIT
                    || status == DragonTraitReroll.Status.SUCCESS && !choices.isEmpty());
            boolean hover = enabled && contains(mouseX, mouseY, 79 + FIELDS_OFFSET_X, 72, 32, 16);
            if (!enabled) {
                graphics.setColor(0.65F, 0.65F, 0.65F, 0.75F);
            }
            graphics.blit(TEXTURE, x + (hover ? 78 : 79) + FIELDS_OFFSET_X, y + (hover ? 71 : 72), 0, hover ? 184 : 167,
                    hover ? 34 : 32, hover ? 18 : 16, 256, 256);
            graphics.setColor(1, 1, 1, 1);
        }
        fitted(graphics, font, Component.translatable("saintsdragons.gui.trait_reroll.cost").getString(),
                x + 67 + FIELDS_OFFSET_X, y + 97, 95, INFO_TEXT_SCALE);
        if (timedOut || status != DragonTraitReroll.Status.SUCCESS) {
            String key = timedOut ? "timeout" : "status." + status.name().toLowerCase(Locale.ROOT);
            String message = Component.translatable("saintsdragons.gui.trait_reroll." + key).getString();
            fitted(graphics, font, message, x + 7, y + 119, WIDTH - 16, 0.7F);
        } else {
            wrapped(graphics, font, Component.translatable("saintsdragons.gui.trait_reroll.tier_safe"),
                    x + 67 + FIELDS_OFFSET_X, y + 107, 95, INFO_TEXT_SCALE);
        }
        graphics.disableScissor();
        drawAcquisitionBursts(graphics, now);
        drawTooltip(graphics, font, mouseX, mouseY);
        graphics.pose().popPose();
    }

    private void drawRollFields(GuiGraphics graphics, Font font, long now) {
        int nameX = x + TRAIT_NAME_FIELD_X + FIELDS_OFFSET_X;
        int tierX = x + TIER_FIELD_X + FIELDS_OFFSET_X;
        int fieldY = y + FIELD_Y;
        if (!rolling || revealStartedAt < 0L) {
            highlighted(graphics, font, traitName(currentTrait), nameX, fieldY, TRAIT_NAME_FIELD_WIDTH,
                    0xFFFFFF, traitHighlightStartedAt, now);
            highlighted(graphics, font, rolling && !skipTierRoll ? "—" : roman(currentTier),
                    tierX, fieldY, TIER_FIELD_WIDTH, CodexTraitRarity.forTier(currentTier).color(), tierHighlightStartedAt, now);
            return;
        }
        long elapsed = now - revealStartedAt;
        if (traitAcquiredFeedbackPlayed) {
            highlighted(graphics, font, traitName(result.currentTrait()), nameX, fieldY, TRAIT_NAME_FIELD_WIDTH,
                    0xFFFFFF, traitHighlightStartedAt, now);
        } else {
            playScrolling(traitReel, elapsed, TRAIT_SHUFFLE_DURATION_MS, TRAIT_REVEAL_HOLD_MS, false, now);
            reel(graphics, font, traitReel, elapsed, TRAIT_SHUFFLE_DURATION_MS, TRAIT_REVEAL_HOLD_MS,
                    nameX, fieldY, TRAIT_NAME_FIELD_WIDTH, FIELD_HEIGHT);
        }
        if (skipTierRoll) {
            centered(graphics, font, roman(currentTier), tierX, fieldY, TIER_FIELD_WIDTH, FIELD_HEIGHT, 0.85F);
            return;
        }
        long tierElapsed = elapsed - TRAIT_SHUFFLE_DURATION_MS - TRAIT_REVEAL_HOLD_MS;
        playScrolling(tierReel, tierElapsed, TIER_SHUFFLE_DURATION_MS, RESULT_REVEAL_HOLD_MS, true, now);
        reel(graphics, font, tierReel, tierElapsed, TIER_SHUFFLE_DURATION_MS, RESULT_REVEAL_HOLD_MS,
                tierX, fieldY, TIER_FIELD_WIDTH, FIELD_HEIGHT);
    }

    private static double reelPosition(Reel reel, long elapsed, long coastDuration, long settleDuration) {
        double landing = reel.frames().size() - 2 + reel.landingOffset();
        if (elapsed < coastDuration) {
            double t = Math.max(0.0D, Math.min(1.0D, elapsed / (double) coastDuration));
            double eased = 1.0D - Math.pow(1.0D - t, 4.0D) * (1.0D + 4.0D * t);
            return eased * landing;
        }
        double t = Math.max(0.0D, Math.min(1.0D, (elapsed - coastDuration) / (double) settleDuration));
        double eased = t * t * (3.0D - 2.0D * t);
        return landing + (Math.round(landing) - landing) * eased;
    }

    private void playScrolling(Reel reel, long elapsed, long coastDuration, long settleDuration, boolean tier, long now) {
        if (elapsed < 0L) {
            return;
        }
        int frame = (int) Math.round(reelPosition(reel, elapsed, coastDuration, settleDuration));
        int previous = tier ? lastTierSoundFrame : lastTraitSoundFrame;
        if (tier) {
            lastTierSoundFrame = frame;
        } else {
            lastTraitSoundFrame = frame;
        }
        if (frame != previous && now - lastScrollSoundAt >= 35L) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.SCROLLING.get(), 1.0F, 0.4F));
            lastScrollSoundAt = now;
        }
    }

    private void playTierAcquired(int tier, long now) {
        SoundEvent sound = switch (tier) {
            case 1 -> ModSounds.TIER_1_ACQUIRED.get();
            case 2 -> ModSounds.TIER_2_ACQUIRED.get();
            case 3 -> ModSounds.TIER_3_ACQUIRED.get();
            case 4 -> ModSounds.TIER_4_ACQUIRED.get();
            case 5 -> ModSounds.TIER_5_ACQUIRED.get();
            default -> null;
        };
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, 0.8F));
        }
        BurstStyle style = switch (tier) {
            case 1 -> TRAIT_BURST;
            case 2 -> UNCOMMON_BURST;
            case 3 -> RARE_BURST;
            case 4 -> EPIC_BURST;
            case 5 -> LEGENDARY_BURST;
            default -> null;
        };
        if (style != null) {
            startEmitterBurst(now, TIER_FIELD_X, TIER_FIELD_WIDTH, style);
        }
    }

    private void playAcquired(long now) {
        traitHighlightStartedAt = now;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.TRAIT_ACQUIRED.get(), 1.0F, 0.8F));
        startEmitterBurst(now, TRAIT_NAME_FIELD_X, TRAIT_NAME_FIELD_WIDTH, TRAIT_BURST);
    }

    private void startEmitterBurst(long now, int fieldX, int fieldWidth, BurstStyle style) {
        List<BurstParticle> particles = new ArrayList<>();
        for (int i = 0; i < style.count(); i++) {
            double angle = (i + shuffleRandom.nextDouble()) * Math.PI * 2.0D / style.count();
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            particles.add(new BurstParticle(cos * fieldWidth * 0.3F, sin * FIELD_HEIGHT * 0.4F,
                    cos * (35.0F + shuffleRandom.nextFloat() * 40.0F),
                    sin * (25.0F + shuffleRandom.nextFloat() * 30.0F) - 14.0F,
                    2.0F + shuffleRandom.nextFloat() * 3.0F, 650L + shuffleRandom.nextInt(451)));
        }
        List<TwinkleStar> stars = new ArrayList<>();
        for (int i = 0; i < style.starCount(); i++) {
            double angle = (i + shuffleRandom.nextDouble()) * Math.PI * 2.0D / style.starCount();
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            float radius = 10.0F + shuffleRandom.nextFloat() * 12.0F;
            stars.add(new TwinkleStar(cos * radius, sin * radius * 0.7F,
                    cos * (30.0F + shuffleRandom.nextFloat() * 30.0F),
                    sin * (25.0F + shuffleRandom.nextFloat() * 25.0F) - 10.0F,
                    6.0F + shuffleRandom.nextFloat() * 5.0F, shuffleRandom.nextInt(100),
                    750L + shuffleRandom.nextInt(251), shuffleRandom.nextFloat() * (float) Math.PI * 2.0F,
                    14.0F + shuffleRandom.nextFloat() * 10.0F));
        }
        acquisitionBursts.add(new EmitterBurst(now, fieldX, fieldWidth, style, List.copyOf(particles), List.copyOf(stars)));
    }

    private void drawAcquisitionBursts(GuiGraphics graphics, long now) {
        acquisitionBursts.removeIf(burst -> now - burst.startedAt() >= 1100L);
        if (acquisitionBursts.isEmpty()) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (EmitterBurst burst : acquisitionBursts) {
            long age = now - burst.startedAt();
            float travel = (float) ((1.0D - Math.exp(-3.0D * age / 1000.0D)) / 3.0D);
            float centerX = x + burst.fieldX() + FIELDS_OFFSET_X + burst.fieldWidth() / 2.0F;
            float centerY = y + FIELD_Y + FIELD_HEIGHT / 2.0F;
            int color = burst.style().color();
            float red = ((color >> 16) & 255) / 255.0F;
            float green = ((color >> 8) & 255) / 255.0F;
            float blue = (color & 255) / 255.0F;
            for (BurstParticle particle : burst.particles()) {
                float progress = age / (float) particle.lifetime();
                if (progress >= 1.0F) {
                    continue;
                }
                int size = Math.max(1, Math.round(particle.size() * (1.0F - progress * 0.4F)));
                graphics.setColor(red, green, blue, (1.0F - progress) * 0.95F);
                graphics.pose().pushPose();
                graphics.pose().translate(centerX + particle.startX() + particle.velocityX() * travel - size / 2.0F,
                        centerY + particle.startY() + particle.velocityY() * travel - size / 2.0F, 10);
                graphics.blit(GLOWING_EMITTER, 0, 0, size, size, 0, 0, 2, 2, 2, 2);
                graphics.pose().popPose();
            }
            BurstAnimation animation = burst.style().animation();
            if (animation != null && age < animation.duration()) {
                int frame = (int) (age * animation.frames().length / animation.duration());
                float progress = age / (float) animation.duration();
                int diameter = Math.round(animation.startSize() + (animation.endSize() - animation.startSize())
                        * (1.0F - (1.0F - progress) * (1.0F - progress)));
                int animationColor = animation.color();
                graphics.setColor(((animationColor >> 16) & 255) / 255.0F,
                        ((animationColor >> 8) & 255) / 255.0F, (animationColor & 255) / 255.0F,
                        (1.0F - progress) * 0.95F);
                graphics.pose().pushPose();
                graphics.pose().translate(centerX - diameter / 2.0F, centerY - diameter / 2.0F, 11);
                graphics.blit(animation.frames()[frame], 0, 0, diameter, diameter, 0, 0,
                        animation.textureSize(), animation.textureSize(), animation.textureSize(), animation.textureSize());
                graphics.pose().popPose();
            }
            for (TwinkleStar star : burst.stars()) {
                long starAge = age - star.delay();
                if (starAge < 0L || starAge >= star.lifetime()) {
                    continue;
                }
                float progress = starAge / (float) star.lifetime();
                float wave = 0.5F + 0.5F * (float) Math.sin(starAge / 1000.0F * star.frequency() + star.phase());
                float twinkle = 0.2F + 0.8F * wave * wave;
                float envelope = (float) Math.sin(Math.PI * progress);
                int size = Math.max(1, Math.round(star.size() * (0.6F + 0.4F * twinkle) * (1.0F - 0.3F * progress)));
                float starTravel = (float) ((1.0D - Math.exp(-3.0D * starAge / 1000.0D)) / 3.0D);
                graphics.setColor(red, green, blue, envelope * twinkle);
                graphics.pose().pushPose();
                graphics.pose().translate(centerX + star.startX() + star.velocityX() * starTravel - size / 2.0F,
                        centerY + star.startY() + star.velocityY() * starTravel - size / 2.0F, 12);
                graphics.blit(STAR, 0, 0, size, size, 0, 0, 128, 128, 128, 128);
                graphics.pose().popPose();
            }
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void reel(GuiGraphics graphics, Font font, Reel reel, long elapsed, long coastDuration, long settleDuration,
                             int x, int y, int width, int height) {
        List<String> frames = reel.frames();
        double position = reelPosition(reel, elapsed, coastDuration, settleDuration);
        int frame = (int) position;
        float offset = (float) (position - frame) * height;
        graphics.enableScissor(x, y, x + width, y + height);
        graphics.pose().pushPose();
        graphics.pose().translate(0, -offset, 0);
        centered(graphics, font, frames.get(frame), x, y, width, height, 0.85F);
        if (frame + 1 < frames.size()) {
            centered(graphics, font, frames.get(frame + 1), x, y + height, width, height, 0.85F);
        }
        graphics.pose().popPose();
        graphics.disableScissor();
    }

    private void drawTooltip(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        if (rolling || Util.getMillis() - openedAt < 250L) {
            return;
        }
        if (contains(mouseX, mouseY, TRAIT_NAME_FIELD_X + FIELDS_OFFSET_X, FIELD_Y, TRAIT_NAME_FIELD_WIDTH, FIELD_HEIGHT)
                || contains(mouseX, mouseY, TIER_FIELD_X + FIELDS_OFFSET_X, FIELD_Y, TIER_FIELD_WIDTH, FIELD_HEIGHT)) {
            graphics.renderComponentTooltip(font, CodexTraitTooltip.build(currentDefinition), mouseX, mouseY);
            return;
        }
        for (int i = listOffset; i < Math.min(choices.size(), listOffset + 6); i++) {
            if (!contains(mouseX, mouseY, 9, 36 + (i - listOffset) * 8, 44, 8)) {
                continue;
            }
            MessageDragonTraitRerollState.Choice choice = choices.get(i);
            int tierIndex = choice.tiers().indexOf(currentTier);
            if (tierIndex < 0) {
                return;
            }
            List<Component> lines = CodexTraitTooltip.build(choice.definitions().get(tierIndex));
            MutableComponent tiers = Component.empty();
            for (int tier : choice.tiers()) {
                if (tier < currentTier) {
                    continue;
                }
                if (!tiers.getSiblings().isEmpty()) {
                    tiers.append(", ");
                }
                tiers.append(Component.literal(roman(tier))
                        .withStyle(style -> style.withColor(CodexTraitRarity.forTier(tier).color())));
            }
            lines.add(Component.translatable("saintsdragons.gui.trait_reroll.possible_tiers", tiers));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
    }

    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || Util.getMillis() - openedAt < 250L) {
            return;
        }
        if (contains(mouseX, mouseY, 157 + FIELDS_OFFSET_X, 8, 14, 14)) {
            closeRequested = true;
        } else if (contains(mouseX, mouseY, 79 + FIELDS_OFFSET_X, 72, 32, 16)) {
            startRoll();
        }
    }

    public void mouseScrolled(double mouseX, double mouseY, double delta) {
        if (contains(mouseX, mouseY, 4, 33, 52, 57)) {
            listOffset = Math.max(0, Math.min(Math.max(0, choices.size() - 6), listOffset + (delta < 0 ? 1 : -1)));
        }
    }

    public boolean closeRequested() {
        return closeRequested;
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void drawBackground(GuiGraphics graphics) {
        graphics.blit(TEXTURE, x, y, 0, 0, 60, HEIGHT, 256, 256);
        graphics.blit(TEXTURE, x + 60, y, 1 + FIELDS_OFFSET_X, HEIGHT, 60, 0, 1, HEIGHT, 256, 256);
        graphics.blit(TEXTURE, x + 61 + FIELDS_OFFSET_X, y, 61, 0, BASE_WIDTH - 61, HEIGHT, 256, 256);
        graphics.fill(x + 60 + FIELDS_OFFSET_X, y + 10, x + 120 + FIELDS_OFFSET_X, y + 24, 0xFFFFF1E1);
        graphics.blit(TEXTURE, x + (WIDTH - 60) / 2, y + 10, 60, 10, 60, 14, 256, 256);
        graphics.fill(x + 67 + FIELDS_OFFSET_X, y + 130, x + 111 + FIELDS_OFFSET_X, y + 157, 0xFFFFF1E1);
        graphics.blit(TEXTURE, x + (WIDTH - 44) / 2, y + 130, 67, 130, 44, 27, 256, 256);
    }

    private boolean contains(double mouseX, double mouseY, int dx, int dy, int width, int height) {
        return mouseX >= x + dx && mouseX < x + dx + width && mouseY >= y + dy && mouseY < y + dy + height;
    }

    private static String traitName(ResourceLocation id) {
        return Component.translatable("trait." + id.getNamespace() + "." + id.getPath().replace('/', '.'))
                .getString().replaceFirst(" (?:I|II|III|IV|V)$", "");
    }

    private static String roman(int tier) {
        return switch (tier) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> "—";
        };
    }

    private static void centered(GuiGraphics graphics, Font font, String text, int x, int y,
                                 int width, int height, float maxScale) {
        centered(graphics, font, text, x, y, width, height, maxScale, COLOR, 0);
    }

    private static void highlighted(GuiGraphics graphics, Font font, String text, int x, int y, int width,
                                    int revealColor, long startedAt, long now) {
        long age = now - startedAt;
        float fade = startedAt < 0L ? 1.0F
                : Math.max(0.0F, Math.min(1.0F, (age - REVEAL_COLOR_HOLD_MS) / (float) REVEAL_COLOR_FADE_MS));
        fade = fade * fade * (3.0F - 2.0F * fade);
        int color = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = (revealColor >> shift) & 255;
            int to = (COLOR >> shift) & 255;
            color |= Math.round(from + (to - from) * fade) << shift;
        }
        centered(graphics, font, text, x, y, width, FIELD_HEIGHT, 0.85F, color, Math.round(255.0F * (1.0F - fade)));
    }

    private static void centered(GuiGraphics graphics, Font font, String text, int x, int y,
                                 int width, int height, float maxScale, int textColor, int outlineAlpha) {
        int textWidth = font.width(text);
        float scale = Math.min(maxScale, Math.min(width / (float) Math.max(1, textWidth), height / (float) font.lineHeight));
        graphics.pose().pushPose();
        graphics.pose().translate(x + (width - textWidth * scale) / 2.0F,
                y + (height - font.lineHeight * scale) / 2.0F, 0);
        graphics.pose().scale(scale, scale, 1);
        if (outlineAlpha > 3) {
            int outlineColor = (outlineAlpha << 24) | 0xFFFFFF;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if (dx != 0 || dy != 0) {
                        graphics.drawString(font, text, dx, dy, outlineColor, false);
                    }
                }
            }
        }
        graphics.pose().translate(0, 0, 1);
        graphics.drawString(font, text, 0, 0, textColor, false);
        graphics.pose().popPose();
    }

    private static void wrapped(GuiGraphics graphics, Font font, Component text, int x, int y, int width, float scale) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        int lineY = 0;
        for (var line : font.split(text, Math.max(1, (int) (width / scale)))) {
            graphics.drawString(font, line, 0, lineY, COLOR, false);
            lineY += font.lineHeight + 1;
        }
        graphics.pose().popPose();
    }

    private static void fitted(GuiGraphics graphics, Font font, String text, int x, int y, int width, float maxScale) {
        float scale = Math.min(maxScale, width / (float) Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, COLOR, false);
        graphics.pose().popPose();
    }

    private static void textSprite(GuiGraphics graphics, int x, int y, int u, int v, int width, int height) {
        graphics.setColor(0.36F, 0.23F, 0.07F, 1);
        graphics.blit(TEXTURE, x, y, u, v, width, height, 256, 256);
        graphics.setColor(1, 1, 1, 1);
    }
}
