package com.mcphonetacz.client.data;

/**
 * A gun pack that contributed at least one gun to the index.
 *
 * <p>Derived from the guns actually loaded, not from scanning a folder: what the phone
 * lists is always what TaCZ really has in memory.
 */
public record PackEntry(String namespace, String name, String version, int count) {
}
