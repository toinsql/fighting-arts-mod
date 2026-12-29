package fightingarts.client;

import fightingarts.MobFrame;

public final class MobClipCheck {
    public static void verify(MobFrame frame) {
        for (boolean impact : new boolean[]{false,true}) {
            var name = MobPresentation.clip(frame,impact);
            var track = MobPresentation.track(frame.style(),name);
            if (track.clip() == null || track.rig().isEmpty() || name.equals("idle"))
                throw new AssertionError("FA-KIT missing " + frame.style() + "/" + name);
            track.clip().sampleOnce(track.clip().length()*.55);
        }
    }
}
