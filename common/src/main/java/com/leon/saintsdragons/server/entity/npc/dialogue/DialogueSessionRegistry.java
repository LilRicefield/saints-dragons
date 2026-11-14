package com.leon.saintsdragons.server.entity.npc.dialogue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.leon.saintsdragons.common.network.MessageDialogueClose;
import com.leon.saintsdragons.common.network.MessageDialogueOpen;
import com.leon.saintsdragons.common.network.NetworkHandler;
import com.leon.saintsdragons.common.item.AbstractDragonBinderItem;
import com.leon.saintsdragons.common.item.IvyOctopusPlushieItem;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.data.DragonCodexSavedData;
import com.leon.saintsdragons.server.entity.npc.IvyTheDragonMerchant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DialogueSessionRegistry {
    private static final double MAX_INTERACTION_DISTANCE_SQR = 64.0D;
    private static final String OWNS_DRAGON_FLAG_PREFIX = "owns_dragon:";
    private static final String OWNS_BABY_DRAGON_FLAG_PREFIX = "owns_baby_dragon:";
    private static final String OWNS_ADULT_DRAGON_FLAG_PREFIX = "owns_adult_dragon:";
    private static final String HAS_DRAGON_BINDER_FLAG = "has_dragon_binder";
    private static final String HAS_DRAGON_BINDER_FLAG_PREFIX = "has_dragon_binder:";
    private static final Set<String> ADVANCED_DRAGONS = Set.of("raevyx", "ignivorus", "volitans", "varasuchus");
    private static final Set<String> BASIC_EXTRA_DRAGONS = Set.of("stegonaut", "nulljaw");
    private static final Set<String> IVY_WORK_TOPIC_FLAGS = Set.of("work_dragons", "work_gardening", "work_expert");
    private static final Map<UUID, DialogueSession> SESSIONS = new ConcurrentHashMap<>();

    private DialogueSessionRegistry() {
    }

    public static void start(ServerPlayer player, IvyTheDragonMerchant ivy, DialogueDefinition dialogue) {
        start(player, ivy, dialogue, null);
    }

    public static void start(ServerPlayer player, IvyTheDragonMerchant ivy, DialogueDefinition dialogue, String chosenName) {
        DialogueDefinition.Node startNode = dialogue.startNode();
        if (startNode == null) {
            NetworkHandler.sendToPlayer(player, MessageDialogueClose.INSTANCE);
            return;
        }
        endForEntity(ivy);
        Set<String> flags = collectFlags(player, ivy, ivy.getRememberedDialogueFlags(player));
        SESSIONS.put(player.getUUID(), new DialogueSession(ivy.getId(), dialogue.id(), dialogue.start(), chosenName, flags));
        sendNode(player, ivy.getId(), dialogue, dialogue.start(), startNode, chosenName, flags);
    }

    public static boolean tryResumeInterrupted(ServerPlayer player, IvyTheDragonMerchant ivy) {
        IvyTheDragonMerchant.DialogueResumePoint resumePoint = ivy.getRememberedDialogueResume(player);
        if (resumePoint == null) {
            return false;
        }
        DialogueDefinition dialogue = DialogueRegistry.get(resumePoint.dialogueId());
        DialogueDefinition.Node node = dialogue == null ? null : dialogue.nodes().get(resumePoint.nodeId());
        if (dialogue == null || !dialogue.resume().enabled() || node == null || !isResumeSafeNode(node)) {
            ivy.clearRememberedDialogueResume(player.getUUID(), resumePoint.dialogueId());
            return false;
        }
        if (!isValidSpeaker(player, ivy)) {
            return false;
        }
        Set<String> flags = collectFlags(player, ivy, ivy.getRememberedDialogueFlags(player));
        if (!flags.containsAll(dialogue.resume().requiresAllFlags())) {
            return false;
        }
        if (visibleChoices(node, flags).isEmpty()) {
            ivy.clearRememberedDialogueResume(player.getUUID(), dialogue.id());
            return false;
        }
        endForEntity(ivy);
        String chosenName = ivy.getRememberedDialogueName(player);
        SESSIONS.put(player.getUUID(), new DialogueSession(
                ivy.getId(), dialogue.id(), resumePoint.nodeId(), chosenName, flags, true));
        sendResumeIntro(player, ivy.getId(), dialogue, resumePoint.nodeId(), node, chosenName);
        return true;
    }

    public static void suspend(ServerPlayer player) {
        DialogueSession session = SESSIONS.remove(player.getUUID());
        if (session == null) {
            return;
        }
        Entity entity = player.level().getEntity(session.entityId());
        if (entity instanceof IvyTheDragonMerchant ivy) {
            rememberResumePoint(ivy, player.getUUID(), session);
            ivy.exitDialogueExpressionAnimation();
        }
    }

    public static void suspend(ServerPlayer player, int entityId) {
        DialogueSession session = SESSIONS.get(player.getUUID());
        if (session == null || session.entityId() != entityId) {
            return;
        }
        suspend(player);
    }

    public static void choose(ServerPlayer player, int entityId, int choiceIndex) {
        DialogueSession session = SESSIONS.get(player.getUUID());
        if (session == null || session.entityId() != entityId) {
            return;
        }
        Entity entity = player.level().getEntity(entityId);
        if (!(entity instanceof IvyTheDragonMerchant ivy) || player.distanceToSqr(entity) > MAX_INTERACTION_DISTANCE_SQR) {
            end(player);
            return;
        }
        DialogueDefinition dialogue = DialogueRegistry.get(session.dialogueId());
        if (dialogue == null) {
            end(player);
            return;
        }
        if (session.interruptionIntro()) {
            continueInterrupted(player, ivy, session, dialogue, choiceIndex);
            return;
        }
        DialogueDefinition.Node currentNode = dialogue.nodes().get(session.nodeId());
        if (currentNode != null && currentNode.requestsNameInput()) {
            return;
        }
        if (currentNode == null || currentNode.isEnd()) {
            end(player);
            return;
        }
        Set<String> currentFlags = collectFlags(player, ivy, mergedFlags(session.flags(), ivy.getRememberedDialogueFlags(player)));
        List<DialogueDefinition.Choice> visibleChoices = visibleChoices(currentNode, currentFlags);
        if (choiceIndex < 0 || choiceIndex >= visibleChoices.size()) {
            end(player);
            return;
        }
        DialogueDefinition.Choice choice = visibleChoices.get(choiceIndex);
        Set<String> nextFlags = withChoiceFlag(currentFlags, choice);
        if (!choice.setFlag().isBlank()) {
            ivy.rememberDialogueFlag(player, choice.setFlag());
        }
        if (!choice.impression().isBlank()) {
            ivy.rememberDialogueImpression(player, choice.impression());
        }
        ResolvedTarget target = resolveTarget(dialogue, choice.next());
        if (target == null) {
            end(player);
            return;
        }
        if (currentNode.opensTrade()) {
            removeSession(player, true);
            NetworkHandler.sendToPlayer(player, MessageDialogueClose.INSTANCE);
            ivy.openDialogueTrade(player, target.dialogue().id(), target.nodeId());
            return;
        }
        if (currentNode.opensInventory()) {
            removeSession(player, true);
            NetworkHandler.sendToPlayer(player, MessageDialogueClose.INSTANCE);
            ivy.openDialogueInventory(player);
            return;
        }
        if (target.node().usesPlayerName()) {
            String chosenName = player.getGameProfile().getName();
            ivy.rememberDialogueName(player, chosenName);
            continueWithChosenName(player, entityId, target.dialogue(), target.node(), chosenName, nextFlags);
            return;
        }
        if (!applyNodeAction(player, ivy, target.node())) {
            end(player);
            return;
        }
        SESSIONS.put(player.getUUID(), new DialogueSession(entityId, target.dialogue().id(), target.nodeId(), session.chosenName(), nextFlags));
        sendNode(player, entityId, target.dialogue(), target.nodeId(), target.node(), session.chosenName(), nextFlags);
    }

    public static void submitName(ServerPlayer player, int entityId, String rawName) {
        DialogueSession session = SESSIONS.get(player.getUUID());
        if (session == null || session.entityId() != entityId) {
            return;
        }
        Entity entity = player.level().getEntity(entityId);
        if (!(entity instanceof IvyTheDragonMerchant ivy) || !isValidSpeaker(player, ivy)) {
            end(player);
            return;
        }
        DialogueDefinition dialogue = DialogueRegistry.get(session.dialogueId());
        if (dialogue == null) {
            end(player);
            return;
        }
        DialogueDefinition.Node currentNode = dialogue.nodes().get(session.nodeId());
        if (currentNode == null || !currentNode.requestsNameInput() || currentNode.choices().isEmpty()) {
            end(player);
            return;
        }
        String name = sanitizeName(rawName);
        if (name.isBlank()) {
            name = player.getGameProfile().getName();
        }
        ivy.rememberDialogueName(player, name);
        continueWithChosenName(player, entityId, dialogue, currentNode, name, session.flags());
    }

    public static void resume(ServerPlayer player, IvyTheDragonMerchant ivy, ResourceLocation dialogueId, String nodeId) {
        DialogueDefinition dialogue = DialogueRegistry.get(dialogueId);
        if (dialogue == null) {
            return;
        }
        DialogueDefinition.Node node = dialogue.nodes().get(nodeId);
        if (node == null || !isValidSpeaker(player, ivy)) {
            return;
        }
        endForEntity(ivy);
        String chosenName = ivy.getRememberedDialogueName(player);
        Set<String> flags = ivy.getRememberedDialogueFlags(player);
        flags = collectFlags(player, ivy, flags);
        if (!applyNodeAction(player, ivy, node)) {
            end(player);
            return;
        }
        SESSIONS.put(player.getUUID(), new DialogueSession(ivy.getId(), dialogue.id(), nodeId, chosenName, flags));
        sendNode(player, ivy.getId(), dialogue, nodeId, node, chosenName, flags);
    }

    public static void end(ServerPlayer player) {
        removeSession(player, true);
        NetworkHandler.sendToPlayer(player, MessageDialogueClose.INSTANCE);
    }

    public static void end(ServerPlayer player, int entityId) {
        DialogueSession session = SESSIONS.get(player.getUUID());
        if (session == null || session.entityId() != entityId) {
            return;
        }
        end(player);
    }

    public static void endForEntity(IvyTheDragonMerchant ivy) {
        for (Map.Entry<UUID, DialogueSession> entry : SESSIONS.entrySet()) {
            if (entry.getValue().entityId() != ivy.getId()) {
                continue;
            }
            ServerPlayer player = getPlayer(ivy, entry.getKey());
            if (player != null) {
                end(player);
            } else {
                suspend(ivy, entry.getKey(), entry.getValue());
            }
        }
    }

    public static ServerPlayer getSpeaker(IvyTheDragonMerchant ivy) {
        for (Map.Entry<UUID, DialogueSession> entry : SESSIONS.entrySet()) {
            DialogueSession session = entry.getValue();
            if (session.entityId() != ivy.getId()) {
                continue;
            }
            ServerPlayer player = getPlayer(ivy, entry.getKey());
            if (player == null || !isValidSpeaker(player, ivy)) {
                if (player != null) {
                    end(player);
                } else {
                    suspend(ivy, entry.getKey(), session);
                }
                continue;
            }
            return player;
        }
        return null;
    }

    public static boolean hasSpeaker(IvyTheDragonMerchant ivy) {
        return getSpeaker(ivy) != null;
    }

    private static ServerPlayer getPlayer(IvyTheDragonMerchant ivy, UUID uuid) {
        if (ivy.level().getServer() == null) {
            return null;
        }
        return ivy.level().getServer().getPlayerList().getPlayer(uuid);
    }

    private static void removeSession(ServerPlayer player, boolean exitExpression) {
        DialogueSession session = SESSIONS.remove(player.getUUID());
        if (exitExpression && session != null && player.level().getEntity(session.entityId()) instanceof IvyTheDragonMerchant ivy) {
            ivy.clearRememberedDialogueResume(player.getUUID(), session.dialogueId());
            ivy.exitDialogueExpressionAnimation();
        }
    }

    private static void removeSession(IvyTheDragonMerchant ivy, UUID playerUuid, boolean exitExpression) {
        DialogueSession session = SESSIONS.remove(playerUuid);
        if (exitExpression && session != null && session.entityId() == ivy.getId()) {
            ivy.clearRememberedDialogueResume(playerUuid, session.dialogueId());
            ivy.exitDialogueExpressionAnimation();
        }
    }

    private static void suspend(IvyTheDragonMerchant ivy, UUID playerUuid, DialogueSession session) {
        if (!SESSIONS.remove(playerUuid, session)) {
            return;
        }
        rememberResumePoint(ivy, playerUuid, session);
        ivy.exitDialogueExpressionAnimation();
    }

    private static void rememberResumePoint(IvyTheDragonMerchant ivy, UUID playerUuid, DialogueSession session) {
        DialogueDefinition dialogue = DialogueRegistry.get(session.dialogueId());
        DialogueDefinition.Node node = dialogue == null ? null : dialogue.nodes().get(session.nodeId());
        if (dialogue != null && dialogue.resume().enabled() && node != null && isResumeSafeNode(node)) {
            ivy.rememberDialogueResume(playerUuid, dialogue.id(), session.nodeId());
        }
    }

    private static boolean isValidSpeaker(ServerPlayer player, IvyTheDragonMerchant ivy) {
        return player.isAlive()
                && !player.isSpectator()
                && ivy.isAlive()
                && player.level() == ivy.level()
                && player.distanceToSqr(ivy) <= MAX_INTERACTION_DISTANCE_SQR;
    }

    private static void continueWithChosenName(ServerPlayer player,
                                               int entityId,
                                               DialogueDefinition dialogue,
                                               DialogueDefinition.Node actionNode,
                                               String chosenName,
                                               Set<String> flags) {
        Entity entity = player.level().getEntity(entityId);
        IvyTheDragonMerchant ivy = entity instanceof IvyTheDragonMerchant ivyEntity ? ivyEntity : null;
        Set<String> currentFlags = ivy == null ? flags : collectFlags(player, ivy, flags);
        List<DialogueDefinition.Choice> choices = visibleChoices(actionNode, currentFlags);
        if (choices.isEmpty()) {
            end(player);
            return;
        }
        DialogueDefinition.Choice choice = choices.get(0);
        Set<String> nextFlags = withChoiceFlag(currentFlags, choice);
        if (ivy != null && !choice.setFlag().isBlank()) {
            ivy.rememberDialogueFlag(player, choice.setFlag());
        }
        ResolvedTarget target = resolveTarget(dialogue, choice.next());
        if (target == null) {
            end(player);
            return;
        }
        if (ivy != null && !applyNodeAction(player, ivy, target.node())) {
            end(player);
            return;
        }
        SESSIONS.put(player.getUUID(), new DialogueSession(entityId, target.dialogue().id(), target.nodeId(), chosenName, nextFlags));
        sendNode(player, entityId, target.dialogue(), target.nodeId(), target.node(), chosenName, nextFlags);
    }

    private static void continueInterrupted(ServerPlayer player,
                                            IvyTheDragonMerchant ivy,
                                            DialogueSession session,
                                            DialogueDefinition dialogue,
                                            int choiceIndex) {
        DialogueDefinition.Node node = dialogue.nodes().get(session.nodeId());
        Set<String> flags = collectFlags(player, ivy,
                mergedFlags(session.flags(), ivy.getRememberedDialogueFlags(player)));
        if (choiceIndex != 0
                || node == null
                || !isResumeSafeNode(node)
                || !flags.containsAll(dialogue.resume().requiresAllFlags())
                || visibleChoices(node, flags).isEmpty()) {
            end(player);
            return;
        }
        ivy.clearRememberedDialogueResume(player.getUUID(), dialogue.id());
        SESSIONS.put(player.getUUID(), new DialogueSession(
                ivy.getId(), dialogue.id(), session.nodeId(), session.chosenName(), flags));
        sendNode(player, ivy.getId(), dialogue, session.nodeId(), node, session.chosenName(), flags);
    }

    private static ResolvedTarget resolveTarget(DialogueDefinition currentDialogue, String next) {
        DialogueTargetReference reference = DialogueTargetReference.parse(currentDialogue.id(), next);
        if (reference == null) {
            return null;
        }
        DialogueDefinition dialogue = reference.external() ? DialogueRegistry.get(reference.dialogueId()) : currentDialogue;
        if (dialogue == null) {
            return null;
        }
        DialogueDefinition.Node node = dialogue.nodes().get(reference.nodeId());
        return node == null ? null : new ResolvedTarget(dialogue, reference.nodeId(), node);
    }

    private static void sendNode(ServerPlayer player,
                                 int entityId,
                                 DialogueDefinition dialogue,
                                 String nodeId,
                                 DialogueDefinition.Node node,
                                 String chosenName,
                                 Set<String> flags) {
        Component selectedText = node.selectText();
        DialogueDefinition.Node resolvedNode = new DialogueDefinition.Node(
                node.speaker(),
                chosenName == null ? selectedText : resolveName(selectedText, chosenName),
                visibleChoices(node, flags),
                node.type()
        );
        NetworkHandler.sendToPlayer(player, MessageDialogueOpen.fromNode(entityId, dialogue.id(), nodeId, resolvedNode));
    }

    private static void sendResumeIntro(ServerPlayer player,
                                        int entityId,
                                        DialogueDefinition dialogue,
                                        String nodeId,
                                        DialogueDefinition.Node resumedNode,
                                        String chosenName) {
        Component text = dialogue.resume().selectText();
        DialogueDefinition.Node introNode = new DialogueDefinition.Node(
                resumedNode.speaker(),
                chosenName == null ? text : resolveName(text, chosenName),
                List.of(new DialogueDefinition.Choice(Component.literal("..."), nodeId)),
                DialogueDefinition.Type.DEFAULT
        );
        NetworkHandler.sendToPlayer(player,
                MessageDialogueOpen.fromNode(entityId, dialogue.id(), nodeId, introNode));
    }

    private static boolean isResumeSafeNode(DialogueDefinition.Node node) {
        return switch (node.type()) {
            case DEFAULT,
                 IVY_EMBARRASSED,
                 IVY_SIGH,
                 IVY_HMM_TRADER,
                 IVY_HMM_GARDENER,
                 IVY_HMM_DRAGON_ADVICE,
                 IVY_HMM_EXIT_TO_IDLE -> true;
            default -> false;
        };
    }

    private static List<DialogueDefinition.Choice> visibleChoices(DialogueDefinition.Node node, Set<String> flags) {
        return node.choices().stream()
                .filter(choice -> choice.requiresFlag().isBlank() || flags.contains(choice.requiresFlag()))
                .filter(choice -> choice.requiresAllFlags().isEmpty() || flags.containsAll(choice.requiresAllFlags()))
                .filter(choice -> choice.hiddenIfFlag().isBlank() || !flags.contains(choice.hiddenIfFlag()))
                .filter(choice -> choice.hiddenIfAllFlags().isEmpty() || !flags.containsAll(choice.hiddenIfAllFlags()))
                .toList();
    }

    private static Set<String> withChoiceFlag(Set<String> flags, DialogueDefinition.Choice choice) {
        if (choice.setFlag().isBlank() || flags.contains(choice.setFlag())) {
            return flags;
        }
        Set<String> nextFlags = new HashSet<>(flags);
        nextFlags.add(choice.setFlag());
        return nextFlags;
    }

    private static Set<String> mergedFlags(Set<String> sessionFlags, Set<String> rememberedFlags) {
        if (rememberedFlags.isEmpty()) {
            return sessionFlags;
        }
        if (sessionFlags.isEmpty()) {
            return rememberedFlags;
        }
        Set<String> flags = new HashSet<>(sessionFlags);
        flags.addAll(rememberedFlags);
        return flags;
    }

    private static Set<String> collectFlags(ServerPlayer player, IvyTheDragonMerchant ivy, Set<String> baseFlags) {
        Set<String> flags = new HashSet<>(baseFlags);
        flags.add("dimension:" + player.serverLevel().dimension().location());
        if (flags.containsAll(IVY_WORK_TOPIC_FLAGS)) {
            flags.add("known_work_done");
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!(stack.getItem() instanceof AbstractDragonBinderItem<?>)) {
                continue;
            }
            String binderPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if (!binderPath.endsWith("_binder")) {
                continue;
            }
            String dragonType = binderPath.substring(0, binderPath.length() - "_binder".length());
            flags.add(HAS_DRAGON_BINDER_FLAG);
            flags.add(HAS_DRAGON_BINDER_FLAG_PREFIX + dragonType);
        }
        List<DragonCodexSavedData.DragonCodexEntry> entries = DragonCodexSavedData.get(player.serverLevel()).getEntriesFor(player);
        boolean hasCindervane = false;
        boolean hasAdvanced = false;
        boolean hasBasicExtra = false;
        for (DragonCodexSavedData.DragonCodexEntry entry : entries) {
            String dragonType = entry.dragonType();
            if (dragonType == null || dragonType.isBlank()) {
                continue;
            }
            flags.add(OWNS_DRAGON_FLAG_PREFIX + dragonType);
            flags.add((entry.isBaby() ? OWNS_BABY_DRAGON_FLAG_PREFIX : OWNS_ADULT_DRAGON_FLAG_PREFIX) + dragonType);
            if ("cindervane".equals(dragonType)) {
                hasCindervane = true;
            }
            if (ADVANCED_DRAGONS.contains(dragonType)) {
                hasAdvanced = true;
            }
            if (BASIC_EXTRA_DRAGONS.contains(dragonType)) {
                hasBasicExtra = true;
            }
        }
        if (hasCindervane) {
            flags.add("has_tamed_cindervane");
        }
        if (hasAdvanced) {
            flags.add("has_advanced_dragon");
        }
        if (hasBasicExtra) {
            flags.add("has_basic_extra_dragon");
        }
        if (ivy.isTame() && ivy.isOwnedBy(player)) {
            flags.add("ivy_recruited");
            IvyTheDragonMerchant.CompanionCommand command = ivy.getCompanionCommand();
            if (command == IvyTheDragonMerchant.CompanionCommand.STAY) {
                flags.add("ivy_command_stay");
            } else if (command == IvyTheDragonMerchant.CompanionCommand.WANDER) {
                flags.add("ivy_command_wander");
            } else if (command == IvyTheDragonMerchant.CompanionCommand.FOLLOW) {
                flags.add("ivy_command_follow");
            }
        }
        return flags;
    }

    private static boolean applyNodeAction(ServerPlayer player, IvyTheDragonMerchant ivy, DialogueDefinition.Node node) {
        if (node.recruitsIvy()) {
            if (!ivy.recruitAsCompanion(player)) return false;
            ivy.rememberDialogueFlag(player, "ivy_recruited");
            ivy.rememberDialogueFlag(player, "cindervane_quest_completed");
        }
        if (node.givesIvyPlushie() && !hasUsableIvyPlushie(player, ivy)) {
            ItemStack plushie = new ItemStack(ModItems.IVY_OCTOPUS_PLUSHIE.get());
            IvyOctopusPlushieItem.bindTo(plushie, ivy, player);
            if (!player.getInventory().add(plushie)) {
                player.drop(plushie, false);
            }
        }
        String animationTrigger = node.ivyAnimationTrigger();
        if (!animationTrigger.isBlank()) {
            ivy.playDialogueAnimation(animationTrigger);
        }
        return true;
    }

    private static boolean hasUsableIvyPlushie(ServerPlayer player, IvyTheDragonMerchant ivy) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (IvyOctopusPlushieItem.canRepresent(player.getInventory().getItem(slot), ivy, player)) {
                return true;
            }
        }
        return false;
    }

    private static Component resolveName(Component component, String chosenName) {
        JsonElement resolvedJson = replaceNamePlaceholder(Component.Serializer.toJsonTree(component), chosenName);
        Component resolved = Component.Serializer.fromJson(resolvedJson);
        return resolved == null ? component : resolved;
    }

    private static JsonElement replaceNamePlaceholder(JsonElement element, String chosenName) {
        if (element.isJsonPrimitive()) {
            JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isString() && primitive.getAsString().contains("{name}")) {
                return new JsonPrimitive(primitive.getAsString().replace("{name}", chosenName));
            }
            return element;
        }
        if (element.isJsonArray()) {
            JsonArray resolved = new JsonArray();
            for (JsonElement child : element.getAsJsonArray()) {
                resolved.add(replaceNamePlaceholder(child, chosenName));
            }
            return resolved;
        }
        if (element.isJsonObject()) {
            JsonObject resolved = new JsonObject();
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                resolved.add(entry.getKey(), replaceNamePlaceholder(entry.getValue(), chosenName));
            }
            return resolved;
        }
        return element;
    }

    private static String sanitizeName(String rawName) {
        StringBuilder builder = new StringBuilder();
        int nonWhitespace = 0;
        for (int offset = 0; offset < rawName.length(); ) {
            int codePoint = rawName.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (!Character.isISOControl(codePoint)) {
                builder.appendCodePoint(codePoint);
                if (!Character.isWhitespace(codePoint)) {
                    nonWhitespace++;
                    if (nonWhitespace >= 50) {
                        break;
                    }
                }
            }
        }
        return builder.toString().trim().replaceAll("\\s+", " ");
    }

    private record ResolvedTarget(DialogueDefinition dialogue, String nodeId, DialogueDefinition.Node node) {
    }
}
