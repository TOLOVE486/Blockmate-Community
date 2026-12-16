package com.team24.blockmate.ui;

/** One fixed colour per person, so avatars and bill share bars use the same colour for the same person. */
public final class PersonColors {

    // Muted tones that sit next to the teal accent; white text and icons stay readable on each.
    private static final int[] PALETTE = {
            0xFF2A8C7C, 0xFFC3553A, 0xFF4F6DB8, 0xFFB8933F, 0xFF8A5BA6, 0xFF3E8E4F, 0xFF6B7482, 0xFFB5577E
    };

    private PersonColors() {
    }

    public static int forPerson(long personId) {
        return PALETTE[(int) Math.floorMod(personId, (long) PALETTE.length)];
    }
}
