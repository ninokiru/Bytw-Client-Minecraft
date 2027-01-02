/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.EnumSet;
import java.util.Map;

/** Result of a suspicion analysis pass over one chunk. */
public record SusResult(float score, EnumSet<SuspicionClass> types, Map<String, Object> metadata) {
}
